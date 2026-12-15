package com.thaumaturgictinkerer.mixin;

import com.leclowndu93150.thaumaturge.client.golem.CopperGolemRig;
import com.leclowndu93150.thaumaturge.client.golem.GolemRenderer;
import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.thaumaturgictinkerer.client.IchorChampionRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An Ichor golem in Champion mode shows its armour plating. */
@Mixin(value = GolemRenderer.class, remap = false)
abstract class IchorChampionMixin {
    @Shadow
    @Final
    private CopperGolemRig model;

    @Inject(method = "render(Lcom/leclowndu93150/thaumaturge/content/golem/EntityThaumaturgeGolem;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V", ordinal = 0))
    private void tinkerer$champion(EntityThaumaturgeGolem golem, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (IchorChampionRenderer.shown(golem)) {
            IchorChampionRenderer.render(this.model, pose, buffers, light);
        }
    }
}
