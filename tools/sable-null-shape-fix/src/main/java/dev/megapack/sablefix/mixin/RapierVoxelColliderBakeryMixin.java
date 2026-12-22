package dev.megapack.sablefix.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Some modded blocks return a null collision shape when Sable asks for it
 * through its stand-in block getter. Sable 2.0.6/2.0.7 then calls isEmpty()
 * on null and crashes the server. Treat a null shape as empty instead.
 */
@Pseudo
@Mixin(targets = "dev.ryanhcode.sable.physics.impl.rapier.collider.RapierVoxelColliderBakery", remap = false)
public abstract class RapierVoxelColliderBakeryMixin {
    private static final Logger LOG = LoggerFactory.getLogger("SableNullShapeFix");

    @ModifyExpressionValue(method = "buildPhysicsDataForBlock", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;"))
    private VoxelShape sablefix$nullCollisionShape(VoxelShape shape) {
        return fix(shape);
    }

    @ModifyExpressionValue(method = "buildPhysicsDataForBlock", require = 0,
            at = @At(value = "INVOKE", target = "Ldev/ryanhcode/sable/api/block/BlockSubLevelCollisionShape;getSubLevelCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/world/phys/shapes/VoxelShape;"))
    private VoxelShape sablefix$nullSubLevelShape(VoxelShape shape) {
        return fix(shape);
    }

    private static VoxelShape fix(VoxelShape shape) {
        if (shape == null) {
            LOG.warn("A block returned a null collision shape to Sable; treating it as empty (see stack trace for the block)", new Throwable("null shape"));
            return Shapes.empty();
        }
        return shape;
    }
}
