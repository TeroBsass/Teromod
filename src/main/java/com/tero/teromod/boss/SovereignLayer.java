package com.tero.teromod.boss;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** GENERATED from tools/boss/model_spec.py - edit the spec and regenerate, or edit by hand. */
public final class SovereignLayer {
    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        Map<String, PartDefinition> parts = new HashMap<>();
        parts.put("body", root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(40, 0).addBox(-5F, -14F, -3F, 10F, 14F, 6F), PartPose.offsetAndRotation(0F, -2F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("belt", parts.get("body").addOrReplaceChild("belt", CubeListBuilder.create().texOffs(28, 63).addBox(-5.5F, -3F, -3.5F, 11F, 3F, 7F), PartPose.offsetAndRotation(0F, 0F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("mantle", parts.get("body").addOrReplaceChild("mantle", CubeListBuilder.create().texOffs(193, 29).addBox(-8F, -4F, -5F, 16F, 5F, 10F), PartPose.offsetAndRotation(0F, -14F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("mantle_front", parts.get("mantle").addOrReplaceChild("mantle_front", CubeListBuilder.create().texOffs(174, 47).addBox(-6F, 0F, -1F, 12F, 9F, 2F), PartPose.offsetAndRotation(0F, 0F, -5F, 0.20944F, 0.00000F, 0.00000F)));
        parts.put("coat_back", parts.get("body").addOrReplaceChild("coat_back", CubeListBuilder.create().texOffs(7, 0).addBox(-6.5F, 0F, 0F, 13F, 18F, 3F), PartPose.offsetAndRotation(0F, -12F, 3F, 0.13963F, 0.00000F, 0.00000F)));
        parts.put("coat_side_r", parts.get("body").addOrReplaceChild("coat_side_r", CubeListBuilder.create().texOffs(225, 0).addBox(-2F, 0F, -3F, 2F, 11F, 6F), PartPose.offsetAndRotation(-5.5F, -3F, 0F, 0.00000F, 0.00000F, 0.17453F)));
        parts.put("coat_side_l", parts.get("body").addOrReplaceChild("coat_side_l", CubeListBuilder.create().texOffs(0, 29).addBox(0F, 0F, -3F, 2F, 11F, 6F), PartPose.offsetAndRotation(5.5F, -3F, 0F, 0.00000F, 0.00000F, -0.17453F)));
        parts.put("head", parts.get("body").addOrReplaceChild("head", CubeListBuilder.create().texOffs(85, 29).addBox(-4F, -8F, -4F, 8F, 8F, 8F).texOffs(124, 47).addBox(-1F, -11F, -5F, 2F, 3F, 10F), PartPose.offsetAndRotation(0F, -14F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("horn_r", parts.get("head").addOrReplaceChild("horn_r", CubeListBuilder.create().texOffs(228, 63).addBox(-1F, -6F, -1F, 2F, 6F, 2F), PartPose.offsetAndRotation(-4F, -7F, 0F, 0.00000F, 0.00000F, -0.43633F)));
        parts.put("horn_l", parts.get("head").addOrReplaceChild("horn_l", CubeListBuilder.create().texOffs(237, 63).addBox(-1F, -6F, -1F, 2F, 6F, 2F), PartPose.offsetAndRotation(4F, -7F, 0F, 0.00000F, 0.00000F, 0.43633F)));
        parts.put("snout", parts.get("head").addOrReplaceChild("snout", CubeListBuilder.create().texOffs(203, 63).addBox(-3F, -2F, -6F, 6F, 3F, 6F), PartPose.offsetAndRotation(0F, -3F, -4F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("jaw", parts.get("head").addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(0, 75).addBox(-2.5F, 0F, -5.5F, 5F, 2F, 5.5F), PartPose.offsetAndRotation(0F, -1F, -4F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("r_arm", parts.get("body").addOrReplaceChild("r_arm", CubeListBuilder.create().texOffs(17, 29).addBox(-2F, -2F, -2F, 4F, 13F, 4F).texOffs(65, 63).addBox(-3F, -4F, -3F, 4F, 4F, 6F), PartPose.offsetAndRotation(-7F, -13F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("r_forearm", parts.get("r_arm").addOrReplaceChild("r_forearm", CubeListBuilder.create().texOffs(34, 29).addBox(-2F, 0F, -2F, 4F, 13F, 4F), PartPose.offsetAndRotation(0F, 11F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("l_arm", parts.get("body").addOrReplaceChild("l_arm", CubeListBuilder.create().texOffs(51, 29).addBox(-2F, -2F, -2F, 4F, 13F, 4F).texOffs(86, 63).addBox(-1F, -4F, -3F, 4F, 4F, 6F), PartPose.offsetAndRotation(7F, -13F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("l_forearm", parts.get("l_arm").addOrReplaceChild("l_forearm", CubeListBuilder.create().texOffs(68, 29).addBox(-2F, 0F, -2F, 4F, 13F, 4F), PartPose.offsetAndRotation(0F, 11F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("katana", parts.get("r_forearm").addOrReplaceChild("katana", CubeListBuilder.create().texOffs(22, 75).addBox(-1F, -3F, -1F, 2F, 6F, 2F).texOffs(162, 75).addBox(-3F, -4.5F, -1.5F, 6F, 1.5F, 3F).texOffs(0, 0).addBox(-0.5F, -30F, -1F, 1F, 25.5F, 2F), PartPose.offsetAndRotation(0F, 12F, 0F, 1.57080F, 0.00000F, 0.00000F)));
        parts.put("wing_r", parts.get("body").addOrReplaceChild("wing_r", CubeListBuilder.create().texOffs(181, 75).addBox(-10F, -1F, 0F, 10F, 3F, 1F), PartPose.offsetAndRotation(-2.5F, -12F, 3.5F, 0.00000F, -0.34907F, -0.13963F)));
        parts.put("wing_r_out", parts.get("wing_r").addOrReplaceChild("wing_r_out", CubeListBuilder.create().texOffs(204, 75).addBox(-12F, -1F, 0F, 12F, 2.5F, 1F).texOffs(107, 63).addBox(-12F, 1.5F, 0F, 12F, 9F, 0.5F), PartPose.offsetAndRotation(-10F, 0.5F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("wing_r_feather", parts.get("wing_r").addOrReplaceChild("wing_r_feather", CubeListBuilder.create().texOffs(133, 63).addBox(-10F, 0F, 0F, 10F, 9F, 0.5F), PartPose.offsetAndRotation(0F, 2F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("r_leg", root.addOrReplaceChild("r_leg", CubeListBuilder.create().texOffs(73, 0).addBox(-2.5F, 0F, -2.5F, 5F, 13F, 5F), PartPose.offsetAndRotation(-2.6F, -2F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("r_shin", parts.get("r_leg").addOrReplaceChild("r_shin", CubeListBuilder.create().texOffs(118, 29).addBox(-2.5F, 0F, -2.5F, 5F, 11F, 5F).texOffs(203, 47).addBox(-3F, 8F, -4.5F, 6F, 3F, 7.5F), PartPose.offsetAndRotation(0F, 13F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("wing_l", parts.get("body").addOrReplaceChild("wing_l", CubeListBuilder.create().texOffs(231, 75).addBox(0F, -1F, 0F, 10F, 3F, 1F), PartPose.offsetAndRotation(2.5F, -12F, 3.5F, 0.00000F, 0.34907F, 0.13963F)));
        parts.put("wing_l_out", parts.get("wing_l").addOrReplaceChild("wing_l_out", CubeListBuilder.create().texOffs(0, 84).addBox(0F, -1F, 0F, 12F, 2.5F, 1F).texOffs(155, 63).addBox(0F, 1.5F, 0F, 12F, 9F, 0.5F), PartPose.offsetAndRotation(10F, 0.5F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("wing_l_feather", parts.get("wing_l").addOrReplaceChild("wing_l_feather", CubeListBuilder.create().texOffs(181, 63).addBox(0F, 0F, 0F, 10F, 9F, 0.5F), PartPose.offsetAndRotation(0F, 2F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("l_leg", root.addOrReplaceChild("l_leg", CubeListBuilder.create().texOffs(94, 0).addBox(-2.5F, 0F, -2.5F, 5F, 13F, 5F), PartPose.offsetAndRotation(2.6F, -2F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("l_shin", parts.get("l_leg").addOrReplaceChild("l_shin", CubeListBuilder.create().texOffs(139, 29).addBox(-2.5F, 0F, -2.5F, 5F, 11F, 5F).texOffs(0, 63).addBox(-3F, 8F, -4.5F, 6F, 3F, 7.5F), PartPose.offsetAndRotation(0F, 13F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("dwing_r", parts.get("body").addOrReplaceChild("dwing_r", CubeListBuilder.create().texOffs(44, 75).addBox(-26F, -1.5F, 0F, 26F, 3F, 3F).texOffs(115, 0).addBox(-26F, 1.5F, 1F, 26F, 17F, 1F), PartPose.offsetAndRotation(-3F, -13F, 4F, 0.00000F, -0.43633F, -0.17453F)));
        parts.put("dwing_r_out", parts.get("dwing_r").addOrReplaceChild("dwing_r_out", CubeListBuilder.create().texOffs(27, 84).addBox(-22F, -1F, 0.5F, 22F, 2F, 2F).texOffs(30, 47).addBox(-22F, 1F, 1F, 22F, 13F, 1F), PartPose.offsetAndRotation(-26F, 0F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("dwing_l", parts.get("body").addOrReplaceChild("dwing_l", CubeListBuilder.create().texOffs(103, 75).addBox(0F, -1.5F, 0F, 26F, 3F, 3F).texOffs(170, 0).addBox(0F, 1.5F, 1F, 26F, 17F, 1F), PartPose.offsetAndRotation(3F, -13F, 4F, 0.00000F, 0.43633F, 0.17453F)));
        parts.put("dwing_l_out", parts.get("dwing_l").addOrReplaceChild("dwing_l_out", CubeListBuilder.create().texOffs(76, 84).addBox(0F, -1F, 0.5F, 22F, 2F, 2F).texOffs(77, 47).addBox(0F, 1F, 1F, 22F, 13F, 1F), PartPose.offsetAndRotation(26F, 0F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("tail1", parts.get("body").addOrReplaceChild("tail1", CubeListBuilder.create().texOffs(160, 29).addBox(-3F, -3F, 0F, 6F, 6F, 10F), PartPose.offsetAndRotation(0F, -2F, 3F, -0.13963F, 0.00000F, 0.00000F)));
        parts.put("tail2", parts.get("tail1").addOrReplaceChild("tail2", CubeListBuilder.create().texOffs(0, 47).addBox(-2.2F, -2.2F, 0F, 4.4F, 4.4F, 10F), PartPose.offsetAndRotation(0F, 0F, 10F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("tail3", parts.get("tail2").addOrReplaceChild("tail3", CubeListBuilder.create().texOffs(149, 47).addBox(-1.4F, -1.4F, 0F, 2.8F, 2.8F, 9F).texOffs(31, 75).addBox(-0.5F, -3.4F, 3F, 1F, 2F, 5F), PartPose.offsetAndRotation(0F, 0F, 10F, 0.00000F, 0.00000F, 0.00000F)));
        return LayerDefinition.create(mesh, 256, 256);
    }

    private SovereignLayer() {
    }
}
