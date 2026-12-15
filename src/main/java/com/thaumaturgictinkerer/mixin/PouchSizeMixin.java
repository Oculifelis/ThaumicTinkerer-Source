package com.thaumaturgictinkerer.mixin;

import com.thaumaturgictinkerer.kami.IchorPouchItem;
import com.thaumaturgictinkerer.kami.IchorPouchMenu;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.leclowndu93150.thaumaturge.content.casters.CasterManager$PouchStore", remap = false)
abstract class PouchSizeMixin {
    @Shadow @Final private Supplier<ItemStack> source;

    @Inject(method = "size", at = @At("HEAD"), cancellable = true)
    private void tinkerer$size(CallbackInfoReturnable<Integer> result) {
        if (source.get().getItem() instanceof IchorPouchItem) {
            result.setReturnValue(IchorPouchMenu.SIZE);
        }
    }

    @Inject(method = "get", at = @At("HEAD"), cancellable = true)
    private void tinkerer$slot(int index, CallbackInfoReturnable<ItemStack> result) {
        ItemStack pouch = source.get();
        if (pouch.getItem() instanceof IchorPouchItem) {
            var contents = pouch.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
            result.setReturnValue(index < contents.getSlots() ? contents.getStackInSlot(index) : ItemStack.EMPTY);
        }
    }
}
