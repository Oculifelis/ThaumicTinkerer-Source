package com.thaumaturgictinkerer.mixin;

import com.leclowndu93150.thaumaturge.content.casters.CasterManager;
import com.thaumaturgictinkerer.kami.IchorPouchItem;
import com.thaumaturgictinkerer.kami.CastingShieldItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CasterManager.class, remap = false)
abstract class CasterPouchMixin {
    @Inject(method = "isPouch", at = @At("HEAD"), cancellable = true)
    private static void tinkerer$recognize(ItemStack stack, CallbackInfoReturnable<Boolean> result) {
        if (stack.getItem() instanceof IchorPouchItem) {
            result.setReturnValue(true);
        }
    }

    // Shift + Misc is unused by the architect controls. Thaumaturge already selected the hand.
    @Inject(method = "adjustArchitectArea", at = @At("HEAD"), cancellable = true)
    private static void tinkerer$shieldStance(ItemStack caster, net.minecraft.world.level.Level level,
            net.minecraft.world.entity.player.Player player, int modifier, CallbackInfo callback) {
        if (modifier == 2 && caster.getItem() instanceof CastingShieldItem) {
            CastingShieldItem.toggleStance(caster, player);
            callback.cancel();
        }
    }

    @Inject(method = "applyFocusChoice", at = @At("HEAD"), cancellable = true)
    private static void tinkerer$protectOpenPouch(ItemStack caster, net.minecraft.world.level.Level level,
            net.minecraft.world.entity.player.Player player, String key, CallbackInfo callback) {
        if (player.containerMenu instanceof com.thaumaturgictinkerer.kami.IchorPouchMenu
                || caster.getItem() instanceof CastingShieldItem && player.getUseItem() == caster) {
            callback.cancel();
        }
    }
}
