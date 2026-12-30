package com.tero.teromod.nethen;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.tero.teromod.TeroMod;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

public class NethenRenderer<R extends LivingEntityRenderState & GeoRenderState>
        extends GeoEntityRenderer<Nethen, R> {

    private static final DataTicket<Boolean> CLOTH_GONE =
            DataTicket.create("nethen_cloth_gone", Boolean.class);
    private static final DataTicket<Boolean> BLINDFOLD_GONE =
            DataTicket.create("nethen_blindfold_gone", Boolean.class);
    private static final DataTicket<Boolean> STANDING_UP =
            DataTicket.create("nethen_standing_up", Boolean.class);

    // Имена групп из Outliner. Отсутствующие просто пропускаются.
    private static final String[] WRAPPING = {
            "wrap_1", "wrap_2", "wrap_3", "wrap_4", "wrap_5", "wrap_6", "wrap_7", "wrap_8",
            "wrap_tip", "cloth_flag", "cloth", "pull_1", "pull_2", "pull_3",
            "cloth_tail_1", "cloth_tail_2"
    };
    private static final String[] HAND_CLOTH = {"cloth_hand", "cloth_bundle", "cloth_thrown"};
    private static final String[] BLINDFOLD = {"P"};

    public NethenRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(
                Identifier.fromNamespaceAndPath(TeroMod.MODID, "nethen")));
        this.shadowRadius = 0.6F;
    }

    @Override
    public void addRenderData(Nethen boss, Void unused, R state, float partialTick) {
        state.addGeckolibData(CLOTH_GONE, boss.isClothGone());
        state.addGeckolibData(BLINDFOLD_GONE, boss.isBlindfoldGone());
        state.addGeckolibData(STANDING_UP, boss.getState() == BossState.TO_PHASE2 || boss.getShow().equals("unwrapped"));
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
        R state = pass.renderState();
        if (state.getOrDefaultGeckolibData(CLOTH_GONE, false)) {
            hide(bones, WRAPPING);
        }
        if (!state.getOrDefaultGeckolibData(STANDING_UP, false)) {
            hide(bones, HAND_CLOTH);
        }
        if (state.getOrDefaultGeckolibData(BLINDFOLD_GONE, false)) {
            hide(bones, BLINDFOLD);
        }
    }

    private static void hide(BoneSnapshots bones, String[] names) {
        for (String name : names) {
            bones.ifPresent(name, bone -> bone.skipRender(true).skipChildrenRender(true));
        }
    }

    // Чтобы игра не заваливала модель набок поверх анимации death
    @Override
    protected float getDeathMaxRotation(GeoRenderState state) {
        return 0.0F;
    }
}