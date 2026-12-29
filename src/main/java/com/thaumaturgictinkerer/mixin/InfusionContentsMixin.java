package com.thaumaturgictinkerer.mixin;

import com.leclowndu93150.thaumaturge.content.infusion.InfusionInput;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionRecipe;
import com.thaumaturgictinkerer.TTConfig;
import com.thaumaturgictinkerer.kami.KamiInfusions;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = InfusionRecipe.class, remap = false)
abstract class InfusionContentsMixin {
    // The 26.1.2 matrix has no result event. This hook is required to keep filled catalysts safe.
    @Inject(method = "assemble(Lcom/leclowndu93150/thaumaturge/content/infusion/InfusionInput;)Lnet/minecraft/world/item/ItemStack;", at = @At("RETURN"))
    private void tinkerer$preserveContents(InfusionInput input, CallbackInfoReturnable<ItemStack> result) {
        if (TTConfig.kami()) {
            KamiInfusions.preserveContents(input.catalyst(), result.getReturnValue());
        }
    }
}
