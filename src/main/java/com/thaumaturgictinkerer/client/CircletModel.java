package com.thaumaturgictinkerer.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

/** The crystal circlet that both Ichorcloth cowls show when worn. */
public final class CircletModel extends HumanoidModel<HumanoidRenderState> {
    public static final int FRAMES = 32;
    public static final CircletModel WORN = new CircletModel(-1);
    /** The crystals alone, one model per frame of the awakened glow. */
    private static final CircletModel[] GLOW = new CircletModel[FRAMES];

    static {
        for (int i = 0; i < FRAMES; i++) GLOW[i] = new CircletModel(i);
    }

    private CircletModel(int frame) {
        super(create(frame).bakeRoot());
    }

    public static CircletModel glow(float ageInTicks) {
        return GLOW[Math.floorMod((int) ageInTicks, FRAMES)];
    }

    /** Armor is posed again when it is drawn, so an armor stand's head pose and small size have to be applied here. */
    @Override
    public void setupAnim(HumanoidRenderState state) {
        super.setupAnim(state);
        if (!(state instanceof ArmorStandRenderState stand)) return;
        float scale = stand.isSmall ? 0.75F : 1F;
        head.setPos(0F, stand.isSmall ? 12.75F : 1F, 0F);
        head.xScale = head.yScale = head.zScale = scale;
        head.setRotation((float) Math.toRadians(stand.headPose.x()), (float) Math.toRadians(stand.headPose.y()),
                (float) Math.toRadians(stand.headPose.z()));
    }

    /** The whole circlet on a 64x32 texture, or only its crystals with their UVs moved down to one frame of the glow strip. */
    private static LayerDefinition create(int frame) {
        boolean glow = frame >= 0;
        int v = glow ? frame * 32 : 0;
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        for (String name : new String[] {"body", "right_arm", "left_arm", "right_leg", "left_leg"})
            root.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.ZERO);
        head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        if (!glow) head.addOrReplaceChild("band", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5F, -7F, -5F, 10F, 2F, 1F)
                .texOffs(0, 3).addBox(-5F, -7F, 4F, 10F, 2F, 1F)
                .texOffs(22, 0).addBox(-5F, -7F, -4F, 1F, 2F, 8F)
                .texOffs(40, 0).addBox(4F, -7F, -4F, 1F, 2F, 8F)
                .texOffs(0, 6).addBox(-2F, -5F, -5F, 4F, 1F, 1F)
                .texOffs(0, 8).addBox(-6F, -8F, -3F, 1F, 3F, 4F)
                .texOffs(10, 8).addBox(5F, -8F, -3F, 1F, 3F, 4F), PartPose.ZERO);
        head.addOrReplaceChild("crystal", CubeListBuilder.create()
                .texOffs(38, 12 + v).addBox(-1F, -13F, -6.5F, 2F, 8F, 2F, new CubeDeformation(0.02F))
                .texOffs(50, 12 + v).addBox(-2F, -11F, -6F, 4F, 4F, 1F), PartPose.ZERO);
        head.addOrReplaceChild("horn_right", CubeListBuilder.create().texOffs(0, 16 + v).addBox(-1F, -3F, -1F, 2F, 3F, 2F),
                        PartPose.offsetAndRotation(-5.4F, -6.8F, -1F, 0F, 0F, -0.5236F))
                .addOrReplaceChild("horn_right_tip", CubeListBuilder.create().texOffs(9, 16 + v).addBox(-0.5F, -2F, -0.5F, 1F, 2F, 1F),
                        PartPose.offsetAndRotation(-0.3F, -2.8F, 0F, 0F, 0F, 0.27925F));
        head.addOrReplaceChild("horn_left", CubeListBuilder.create().texOffs(18, 16 + v).addBox(-1F, -3F, -1F, 2F, 3F, 2F),
                        PartPose.offsetAndRotation(5.4F, -6.8F, -1F, 0F, 0F, 0.5236F))
                .addOrReplaceChild("horn_left_tip", CubeListBuilder.create().texOffs(27, 16 + v).addBox(-0.5F, -2F, -0.5F, 1F, 2F, 1F),
                        PartPose.offsetAndRotation(0.3F, -2.8F, 0F, 0F, 0F, -0.27925F));
        return LayerDefinition.create(mesh, 64, glow ? FRAMES * 32 : 32);
    }
}
