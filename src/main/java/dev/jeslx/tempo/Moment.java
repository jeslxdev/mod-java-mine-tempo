package dev.jeslx.tempo;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

record Moment(Vec3 position, float yaw, float pitch, float health, int food, float saturation, int air) {
    static Moment capture(ServerPlayer p) {
        if (!p.onGround() || p.isPassenger() || p.isSleeping() || p.isOnFire()
                || p.isInWater() || p.isInLava() || p.getHealth() <= 0) return null;
        var food = p.getFoodData();
        return new Moment(p.position(), p.getYRot(), p.getXRot(), p.getHealth(),
                food.getFoodLevel(), food.getSaturationLevel(), p.getAirSupply());
    }

    boolean safe(ServerLevel level, ServerPlayer player) {
        var box = player.getDimensions(Pose.STANDING).makeBoundingBox(position);
        var low = BlockPos.containing(box.minX, box.minY - .06, box.minZ);
        var high = BlockPos.containing(box.maxX, box.maxY, box.maxZ);
        if (!level.getWorldBorder().isWithinBounds(low) || !level.getWorldBorder().isWithinBounds(high)
                || !level.hasChunksAt(low, high)) return false;
        for (var pos : BlockPos.betweenClosed(low, high)) {
            var state = level.getBlockState(pos);
            if (!state.getFluidState().isEmpty() || hazard(state)) return false;
        }
        // The standing player must fit, with real block support immediately below.
        return level.noCollision(player, box)
                && level.getBlockCollisions(player, box.move(0, -.05, 0)).iterator().hasNext();
    }

    private static boolean hazard(BlockState state) {
        return state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE) || state.is(Blocks.MAGMA_BLOCK)
                || state.is(Blocks.CACTUS) || state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE)
                || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.WITHER_ROSE)
                || state.is(Blocks.POWDER_SNOW) || state.is(Blocks.NETHER_PORTAL)
                || state.is(Blocks.END_PORTAL) || state.is(Blocks.END_GATEWAY);
    }

    void restore(ServerPlayer player) {
        player.stopRiding();
        player.stopUsingItem();
        player.connection.teleport(position.x, position.y, position.z, yaw, pitch);
        player.setDeltaMovement(Vec3.ZERO);
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(player));
        player.fallDistance = 0;
        player.clearFire();
        player.setTicksFrozen(0);
        player.setHealth(Math.min(health, player.getMaxHealth()));
        player.getFoodData().setFoodLevel(food);
        player.getFoodData().setSaturation(saturation);
        player.setAirSupply(Math.min(air, player.getMaxAirSupply()));
    }
}
