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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.jspecify.annotations.Nullable;

/** Draws the crystals of worn Ichorcloth chest, leg and foot pieces again at full brightness. */
public final class IchorCloakGlowLayer<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {
    /** Same depth offset as armor, so the glow lands exactly on the crystals under it. */
    private static final RenderType PLAIN = glow(""), AWAKENED = glow("_awakened");
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private IchorCloakGlowLayer(RenderLayerParent<S, M> parent) {
        super(parent);
    }

    private static RenderType glow(String look) {
        return RenderType.create("thaumaturgictinkerer_cloak_glow" + look, RenderSetup.builder(RenderPipelines.EYES)
                .withTexture("Sampler0", ThaumaturgicTinkerer.id("textures/entity/ichorcloth_cloak" + look + "_glow.png"))
                .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING).createRenderSetup());
    }

    /** Null for anything that is not a piece of the cloak set. */
    private static @Nullable RenderType type(ItemStack stack) {
        if (stack.is(TTKRegistry.ICHORCLOTH_CHEST.get()) || stack.is(TTKRegistry.ICHORCLOTH_LEGS.get()) || stack.is(TTKRegistry.ICHORCLOTH_BOOTS.get())) return PLAIN;
        if (stack.is(TTKRegistry.AWAKENED_ICHORCLOTH_CHEST.get()) || stack.is(TTKRegistry.AWAKENED_ICHORCLOTH_LEGS.get())
                || stack.is(TTKRegistry.AWAKENED_ICHORCLOTH_BOOTS.get())) return AWAKENED;
        return null;
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
        if (state.isBaby && !(state instanceof ArmorStandRenderState)) return;
        for (EquipmentSlot slot : SLOTS) {
            RenderType type = type(slot == EquipmentSlot.CHEST ? state.chestEquipment : slot == EquipmentSlot.LEGS ? state.legsEquipment : state.feetEquipment);
            if (type != null) collector.order(2).submitModel(IchorCloakModel.of(getParentModel(), slot, true), state, poseStack, type, FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, state.outlineColor, null);
        }
    }

    public static void addTo(EntityRenderersEvent.AddLayers e) {
        IchorCloakModel.clear();
        for (var skin : e.getSkins()) {
            add(e.getPlayerRenderer(skin));
            add(e.getMannequinRenderer(skin));
        }
        for (var type : e.getEntityTypes()) add(e.getRenderer(type));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void add(Object renderer) {
        if (renderer instanceof LivingEntityRenderer living && living.getModel() instanceof HumanoidModel) living.addLayer(new IchorCloakGlowLayer(living));
    }
}
