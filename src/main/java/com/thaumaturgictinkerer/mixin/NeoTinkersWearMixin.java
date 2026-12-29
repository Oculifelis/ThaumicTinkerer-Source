package com.thaumaturgictinkerer.mixin;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Pseudo
@Mixin(targets = "slimeknights.tconstruct.library.tools.helper.ToolDamageUtil", remap = false)
public abstract class NeoTinkersWearMixin {
    @Inject(method = "directDamage(Lslimeknights/tconstruct/library/tools/nbt/IToolStackView;ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tinkerer$preserveWear(slimeknights.tconstruct.library.tools.nbt.IToolStackView tool, int damage, net.minecraft.world.entity.LivingEntity user,
                                 net.minecraft.world.item.ItemStack stack, CallbackInfoReturnable<Boolean> ci) {
        if (damage > 0 && com.thaumaturgictinkerer.TTConfig.kami() && com.thaumaturgictinkerer.compat.NeoTinkersIchorium.parts(tool) >= 2) ci.setReturnValue(false);
    }
}
