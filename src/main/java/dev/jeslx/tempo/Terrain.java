package dev.jeslx.tempo;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** One shared journal per dimension. A recovered block consumes its drops exactly once. */
public final class Terrain {
    private static final Map<ServerLevel, Terrain> levels = new IdentityHashMap<>();
    private static final int LIMIT = 4096;
    private static final int RADIUS = 12;
    // Only ordinary solid materials. No inventories, ores, redstone, falling blocks or fluids.
    private static final Set<Block> materials = Set.of(
            Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT, Blocks.PODZOL,
            Blocks.MYCELIUM, Blocks.DIRT_PATH, Blocks.CLAY, Blocks.MUD, Blocks.PACKED_MUD,
            Blocks.STONE, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.STONE_BRICKS,
            Blocks.GRANITE, Blocks.DIORITE, Blocks.ANDESITE, Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE,
            Blocks.TUFF, Blocks.CALCITE, Blocks.SANDSTONE, Blocks.RED_SANDSTONE, Blocks.NETHERRACK,
            Blocks.END_STONE, Blocks.BLACKSTONE, Blocks.BASALT, Blocks.BRICKS, Blocks.GLASS,
            Blocks.OAK_LOG, Blocks.SPRUCE_LOG, Blocks.BIRCH_LOG, Blocks.DARK_OAK_LOG, Blocks.JUNGLE_LOG,
            Blocks.ACACIA_LOG, Blocks.CHERRY_LOG, Blocks.MANGROVE_LOG, Blocks.OAK_PLANKS,
            Blocks.SPRUCE_PLANKS, Blocks.BIRCH_PLANKS, Blocks.DARK_OAK_PLANKS, Blocks.JUNGLE_PLANKS,
            Blocks.ACACIA_PLANKS, Blocks.CHERRY_PLANKS, Blocks.MANGROVE_PLANKS);
    private record Drop(ItemStack stack, BlockPos pos) {}
    private record Change(BlockPos pos, BlockState state, long tick, Set<UUID> witnesses,
                          List<Drop> loot, boolean rescued) {
        void release(ServerLevel level) {
            for (var d : loot) Block.popResource(level, d.pos, d.stack);
        }
    }
    private final Map<BlockPos, Change> pending = new LinkedHashMap<>();
    private final List<Change> cancelled = new ArrayList<>();
    private final Set<Entity> fatalSources = Collections.newSetFromMap(new IdentityHashMap<>());

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (var level : List.copyOf(levels.keySet())) levels.get(level).finish(level);
        });
        ServerChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> {
            var journal = levels.get(level);
            if (journal == null) return;
            var cp = chunk.getPos();
            for (var c : List.copyOf(journal.pending.values())) {
                if (cp.equals(new net.minecraft.world.level.ChunkPos(c.pos.getX() >> 4, c.pos.getZ() >> 4)))
                    journal.release(level, c);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            levels.forEach((level, journal) -> {
                for (var c : List.copyOf(journal.pending.values())) journal.release(level, c);
                journal.flushCancelled(level);
            });
            levels.clear();
        });
    }

    // Vanilla damages entities BEFORE iterating the blocks of the same explosion.
    static void rescued(ServerLevel level, Entity source) {
        if (source != null) levels.computeIfAbsent(level, l -> new Terrain()).fatalSources.add(source);
    }

    public static void hit(ServerLevel level, BlockPos pos, Explosion explosion,
                           BiConsumer<ItemStack, BlockPos> vanilla,
                           Consumer<BiConsumer<ItemStack, BlockPos>> hit) {
        var before = level.getBlockState(pos);
        if (!materials.contains(before.getBlock()) || before.hasBlockEntity() || !before.getFluidState().isEmpty()) {
            hit.accept(vanilla);
            return;
        }
        var journal = levels.computeIfAbsent(level, l -> new Terrain());
        boolean rescued = journal.fatalSources.contains(explosion.getDirectSourceEntity());
        Set<UUID> witnesses = new HashSet<>();
        for (var player : level.players()) {
            if (!player.isCreative() && !player.isSpectator() && player.isAlive()
                    && player.position().distanceToSqr(Vec3.atCenterOf(pos)) <= RADIUS * RADIUS)
                witnesses.add(player.getUUID());
        }
        if ((!rescued && witnesses.isEmpty()) || journal.pending.size() >= LIMIT) {
            hit.accept(vanilla);
            return;
        }
        var key = pos.immutable();
        List<Drop> loot = new ArrayList<>();
        hit.accept((stack, at) -> loot.add(new Drop(stack.copy(), at.immutable())));
        if (!level.getBlockState(key).isAir() || journal.pending.containsKey(key)) {
            loot.forEach(d -> vanilla.accept(d.stack, d.pos));
            return;
        }
        journal.pending.put(key, new Change(key, before, level.getGameTime(), witnesses, loot, rescued));
    }

    /** Any later write invalidates the hole, even if someone subsequently mines it back to air. */
    public static void edited(ServerLevel level, BlockPos pos) {
        var journal = levels.get(level);
        if (journal == null) return;
        var change = journal.pending.remove(pos);
        if (change != null) journal.cancelled.add(change);
    }

    static int rewind(ServerLevel level, ServerPlayer player, long target) {
        var journal = levels.get(level);
        if (journal == null) return 0;
        int count = 0;
        for (var c : List.copyOf(journal.pending.values())) {
            if (c.tick > target && level.getGameTime() - c.tick <= Timeline.MAX
                    && c.witnesses.contains(player.getUUID()) && journal.restore(level, c)) count++;
        }
        return count;
    }

    private boolean restore(ServerLevel level, Change c) {
        if (!level.hasChunkAt(c.pos) || !level.getWorldBorder().isWithinBounds(c.pos)
                || !level.getBlockState(c.pos).isAir()
                || !level.getEntitiesOfClass(LivingEntity.class, new AABB(c.pos)).isEmpty()) return false;
        if (!pending.remove(c.pos, c)) return false;
        if (level.setBlockAndUpdate(c.pos, c.state)) return true;
        c.release(level);
        return false;
    }

    private void release(ServerLevel level, Change c) {
        if (pending.remove(c.pos, c)) c.release(level);
    }

    private void flushCancelled(ServerLevel level) {
        for (var c : cancelled) c.release(level);
        cancelled.clear();
    }

    private void finish(ServerLevel level) {
        flushCancelled(level);
        long now = level.getGameTime();
        for (var change : List.copyOf(pending.values())) {
            if (change.rescued) {
                if (!restore(level, change)) release(level, change);
            } else if (now - change.tick >= Timeline.MAX || now < change.tick) release(level, change);
        }
        fatalSources.clear();
        if (pending.isEmpty() && cancelled.isEmpty()) levels.remove(level);
    }
}
