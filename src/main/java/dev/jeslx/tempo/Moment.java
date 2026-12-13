package dev.jeslx.tempo;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

record Moment(Vec3 position, float yaw, float pitch, float health, int food, float saturation, int air,
              boolean grounded, Motion motion, boolean wither, boolean poison) {
    static Moment capture(ServerPlayer p, Moment previous) {
        boolean stable = p.onGround() && !p.isPassenger() && !p.isSleeping() && !p.isOnFire()
                && !p.isInWater() && !p.isInLava() && p.getHealth() > 0;
        var motion = stable && previous != null && previous.grounded
                ? Motion.between(p.getX() - previous.position.x, p.getZ() - previous.position.z)
                : Motion.STOP;
        var food = p.getFoodData();
        return new Moment(p.position(), p.getYRot(), p.getXRot(), p.getHealth(),
                food.getFoodLevel(), food.getSaturationLevel(), p.getAirSupply(), stable, motion,
                p.hasEffect(MobEffects.WITHER), p.hasEffect(MobEffects.POISON));
    }

    boolean safe(ServerLevel level, ServerPlayer player) {
        return grounded && safeAt(level, player, position);
    }

    static boolean safeAt(ServerLevel level, ServerPlayer player, Vec3 point) {
        var box = player.getDimensions(Pose.STANDING).makeBoundingBox(point);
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

    void restore(ServerPlayer player, boolean rescue) {
        var level = (ServerLevel) player.level();
        // Keep walking momentum only if the next two projected positions also have support.
        boolean clear = !rescue && motion != Motion.STOP
                && safeAt(level, player, position.add(motion.x(), 0, motion.z()))
                && safeAt(level, player, position.add(2 * motion.x(), 0, 2 * motion.z()));
        var velocity = motion.resume(rescue, clear);
        move(player, position, yaw, pitch, new Vec3(velocity.x(), 0, velocity.z()));
        if (!wither) player.removeEffect(MobEffects.WITHER);
        if (!poison) player.removeEffect(MobEffects.POISON);
        player.clearFire();
        player.setTicksFrozen(0);
        player.setHealth(Math.min(health, player.getMaxHealth()));
        player.getFoodData().setFoodLevel(food);
        player.getFoodData().setSaturation(saturation);
        player.setAirSupply(Math.min(air, player.getMaxAirSupply()));
    }

    static void move(ServerPlayer player, Vec3 position, float yaw, float pitch, Vec3 speed) {
        player.stopRiding();
        player.stopUsingItem();
        player.connection.teleport(position.x, position.y, position.z, yaw, pitch);
        player.setDeltaMovement(speed);
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(player));
        player.resetFallDistance();
        player.setOnGround(true);
    }
}
