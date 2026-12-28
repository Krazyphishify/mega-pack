package dev.megapack.sablefix;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;

@Mod(SableNullShapeFix.MOD_ID)
public final class SableNullShapeFix {
    public static final String MOD_ID = "sable_null_shape_fix";

    public SableNullShapeFix(IEventBus modBus) {
        // kept in its own class so Hex Casting's classes are only touched when it is installed
        if (ModList.get().isLoaded("hexcasting"))
            modBus.addListener(dev.megapack.sablefix.hex.ReadabilityPatterns::register);
    }
}
