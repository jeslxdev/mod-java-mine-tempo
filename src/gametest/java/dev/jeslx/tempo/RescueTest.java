package dev.jeslx.tempo;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class RescueTest {
    @GameTest(maxTicks = 160)
    public void fatalFall(GameTestHelper helper) {
        var level = helper.getLevel();
        // GameTestHelper's built-in mock always reports Creative, even after setGameMode.
        var profile = new GameProfile(UUID.randomUUID(), "TempoTest");
        var player = new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault());
        player.connection = new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND),
                player, CommonListenerCookie.createInitial(profile, false));
        player.setGameMode(GameType.SURVIVAL);
        var floor = new BlockPos(1, 0, 1);
        helper.setBlock(floor, Blocks.STONE);
        var origin = Vec3.atBottomCenterOf(helper.absolutePos(floor.above()));
        player.setPos(origin);
        player.setOnGround(true);
        player.setHealth(17);
        player.getAbilities().invulnerable = false;
        var sample = Moment.capture(player, null);
        if (!sample.safe(level, player)) throw new AssertionError("Origem inválida");
        helper.setBlock(floor, Blocks.AIR);
        if (sample.safe(level, player)) throw new AssertionError("Sem apoio");
        helper.setBlock(floor, Blocks.STONE);
        helper.setBlock(floor.above(), Blocks.STONE);
        if (sample.safe(level, player)) throw new AssertionError("Destino obstruído");
        helper.setBlock(floor.above(), Blocks.AIR);

        // This player is detached from the player list, so advance its spawn protection explicitly.
        for (int i = 0; i < 100; i++) player.tick();
        helper.runAfterDelay(80, () -> {
            player.setGameMode(GameType.SURVIVAL);
            if (player.isCreative() || player.isSpectator()) throw new AssertionError("Esperava Sobrevivência");
            player.getAbilities().invulnerable = false;
            player.setPos(origin);
            player.setOnGround(true);
            player.setHealth(17);
            // Seed a manual 10-second return, then exercise a separate fatal 5-second return.
            Tempo.record(player, level.getGameTime() - 200);
            player.setPos(origin.add(2, 0, 0));
            if (!Tempo.rewind(player, 10, false) || player.position().distanceTo(origin) > .001
                    || Tempo.rewind(player, 5, false)) throw new AssertionError("Retorno manual ou consumo");
        });
        helper.runAfterDelay(130, () -> {
            player.setPos(origin);
            player.setOnGround(true);
            player.setHealth(17);
            Tempo.record(player, level.getGameTime() - 100);
            player.setPos(origin.add(2, 0, 0));
            player.setDeltaMovement(0, -2, 0);
            player.fallDistance = 50;
            boolean damage = player.hurtServer(level, player.damageSources().fall(), 1000);
            if (!player.isAlive() || player.getHealth() != 17 || player.position().distanceTo(origin) > .001
                    || player.fallDistance != 0 || player.getDeltaMovement().lengthSqr() > .0001) {
                throw new AssertionError("Resgate falhou: " + player.position() + ", HP " + player.getHealth()
                        + ", origem " + origin + ", dano " + damage + ", queda " + player.fallDistance
                        + ", velocidade " + player.getDeltaMovement());
            }
            if (player.hurtServer(level, player.damageSources().generic(), 1000) || !player.isAlive())
                throw new AssertionError("Proteção após o resgate");
            // Use a deterministic clock to check the entire cooldown and persistence boundary.
            long clock = 1_000_000L;
            if (Waypoint.use(player, "marcar", clock) != 1) throw new AssertionError("Marcação");
            player.setPos(origin.add(2, 0, 0));
            player.setHealth(8);
            helper.setBlock(floor.above(), Blocks.STONE);
            if (Waypoint.use(player, "ponto", clock) != 0) throw new AssertionError("Destino bloqueado");
            helper.setBlock(floor.above(), Blocks.AIR);
            if (Waypoint.use(player, "ponto", clock) != 1 || player.position().distanceTo(origin) > .001
                    || player.getHealth() != 8) throw new AssertionError("Retorno ao ponto sem cura");
            if (Waypoint.use(player, "marcar", clock + 1) != 1) throw new AssertionError("Remarcação");
            player.setPos(origin.add(2, 0, 0));
            if (Waypoint.use(player, "ponto", clock + 299999) != 0
                    || Waypoint.use(player, "ponto", clock + 300000) != 1
                    || player.position().distanceTo(origin) > .001) throw new AssertionError("Recarga de 5 min");
            System.out.println("TEMPO PASS bloqueio, ponto, vida preservada, remarcação e recarga 299999/300000");
            helper.succeed();
        });
    }
}
