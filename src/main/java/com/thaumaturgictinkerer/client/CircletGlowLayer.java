package com.thaumaturgictinkerer.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Draws the crystals of a worn Awakened Ichorcloth Cowl again at full brightness. */
public final class CircletGlowLayer<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {
    /** Same depth offset as armor, so the glow lands exactly on the crystals under it. */
    private static final RenderType TYPE = RenderType.create("thaumaturgictinkerer_circlet_glow", RenderSetup.builder(RenderPipelines.EYES)
            .withTexture("Sampler0", ThaumaturgicTinkerer.id("textures/entity/ichorcloth_circlet_awakened_glow.png"))
            .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING).createRenderSetup());

    private static final int FULL_BRIGHT = 0xF000F0;

    private CircletGlowLayer(RenderLayerParent<S, M> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
        if (!state.headEquipment.is(TTKRegistry.AWAKENED_ICHORCLOTH_HELM.get()) || state.isBaby && !(state instanceof ArmorStandRenderState)) return;
        collector.order(2).submitModel(CircletModel.glow(state.ageInTicks), state, poseStack, TYPE, FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, state.outlineColor, null);
    }

    public static void addTo(EntityRenderersEvent.AddLayers e) {
        for (var skin : e.getSkins()) {
            add(e.getPlayerRenderer(skin));
            add(e.getMannequinRenderer(skin));
        }
        for (var type : e.getEntityTypes()) add(e.getRenderer(type));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void add(Object renderer) {
        if (renderer instanceof LivingEntityRenderer living && living.getModel() instanceof HumanoidModel) living.addLayer(new CircletGlowLayer(living));
    }
}
