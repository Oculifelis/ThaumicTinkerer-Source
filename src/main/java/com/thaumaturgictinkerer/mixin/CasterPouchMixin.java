package com.thaumaturgictinkerer.mixin;

import com.leclowndu93150.thaumaturge.content.casters.CasterManager;
import com.thaumaturgictinkerer.kami.IchorPouchItem;
import com.thaumaturgictinkerer.kami.CastingShieldItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CasterManager.class, remap = false)
abstract class CasterPouchMixin {
    // The older dependency tests the item class inline, also inside its Curios predicate.
    @ModifyExpressionValue(method = "changeFocus", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;", ordinal = 1))
    private static Item tinkerer$inventoryPouch(Item item) {
        return IchorPouchItem.focusWheelType(item);
    }

    @ModifyExpressionValue(method = {"addFocusToPouch", "fetchFocusFromPouch", "lambda$changeFocus$0"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;"))
    private static Item tinkerer$pouchType(Item item) {
        return IchorPouchItem.focusWheelType(item);
    }

    // Shift + Misc is unused by the architect controls. Thaumaturge already selected the hand.
    @Inject(method = "toggleMisc", at = @At("HEAD"), cancellable = true)
    private static void tinkerer$shieldStance(ItemStack caster, net.minecraft.world.level.Level level,
            net.minecraft.world.entity.player.Player player, int modifier, CallbackInfo callback) {
        if (modifier == 2 && caster.getItem() instanceof CastingShieldItem) {
            CastingShieldItem.toggleStance(caster, player);
            callback.cancel();
        }
    }

    @Inject(method = "changeFocus", at = @At("HEAD"), cancellable = true)
    private static void tinkerer$protectOpenPouch(ItemStack caster, net.minecraft.world.level.Level level,
            net.minecraft.world.entity.player.Player player, String key, CallbackInfo callback) {
        if (player.containerMenu instanceof com.thaumaturgictinkerer.kami.IchorPouchMenu
                || caster.getItem() instanceof CastingShieldItem && player.getUseItem() == caster) {
            callback.cancel();
        }
    }
}
