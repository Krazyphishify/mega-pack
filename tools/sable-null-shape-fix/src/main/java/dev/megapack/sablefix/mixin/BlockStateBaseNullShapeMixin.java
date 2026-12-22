package dev.megapack.sablefix.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.megapack.sablefix.ShapeFallback;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Create: Split the Atom (and Ruminate) add extra "brinelogged"/"ichorlogged"
 * properties to every waterloggable block. Blocks that look their shape up in
 * a map keyed by block state (vanilla walls, for example) then return null for
 * those new variants, which crashes the server. If a shape comes back null,
 * use the shape of the same block with those extra flags cleared.
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBaseNullShapeMixin {

    private BlockState megafix$self() {
        return (BlockState) (Object) this;
    }

    @ModifyReturnValue(method = "getShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/shapes/VoxelShape;", at = @At("RETURN"), require = 0)
    private VoxelShape megafix$shape(VoxelShape shape, BlockGetter level, BlockPos pos) {
        return shape != null ? shape : ShapeFallback.fix(megafix$self(), s -> s.getShape(level, pos));
    }

    @ModifyReturnValue(method = "getShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;", at = @At("RETURN"), require = 0)
    private VoxelShape megafix$shapeCtx(VoxelShape shape, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shape != null ? shape : ShapeFallback.fix(megafix$self(), s -> s.getShape(level, pos, ctx));
    }

    @ModifyReturnValue(method = "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/shapes/VoxelShape;", at = @At("RETURN"), require = 0)
    private VoxelShape megafix$collision(VoxelShape shape, BlockGetter level, BlockPos pos) {
        return shape != null ? shape : ShapeFallback.fix(megafix$self(), s -> s.getCollisionShape(level, pos));
    }

    @ModifyReturnValue(method = "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;", at = @At("RETURN"), require = 0)
    private VoxelShape megafix$collisionCtx(VoxelShape shape, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shape != null ? shape : ShapeFallback.fix(megafix$self(), s -> s.getCollisionShape(level, pos, ctx));
    }

    @ModifyReturnValue(method = "getVisualShape", at = @At("RETURN"), require = 0)
    private VoxelShape megafix$visual(VoxelShape shape, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shape != null ? shape : ShapeFallback.fix(megafix$self(), s -> s.getVisualShape(level, pos, ctx));
    }

    @ModifyReturnValue(method = "getInteractionShape", at = @At("RETURN"), require = 0)
    private VoxelShape megafix$interaction(VoxelShape shape, BlockGetter level, BlockPos pos) {
        return shape != null ? shape : ShapeFallback.fix(megafix$self(), s -> s.getInteractionShape(level, pos));
    }

    @ModifyReturnValue(method = "getBlockSupportShape", at = @At("RETURN"), require = 0)
    private VoxelShape megafix$support(VoxelShape shape, BlockGetter level, BlockPos pos) {
        return shape != null ? shape : ShapeFallback.fix(megafix$self(), s -> s.getBlockSupportShape(level, pos));
    }
}
