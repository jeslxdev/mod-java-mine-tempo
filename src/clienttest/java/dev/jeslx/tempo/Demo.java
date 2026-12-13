package dev.jeslx.tempo;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.LeavesBlock;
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
        if (System.getenv("TEMPO_SCENE") != null) {
            new SeriesDemo().runTest(context);
            return;
        }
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
                s.setDifficulty(Difficulty.NORMAL, true);
                y = Math.max(95, p.getBlockY() + 18);
                var rng = new java.util.Random(142);
                // Set up a grassy clearing and a cottage in the disposable test world.
                for (int i=-10; i<=29; i++) for (int j=-16; j<=16; j++) {
                    var floor = new BlockPos(x+j, y-1, z+i);
                    boolean path = Math.abs(j)<=1 && i<16;
                    var top = path ? (rng.nextInt(5)==0 ? Blocks.COARSE_DIRT : Blocks.DIRT) : Blocks.GRASS_BLOCK;
                    level.setBlockAndUpdate(floor, top.defaultBlockState());
                    for(int k=1;k<=4;k++) level.setBlockAndUpdate(floor.below(k),Blocks.DIRT.defaultBlockState());
                    if (!path && rng.nextInt(6)==0) {
                        var flower = switch(rng.nextInt(5)) {
                            case 0 -> Blocks.POPPY;
                            case 1 -> Blocks.OXEYE_DAISY;
                            case 2 -> Blocks.DANDELION;
                            default -> Blocks.SHORT_GRASS;
                        };
                        level.setBlockAndUpdate(floor.above(),flower.defaultBlockState());
                    }
                }
                for(int[] tree : new int[][]{{-6,1},{6,4},{-8,8},{-5,14},{9,12},{12,6},
                        {-10,16},{11,19},{-9,24},{8,25},{-2,24},{3,26},{-13,10},{-12,2},{-5,21}}) {
                    var root = new BlockPos(x+tree[0], y, z+tree[1]);
                    int h = 5+rng.nextInt(3);
                    for(int k=h-3;k<=h;k++) {
                        int w=k>=h-1 ? 1 : 2;
                        for(int a=-w;a<=w;a++) for(int d=-w;d<=w;d++) {
                            if (Math.abs(a)==w && Math.abs(d)==w && rng.nextBoolean()) continue;
                            level.setBlockAndUpdate(root.offset(a,k,d),Blocks.OAK_LEAVES.defaultBlockState()
                                    .setValue(LeavesBlock.PERSISTENT,true));
                        }
                    }
                    for(int k=0;k<h;k++) level.setBlockAndUpdate(root.above(k),Blocks.OAK_LOG.defaultBlockState());
                }
                for(int j=-3;j<=3;j++) for(int i=16;i<=21;i++) {
                    var at = new BlockPos(x+j,y,z+i);
                    if (Math.abs(j)==3 || i==16 || i==21) {
                        for(int k=0;k<4;k++) {
                            var block = Math.abs(j)==3 ? Blocks.SPRUCE_LOG : k==0 ? Blocks.COBBLESTONE :
                                    (k==1 || k==2) && Math.abs(j)==2 ? Blocks.GLASS : Blocks.OAK_PLANKS;
                            if (i==16 && j==0 && k<2) block=Blocks.AIR;
                            level.setBlockAndUpdate(at.above(k),block.defaultBlockState());
                        }
                    }
                    for(int k=4;k<7-Math.abs(j);k++) level.setBlockAndUpdate(at.above(k),Blocks.OAK_PLANKS.defaultBlockState());
                }
                for(int j=-4;j<=4;j++) for(int i=15;i<=22;i++)
                    level.setBlockAndUpdate(new BlockPos(x+j,y+7-Math.abs(j),z+i),Blocks.SPRUCE_PLANKS.defaultBlockState());
                for(int j : new int[]{-3,3}) for(int i : new int[]{3,13}) {
                    var at=new BlockPos(x+j,y,z+i);
                    level.setBlockAndUpdate(at,Blocks.COBBLESTONE_WALL.defaultBlockState());
                    level.setBlockAndUpdate(at.above(),Blocks.SPRUCE_FENCE.defaultBlockState());
                    level.setBlockAndUpdate(at.above(2),Blocks.LANTERN.defaultBlockState());
                }
                p.connection.teleport(x+.5,y,z+.5,0,10);
                p.getFoodData().setFoodLevel(17); // prevent regeneration during the demonstration
            });
            c.runOnClient(mc -> {
                mc.options.hideGui = false;
                mc.options.guiScale().set(2);
                mc.options.bobView().set(true);
                mc.options.autoJump().set(false);
                mc.options.renderDistance().set(5);
            });
            c.waitTicks(140);
            world.getClientWorld().waitForChunksRender();
            report("inicio");
            shoot(8);
            c.getInput().holdKey(GLFW.GLFW_KEY_LEFT_SHIFT);
            shoot(3);
            c.getInput().pressKey(GLFW.GLFW_KEY_V);
            shoot(6);
            c.getInput().releaseKey(GLFW.GLFW_KEY_LEFT_SHIFT);
            shoot(27);
            c.getInput().holdKey(GLFW.GLFW_KEY_W);
            shoot(26);
            tilt(10,69,12);
            c.getInput().releaseKey(GLFW.GLFW_KEY_W);
            shoot(10);
            report("antes");
            server.runOnServer(s -> {
                var p = s.getPlayerList().getPlayers().getFirst();
                var level = s.overworld();
                if (p.getHealth() != 20 || p.isCreative() || level.getDifficulty() != Difficulty.NORMAL)
                    throw new AssertionError("Condições de Sobrevivência inválidas");
                var creeper = EntityType.CREEPER.create(level,EntitySpawnReason.COMMAND);
                creeper.setPos(p.getX(),p.getY(),p.getZ()+2.824009622509346);
                creeper.setYRot(180);
                creeper.setYHeadRot(180);
                creeper.setTarget(p);
                level.addFreshEntity(creeper);
                System.out.println("DEMO mode=survival difficulty=" + level.getDifficulty()
                        + " mob=" + creeper.getType() + " distance=" + creeper.distanceTo(p));
            });
            tilt(69,13,9);
            shoot(18);
            report("creeper");
            shoot(11);
            report("depois");
            shoot(27);
            report("antes R");
            int holes = holes();
            if (holes < 1) throw new AssertionError("Nenhuma cratera detectada");
            float after = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getHealth());
            c.getInput().pressKey(GLFW.GLFW_KEY_R);
            shoot(16);
            report("apos R");
            shoot(56);
            report("fim");
            int remaining = holes();
            System.out.println("DEMO crater " + holes + " -> " + remaining);
            if (remaining != 0) throw new AssertionError("Chão incompleto");
            server.runOnServer(s -> {
                var p=s.getPlayerList().getPlayers().getFirst();
                if (after <= 1 || after > 2 || p.getHealth()!=20 || !p.isAlive() || p.getZ()-z>5.5)
                    throw new AssertionError("Verificar corações e retorno: " + after + " -> " + p.getHealth());
            });
            c.getInput().holdKey(GLFW.GLFW_KEY_W);
            shoot(27);
            c.getInput().releaseKey(GLFW.GLFW_KEY_W);
            shoot(14);
            report("antes V");
            c.getInput().pressKey(GLFW.GLFW_KEY_V);
            shoot(39);
            report("apos V");
            if (Math.abs(offset()) > .05) throw new AssertionError("Não voltou ao ponto");
            c.getInput().holdKey(GLFW.GLFW_KEY_W);
            shoot(18);
            c.getInput().releaseKey(GLFW.GLFW_KEY_W);
            shoot(8);
            c.getInput().pressKey(GLFW.GLFW_KEY_V);
            shoot(45);
            report("recarga");
            if (offset() < 2) throw new AssertionError("Voltou durante a recarga");
            // Past the ten-second window, restored dirt must not also exist as item drops.
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                var area = new net.minecraft.world.phys.AABB(x-7, y-6, z+2, x+7, y+5, z+18);
                var drops = s.overworld().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, area);
                for (var item : drops) {
                    if (item.getItem().is(Blocks.DIRT.asItem()) || item.getItem().is(Blocks.COARSE_DIRT.asItem()))
                        throw new AssertionError("Terra duplicada na trilha");
                }
                for (int i=0; i<player.getInventory().getContainerSize(); i++) {
                    var stack = player.getInventory().getItem(i);
                    if (stack.is(Blocks.DIRT.asItem()) || stack.is(Blocks.COARSE_DIRT.asItem()))
                        throw new AssertionError("Terra duplicada no inventário");
                }
                System.out.println("DEMO sem duplicação de terra após 200 ticks");
            });
        }
    }
    private double offset() {
        return server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getZ() - z - .5);
    }
    private int holes() {
        return server.computeOnServer(s -> {
            int count = 0;
            for (int i=5;i<=16;i++) for(int j=-5;j<=5;j++) for(int k=1;k<=5;k++)
                if (s.overworld().getBlockState(new BlockPos(x+j,y-k,z+i)).isAir()) count++;
            return count;
        });
    }
    private void tilt(float a,float b,int count) {
        for(int i=1;i<=count;i++) {
            final float pitch = a+(b-a)*(float)(.5-.5*Math.cos(i*Math.PI/count));
            c.runOnClient(mc -> mc.player.setXRot(pitch));
            shoot(1);
        }
    }
    private void report(String event) {
        server.runOnServer(s -> {
            var p = s.getPlayerList().getPlayers().getFirst();
            System.out.println("DEMO " + frame + " " + event + " z=" + (p.getZ()-z-.5)
                    + " y=" + (p.getY()-y) + " hp=" + p.getHealth() + " onGround=" + p.onGround() + " tick=" + s.overworld().getGameTime());
        });
    }
    private void shoot(int ticks) {
        for (int i=0;i<ticks;i++) {
            String name = String.format("tempo%04d",frame++);
            var png = c.takeScreenshot(name);
            try {
                Files.copy(png, dir.resolve(name+".png"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) { throw new RuntimeException(e); }
        }
    }
}
