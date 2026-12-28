package dev.megapack.sablefix.hex;

import at.petrak.hexcasting.api.addldata.ADIotaHolder;
import at.petrak.hexcasting.api.casting.ActionRegistryEntry;
import at.petrak.hexcasting.api.casting.OperatorUtils;
import at.petrak.hexcasting.api.casting.castables.ConstMediaAction;
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment;
import at.petrak.hexcasting.api.casting.iota.BooleanIota;
import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.api.casting.math.HexDir;
import at.petrak.hexcasting.api.casting.math.HexPattern;
import at.petrak.hexcasting.common.lib.HexRegistries;
import at.petrak.hexcasting.xplat.IXplatAbstractions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.List;

/**
 * Auditor's and Assessor's Reflection/Purification were removed from Hex Casting's 1.21 dev builds.
 * These are the 1.20.1 versions (same IDs and patterns, so old notes and spellbooks still match),
 * ported to the 1.21 API. Only loaded when Hex Casting is installed.
 */
public final class ReadabilityPatterns {
    private ReadabilityPatterns() {}

    public static void register(RegisterEvent event) {
        event.register(HexRegistries.ACTION, helper -> {
            helper.register(id("readable"), entry("aqqqqqe", new Readable()));
            helper.register(id("readable/entity"), entry("wawqwqwqwqwqwew", new ReadableEntity()));
            helper.register(id("writable"), entry("deeeeeq", new Writable()));
            helper.register(id("writable/entity"), entry("wdwewewewewewqw", new WritableEntity()));
        });
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("hexcasting", path);
    }

    private static ActionRegistryEntry entry(String angles, ConstMediaAction action) {
        return new ActionRegistryEntry(HexPattern.fromAngleString(angles, HexDir.EAST), action);
    }

    private static List<Iota> bool(boolean b) {
        return List.of(new BooleanIota(b));
    }

    /** Auditor's Reflection: can I read an iota from the item in my other hand? */
    static final class Readable implements ConstMediaAction {
        @Override public int getArgc() { return 0; }
        @Override public List<Iota> execute(List<? extends Iota> args, CastingEnvironment env) {
            CastingEnvironment.HeldItemInfo held = env.getHeldItemToOperateOn(it -> IXplatAbstractions.INSTANCE.findDataHolder(it) != null);
            if (held == null) return bool(false);
            ADIotaHolder holder = IXplatAbstractions.INSTANCE.findDataHolder(held.stack());
            if (holder == null) return bool(false);
            // an empty holder still counts if it has a default empty iota
            if (holder.readIota() == null) return bool(holder.emptyIota() != null);
            return bool(true);
        }
    }

    /** Auditor's Purification: can I read an iota from this entity? */
    static final class ReadableEntity implements ConstMediaAction {
        @Override public int getArgc() { return 1; }
        @Override public List<Iota> execute(List<? extends Iota> args, CastingEnvironment env) {
            Entity target = OperatorUtils.getEntity(args, env.getWorld(), 0, getArgc());
            env.assertEntityInRange(target);
            ADIotaHolder holder = IXplatAbstractions.INSTANCE.findDataHolder(target);
            if (holder == null) return bool(false);
            return bool(holder.readIota() != null || holder.emptyIota() != null);
        }
    }

    /** Assessor's Reflection: can I write an iota into the item in my other hand? */
    static final class Writable implements ConstMediaAction {
        @Override public int getArgc() { return 0; }
        @Override public List<Iota> execute(List<? extends Iota> args, CastingEnvironment env) {
            CastingEnvironment.HeldItemInfo held = env.getHeldItemToOperateOn(it -> IXplatAbstractions.INSTANCE.findDataHolder(it) != null);
            if (held == null) return bool(false);
            ADIotaHolder holder = IXplatAbstractions.INSTANCE.findDataHolder(held.stack());
            return bool(holder != null && holder.writeable());
        }
    }

    /** Assessor's Purification: can I write an iota into this entity? */
    static final class WritableEntity implements ConstMediaAction {
        @Override public int getArgc() { return 1; }
        @Override public List<Iota> execute(List<? extends Iota> args, CastingEnvironment env) {
            Entity target = OperatorUtils.getEntity(args, env.getWorld(), 0, getArgc());
            env.assertEntityInRange(target);
            ADIotaHolder holder = IXplatAbstractions.INSTANCE.findDataHolder(target);
            return bool(holder != null && holder.writeable());
        }
    }
}
