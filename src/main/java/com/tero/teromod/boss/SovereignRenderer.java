package com.tero.teromod.boss;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class SovereignRenderer extends MobRenderer<AbyssalSovereign, SovereignRenderState, SovereignModel> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath("teromod", "textures/entity/abyssal_sovereign.png");

    public SovereignRenderer(EntityRendererProvider.Context context) {
        super(context, new SovereignModel(context.bakeLayer(SovereignModel.LAYER)), 1.3F);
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
}
