package com.tero.teromod.boss;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

public class SovereignRenderState extends LivingEntityRenderState {
    public final AnimationState idleState = new AnimationState();
    public final AnimationState flyState = new AnimationState();
    public final AnimationState[] actionStates = new AnimationState[SovereignAction.values().length];
    public int action;
    public int phase = 1;
    public boolean flying;

    public SovereignRenderState() {
        for (int i = 0; i < actionStates.length; i++) {
            actionStates[i] = new AnimationState();
        }
    }
}
