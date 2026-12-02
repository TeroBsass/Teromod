package com.tero.teromod.boss;

import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.entity.animation.json.AnimationLoader;
import org.jspecify.annotations.Nullable;

/**
 * Model of the Abyssal Sovereign. Poses come from JSON animations
 * (assets/teromod/neoforge/animations/entity/sovereign_*.json) applied on top of the rest pose;
 * walking and head-look are done here in code.
 */
public class SovereignModel extends EntityModel<SovereignRenderState> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath("teromod", "abyssal_sovereign"), "main");

    private final ModelPart body, head, rArm, lArm, rLeg, lLeg;
    private final ModelPart dwingR, dwingL, tail1, snout, jaw, hornR, hornL;
    private final @Nullable KeyframeAnimation idleAnim, flyAnim;
    private final @Nullable KeyframeAnimation[] actionAnims = new KeyframeAnimation[SovereignAction.values().length];

    public SovereignModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.rArm = body.getChild("r_arm");
        this.lArm = body.getChild("l_arm");
        this.rLeg = root.getChild("r_leg");
        this.lLeg = root.getChild("l_leg");
        this.dwingR = body.getChild("dwing_r");
        this.dwingL = body.getChild("dwing_l");
        this.tail1 = body.getChild("tail1");
        this.snout = head.getChild("snout");
        this.jaw = head.getChild("jaw");
        this.hornR = head.getChild("horn_r");
        this.hornL = head.getChild("horn_l");
        this.idleAnim = bake(root, "idle");
        this.flyAnim = bake(root, "fly");
        for (SovereignAction action : SovereignAction.values()) {
            if (action.animation != null) {
                actionAnims[action.ordinal()] = bake(root, action.animation);
            }
        }
    }

    private static @Nullable KeyframeAnimation bake(ModelPart root, String name) {
        AnimationDefinition definition = AnimationLoader.INSTANCE.getAnimation(
                Identifier.fromNamespaceAndPath("teromod", "sovereign_" + name));
        return definition == null ? null : definition.bake(root);
    }

    @Override
    public void setupAnim(SovereignRenderState state) {
        super.setupAnim(state);
        boolean dragon = state.phase >= 3;
        dwingR.visible = dwingL.visible = tail1.visible = dragon;
        snout.visible = jaw.visible = hornR.visible = hornL.visible = dragon;

        SovereignAction action = SovereignAction.byId(state.action);
        if (action == SovereignAction.NONE) {
            KeyframeAnimation base = state.flying ? flyAnim : idleAnim;
            if (base != null) {
                base.apply(state.flying ? state.flyState : state.idleState, state.ageInTicks);
            }
            head.yRot += Mth.clamp(state.yRot, -50.0F, 50.0F) * ((float) Math.PI / 180F);
            head.xRot += state.xRot * ((float) Math.PI / 180F);
            if (!state.flying) {
                float swing = Mth.cos(state.walkAnimationPos * 0.6662F) * 1.1F * state.walkAnimationSpeed;
                rLeg.xRot += swing;
                lLeg.xRot -= swing;
                rArm.xRot -= swing * 0.35F;
                lArm.xRot += swing * 0.5F;
            }
        } else {
            KeyframeAnimation anim = actionAnims[action.ordinal()];
            if (anim != null) {
                anim.apply(state.actionStates[action.ordinal()], state.ageInTicks);
            }
        }
    }
}
