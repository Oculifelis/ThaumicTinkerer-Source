package com.thaumaturgictinkerer.mixin;

import com.leclowndu93150.thaumaturge.client.golem.CopperGolemRig;
import com.leclowndu93150.thaumaturge.client.golem.GolemRenderState;
import com.leclowndu93150.thaumaturge.client.golem.GolemRenderer;
import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.thaumaturgictinkerer.client.IchorChampionRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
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
    private CopperGolemRig rig;

    @Inject(method = "extractRenderState(Lcom/leclowndu93150/thaumaturge/content/golem/EntityThaumaturgeGolem;Lcom/leclowndu93150/thaumaturge/client/golem/GolemRenderState;F)V",
            at = @At("TAIL"))
    private void tinkerer$championState(EntityThaumaturgeGolem golem, GolemRenderState state, float partialTick, CallbackInfo ci) {
        IchorChampionRenderer.mark(state, IchorChampionRenderer.shown(golem));
    }

    @Inject(method = "submit(Lcom/leclowndu93150/thaumaturge/client/golem/GolemRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("TAIL"))
    private void tinkerer$champion(GolemRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
        if (IchorChampionRenderer.marked(state)) {
            IchorChampionRenderer.submit(this.rig, state, pose, collector);
        }
    }
}
