package com.tero.teromod.nethen;

import com.mojang.blaze3d.platform.NativeImage;
import com.tero.teromod.ModPayloads;
import com.tero.teromod.TeroMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

/** Катсцена на весь экран. Пока открыта, игрок не двигается; после неё босс договаривает. */
public class CutsceneScreen extends Screen {
    private static final int FPS = 10; // как в tools/make_cutscene.py
    private static final Identifier SCREEN =
            Identifier.fromNamespaceAndPath(TeroMod.MODID, "cutscene_screen");

    private final int bossId;
    private final int frames = countFrames();
    // кадры 1080p читаются заранее в отдельном потоке, иначе игра подтормаживает
    private final BlockingQueue<NativeImage> ready = new ArrayBlockingQueue<>(6);
    private volatile boolean stopped;
    private Thread loader;
    private DynamicTexture texture;
    private SoundInstance sound;
    private int shown;      // номер кадра на экране
    private int imageWidth;
    private int imageHeight;
    private long startedAt;

    public CutsceneScreen(int bossId) {
        super(Component.empty());
        this.bossId = bossId;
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

    /** Ролик один, а звук по языку игры. Пока английского файла нет, играет русский. */
    private static Identifier voice() {
        Minecraft minecraft = Minecraft.getInstance();
        boolean english = !minecraft.getLanguageManager().getSelected().startsWith("ru")
                && minecraft.getResourceManager().getResource(Identifier.fromNamespaceAndPath(
                        TeroMod.MODID, "sounds/cutscene/backstage_en.ogg")).isPresent();
        return Identifier.fromNamespaceAndPath(TeroMod.MODID,
                english ? "cutscene.backstage.en" : "cutscene.backstage");
    }

    @Override
    protected void init() {
        if (loader != null || frames == 0) return; // init вызывается и при смене размера окна
        ResourceManager resources = Minecraft.getInstance().getResourceManager();
        loader = new Thread(() -> load(resources), "teromod-cutscene");
        loader.setDaemon(true);
        loader.start();
    }

    private void load(ResourceManager resources) {
        for (int i = 1; i <= frames && !stopped; i++) {
            NativeImage image = null;
            try (InputStream stream = resources.getResourceOrThrow(frame(i)).open()) {
                image = NativeImage.read(stream);
                while (!stopped) {
                    if (ready.offer(image, 50, TimeUnit.MILLISECONDS)) {
                        image = null;
                        break;
                    }
                }
            } catch (IOException e) {
                TeroMod.LOGGER.error("Cutscene frame {} failed", i, e);
                return;
            } catch (InterruptedException e) {
                return;
            } finally {
                if (image != null) image.close();
            }
        }
    }

    @Override
    public void tick() {
        Minecraft.getInstance().getMusicManager().stopPlaying();
        boolean over = startedAt != 0 && (System.nanoTime() - startedAt) / 1e9 >= (double) frames / FPS;
        if (frames == 0 || over) {
            // 2 = "ролик закончился": ещё несколько реплик и бой
            ClientPacketDistributor.sendToServer(new ModPayloads.MenuChoice(bossId, 2));
            onClose();
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(RenderPipelines.GUI, 0, 0, width, height, 0xFF000000);
        update();
        if (texture == null) return;
        int w = Math.min(width, height * imageWidth / imageHeight);
        int h = w * imageHeight / imageWidth;
        graphics.blit(RenderPipelines.GUI_TEXTURED, SCREEN, (width - w) / 2, (height - h) / 2, 0, 0,
                w, h, imageWidth, imageHeight, imageWidth, imageHeight);
    }

    /** Ставит на экран кадр, который сейчас должен идти по времени. */
    private void update() {
        int wanted = startedAt == 0 ? 1
                : Math.min(frames, 1 + (int) ((System.nanoTime() - startedAt) * FPS / 1_000_000_000L));
        NativeImage image = null;
        while (shown < wanted) {
            NativeImage next = ready.poll();
            if (next == null) break;
            if (image != null) image.close(); // пропущенный кадр
            image = next;
            shown++;
        }
        if (image == null) return;

        if (texture == null) {
            imageWidth = image.getWidth();
            imageHeight = image.getHeight();
            texture = new DynamicTexture(() -> "teromod cutscene", image);
            Minecraft.getInstance().getTextureManager().register(SCREEN, texture);
            startedAt = System.nanoTime(); // звук стартует вместе с первым кадром
            sound = SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(voice()), 1.0F, 1.0F);
            Minecraft.getInstance().getSoundManager().play(sound);
        } else {
            texture.setPixels(image);
            texture.upload();
        }
    }

    @Override
    public void removed() {
        stopped = true;
        if (loader != null) {
            loader.interrupt();
            try {
                loader.join(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        NativeImage left;
        while ((left = ready.poll()) != null) left.close();
        if (texture != null) Minecraft.getInstance().getTextureManager().release(SCREEN);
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
