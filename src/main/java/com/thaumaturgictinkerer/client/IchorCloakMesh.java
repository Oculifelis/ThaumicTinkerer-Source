package com.thaumaturgictinkerer.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;

/** Boxes of the worn Ichorcloth cloak, leggings and boots, and the swing of their loose cloth. One texture serves all three. */
final class IchorCloakMesh {
    private static final String[] CLOAK = {"cloak_0", "cloak_1", "cloak_2", "cloak_3"};
    /** How much of the outward swing each link of the cloak takes, from the shoulders down. */
    private static final float[] SHARE = {0.08F, 0.2F, 0.34F, 0.06F};

    private final Map<String, PartDefinition> parts = new HashMap<>();
    private final boolean glowOnly;
    private int turned;

    private IchorCloakMesh(PartDefinition root, boolean glowOnly) {
        this.glowOnly = glowOnly;
        for (String name : new String[] {"head", "hat", "body", "right_arm", "left_arm", "right_leg", "left_leg"})
            parts.put(name, root.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.ZERO));
        parts.get("head").addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
    }

    /** One piece on its own, or only its lit crystals. */
    static ModelPart bake(EquipmentSlot slot, boolean glowOnly) {
        MeshDefinition mesh = new MeshDefinition();
        IchorCloakMesh boxes = new IchorCloakMesh(mesh.getRoot(), glowOnly);
        switch (slot) {
            case CHEST -> boxes.chest();
            case LEGS -> boxes.legs();
            default -> boxes.boots();
        }
        return LayerDefinition.create(mesh, 128, 64).bakeRoot();
    }

    /**
     * Swings the cloth away from the legs. Needs the wearer's pose on the body and leg parts.
     *
     * @param speed how fast the wearer walks, 0 to 1
     */
    static void swing(ModelPart body, ModelPart rightLeg, ModelPart leftLeg, float speed, float ageInTicks) {
        float right = rightLeg.xRot - body.xRot, left = leftLeg.xRot - body.xRot;
        float ahead = Math.min(right, left), behind = Math.max(right, left);
        if (body.hasChild(CLOAK[0])) {
            float out = Mth.clamp(behind, 0F, 1.6F);
            float wave = 0.015F + 0.04F * Math.min(1F, speed);
            // Past the hips the cloak hangs straight down when sneaking and lies on the seat when riding.
            float hips = behind < -1F ? 1.1F : -body.xRot;
            ModelPart link = body;
            for (int i = 0; i < CLOAK.length; i++) {
                link = link.getChild(CLOAK[i]);
                link.xRot = link.getInitialPose().xRot() + SHARE[i] * out + wave * Mth.sin(ageInTicks * 0.085F - i * 0.9F) + (i == 2 ? hips : 0F);
            }
        }
        if (body.hasChild("front_0")) {
            ModelPart front = body.getChild("front_0");
            float lift = Mth.clamp(-ahead, 0F, 1.6F);
            // The cloth hangs in front of the hip joint, so it needs a little more turn than the leg to stay clear of the knee.
            front.xRot = front.getInitialPose().xRot() - lift - 0.65F * Math.max(0F, 1F - Mth.cos(lift));
            // Sneaking moves the hips back into the cloth.
            front.z = front.getInitialPose().z() - 3F * Math.max(0F, body.xRot);
        }
    }

    private void group(String name, String parent, float x, float y, float z, float xRot, float yRot, float zRot) {
        parts.put(name, parts.get(parent).addOrReplaceChild(name, CubeListBuilder.create(), PartPose.offsetAndRotation(x, y, z, xRot, yRot, zRot)));
    }

    private void box(boolean lit, String parent, int u, int v, float x, float y, float z, float width, float height, float depth, float grow) {
        turned(lit, parent, u, v, x, y, z, width, height, depth, grow, 0F, 0F, 0F, 0F, 0F, 0F);
    }

    private void turned(boolean lit, String parent, int u, int v, float x, float y, float z, float width, float height, float depth, float grow,
            float pivotX, float pivotY, float pivotZ, float xRot, float yRot, float zRot) {
        if (glowOnly && !lit) return;
        parts.get(parent).addOrReplaceChild("box_" + turned++, CubeListBuilder.create().texOffs(u, v)
                .addBox(x, y, z, width, height, depth, new CubeDeformation(grow)), PartPose.offsetAndRotation(pivotX, pivotY, pivotZ, xRot, yRot, zRot));
    }

    private void chest() {
        box(false, "body", 0, 0, -4F, 0F, -2F, 8F, 12F, 4F, 0.4F);
        box(true, "body", 52, 40, -3F, 3F, -3F, 6F, 6F, 1F, 0.075F);
        box(false, "body", 24, 59, -5F, 3F, -4F, 4F, 1F, 2F, 0.15F);
        box(false, "body", 36, 59, 1F, 3F, -4F, 4F, 1F, 2F, 0.15F);
        box(false, "body", 48, 59, -5F, 5F, -4F, 4F, 1F, 2F, 0.105F);
        box(false, "body", 60, 59, 1F, 5F, -4F, 4F, 1F, 2F, 0.105F);
        box(false, "body", 72, 59, -5F, 7F, -4F, 3F, 1F, 2F, 0.06F);
        box(false, "body", 82, 59, 2F, 7F, -4F, 3F, 1F, 2F, 0.06F);
        box(false, "body", 74, 54, -5F, 1F, -4F, 5F, 2F, 2F, 0.015F);
        box(false, "body", 88, 54, 0F, 1F, -4F, 5F, 2F, 2F, 0.015F);
        box(false, "body", 92, 59, -4F, 9F, -3.4F, 8F, 2F, 1F, 0.165F);
        box(false, "body", 60, 16, -6F, -2F, -3F, 12F, 3F, 8F, 0.095F);
        box(false, "body", 0, 54, -5F, -3F, -4F, 3F, 3F, 2F, 0.12F);
        box(false, "body", 10, 54, 2F, -3F, -4F, 3F, 3F, 2F, 0.12F);
        box(false, "body", 0, 48, -5F, -3F, 3F, 10F, 3F, 3F, 0.075F);
        box(false, "right_arm", 96, 0, -5F, -4F, -4F, 6F, 5F, 8F, 0.25F);
        box(false, "left_arm", 0, 16, -1F, -4F, -4F, 6F, 5F, 8F, 0.25F);
        box(false, "right_arm", 100, 16, -5F, 1F, -4F, 6F, 3F, 8F, 0.205F);
        box(false, "left_arm", 0, 29, -1F, 1F, -4F, 6F, 3F, 8F, 0.205F);
        box(false, "right_arm", 66, 40, -5F, -5F, -3F, 5F, 1F, 6F, 0.06F);
        box(false, "left_arm", 88, 40, 0F, -5F, -3F, 5F, 1F, 6F, 0.06F);
        turned(true, "right_arm", 110, 40, -1F, -5F, -1F, 2F, 5F, 2F, 0.015F, -5F, -3F, 0F, 0F, 0F, -0.9774F);
        turned(true, "left_arm", 118, 40, -1F, -5F, -1F, 2F, 5F, 2F, 0.015F, 5F, -3F, 0F, 0F, 0F, 0.9774F);
        turned(true, "right_arm", 26, 48, -1F, -4F, -1F, 2F, 4F, 2F, 0.165F, -5F, -2F, -1.6F, 0.2094F, 0F, -1.2566F);
        turned(true, "left_arm", 34, 48, -1F, -4F, -1F, 2F, 4F, 2F, 0.165F, 5F, -2F, -1.6F, 0.2094F, 0F, 1.2566F);
        turned(true, "right_arm", 102, 54, -0.5F, -3F, -0.5F, 1F, 3F, 1F, 0.12F, -5F, -3F, 2.1F, -0.2793F, 0F, -0.9774F);
        turned(true, "left_arm", 106, 54, -0.5F, -3F, -0.5F, 1F, 3F, 1F, 0.12F, 5F, -3F, 2.1F, -0.2793F, 0F, 0.9774F);
        turned(true, "right_arm", 20, 54, -0.5F, -4F, -0.5F, 1F, 4F, 1F, 0.075F, -5.2F, -1.6F, 1.9F, -0.3491F, 0F, -1.3614F);
        turned(true, "left_arm", 24, 54, -0.5F, -4F, -0.5F, 1F, 4F, 1F, 0.075F, 5.2F, -1.6F, 1.9F, -0.3491F, 0F, 1.3614F);
        group("cloak_0", "body", 0F, 0F, 5.5F, 0.0698F, 0F, 0F);
        box(true, "cloak_0", 42, 48, -6F, 0F, -0.5F, 12F, 5F, 1F, 0.03F);
        group("cloak_1", "cloak_0", 0F, 5F, 0F, 0.0349F, 0F, 0F);
        box(true, "cloak_1", 68, 48, -6F, 0F, -0.5F, 12F, 5F, 1F, 0.105F);
        group("cloak_2", "cloak_1", 0F, 5F, 0F, 0.0175F, 0F, 0F);
        box(true, "cloak_2", 28, 54, -6F, 0F, -0.5F, 12F, 4F, 1F, 0.18F);
        group("cloak_3", "cloak_2", 0F, 4F, 0F, 0.0175F, 0F, 0F);
        box(false, "cloak_3", 94, 48, -6F, 0F, -0.5F, 12F, 5F, 1F, 0.06F);
        box(false, "right_arm", 24, 0, -3F, -2F, -2F, 4F, 12F, 4F, 0.435F);
        box(false, "left_arm", 40, 0, -1F, -2F, -2F, 4F, 12F, 4F, 0.435F);
        box(true, "right_arm", 28, 29, -4F, 5F, -3F, 5F, 4F, 6F, 0.09F);
        box(true, "left_arm", 50, 29, -1F, 5F, -3F, 5F, 4F, 6F, 0.09F);
        turned(true, "right_arm", 110, 54, -0.5F, -3F, -0.5F, 1F, 3F, 1F, 0.045F, -4.5F, 6.6F, -0.5F, 0F, 0F, -0.4189F);
        turned(true, "left_arm", 114, 54, -0.5F, -3F, -0.5F, 1F, 3F, 1F, 0.045F, 4.5F, 6.6F, -0.5F, 0F, 0F, 0.4189F);
    }

    private void legs() {
        box(false, "body", 0, 40, -5F, 10F, -3F, 10F, 2F, 6F, 0.2F);
        box(false, "body", 118, 54, -1F, 9.6F, -4F, 2F, 3F, 1F, 0.075F);
        box(false, "right_leg", 28, 16, -2.1F, 0F, -2F, 4F, 8F, 4F, 0.45F);
        box(false, "left_leg", 44, 16, -1.9F, 0F, -2F, 4F, 8F, 4F, 0.45F);
        box(false, "right_leg", 56, 0, -3.1F, 0F, -3F, 4F, 8F, 6F, 0.155F);
        box(false, "left_leg", 76, 0, -0.9F, 0F, -3F, 4F, 8F, 6F, 0.155F);
        box(false, "right_leg", 32, 40, -4.1F, 0F, -2F, 1F, 4F, 4F, 0.06F);
        box(false, "left_leg", 42, 40, 3.1F, 0F, -2F, 1F, 4F, 4F, 0.06F);
        group("front_0", "body", 0F, 12F, -3.9F, -0.0349F, 0F, 0F);
        box(true, "front_0", 54, 54, -2F, 0F, -0.5F, 4F, 4F, 1F, 0.015F);
        group("front_1", "front_0", 0F, 4F, 0F, 0.0175F, 0F, 0F);
        box(true, "front_1", 64, 54, -2F, 0F, -0.5F, 4F, 4F, 1F, 0.09F);
    }

    private void boots() {
        box(false, "right_leg", 72, 29, -2.1F, 7F, -2F, 4F, 5F, 4F, 0.665F);
        box(false, "left_leg", 88, 29, -1.9F, 7F, -2F, 4F, 5F, 4F, 0.665F);
        box(false, "right_leg", 0, 59, -2.1F, 10F, -4F, 4F, 2F, 2F, 0.32F);
        box(false, "left_leg", 12, 59, -1.9F, 10F, -4F, 4F, 2F, 2F, 0.32F);
        box(false, "right_leg", 110, 59, -1.1F, 8F, -3F, 2F, 2F, 1F, 0.075F);
        box(false, "left_leg", 116, 59, -0.9F, 8F, -3F, 2F, 2F, 1F, 0.075F);
    }
}
