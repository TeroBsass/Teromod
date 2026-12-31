package com.tero.teromod.nethen;

import com.tero.teromod.TeroMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Катсцена: кадры на весь экран и звук. Пока открыта, игрок не двигается. */
public class CutsceneScreen extends Screen {
    private static final int FPS = 10;            // как в tools/make_cutscene.py
    private static final int WIDTH = 640;
    private static final int HEIGHT = 360;

    private final int frames = countFrames();
    private SoundInstance sound;
    private Identifier shown;
    private long startedAt;

    public CutsceneScreen() {
        super(Component.empty());
    }

    private static Identifier frame(int number) {
        return Identifier.fromNamespaceAndPath(TeroMod.MODID,
                String.format(java.util.Locale.ROOT, "textures/cutscene/backstage/%04d.png", number));
    }

    private static int countFrames() {
        int count = 0;
        while (Minecraft.getInstance().getResourceManager().getResource(frame(count + 1)).isPresent()) {
            count++;
        }
        return count;
    }

    @Override
    public void tick() {
        Minecraft.getInstance().getMusicManager().stopPlaying();
        boolean over = startedAt != 0 && (System.nanoTime() - startedAt) / 1e9 >= (double) frames / FPS;
        if (frames == 0 || over) onClose();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(RenderPipelines.GUI, 0, 0, width, height, 0xFF000000);
        if (frames == 0) return;
        if (startedAt == 0) {
            startedAt = System.nanoTime();
            sound = SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(
                    Identifier.fromNamespaceAndPath(TeroMod.MODID, "cutscene.backstage")), 1.0F, 1.0F);
            Minecraft.getInstance().getSoundManager().play(sound);
        }
        int number = Math.min(frames, 1 + (int) ((System.nanoTime() - startedAt) * FPS / 1_000_000_000L));
        Identifier next = frame(number);
        int w = Math.min(width, height * WIDTH / HEIGHT);
        int h = w * HEIGHT / WIDTH;
        graphics.blit(RenderPipelines.GUI_TEXTURED, next, (width - w) / 2, (height - h) / 2, 0, 0,
                w, h, WIDTH, HEIGHT, WIDTH, HEIGHT);
        // прошлый кадр выгружаем, чтобы не забивать видеопамять
        if (shown != null && !shown.equals(next)) {
            Minecraft.getInstance().getTextureManager().release(shown);
        }
        shown = next;
    }

    @Override
    public void removed() {
        if (sound != null) Minecraft.getInstance().getSoundManager().stop(sound);
        super.removed();
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false; // поставьте true, если катсцену можно пропускать
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
