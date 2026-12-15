package com.thaumaturgictinkerer.client;

import com.leclowndu93150.thaumaturge.api.client.golems.GolemAccessoryAnchor;
import com.leclowndu93150.thaumaturge.api.golems.parts.GolemPartModel;
import com.leclowndu93150.thaumaturge.client.golem.CopperGolemRig;
import com.leclowndu93150.thaumaturge.client.golem.GolemRenderState;
import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import com.thaumaturgictinkerer.golem.IchorGolems;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The Champion's Warden plating: lamellar shoulders with an ichor seam, rune bracers, a closed visor with glowing eye
 * slits, a fauld with an ichor buckle and a back plate with an ichor core. Each piece follows its part of the rig, so
 * it moves with every step and swing; the ichor renders emissive. Cubes sit in each part's own model space, one texture
 * pixel per model pixel like the golem's own skin.
 */
public final class IchorChampionRenderer {
    private static final Identifier TEXTURE = ThaumaturgicTinkerer.id("textures/entity/golem/ichor_champion.png");
    private static final Identifier GLOW = ThaumaturgicTinkerer.id("textures/entity/golem/ichor_champion_glow.png");
    // render data set during extract does not survive to submit here, so the flag rides on the state object itself
    private static final Map<GolemRenderState, Boolean> SHOWN = new WeakHashMap<>();
    private static ModelPart plating;

    private IchorChampionRenderer() {
    }

    public static boolean shown(EntityThaumaturgeGolem golem) {
        return IchorGolems.isIchor(golem) && IchorGolems.mode(golem) == IchorGolems.Mode.CHAMPION;
    }

    public static void mark(GolemRenderState state, boolean shown) {
        if (shown) {
            SHOWN.put(state, Boolean.TRUE);
        } else {
            SHOWN.remove(state);
        }
    }

    public static boolean marked(GolemRenderState state) {
        return SHOWN.containsKey(state);
    }

    private static ModelPart plating() {
        if (plating == null) {
            plating = IchorChampionModel.create().bakeRoot();
        }
        return plating;
    }

    /** Draws the plating on the rig, posed exactly as the golem renderer posed the body this frame. */
    public static void submit(CopperGolemRig rig, GolemRenderState state, PoseStack pose, SubmitNodeCollector collector) {
        if (state.invisible || state.props == null) {
            return;
        }
        ModelPart root = plating();

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - state.bodyRot));
        pose.scale(-0.6F, -0.6F, 0.6F);
        pose.translate(0.0F, -1.5F, 0.0F);

        pose.pushPose();
        rig.translateToAnchor(pose, GolemAccessoryAnchor.HEAD);
        pose.scale(-1.0F, -1.0F, 1.0F);
        draw(root.getChild("head"), pose, collector, state);
        pose.popPose();

        pose.pushPose();
        rig.translateToAnchor(pose, GolemAccessoryAnchor.BODY);
        pose.scale(-1.0F, -1.0F, 1.0F);
        draw(root.getChild("body"), pose, collector, state);
        pose.popPose();

        for (GolemPartModel.LimbSide side : new GolemPartModel.LimbSide[]{GolemPartModel.LimbSide.RIGHT, GolemPartModel.LimbSide.LEFT}) {
            boolean right = side == GolemPartModel.LimbSide.RIGHT;
            pose.pushPose();
            rig.translateToLimb(pose, GolemPartModel.AttachPoint.ARMS, side);
            // translateToLimb ends in part-mesh space; step back into the arm's own model space
            pose.translate((right ? -1.5F : 1.5F) / 16.0F, 7.0F / 16.0F, 0.0F);
            pose.scale(-1.0F, -1.0F, 1.0F);
            draw(root.getChild(right ? "rarm" : "larm"), pose, collector, state);
            pose.popPose();
        }
        pose.popPose();
    }

    private static void draw(ModelPart part, PoseStack pose, SubmitNodeCollector collector, GolemRenderState state) {
        collector.submitModelPart(part, pose, RenderTypes.entityCutout(TEXTURE), state.lightCoords, OverlayTexture.NO_OVERLAY, null);
        collector.submitModelPart(part, pose, RenderTypes.eyes(GLOW), state.lightCoords, OverlayTexture.NO_OVERLAY, null);
    }
}
