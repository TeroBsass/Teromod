package com.tero.teromod.nethen;

import com.tero.teromod.TeroMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = TeroMod.MODID, value = Dist.CLIENT)
public class BossMusic {
    private static final double FULL = 16;   // полная громкость
    private static final double SILENT = 48; // тишина
    private static Track current;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            current = null;
            return;
        }
        Nethen boss = null;
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof Nethen found && found.isAlive()
                    && found.getState() != BossState.IDLE
                    && found.distanceTo(minecraft.player) < SILENT) {
                boss = found;
                break;
            }
        }
        int phase = boss == null ? 0 : boss.getState().phaseIndex() + 1;

        if (current != null && current.isStopped()) current = null;
        if (current != null && current.phase != phase) {
            current.ending = true; // старый трек доиграет затухание
            current = null;
        }
        if (current == null && phase != 0) {
            current = new Track(boss, phase);
            minecraft.getSoundManager().play(current);
        }
    }

    private static class Track extends AbstractTickableSoundInstance {
        private final Entity boss;
        private final int phase;
        private boolean ending;
        private float fade;

        Track(Entity boss, int phase) {
            super(SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(
                            TeroMod.MODID, "music.phase" + phase)),
                    SoundSource.MUSIC, SoundInstance.createUnseededRandom());
            this.boss = boss;
            this.phase = phase;
            this.looping = true;
            this.delay = 0;
            this.relative = true; // громкость считаем сами
            this.attenuation = SoundInstance.Attenuation.NONE;
            this.volume = 0.01F;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            Minecraft minecraft = Minecraft.getInstance();
            fade = Mth.clamp(fade + (ending ? -0.025F : 0.025F), 0.0F, 1.0F);
            if (minecraft.player == null || (ending && fade == 0)) {
                stop();
                return;
            }
            double near = (SILENT - boss.distanceTo(minecraft.player)) / (SILENT - FULL);
            volume = fade * (float) Mth.clamp(near, 0.0, 1.0);
            minecraft.getMusicManager().stopPlaying();
        }
    }
}