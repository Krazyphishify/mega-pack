package dev.megapack.sablefix;

import java.util.function.Function;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ShapeFallback {
    private static final Logger LOG = LoggerFactory.getLogger("MegaPackShapeFix");
    private static final ThreadLocal<Boolean> BUSY = ThreadLocal.withInitial(() -> false);
    private static final java.util.Set<String> LOGGED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private ShapeFallback() {}

    /** Shape of the same block with every extra "...logged" flag (not waterlogged) set to false; empty if that fails. */
    public static VoxelShape fix(BlockState state, Function<BlockState, VoxelShape> getter) {
        if (BUSY.get()) return Shapes.empty();
        BlockState dry = state;
        for (Property<?> p : state.getProperties()) {
            if (p instanceof BooleanProperty b && b.getName().endsWith("logged") && !b.getName().equals("waterlogged") && state.getValue(b)) {
                dry = dry.setValue(b, false);
            }
        }
        VoxelShape result = null;
        if (dry != state) {
            BUSY.set(true);
            try {
                result = getter.apply(dry);
            } catch (RuntimeException ignored) {
            } finally {
                BUSY.set(false);
            }
        }
        if (LOGGED.add(state.toString())) {
            LOG.warn("{} had no shape; using {}", state, result != null ? "the shape of " + dry : "an empty shape");
        }
        return result != null ? result : Shapes.empty();
    }
}
