package com.thaumaturgictinkerer.client;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import com.thaumaturgictinkerer.kami.NichorBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Draws the Nichor flame. The flame always shows; sparks and arcs follow the Particles video setting. */
public class NichorRenderer implements BlockEntityRenderer<NichorBlockEntity, NichorRenderer.State> {
    /** Own fragment shader, because the vanilla one mixes fog colour into the see-through parts of the planes. */
    public static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(ThaumaturgicTinkerer.id("pipeline/nichor"))
            .withVertexShader("core/entity")
            .withFragmentShader(ThaumaturgicTinkerer.id("core/nichor"))
            .withShaderDefine("EMISSIVE")
            .withShaderDefine("NO_OVERLAY")
            .withShaderDefine("NO_CARDINAL_LIGHTING")
            .withSampler("Sampler0")
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA))
            .withVertexFormat(DefaultVertexFormat.ENTITY, VertexFormat.Mode.QUADS)
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .withCull(false)
            .build();
    private static final RenderType TYPE = RenderType.create("thaumaturgictinkerer_nichor",
            RenderSetup.builder(PIPELINE).withTexture("Sampler0", ThaumaturgicTinkerer.id("textures/entity/nichor.png")).createRenderSetup());

    public NichorRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(NichorBlockEntity be, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
        state.time = be.getLevel() == null ? 0 : be.getLevel().getGameTime();
        state.partial = partialTicks;
        state.detail = !Vec3.atCenterOf(be.getBlockPos()).closerThan(cameraPosition, NichorFlame.DETAIL_DISTANCE) ? NichorFlame.NONE
                : switch (Minecraft.getInstance().options.particles().get()) {
                    case ALL -> NichorFlame.FULL;
                    case DECREASED -> NichorFlame.FEWER;
                    case MINIMAL -> NichorFlame.NONE;
                };
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        BlockPos pos = state.blockPos;
        Vector3f eye = new Vector3f((float) (camera.pos.x - pos.getX()), (float) (camera.pos.y - pos.getY()), (float) (camera.pos.z - pos.getZ()));
        Quaternionf facing = new Quaternionf(camera.orientation);
        long time = state.time, seed = pos.asLong();
        float partial = state.partial;
        int detail = state.detail;
        collector.submitCustomGeometry(poseStack, TYPE, (pose, buffer) -> NichorFlame.draw(pose, buffer, eye, facing, time, partial, seed, detail));
    }

    @Override
    public AABB getRenderBoundingBox(NichorBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(1);
    }

    @Override
    public int getViewDistance() {
        return 192;
    }

    public static class State extends BlockEntityRenderState {
        long time;
        float partial;
        int detail;
    }
}
