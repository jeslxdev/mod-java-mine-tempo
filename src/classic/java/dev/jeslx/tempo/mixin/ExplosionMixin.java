package dev.jeslx.tempo.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.jeslx.tempo.Terrain;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class ExplosionMixin {
    @WrapMethod(method = "onExplosionHit")
    private void tempo$hit(net.minecraft.world.level.Level world, BlockPos pos, Explosion explosion,
                           BiConsumer<ItemStack, BlockPos> drops, Operation<Void> original) {
        if (!(world instanceof ServerLevel level)) {
            original.call(world, pos, explosion, drops);
            return;
        }
        Terrain.hit(level, pos, explosion, drops, sink -> original.call(level, pos, explosion, sink));
    }
}
