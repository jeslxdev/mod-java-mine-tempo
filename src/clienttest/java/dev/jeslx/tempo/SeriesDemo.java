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

public class SeriesDemo implements FabricClientGameTest {
    private final String scene = System.getenv("TEMPO_SCENE");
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
                if (scene.equals("resgate")) p.connection.teleport(x+.5,y,z+.5,0,10);
                else {
                    boolean diving = scene.equals("ponto");
                    int h = diving ? 23 : 56;
                    int end = diving ? 8 : 20;
                    level.setDayTime(diving ? 11500L : 1000L);
                    // A high dive into a spring or an unfinished footbridge.
                    for (int i=-4;i<=end;i++) for(int j=-2;j<=2;j++){
                        var deck = new BlockPos(x+j,y+h-1,z+i);
                        boolean edge = Math.abs(j)==2;
                        var material = edge ? Blocks.DARK_OAK_LOG : diving ? Blocks.BIRCH_PLANKS : Blocks.SPRUCE_PLANKS;
                        level.setBlockAndUpdate(deck,material.defaultBlockState());
                        if (edge) {
                            level.setBlockAndUpdate(deck.above(),Blocks.DARK_OAK_FENCE.defaultBlockState());
                            if (i%5==0 || i==end) {
                                level.setBlockAndUpdate(deck.above(2), (diving ? Blocks.LANTERN : Blocks.SOUL_LANTERN).defaultBlockState());
                                for (int k=1;k<h;k++) level.setBlockAndUpdate(deck.below(k),Blocks.DARK_OAK_LOG.defaultBlockState());
                            }
                        }
                    }
                    for(int j=-1;j<=1;j++) {
                        level.setBlockAndUpdate(new BlockPos(x+j,y+h-1,z),Blocks.GOLD_BLOCK.defaultBlockState());
                        level.setBlockAndUpdate(new BlockPos(x+j,y+h-1,z+end),
                                (diving?Blocks.PRISMARINE_BRICKS:Blocks.RED_CONCRETE).defaultBlockState());
                    }
                    if (diving) {
                        for(int i=4;i<=15;i++) for(int j=-5;j<=5;j++) {
                            boolean edge = i==4 || i==15 || Math.abs(j)==5;
                            var at = new BlockPos(x+j,y-1,z+i);
                            for(int k=0;k<5;k++)level.setBlockAndUpdate(at.above(k+1),Blocks.AIR.defaultBlockState());
                            level.setBlockAndUpdate(at.below(3),((j%3==0 && i%3==0)?Blocks.SEA_LANTERN:Blocks.PRISMARINE).defaultBlockState());
                            for (int k=2;k>=0;k--) level.setBlockAndUpdate(at.below(k),
                                    (edge ? Blocks.PRISMARINE_BRICKS : Blocks.WATER).defaultBlockState());
                        }
                        for(int i=0;i<=end;i+=4) for(int side : new int[]{-1,1}) {
                            var post = new BlockPos(x+side*2,y+h,z+i);
                            for(int k=0;k<=4;k++) level.setBlockAndUpdate(post.above(k),Blocks.CHERRY_LOG.defaultBlockState());
                            for(int a=0;a<=2;a++)level.setBlockAndUpdate(post.above(4).offset(-side*a,0,0),Blocks.CHERRY_PLANKS.defaultBlockState());
                            level.setBlockAndUpdate(post.above(3).offset(-side,0,0),Blocks.SHROOMLIGHT.defaultBlockState());
                        }
                    }
                    p.connection.teleport(x+.5,y+h,z+.5,0,diving?17:22);
                }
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
            switch (scene) {
                case "resgate" -> rescue();
                case "queda" -> fall();
                case "ponto" -> point();
                default -> throw new AssertionError(scene);
            }
        }
    }

    private void rescue() {
        shoot(45);
        c.getInput().holdKey(GLFW.GLFW_KEY_W);
        shoot(29);
        tilt(10,52,11);
        c.getInput().releaseKey(GLFW.GLFW_KEY_W);
        shoot(9);
        report("perigo");
        double before=offset();
        server.runOnServer(s -> {
            var p=s.getPlayerList().getPlayers().getFirst();
            var level=s.overworld();
            var mob=EntityType.CREEPER.create(level,EntitySpawnReason.COMMAND);
            mob.setPos(p.getX(),p.getY(),p.getZ()+1.65);
            mob.setYRot(180);
            mob.setYHeadRot(180);
            mob.setTarget(p);
            level.addFreshEntity(mob);
            mob.ignite();
            System.out.println("DEMO creeper=" + mob.distanceTo(p) + " mode=" + (p.isCreative()?"creative":"survival"));
        });
        tilt(52,15,9);
        shoot(18);
        report("antes do impacto");
        shoot(12);
        report("depois do impacto");
        shoot(47);
        tilt(10,22,12);
        shoot(18);
        report("fim");
        System.out.println("DEMO cratera remanescente=" + holes());
        if(before-offset()<3 || holes()!=0 || hp()!=20) throw new AssertionError("Resgate automático");
    }

    private void fall() {
        shoot(37);
        c.getInput().holdKey(GLFW.GLFW_KEY_W);
        shoot(70);
        tilt(22,63,23);
        shoot(11);
        report("borda");
        c.getInput().releaseKey(GLFW.GLFW_KEY_W);
        tilt(63,82,14);
        shoot(6);
        report("queda");
        double dropped=56-altitude();
        c.getInput().holdKey(GLFW.GLFW_KEY_LEFT_SHIFT);
        shoot(3);
        c.getInput().pressKey(GLFW.GLFW_KEY_R);
        shoot(5);
        c.getInput().releaseKey(GLFW.GLFW_KEY_LEFT_SHIFT);
        shoot(47);
        report("de volta");
        tilt(22,13,15);
        shoot(14);
        if(dropped<5 || Math.abs(altitude()-56)>.1 || hp()!=20 || Math.abs(offset())>.2)
            throw new AssertionError("Rebobinar 10 segundos");
    }

    private void point() {
        shoot(23);
        c.getInput().holdKey(GLFW.GLFW_KEY_LEFT_SHIFT);
        shoot(4);
        c.getInput().pressKey(GLFW.GLFW_KEY_V);
        shoot(7);
        c.getInput().releaseKey(GLFW.GLFW_KEY_LEFT_SHIFT);
        shoot(32);
        report("marcado");
        c.getInput().holdKey(GLFW.GLFW_KEY_W);
        shoot(23);
        tilt(17,72,18);
        shoot(6);
        c.getInput().releaseKey(GLFW.GLFW_KEY_W);
        shoot(24);
        report("mergulho");
        double low = altitude();
        c.getInput().holdKey(GLFW.GLFW_KEY_SPACE);
        tilt(72,4,17);
        shoot(31);
        c.getInput().releaseKey(GLFW.GLFW_KEY_SPACE);
        report("antes V");
        c.getInput().pressKey(GLFW.GLFW_KEY_V);
        shoot(52);
        report("volta");
        if (low>2 || Math.abs(altitude()-23)>.05 || Math.abs(offset())>.05 || hp()!=20)
            throw new AssertionError("Volta ao ponto");
        c.getInput().holdKey(GLFW.GLFW_KEY_W);
        shoot(14);
        c.getInput().releaseKey(GLFW.GLFW_KEY_W);
        shoot(9);
        c.getInput().pressKey(GLFW.GLFW_KEY_V);
        shoot(55);
        report("recarga");
        if(offset()<2) throw new AssertionError("Recarga");
    }
    private double altitude() {
        return server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getY()-y);
    }
    private float hp() {
        return server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getHealth());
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
