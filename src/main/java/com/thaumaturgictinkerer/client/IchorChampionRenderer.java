package com.thaumaturgictinkerer.client;

import com.leclowndu93150.thaumaturge.api.client.golems.GolemAccessoryAnchor;
import com.leclowndu93150.thaumaturge.api.golems.parts.GolemPartModel;
import com.leclowndu93150.thaumaturge.client.golem.CopperGolemRig;
import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import com.thaumaturgictinkerer.golem.IchorGolems;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * The Champion's Warden plating: lamellar shoulders with an ichor seam, rune bracers, a closed visor with glowing eye
 * slits, a fauld with an ichor buckle and a back plate with an ichor core. Each piece follows its part of the rig, so
 * it moves with every step and swing; the ichor renders emissive. Cubes sit in each part's own model space, one texture
 * pixel per model pixel like the golem's own skin.
 */
public final class IchorChampionRenderer {
    private static final ResourceLocation TEXTURE = ThaumaturgicTinkerer.id("textures/entity/golem/ichor_champion.png");
    private static final ResourceLocation GLOW = ThaumaturgicTinkerer.id("textures/entity/golem/ichor_champion_glow.png");
    private static ModelPart plating;

    private IchorChampionRenderer() {
    }

    public static boolean shown(EntityThaumaturgeGolem golem) {
        return !golem.isInvisible() && IchorGolems.isIchor(golem) && IchorGolems.mode(golem) == IchorGolems.Mode.CHAMPION;
    }

    private static ModelPart plating() {
        if (plating == null) {
            plating = IchorChampionModel.create().bakeRoot();
        }
        return plating;
    }

    /** Draws the plating on the rig. The pose is the golem renderer's body pose after setupAnim. */
    public static void render(CopperGolemRig rig, PoseStack pose, MultiBufferSource buffers, int light) {
        ModelPart root = plating();

        pose.pushPose();
        rig.translateToAnchor(pose, GolemAccessoryAnchor.HEAD);
        pose.scale(-1.0F, -1.0F, 1.0F);
        draw(root.getChild("head"), pose, buffers, light);
        pose.popPose();

        pose.pushPose();
        rig.translateToAnchor(pose, GolemAccessoryAnchor.BODY);
        pose.scale(-1.0F, -1.0F, 1.0F);
        draw(root.getChild("body"), pose, buffers, light);
        pose.popPose();

        for (GolemPartModel.LimbSide side : new GolemPartModel.LimbSide[]{GolemPartModel.LimbSide.RIGHT, GolemPartModel.LimbSide.LEFT}) {
            boolean right = side == GolemPartModel.LimbSide.RIGHT;
            pose.pushPose();
            rig.translateToLimb(pose, GolemPartModel.AttachPoint.ARMS, side);
            // translateToLimb ends in part-mesh space; step back into the arm's own model space
            pose.translate((right ? -1.5F : 1.5F) / 16.0F, 7.0F / 16.0F, 0.0F);
            pose.scale(-1.0F, -1.0F, 1.0F);
            draw(root.getChild(right ? "rarm" : "larm"), pose, buffers, light);
            pose.popPose();
        }
    }

    private static void draw(ModelPart part, PoseStack pose, MultiBufferSource buffers, int light) {
        part.render(pose, buffers.getBuffer(RenderType.entityCutout(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        part.render(pose, buffers.getBuffer(RenderType.eyes(GLOW)), light, OverlayTexture.NO_OVERLAY);
    }
}
