package com.thaumaturgictinkerer.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Draws the crystals of a worn Awakened Ichorcloth Cowl again at full brightness. */
public final class CircletGlowLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    /** Same depth offset as armor, so the glow lands exactly on the crystals under it. */
    private static final RenderType TYPE = RenderType.create("thaumaturgictinkerer_circlet_glow", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS,
            1536, false, true, RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_EYES_SHADER)
                    .setTextureState(new RenderStateShard.TextureStateShard(
                            ThaumaturgicTinkerer.id("textures/entity/ichorcloth_circlet_awakened_glow.png"), false, false))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setLayeringState(RenderStateShard.VIEW_OFFSET_Z_LAYERING)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false));

    private CircletGlowLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!entity.getItemBySlot(EquipmentSlot.HEAD).is(TTKRegistry.AWAKENED_ICHORCLOTH_HELM.get())) return;
        CircletModel model = CircletModel.glow(ageInTicks);
        ClientHooks.copyModelProperties(getParentModel(), model);
        model.head.visible = true;
        model.renderToBuffer(poseStack, buffers.getBuffer(TYPE), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }

    public static void addTo(EntityRenderersEvent.AddLayers e) {
        for (var skin : e.getSkins()) add(e.getSkin(skin));
        for (var type : e.getEntityTypes()) add(e.getRenderer(type));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void add(Object renderer) {
        if (renderer instanceof LivingEntityRenderer living && living.getModel() instanceof HumanoidModel) living.addLayer(new CircletGlowLayer(living));
    }
}
