package dev.jeslx.tempo;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.io.IOException;

public class Demo implements FabricClientGameTest {
    private int frame;
    private int x, z, y;
    private ClientGameTestContext c;
    private TestServerContext server;
    private final Path dir = Path.of(System.getenv("GITHUB_WORKSPACE"), "frames");

    @Override public void runTest(ClientGameTestContext context) {
        c = context;
        try (var world = c.worldBuilder().create()) {
            server = world.getServer();
            world.getClientWorld().waitForChunksRender();
            server.runOnServer(s -> {
                var p = s.getPlayerList().getPlayers().getFirst();
                var level = s.overworld();
                p.setGameMode(GameType.SURVIVAL);
                x = p.getBlockX();
                z = p.getBlockZ();
                y = Math.max(112, p.getBlockY() + 45);
                for (int i=-5; i<=28; i++) {
                    for (int j=-3; j<=3; j++) {
                        var block = Math.abs(j) == 3 ? Blocks.DEEPSLATE_BRICKS :
                                i == 0 ? Blocks.DIAMOND_BLOCK : i == 25 ? Blocks.GOLD_BLOCK :
                                i >= 27 ? Blocks.RED_CONCRETE : i%5==0 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.SPRUCE_PLANKS;
                        level.setBlockAndUpdate(new BlockPos(x+j, y-1, z+i), block.defaultBlockState());
                    }
                    for (int j : new int[]{-3,3}) {
                        var b = new BlockPos(x+j,y,z+i);
                        level.setBlockAndUpdate(b, Blocks.SPRUCE_FENCE.defaultBlockState());
                        if (i%5 == 0) {
                            level.setBlockAndUpdate(b.above(), Blocks.SPRUCE_FENCE.defaultBlockState());
                            level.setBlockAndUpdate(b.above(2), Blocks.LANTERN.defaultBlockState());
                        }
                    }
                }
                for (int i=29;i<54;i++) for (int j=-8;j<=8;j++) {
                    var b = new BlockPos(x+j, y-40, z+i);
                    level.setBlockAndUpdate(b, (i%4==0 || j%4==0 ? Blocks.SEA_LANTERN : Blocks.DEEPSLATE_TILES).defaultBlockState());
                }
                p.connection.teleport(x+.5,y,z+.5,0,18);
            });
            c.runOnClient(mc -> {
                mc.options.hideGui = false;
                mc.options.guiScale().set(2);
                mc.options.bobView().set(false);
                mc.options.autoJump().set(false);
                mc.options.renderDistance().set(5);
            });
            c.waitTicks(140);
            world.getClientWorld().waitForChunksRender();
            report("inicio");
            shoot(30);
            walk(75);
            shoot(6);
            report("antes R");
            c.getInput().pressKey(GLFW.GLFW_KEY_R);
            shoot(50);
            verify("R", 0);
            c.waitTicks(65);
            shoot(16);
            walk(109);
            c.getInput().holdShift();
            shoot(6);
            report("antes Shift R");
            c.getInput().pressKey(GLFW.GLFW_KEY_R);
            shoot(5);
            c.getInput().releaseShift();
            shoot(45);
            verify("Shift R", 0);
            c.waitTicks(35);
            shoot(12);
            walk(125);
            c.runOnClient(mc -> mc.player.setXRot(60));
            walk(19);
            report("queda");
            shoot(75);
            verify("automatico", 22);
        }
    }
    private void report(String event) {
        server.runOnServer(s -> {
            var p = s.getPlayerList().getPlayers().getFirst();
            System.out.println("DEMO " + frame + " " + event + " z=" + (p.getZ()-z-.5)
                    + " y=" + (p.getY()-y) + " hp=" + p.getHealth() + " onGround=" + p.onGround());
        });
    }
    private void verify(String event, int max) {
        report(event);
        server.runOnServer(s -> {
            var p = s.getPlayerList().getPlayers().getFirst();
            if (!p.isAlive() || Math.abs(p.getY()-y) > .2 || Math.abs(p.getZ()-z-.5) > max+.8)
                throw new AssertionError("Retorno não confirmado: " + event);
        });
    }
    private void walk(int ticks) {
        c.getInput().holdKey(GLFW.GLFW_KEY_W);
        shoot(ticks);
        c.getInput().releaseKey(GLFW.GLFW_KEY_W);
    }
    private void shoot(int ticks) {
        for (int i=0;i<ticks;i++) {
            c.waitTick();
            String name = String.format("tempo%04d",frame++);
            var png = c.takeScreenshot(name);
            try {
                Files.copy(png, dir.resolve(name+".png"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) { throw new RuntimeException(e); }
        }
    }
}
