package com.tero.teromod.nethen;

import com.tero.teromod.ModPayloads;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public class BossMenuScreen extends Screen {
    private static final int PANEL_WIDTH = 220;
    private static final int PANEL_HEIGHT = 176;

    private final int bossId;

    public BossMenuScreen(int bossId) {
        super(Component.translatable("entity.teromod.nethen"));
        this.bossId = bossId;
    }

    private int left() { return (width - PANEL_WIDTH) / 2; }

    private int top() { return (height - PANEL_HEIGHT) / 2; }

    @Override
    protected void init() {
        int y = top();
        label(title.copy().withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD), y + 8);
        label(Component.translatable("menu.nethen.subtitle")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), y + 22);
        button("menu.nethen.story", ChatFormatting.WHITE, y + 44, 0);
        button("menu.nethen.who", ChatFormatting.WHITE, y + 68, 3);
        button("menu.nethen.how", ChatFormatting.WHITE, y + 92, 4);
        button("menu.nethen.challenge", ChatFormatting.RED, y + 120, 1);
        addRenderableWidget(Button.builder(
                        Component.translatable("menu.nethen.leave").withStyle(ChatFormatting.GRAY),
                        b -> onClose())
                .bounds(left() + 10, y + 148, PANEL_WIDTH - 20, 20).build());
    }

    private void label(Component text, int y) {
        int w = font.width(text);
        addRenderableWidget(new StringWidget((width - w) / 2, y, w, 12, text, font));
    }

    private void button(String key, ChatFormatting color, int y, int choice) {
        addRenderableWidget(Button.builder(
                        Component.translatable(key).withStyle(color), b -> choose(choice))
                .bounds(left() + 10, y, PANEL_WIDTH - 20, 20).build());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int x = left();
        int y = top();
        int right = x + PANEL_WIDTH;
        int bottom = y + PANEL_HEIGHT;
        graphics.fill(RenderPipelines.GUI, x - 2, y - 2, right + 2, bottom + 2, 0xFF7A3FA0); // рамка
        graphics.fill(RenderPipelines.GUI, x, y, right, bottom, 0xF0140A1F);
        graphics.fill(RenderPipelines.GUI, x + 30, y + 36, right - 30, y + 37, 0xFFC9B6E4); // черта
        graphics.fill(RenderPipelines.GUI, x + 60, y + 115, right - 60, y + 116, 0xFF6A2C91);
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
