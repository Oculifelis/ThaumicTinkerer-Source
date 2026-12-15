package com.thaumaturgictinkerer.mixin;

import com.leclowndu93150.thaumaturge.content.wands.WandParts;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.kami.AscendedGauntletItem;
import com.thaumaturgictinkerer.kami.CastingShieldItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = WandVisHelper.class, remap = false)
abstract class AscendedPartsMixin {
    @Inject(method = "getParts", at = @At("HEAD"), cancellable = true)
    private static void tinkerer$fixedParts(ItemStack stack, CallbackInfoReturnable<WandParts> result) {
        if (stack.getItem() instanceof AscendedGauntletItem) {
            result.setReturnValue(new WandParts(TTKRegistry.ASCENDED_CAP.get(), TTKRegistry.ROD_ICHORCLOTH.get(), false));
        } else if (stack.getItem() instanceof CastingShieldItem) {
            result.setReturnValue(new WandParts(TTKRegistry.CAP_ICHORIUM.get(), TTKRegistry.ROD_ICHORCLOTH.get(), false));
        }
    }
}
