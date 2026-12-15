package com.thaumaturgictinkerer.mixin;

import com.leclowndu93150.thaumaturge.client.casters.RadialFocusOverlay;
import com.thaumaturgictinkerer.kami.IchorPouchItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.Inject;

@Mixin(value = RadialFocusOverlay.class, remap = false)
abstract class RadialPouchMixin {
    @Inject(method = "isPouch", at = @At("HEAD"), cancellable = true)
    private static void tinkerer$recognize(ItemStack stack, CallbackInfoReturnable<Boolean> result) {
        if (stack.getItem() instanceof IchorPouchItem) {
            result.setReturnValue(true);
        }
    }
}
