package dev.megapack.sablefix.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.nbt.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Hexcassettes 1.0.2+1.21.1 saves each queued hex as {key: <iota>, hex: <queued hex>},
 * but when loading it reads the key from "hex" instead of "key". The decode then fails
 * and throws while the player's data is being read, so anyone who logged off with a
 * hex still queued could not load back in properly. Read the key from "key", and if an
 * entry still can't be read, skip just that entry instead of failing the whole load.
 */
@Pseudo
@Mixin(targets = "miyucomics.hexcassettes.data.CassetteState", remap = false)
public class HexcassettesLoadFixMixin {
    private static final Logger MEGAPACK$LOG = LoggerFactory.getLogger("Mega Pack Fixes");

    @ModifyArg(method = "lambda$new$0",
            at = @At(value = "INVOKE", ordinal = 0,
                    target = "Lnet/minecraft/nbt/CompoundTag;get(Ljava/lang/String;)Lnet/minecraft/nbt/Tag;"),
            index = 0, require = 0)
    private String megapack$readKeyFromKey(String name) {
        return "key";
    }

    @WrapMethod(method = "lambda$new$0", require = 0)
    private void megapack$skipBadEntry(Tag entry, Operation<Void> original) {
        try {
            original.call(entry);
        } catch (RuntimeException e) {
            MEGAPACK$LOG.warn("Skipped a queued Hexcassettes hex that could not be loaded: {}", e.toString());
        }
    }
}
