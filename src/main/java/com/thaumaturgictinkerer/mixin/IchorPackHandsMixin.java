package com.thaumaturgictinkerer.mixin;

import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import com.thaumaturgictinkerer.golem.IchorPackHands;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A Paragon Ichor golem's hands spill over into the Ichor Pouch on its back, and draw from it. */
@Mixin(targets = "com.leclowndu93150.thaumaturge.content.golem.GolemHands", remap = false)
abstract class IchorPackHandsMixin {
    @Shadow @Final private EntityThaumaturgeGolem golem;

    @Inject(method = "hold", at = @At("RETURN"), cancellable = true)
    private void tinkerer$hold(ItemStack stack, CallbackInfoReturnable<ItemStack> result) {
        result.setReturnValue(IchorPackHands.hold(golem, result.getReturnValue()));
    }

    @Inject(method = "release", at = @At("RETURN"), cancellable = true)
    private void tinkerer$release(ItemStack wanted, CallbackInfoReturnable<ItemStack> result) {
        result.setReturnValue(IchorPackHands.release(golem, wanted, result.getReturnValue()));
    }

    @Inject(method = "room", at = @At("RETURN"), cancellable = true)
    private void tinkerer$room(ItemStack stack, CallbackInfoReturnable<Integer> result) {
        result.setReturnValue(IchorPackHands.room(golem, stack, result.getReturnValueI()));
    }

    @Inject(method = "holds", at = @At("RETURN"), cancellable = true)
    private void tinkerer$holds(ItemStack stack, CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValueZ() && IchorPackHands.holds(golem, stack)) {
            result.setReturnValue(true);
        }
    }
}
