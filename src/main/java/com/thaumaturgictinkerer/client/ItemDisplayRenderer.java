package com.thaumaturgictinkerer.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.thaumaturgictinkerer.device.DisplayBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws the item a {@link DisplayBlockEntity} holds, slowly turning, where the block entity says. */
public class ItemDisplayRenderer<T extends DisplayBlockEntity> implements BlockEntityRenderer<T, ItemDisplayRenderer.State> {
    private final ItemModelResolver itemModelResolver;

    public ItemDisplayRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        final ItemStackRenderState item = new ItemStackRenderState();
        Vec3 offset = Vec3.ZERO;
        float scale = 0.5f;
        float spin;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(T be, State state, float partialTicks, Vec3 cameraPosition,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
        itemModelResolver.updateForTopItem(state.item, be.held(), ItemDisplayContext.FIXED, be.getLevel(), null,
                (int) be.getBlockPos().asLong());
        state.offset = be.displayOffset();
        state.scale = be.displayScale();
        state.spin = be.getLevel() == null ? 0 : (be.getLevel().getGameTime() + partialTicks) * 2f % 360f;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.item.isEmpty()) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(state.offset.x, state.offset.y, state.offset.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(state.spin));
        poseStack.scale(state.scale, state.scale, state.scale);
        state.item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }
}
