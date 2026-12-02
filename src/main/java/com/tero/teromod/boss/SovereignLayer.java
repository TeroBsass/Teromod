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
        parts.put("body", root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(36, 0).addBox(-5F, -14F, -3F, 10F, 14F, 6F), PartPose.offsetAndRotation(0F, -2F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("belt", parts.get("body").addOrReplaceChild("belt", CubeListBuilder.create().texOffs(66, 62).addBox(-5.5F, -3F, -3.5F, 11F, 3F, 7F), PartPose.offsetAndRotation(0F, 0F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("mantle", parts.get("body").addOrReplaceChild("mantle", CubeListBuilder.create().texOffs(0, 46).addBox(-8F, -4F, -5F, 16F, 5F, 10F), PartPose.offsetAndRotation(0F, -14F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("mantle_front", parts.get("mantle").addOrReplaceChild("mantle_front", CubeListBuilder.create().texOffs(223, 46).addBox(-6F, 0F, -1F, 12F, 9F, 2F), PartPose.offsetAndRotation(0F, 0F, -5F, 0.20944F, 0.00000F, 0.00000F)));
        parts.put("coat_back", parts.get("body").addOrReplaceChild("coat_back", CubeListBuilder.create().texOffs(3, 0).addBox(-6.5F, 0F, 0F, 13F, 18F, 3F), PartPose.offsetAndRotation(0F, -12F, 3F, 0.13963F, 0.00000F, 0.00000F)));
        parts.put("coat_side_r", parts.get("body").addOrReplaceChild("coat_side_r", CubeListBuilder.create().texOffs(55, 27).addBox(-2F, 0F, -3F, 2F, 11F, 6F), PartPose.offsetAndRotation(-5.5F, -3F, 0F, 0.00000F, 0.00000F, 0.17453F)));
        parts.put("coat_side_l", parts.get("body").addOrReplaceChild("coat_side_l", CubeListBuilder.create().texOffs(72, 27).addBox(0F, 0F, -3F, 2F, 11F, 6F), PartPose.offsetAndRotation(5.5F, -3F, 0F, 0.00000F, 0.00000F, -0.17453F)));
        parts.put("head", parts.get("body").addOrReplaceChild("head", CubeListBuilder.create().texOffs(69, 0).addBox(-4.5F, -9F, -4.5F, 9F, 9F, 9F), PartPose.offsetAndRotation(0F, -14F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("crown_band", parts.get("head").addOrReplaceChild("crown_band", CubeListBuilder.create().texOffs(227, 84).addBox(-4.5F, -1F, -5F, 9F, 2F, 2F), PartPose.offsetAndRotation(0F, -6F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("crown_peak", parts.get("head").addOrReplaceChild("crown_peak", CubeListBuilder.create().texOffs(74, 74).addBox(-1.5F, -5F, -3F, 3F, 5F, 2F), PartPose.offsetAndRotation(0F, -8F, -2F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("crown_flare_r", parts.get("head").addOrReplaceChild("crown_flare_r", CubeListBuilder.create().texOffs(85, 74).addBox(-1F, -3F, -1F, 2F, 4F, 3F), PartPose.offsetAndRotation(-3.5F, -7F, -1F, 0.00000F, 0.00000F, -0.31416F)));
        parts.put("crown_flare_l", parts.get("head").addOrReplaceChild("crown_flare_l", CubeListBuilder.create().texOffs(96, 74).addBox(-1F, -3F, -1F, 2F, 4F, 3F), PartPose.offsetAndRotation(3.5F, -7F, -1F, 0.00000F, 0.00000F, 0.31416F)));
        parts.put("faceplate", parts.get("head").addOrReplaceChild("faceplate", CubeListBuilder.create().texOffs(107, 74).addBox(-3F, -6F, -4.5F, 6F, 5F, 1.5F), PartPose.offsetAndRotation(0F, 0F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("cheek_r", parts.get("head").addOrReplaceChild("cheek_r", CubeListBuilder.create().texOffs(224, 74).addBox(-1F, -2F, -1F, 2F, 4F, 2F), PartPose.offsetAndRotation(-3F, -3F, -5.4F, 0.00000F, 0.00000F, -0.20944F)));
        parts.put("cheek_l", parts.get("head").addOrReplaceChild("cheek_l", CubeListBuilder.create().texOffs(233, 74).addBox(-1F, -2F, -1F, 2F, 4F, 2F), PartPose.offsetAndRotation(3F, -3F, -5.4F, 0.00000F, 0.00000F, 0.20944F)));
        parts.put("nose_guard", parts.get("head").addOrReplaceChild("nose_guard", CubeListBuilder.create().texOffs(0, 91).addBox(-1F, -1.5F, -0.5F, 2F, 3F, 1F), PartPose.offsetAndRotation(0F, -3.5F, -6.1F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("horn_r", parts.get("head").addOrReplaceChild("horn_r", CubeListBuilder.create().texOffs(25, 74).addBox(-1F, -6F, -1F, 2F, 6F, 2F), PartPose.offsetAndRotation(-4F, -7F, 0F, 0.00000F, 0.00000F, -0.43633F)));
        parts.put("horn_l", parts.get("head").addOrReplaceChild("horn_l", CubeListBuilder.create().texOffs(34, 74).addBox(-1F, -6F, -1F, 2F, 6F, 2F), PartPose.offsetAndRotation(4F, -7F, 0F, 0.00000F, 0.00000F, 0.43633F)));
        parts.put("snout", parts.get("head").addOrReplaceChild("snout", CubeListBuilder.create().texOffs(0, 74).addBox(-3F, -2F, -6F, 6F, 3F, 6F), PartPose.offsetAndRotation(0F, -3F, -4F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("jaw", parts.get("head").addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(43, 74).addBox(-2.5F, 0F, -5.5F, 5F, 2F, 5.5F), PartPose.offsetAndRotation(0F, -1F, -4F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("r_arm", parts.get("body").addOrReplaceChild("r_arm", CubeListBuilder.create().texOffs(89, 27).addBox(-2F, -2F, -2F, 4F, 13F, 4F).texOffs(103, 62).addBox(-3F, -4F, -3F, 4F, 4F, 6F), PartPose.offsetAndRotation(-7F, -13F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("r_forearm", parts.get("r_arm").addOrReplaceChild("r_forearm", CubeListBuilder.create().texOffs(106, 27).addBox(-2F, 0F, -2F, 4F, 13F, 4F), PartPose.offsetAndRotation(0F, 11F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("l_arm", parts.get("body").addOrReplaceChild("l_arm", CubeListBuilder.create().texOffs(123, 27).addBox(-2F, -2F, -2F, 4F, 13F, 4F).texOffs(124, 62).addBox(-1F, -4F, -3F, 4F, 4F, 6F), PartPose.offsetAndRotation(7F, -13F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("l_forearm", parts.get("l_arm").addOrReplaceChild("l_forearm", CubeListBuilder.create().texOffs(140, 27).addBox(-2F, 0F, -2F, 4F, 13F, 4F), PartPose.offsetAndRotation(0F, 11F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("katana", parts.get("r_forearm").addOrReplaceChild("katana", CubeListBuilder.create().texOffs(65, 74).addBox(-1F, -3F, -1F, 2F, 6F, 2F).texOffs(0, 84).addBox(-3.4F, -4.5F, -1.7F, 6.8F, 1.8F, 3.4F).texOffs(140, 84).addBox(-2.7F, -7F, -1.2F, 5.4F, 2.5F, 2.4F).texOffs(177, 46).addBox(-1.05F, -9.5F, -1.05F, 2.1F, 9F, 2.1F).texOffs(187, 46).addBox(-1.25F, -18.5F, -1.25F, 2.5F, 9F, 2.5F).texOffs(0, 62).addBox(-1.05F, -27F, -1.05F, 2.1F, 8.5F, 2.1F), PartPose.offsetAndRotation(0F, 12F, 0F, 1.57080F, 0.00000F, 0.00000F)));
        parts.put("katana_fuller", parts.get("katana").addOrReplaceChild("katana_fuller", CubeListBuilder.create().texOffs(0, 0).addBox(-0.25F, 0F, 0F, 0.5F, 25F, 0.35F), PartPose.offsetAndRotation(0F, -18F, -1.3F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("katana_tip", parts.get("katana").addOrReplaceChild("katana_tip", CubeListBuilder.create().texOffs(157, 84).addBox(-0.85F, -2F, -0.85F, 1.7F, 3F, 1.7F).texOffs(165, 84).addBox(-0.55F, -5F, -0.55F, 1.1F, 3F, 1.1F), PartPose.offsetAndRotation(0F, -35.5F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("wing_r", parts.get("body").addOrReplaceChild("wing_r", CubeListBuilder.create().texOffs(7, 91).addBox(-10F, -1F, 0F, 10F, 3F, 1F), PartPose.offsetAndRotation(-2.5F, -12F, 3.5F, 0.00000F, -0.34907F, -0.13963F)));
        parts.put("wing_r_out", parts.get("wing_r").addOrReplaceChild("wing_r_out", CubeListBuilder.create().texOffs(30, 91).addBox(-12F, -1F, 0F, 12F, 2.5F, 1F).texOffs(145, 62).addBox(-12F, 1.5F, 0F, 12F, 9F, 0.5F), PartPose.offsetAndRotation(-10F, 0.5F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("wing_r_feather", parts.get("wing_r").addOrReplaceChild("wing_r_feather", CubeListBuilder.create().texOffs(171, 62).addBox(-10F, 0F, 0F, 10F, 9F, 0.5F), PartPose.offsetAndRotation(0F, 2F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("r_leg", root.addOrReplaceChild("r_leg", CubeListBuilder.create().texOffs(106, 0).addBox(-2.5F, 0F, -2.5F, 5F, 13F, 5F), PartPose.offsetAndRotation(-2.6F, -2F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("r_knee", parts.get("r_leg").addOrReplaceChild("r_knee", CubeListBuilder.create().texOffs(123, 74).addBox(-2.8F, -2F, -1.2F, 5.6F, 4F, 2.4F).texOffs(140, 74).addBox(-1F, -1.5F, -1.8F, 2F, 3F, 3.6F), PartPose.offsetAndRotation(0F, 10F, -2.8F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("r_shin", parts.get("r_leg").addOrReplaceChild("r_shin", CubeListBuilder.create().texOffs(157, 27).addBox(-2.5F, 0F, -2.5F, 5F, 11F, 5F).texOffs(171, 84).addBox(-3F, -0.5F, -4.1F, 6F, 3F, 1.2F).texOffs(153, 74).addBox(-2.7F, 3F, -4.6F, 5.4F, 5F, 1.1F).texOffs(187, 84).addBox(-2.2F, 8F, -4.4F, 4.4F, 3F, 1.1F).texOffs(205, 91).addBox(-3.2F, 9.5F, -4.7F, 6.4F, 1.2F, 1.4F).texOffs(10, 62).addBox(-3F, 8F, -4.5F, 6F, 3F, 7.5F), PartPose.offsetAndRotation(0F, 13F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("wing_l", parts.get("body").addOrReplaceChild("wing_l", CubeListBuilder.create().texOffs(57, 91).addBox(0F, -1F, 0F, 10F, 3F, 1F), PartPose.offsetAndRotation(2.5F, -12F, 3.5F, 0.00000F, 0.34907F, 0.13963F)));
        parts.put("wing_l_out", parts.get("wing_l").addOrReplaceChild("wing_l_out", CubeListBuilder.create().texOffs(80, 91).addBox(0F, -1F, 0F, 12F, 2.5F, 1F).texOffs(193, 62).addBox(0F, 1.5F, 0F, 12F, 9F, 0.5F), PartPose.offsetAndRotation(10F, 0.5F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("wing_l_feather", parts.get("wing_l").addOrReplaceChild("wing_l_feather", CubeListBuilder.create().texOffs(219, 62).addBox(0F, 0F, 0F, 10F, 9F, 0.5F), PartPose.offsetAndRotation(0F, 2F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("l_leg", root.addOrReplaceChild("l_leg", CubeListBuilder.create().texOffs(127, 0).addBox(-2.5F, 0F, -2.5F, 5F, 13F, 5F), PartPose.offsetAndRotation(2.6F, -2F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("l_knee", parts.get("l_leg").addOrReplaceChild("l_knee", CubeListBuilder.create().texOffs(167, 74).addBox(-2.8F, -2F, -1.2F, 5.6F, 4F, 2.4F).texOffs(184, 74).addBox(-1F, -1.5F, -1.8F, 2F, 3F, 3.6F), PartPose.offsetAndRotation(0F, 10F, -2.8F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("l_shin", parts.get("l_leg").addOrReplaceChild("l_shin", CubeListBuilder.create().texOffs(178, 27).addBox(-2.5F, 0F, -2.5F, 5F, 11F, 5F).texOffs(199, 84).addBox(-3F, -0.5F, -4.1F, 6F, 3F, 1.2F).texOffs(197, 74).addBox(-2.7F, 3F, -4.6F, 5.4F, 5F, 1.1F).texOffs(215, 84).addBox(-2.2F, 8F, -4.4F, 4.4F, 3F, 1.1F).texOffs(222, 91).addBox(-3.2F, 9.5F, -4.7F, 6.4F, 1.2F, 1.4F).texOffs(38, 62).addBox(-3F, 8F, -4.5F, 6F, 3F, 7.5F), PartPose.offsetAndRotation(0F, 13F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("dwing_r", parts.get("body").addOrReplaceChild("dwing_r", CubeListBuilder.create().texOffs(22, 84).addBox(-26F, -1.5F, 0F, 26F, 3F, 3F).texOffs(148, 0).addBox(-26F, 1.5F, 1F, 26F, 17F, 1F), PartPose.offsetAndRotation(-3F, -13F, 4F, 0.00000F, -0.43633F, -0.17453F)));
        parts.put("dwing_r_out", parts.get("dwing_r").addOrReplaceChild("dwing_r_out", CubeListBuilder.create().texOffs(107, 91).addBox(-22F, -1F, 0.5F, 22F, 2F, 2F).texOffs(83, 46).addBox(-22F, 1F, 1F, 22F, 13F, 1F), PartPose.offsetAndRotation(-26F, 0F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("dwing_l", parts.get("body").addOrReplaceChild("dwing_l", CubeListBuilder.create().texOffs(81, 84).addBox(0F, -1.5F, 0F, 26F, 3F, 3F).texOffs(0, 27).addBox(0F, 1.5F, 1F, 26F, 17F, 1F), PartPose.offsetAndRotation(3F, -13F, 4F, 0.00000F, 0.43633F, 0.17453F)));
        parts.put("dwing_l_out", parts.get("dwing_l").addOrReplaceChild("dwing_l_out", CubeListBuilder.create().texOffs(156, 91).addBox(0F, -1F, 0.5F, 22F, 2F, 2F).texOffs(130, 46).addBox(0F, 1F, 1F, 22F, 13F, 1F), PartPose.offsetAndRotation(26F, 0F, 0F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("tail1", parts.get("body").addOrReplaceChild("tail1", CubeListBuilder.create().texOffs(199, 27).addBox(-3F, -3F, 0F, 6F, 6F, 10F), PartPose.offsetAndRotation(0F, -2F, 3F, -0.13963F, 0.00000F, 0.00000F)));
        parts.put("tail2", parts.get("tail1").addOrReplaceChild("tail2", CubeListBuilder.create().texOffs(53, 46).addBox(-2.2F, -2.2F, 0F, 4.4F, 4.4F, 10F), PartPose.offsetAndRotation(0F, 0F, 10F, 0.00000F, 0.00000F, 0.00000F)));
        parts.put("tail3", parts.get("tail2").addOrReplaceChild("tail3", CubeListBuilder.create().texOffs(198, 46).addBox(-1.4F, -1.4F, 0F, 2.8F, 2.8F, 9F).texOffs(211, 74).addBox(-0.5F, -3.4F, 3F, 1F, 2F, 5F), PartPose.offsetAndRotation(0F, 0F, 10F, 0.00000F, 0.00000F, 0.00000F)));
        return LayerDefinition.create(mesh, 256, 256);
    }

    private SovereignLayer() {
    }
}
