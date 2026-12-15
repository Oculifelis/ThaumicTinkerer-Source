package com.thaumaturgictinkerer.mixin;

import com.leclowndu93150.thaumaturge.client.casters.RadialFocusOverlay;
import com.thaumaturgictinkerer.kami.IchorPouchItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.item.Item;

@Mixin(value = RadialFocusOverlay.class, remap = false)
abstract class RadialPouchMixin {
    @ModifyExpressionValue(method = "getFociInfo", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;"))
    private Item tinkerer$inventoryPouch(Item item) {
        return IchorPouchItem.focusWheelType(item);
    }

    @ModifyExpressionValue(method = "lambda$getFociInfo$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;"))
    private static Item tinkerer$pouchType(Item item) {
        return IchorPouchItem.focusWheelType(item);
    }
}
