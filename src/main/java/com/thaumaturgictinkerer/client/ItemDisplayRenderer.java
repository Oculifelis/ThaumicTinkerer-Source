package com.thaumaturgictinkerer.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.thaumaturgictinkerer.device.DisplayBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Draws the item a {@link DisplayBlockEntity} holds, slowly turning, where the block entity says. */
public class ItemDisplayRenderer<T extends DisplayBlockEntity> implements BlockEntityRenderer<T> {
    public ItemDisplayRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(T be, float partialTicks, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
        ItemStack held = be.held();
        if (held.isEmpty()) {
            return;
        }
        Vec3 offset = be.displayOffset();
        float scale = be.displayScale();
        float spin = be.getLevel() == null ? 0 : (be.getLevel().getGameTime() + partialTicks) * 2f % 360f;
        poseStack.pushPose();
        poseStack.translate(offset.x, offset.y, offset.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(spin));
        poseStack.scale(scale, scale, scale);
        Minecraft.getInstance().getItemRenderer().renderStatic(held, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY,
                poseStack, buffers, be.getLevel(), (int) be.getBlockPos().asLong());
        poseStack.popPose();
    }
}
