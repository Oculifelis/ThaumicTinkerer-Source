package com.thaumaturgictinkerer.mixin;

import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import com.thaumaturgictinkerer.golem.IchorGolems;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** An Ichor golem's name shows its current mode, for example "Ichor Golem (Champion)". */
@Mixin(value = EntityThaumaturgeGolem.class, remap = false)
abstract class IchorGolemNameMixin {
    @Inject(method = "getTypeName", at = @At("RETURN"), cancellable = true)
    private void tinkerer$modeName(CallbackInfoReturnable<Component> result) {
        Component named = IchorGolems.withMode((EntityThaumaturgeGolem) (Object) this, result.getReturnValue());
        if (named != null) {
            result.setReturnValue(named);
        }
    }
}
