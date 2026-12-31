package com.thaumaturgictinkerer.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import com.thaumaturgictinkerer.kami.NichorBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Draws the Nichor flame. The flame always shows; sparks and arcs follow the Particles video setting. */
public class NichorRenderer implements BlockEntityRenderer<NichorBlockEntity> {
    private static final RenderType TYPE = RenderType.create("thaumaturgictinkerer_nichor", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS,
            1536, false, false, RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_EYES_SHADER)
                    .setTextureState(new RenderStateShard.TextureStateShard(ThaumaturgicTinkerer.id("textures/entity/nichor.png"), false, false))
                    .setTransparencyState(new RenderStateShard.TransparencyStateShard("premultiplied_transparency", () -> {
                        RenderSystem.enableBlend();
                        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
                    }, () -> {
                        RenderSystem.disableBlend();
                        RenderSystem.defaultBlendFunc();
                    }))
                    .setCullState(RenderStateShard.NO_CULL)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false));

    private final BlockEntityRenderDispatcher dispatcher;

    public NichorRenderer(BlockEntityRendererProvider.Context context) {
        dispatcher = context.getBlockEntityRenderDispatcher();
    }

    @Override
    public void render(NichorBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
        BlockPos pos = be.getBlockPos();
        Vec3 camera = dispatcher.camera.getPosition();
        int detail = !Vec3.atCenterOf(pos).closerThan(camera, NichorFlame.DETAIL_DISTANCE) ? NichorFlame.NONE
                : switch (Minecraft.getInstance().options.particles().get()) {
                    case ALL -> NichorFlame.FULL;
                    case DECREASED -> NichorFlame.FEWER;
                    case MINIMAL -> NichorFlame.NONE;
                };
        NichorFlame.draw(poseStack.last(), buffers.getBuffer(TYPE),
                new Vector3f((float) (camera.x - pos.getX()), (float) (camera.y - pos.getY()), (float) (camera.z - pos.getZ())),
                dispatcher.camera.rotation(), be.getLevel() == null ? 0 : be.getLevel().getGameTime(), partialTick, pos.asLong(), detail);
    }

    @Override
    public AABB getRenderBoundingBox(NichorBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(1);
    }

    @Override
    public int getViewDistance() {
        return 192;
    }
}
