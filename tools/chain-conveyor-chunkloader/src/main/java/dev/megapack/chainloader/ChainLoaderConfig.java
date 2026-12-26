package dev.megapack.chainloader;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ChainLoaderConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.BooleanValue INCLUDE_PORTS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ENABLED = b.comment("Keep the chunks that Create chain conveyor chains run through loaded.")
                .define("enabled", true);
        INCLUDE_PORTS = b.comment("Also keep the chunks of Frogports / package ports on those chains loaded, including the blocks right next to them (the Packager or container they feed).")
                .define("includePorts", true);
        SPEC = b.build();
    }

    private ChainLoaderConfig() {}
}
