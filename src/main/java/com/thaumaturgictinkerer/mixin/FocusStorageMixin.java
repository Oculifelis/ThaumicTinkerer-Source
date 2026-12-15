package com.thaumaturgictinkerer.mixin;

import com.leclowndu93150.thaumaturge.content.casters.FocusPouchItem;
import com.thaumaturgictinkerer.kami.IchorPouchItem;
import com.thaumaturgictinkerer.kami.IchorPouchMenu;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = FocusPouchItem.class, remap = false)
abstract class FocusStorageMixin {
    @Inject(method = "getInventory", at = @At("HEAD"), cancellable = true)
    private static void tinkerer$read(ItemStack pouch, CallbackInfoReturnable<NonNullList<ItemStack>> result) {
        if (pouch.getItem() instanceof IchorPouchItem) {
            var items = NonNullList.withSize(IchorPouchMenu.SIZE, ItemStack.EMPTY);
            pouch.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
            result.setReturnValue(items);
        }
    }

    @Inject(method = "setInventory", at = @At("HEAD"), cancellable = true)
    private static void tinkerer$write(ItemStack pouch, NonNullList<ItemStack> items, CallbackInfo callback) {
        if (pouch.getItem() instanceof IchorPouchItem) {
            pouch.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
            callback.cancel();
        }
    }
}
