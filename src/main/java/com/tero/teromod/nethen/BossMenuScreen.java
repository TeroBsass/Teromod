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

/** Меню мечника: портрет, скрещённые катаны и две свои кнопки. Всё нарисовано кодом. */
public class BossMenuScreen extends Screen {
    private static final int W = 140;
    private static final int H = 84;
    private static final int BUTTON_W = W - 24;
    private static final int BUTTON_H = 17;
    private static final int GOLD = 0xFFD8B87C;

    // каждый символ - один "пиксель" картинки, точка - пустота
    private static final String[] HEAD = {
            "...W...WW..W....", "..WWW.WWWWWW.W..", "..WWWWWWWWWWWW..", ".WWWWWWWWWWWWWW.",
            ".WWwWWWwWWWwWWW.", ".WwsswsssswsswW.", ".kkkkkkkkkkkkkk.", ".kkkkkkkkkkkkkk.",
            ".wsssssddsssssw.", ".wssssssssssssw.", "..sssssrrsssss..", "...dssssssssd...",
            "....dddsssdd....", "..ppPPsssPPpp...", ".pPPPPPsPPPPPp..", "pPPPPPPpPPPPPPp."};
    private static final String[] SWORD = {
            "..............bb", ".............bbb", "............bbb.", "...........bbb..",
            "..........bbb...", ".........bbb....", "........bbb.....", ".......bbb......",
            "...g..bbb.......", "...ggbbb........", "....ggb.........", "....pgg.........",
            "...ppggg........", "..ppp..g........", "gpp.............", "gg.............."};

    private final int bossId;
    private Button talk;
    private Button attack;

    public BossMenuScreen(int bossId) {
        super(Component.translatable("entity.teromod.nethen"));
        this.bossId = bossId;
    }

    private int left() { return (width - W) / 2; }

    private int top() { return (height - H) / 2; }

    @Override
    protected void init() {
        int x = left() + 12;
        int y = top();
        label(title.copy().withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD), y + 23);
        talk = hiddenButton(x, y + 44, 0);
        attack = hiddenButton(x, y + 64, 1);
        label(Component.translatable("menu.nethen.talk").withStyle(ChatFormatting.WHITE), y + 46);
        label(Component.translatable("menu.nethen.attack").withStyle(ChatFormatting.RED), y + 66);
    }

    /** Кнопка ловит клики, но не рисуется: внешний вид свой. */
    private Button hiddenButton(int x, int y, int choice) {
        return addWidget(Button.builder(Component.empty(), b -> choose(choice))
                .bounds(x, y, BUTTON_W, BUTTON_H).build());
    }

    private void label(Component text, int y) {
        int w = font.width(text);
        addRenderableWidget(new StringWidget((width - w) / 2, y, w, 12, text, font));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int x = left();
        int y = top();
        box(graphics, x - 2, y - 2, x + W + 2, y + H + 2, GOLD);
        box(graphics, x - 1, y - 1, x + W + 1, y + H + 1, 0xFF2E193C);
        box(graphics, x, y, x + W, y + H, 0xFF140A1F);
        for (int i = 0; i < W; i += 8) {
            box(graphics, x + i, y + 2, x + Math.min(W, i + 4), y + 3, 0xFF43195F);
        }
        art(graphics, SWORD, x + 30, y - 10, 2, false);
        art(graphics, SWORD, x + 78, y - 10, 2, true);
        art(graphics, HEAD, x + 54, y - 12, 2, false);
        plate(graphics, talk, 0xFF6A2C91, mouseX, mouseY);
        plate(graphics, attack, 0xFF7A2230, mouseX, mouseY);
    }

    private void plate(GuiGraphicsExtractor graphics, Button button, int accent, int mouseX, int mouseY) {
        int x = button.getX();
        int y = button.getY();
        int right = x + BUTTON_W;
        int bottom = y + BUTTON_H;
        boolean hover = mouseX >= x && mouseX < right && mouseY >= y && mouseY < bottom;
        box(graphics, x, y, right, bottom, hover ? 0xFFFFFFFF : GOLD);
        box(graphics, x + 1, y + 1, right - 1, bottom - 1, hover ? accent : 0xFF2A1B16);
        box(graphics, x + 1, y + 1, right - 1, y + 3, 0xFF4A3329);
        box(graphics, x + 1, y + 1, x + 5, bottom - 1, accent);
        box(graphics, right - 5, y + 1, right - 1, bottom - 1, accent);
    }

    private static void box(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int color) {
        graphics.fill(RenderPipelines.GUI, x1, y1, x2, y2, color);
    }

    private static void art(GuiGraphicsExtractor graphics, String[] rows, int x, int y, int size,
                            boolean mirror) {
        for (int row = 0; row < rows.length; row++) {
            for (int column = 0; column < rows[row].length(); column++) {
                int color = color(rows[row].charAt(mirror ? rows[row].length() - 1 - column : column));
                if (color != 0) {
                    box(graphics, x + column * size, y + row * size,
                            x + (column + 1) * size, y + (row + 1) * size, color);
                }
            }
        }
    }

    private static int color(char symbol) {
        return switch (symbol) {
            case 'k' -> 0xFF15171C;
            case 'W' -> 0xFFF4F7FB;
            case 'w' -> 0xFFC9D3E2;
            case 's' -> 0xFFEBCDB6;
            case 'd' -> 0xFFC9A38A;
            case 'p' -> 0xFF6A2C91;
            case 'P' -> 0xFF8E5BBF;
            case 'g' -> GOLD;
            case 'b' -> 0xFFCBD3DE;
            case 'r' -> 0xFF7A2230;
            default -> 0;
        };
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
