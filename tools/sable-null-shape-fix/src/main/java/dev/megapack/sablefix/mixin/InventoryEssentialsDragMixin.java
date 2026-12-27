package dev.megapack.sablefix.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Inventory Essentials' drag-to-move sends clicks for every slot the menu calls valid.
 * Sophisticated Backpacks reports extra slots (outside the menu's normal slot list) as valid,
 * and ExtraSounds Next then reads menu.slots.get(slotId) for its click sound and crashes the
 * client with IndexOutOfBoundsException. Skip drag-move clicks on those extra slots.
 */
@Pseudo
@Mixin(targets = "net.blay09.mods.inventoryessentials.client.ClientOnlyInventoryControls")
public abstract class InventoryEssentialsDragMixin {
    private static final Logger LOG = LoggerFactory.getLogger("MegaPackShapeFix");
    private static boolean warned;

    @WrapOperation(
            method = "slotClick(Lnet/minecraft/world/inventory/AbstractContainerMenu;IILnet/minecraft/world/inventory/ClickType;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;handleInventoryMouseClick(IIILnet/minecraft/world/inventory/ClickType;Lnet/minecraft/world/entity/player/Player;)V"),
            require = 0)
    private void megafix$skipSlotsOutsideMenu(MultiPlayerGameMode gameMode, int containerId, int slotId, int button,
                                             ClickType type, Player player, Operation<Void> original) {
        AbstractContainerMenu menu = player.containerMenu;
        if (slotId >= 0 && menu != null && slotId >= menu.slots.size()) {
            if (!warned) {
                warned = true;
                LOG.warn("Skipped an Inventory Essentials click on slot {} (menu has {} slots) to avoid an ExtraSounds crash", slotId, menu.slots.size());
            }
            return;
        }
        original.call(gameMode, containerId, slotId, button, type, player);
    }
}
