package com.tero.teromod.boss;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public class SovereignRenderer extends MobRenderer<AbyssalSovereign, SovereignRenderState, SovereignModel> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath("teromod", "textures/entity/abyssal_sovereign.png");
    private static final Identifier GLOW =
            Identifier.fromNamespaceAndPath("teromod", "textures/entity/abyssal_sovereign_glow.png");
    private static final int FULL_BRIGHT = 0xF000F0;

    public SovereignRenderer(EntityRendererProvider.Context context) {
        super(context, new SovereignModel(context.bakeLayer(SovereignModel.LAYER)), 1.3F);
        addLayer(new GlowLayer(this));
    }

    @Override
    public SovereignRenderState createRenderState() {
        return new SovereignRenderState();
    }

    @Override
    public void extractRenderState(AbyssalSovereign entity, SovereignRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.action = entity.getAction().ordinal();
        state.phase = entity.getPhase();
        state.flying = entity.isFlyingPose();
        state.idleState.copyFrom(entity.idleState);
        state.flyState.copyFrom(entity.flyState);
        for (int i = 0; i < state.actionStates.length; i++) {
            state.actionStates[i].copyFrom(entity.actionStates[i]);
        }
    }

    @Override
    public Identifier getTextureLocation(SovereignRenderState state) {
        return TEXTURE;
    }

    /** Glowing eyes, runes, blade edge and wing veins: same model, full-bright glow texture. */
    private static final class GlowLayer extends RenderLayer<SovereignRenderState, SovereignModel> {
        GlowLayer(SovereignRenderer renderer) {
            super(renderer);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords,
                           SovereignRenderState state, float netHeadYaw, float headPitch) {
            collector.submitModel(getParentModel(), state, poseStack, getParentModel().renderType(GLOW),
                    FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
        }
    }
}
