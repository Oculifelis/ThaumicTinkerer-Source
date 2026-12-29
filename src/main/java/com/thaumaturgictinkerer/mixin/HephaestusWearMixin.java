package com.thaumaturgictinkerer.mixin;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Pseudo
@Mixin(targets = "com.titammods.hephaestus_tools.tools.helper.ToolDurability", remap = false)
public abstract class HephaestusWearMixin {
    @Inject(method = "hurt(Lnet/minecraft/world/item/ItemStack;ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lcom/titammods/hephaestus_tools/effect/WearCause;)V", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tinkerer$preserveWear(net.minecraft.world.item.ItemStack stack, int damage, net.minecraft.server.level.ServerLevel level,
                                 net.minecraft.world.entity.LivingEntity user, com.titammods.hephaestus_tools.effect.WearCause cause, CallbackInfo ci) {
        if (damage > 0 && com.thaumaturgictinkerer.TTConfig.kami() && com.thaumaturgictinkerer.compat.HephaestusIchorium.parts(stack) >= 2) ci.cancel();
    }
}
