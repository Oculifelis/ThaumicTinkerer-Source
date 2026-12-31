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
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.jetbrains.annotations.Nullable;

/** Draws the crystals of worn Ichorcloth chest, leg and foot pieces again at full brightness. */
public final class IchorCloakGlowLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    /** Same depth offset as armor, so the glow lands exactly on the crystals under it. */
    private static final RenderType PLAIN = glow(""), AWAKENED = glow("_awakened");
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private IchorCloakGlowLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    private static RenderType glow(String look) {
        return RenderType.create("thaumaturgictinkerer_cloak_glow" + look, DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS,
            1536, false, true, RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_EYES_SHADER)
                    .setTextureState(new RenderStateShard.TextureStateShard(
                            ThaumaturgicTinkerer.id("textures/entity/ichorcloth_cloak" + look + "_glow.png"), false, false))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setLayeringState(RenderStateShard.VIEW_OFFSET_Z_LAYERING)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false));
    }

    /** Null for anything that is not a piece of the cloak set. */
    private static @Nullable RenderType type(ItemStack stack) {
        if (stack.is(TTKRegistry.ICHORCLOTH_CHEST.get()) || stack.is(TTKRegistry.ICHORCLOTH_LEGS.get()) || stack.is(TTKRegistry.ICHORCLOTH_BOOTS.get())) return PLAIN;
        if (stack.is(TTKRegistry.AWAKENED_ICHORCLOTH_CHEST.get()) || stack.is(TTKRegistry.AWAKENED_ICHORCLOTH_LEGS.get())
                || stack.is(TTKRegistry.AWAKENED_ICHORCLOTH_BOOTS.get())) return AWAKENED;
        return null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void render(PoseStack poseStack, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        for (EquipmentSlot slot : SLOTS) {
            RenderType type = type(entity.getItemBySlot(slot));
            if (type == null) continue;
            IchorCloakModel model = IchorCloakModel.of(slot, true);
            getParentModel().copyPropertiesTo((HumanoidModel<T>) (HumanoidModel<?>) model);
            model.swing(limbSwingAmount, ageInTicks);
            model.renderToBuffer(poseStack, buffers.getBuffer(type), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
    }

    public static void addTo(EntityRenderersEvent.AddLayers e) {
        for (var skin : e.getSkins()) add(e.getSkin(skin));
        for (var type : e.getEntityTypes()) add(e.getRenderer(type));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void add(Object renderer) {
        if (renderer instanceof LivingEntityRenderer living && living.getModel() instanceof HumanoidModel) living.addLayer(new IchorCloakGlowLayer(living));
    }
}
