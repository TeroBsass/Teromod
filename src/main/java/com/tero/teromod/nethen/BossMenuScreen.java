package com.tero.teromod.nethen;

import com.tero.teromod.ModPayloads;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public class BossMenuScreen extends Screen {
    private final int bossId;

    public BossMenuScreen(int bossId) {
        super(Component.translatable("entity.teromod.nethen"));
        this.bossId = bossId;
    }

    @Override
    protected void init() {
        int center = width / 2;
        int y = height * 2 / 3;
        addRenderableWidget(new StringWidget(center - 100, y - 24, 200, 20, title, font));
        addRenderableWidget(Button.builder(
                        Component.translatable("menu.nethen.talk"), button -> choose(0))
                .bounds(center - 105, y, 100, 20).build());
        addRenderableWidget(Button.builder(
                        Component.translatable("menu.nethen.attack"), button -> choose(1))
                .bounds(center + 5, y, 100, 20).build());
    }

    private void choose(int choice) {
        ClientPacketDistributor.sendToServer(new ModPayloads.MenuChoice(bossId, choice));
        onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
