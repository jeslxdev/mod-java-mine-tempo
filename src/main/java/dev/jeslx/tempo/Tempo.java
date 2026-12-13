package dev.jeslx.tempo;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.phys.Vec3;

import java.util.IdentityHashMap;
import java.util.Map;

public final class Tempo implements ModInitializer {
    private static final Map<ServerPlayer, Memory> memories = new IdentityHashMap<>();

    private static final class Memory {
        final ServerLevel level;
        final Timeline<Moment> timeline = new Timeline<>();
        long protectedUntil = Long.MIN_VALUE;
        Memory(ServerLevel level) { this.level = level; }
    }

    @Override public void onInitialize() {
        Terrain.init();
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> memories.clear());
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            var players = java.util.Set.copyOf(server.getPlayerList().getPlayers());
            memories.keySet().removeIf(p -> !players.contains(p));
            for (ServerPlayer player : players) {
                if (!survival(player) || !player.isAlive()) {
                    memories.remove(player);
                    continue;
                }
                record(player, player.level().getGameTime());
            }
        });

        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayer player) || source.is(DamageTypes.GENERIC_KILL)) return true;
            // Health is already zero here. Cancel death only after a successful rescue.
            if (!rewind(player, 5, true)) return true;
            if (source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION))
                Terrain.rescued((ServerLevel) player.level(), source.getDirectEntity());
            return false;
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayer player) || source.is(DamageTypes.GENERIC_KILL)) return true;
            var memory = memories.get(player);
            return memory == null || memory.level != player.level()
                    || memory.level.getGameTime() >= memory.protectedUntil;
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> {
            var command = Commands.literal("voltar").executes(ctx ->
                    rewind(ctx.getSource().getPlayerOrException(), 5, false) ? 1 : 0);
            for (int seconds = 5; seconds <= 10; seconds++) {
                final int age = seconds;
                command.then(Commands.literal(Integer.toString(age)).executes(ctx ->
                        rewind(ctx.getSource().getPlayerOrException(), age, false) ? 1 : 0));
            }
            command.then(Commands.literal("status").executes(ctx -> {
                var player = ctx.getSource().getPlayerOrException();
                var memory = memories.get(player);
                var target = memory == null || memory.level != player.level() || !survival(player) || player.isSleeping()
                        ? null : memory.timeline.find(memory.level.getGameTime(), 5, m -> m.safe(memory.level, player));
                message(player, target == null ? "Sem destino seguro para resgate." : "Resgate disponível agora.");
                return target == null ? 0 : 1;
            }));
            command.then(Commands.literal("marcar").executes(ctx ->
                    Waypoint.use(ctx.getSource().getPlayerOrException(), "marcar", System.currentTimeMillis())));
            command.then(Commands.literal("ponto").executes(ctx ->
                    Waypoint.use(ctx.getSource().getPlayerOrException(), "ponto", System.currentTimeMillis()))
                    .then(Commands.literal("status").executes(ctx ->
                            Waypoint.use(ctx.getSource().getPlayerOrException(), "status", System.currentTimeMillis()))));
            dispatcher.register(command);
        });
    }

    static void record(ServerPlayer player, long tick) {
        var level = (ServerLevel) player.level();
        var memory = memories.get(player);
        if (memory == null || memory.level != level) {
            memory = new Memory(level);
            memories.put(player, memory);
        }
        memory.timeline.record(tick, Moment.capture(player, memory.timeline.previous(tick)));
    }

    private static boolean survival(ServerPlayer player) {
        return !player.isCreative() && !player.isSpectator();
    }

    static boolean rewind(ServerPlayer player, int seconds, boolean fatal) {
        if (!survival(player) || player.isRemoved() || (!fatal && !player.isAlive())) {
            if (!fatal) message(player, "Tempo indisponível neste modo de jogo.");
            return false;
        }
        var memory = memories.get(player);
        long now = player.level().getGameTime();
        var target = memory == null || memory.level != player.level() ? null
                : memory.timeline.find(now, seconds, m -> m.safe(memory.level, player));
        if (target == null || player.isSleeping()) {
            if (!fatal) message(player, "Sem destino seguro. Fique em terra firme por " + seconds + " s.");
            return false;
        }

        var from = player.position();
        var moment = target.value();
        memory.timeline.trace(target.tick(), point -> {
            var pos = point.position();
            memory.level.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y + .7, pos.z, 2, .06, .12, .06, .005);
        });
        memory.timeline.clear();
        memory.protectedUntil = now + 2 * Timeline.TPS;
        moment.restore(player, fatal);
        int blocks = Terrain.rewind(memory.level, player, target.tick());
        effect(memory.level, from);
        effect(memory.level, moment.position());
        String elapsed = String.format(java.util.Locale.ROOT, "%.2f", (now - target.tick()) / 20.0)
                .replaceAll("\\.00$", "").replace('.', ',');
        message(player, (fatal ? "Resgate automático" : "Retorno") + " • " + elapsed + " s  |  Proteção por 2 s"
                + (blocks > 0 ? "  |  Blocos restaurados: " + blocks : ""));
        return true;
    }

    static void forget(ServerPlayer player) { memories.remove(player); }

    static void effect(ServerLevel level, Vec3 pos) {
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.x, pos.y + 1, pos.z, 48, .32, .65, .32, .04);
    }

    static void message(ServerPlayer player, String text) {
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket(
                Component.literal(text).withStyle(net.minecraft.ChatFormatting.AQUA)));
    }
}
