package com.thaumaturgictinkerer.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** The Champion's plating, one root part per rig part; tools/champion_plating.py paints its texture from the same spec. */
public final class IchorChampionModel {
    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_head = root.addOrReplaceChild("head", CubeListBuilder.create()
            .texOffs(0, 22).addBox(-4F, -5F, -7F, 8F, 4F, 1F, new CubeDeformation(0.0F))
            .texOffs(28, 22).addBox(-4F, -5F, -6F, 1F, 4F, 1F, new CubeDeformation(0.0F))
            .texOffs(33, 22).addBox(3F, -5F, -6F, 1F, 4F, 1F, new CubeDeformation(0.0F))
            .texOffs(21, 0).addBox(-3F, -6F, -5F, 6F, 1F, 9F, new CubeDeformation(0.0F)), PartPose.offset(0F, 0F, 0F));
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
            .texOffs(38, 22).addBox(-4F, -3F, -4F, 8F, 3F, 1F, new CubeDeformation(0.0F))
            .texOffs(40, 12).addBox(-3F, -6F, 3F, 6F, 5F, 1F, new CubeDeformation(0.0F))
            .texOffs(19, 22).addBox(-1F, -5F, 4F, 2F, 3F, 2F, new CubeDeformation(0.0F)), PartPose.offset(0F, 0F, 0F));
        PartDefinition p_rarm = root.addOrReplaceChild("rarm", CubeListBuilder.create()
            .texOffs(17, 12).addBox(-4F, -2F, -3F, 5F, 2F, 6F, new CubeDeformation(0.0F))
            .texOffs(0, 12).addBox(-5F, 0F, -3F, 2F, 3F, 6F, new CubeDeformation(0.0F))
            .texOffs(0, 0).addBox(-4F, 4F, -3F, 4F, 5F, 6F, new CubeDeformation(0.0F)), PartPose.offset(0F, 0F, 0F));
        PartDefinition p_larm = root.addOrReplaceChild("larm", CubeListBuilder.create()
            .texOffs(17, 12).mirror().addBox(-1F, -2F, -3F, 5F, 2F, 6F, new CubeDeformation(0.0F)).mirror(false)
            .texOffs(0, 12).mirror().addBox(3F, 0F, -3F, 2F, 3F, 6F, new CubeDeformation(0.0F)).mirror(false)
            .texOffs(0, 0).mirror().addBox(0F, 4F, -3F, 4F, 5F, 6F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(0F, 0F, 0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    private IchorChampionModel() {}
}
