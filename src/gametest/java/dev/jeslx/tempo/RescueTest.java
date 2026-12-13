package dev.jeslx.tempo;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class RescueTest {
    @GameTest
    public void fatalFall(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var floor = new BlockPos(1, 0, 1);
        helper.setBlock(floor, Blocks.STONE);
        var origin = Vec3.atBottomCenterOf(helper.absolutePos(floor.above()));
        player.setPos(origin);
        player.setOnGround(true);
        player.setHealth(17);
        player.setInvulnerable(false);
        player.getAbilities().invulnerable = false;
        player.invulnerableTime = 0;
        if (!Moment.capture(player, null).safe(level, player)) throw new AssertionError("Origem inválida");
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
        helper.succeed();
    }
}
