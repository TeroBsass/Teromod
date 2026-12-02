package com.tero.teromod;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.NonNull;

/** Digitised, End-styled altar screen: an inscription types itself out above the sigil slot. */
public class DragonAltarScreen extends AbstractContainerScreen<DragonAltarMenu> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(TeroMod.MODID, "textures/gui/dragon_altar_gui.png");
    private static final String GLITCH = "#%&?!<>/\\|=+*0123456789";
    private static final String[] LINES = {
            "gui.teromod.altar.line1", "gui.teromod.altar.line2", "gui.teromod.altar.line3",
            "gui.teromod.altar.line4", "gui.teromod.altar.line5"};
    private static final int[] COLORS = {0xFFB69CE8, 0xFFB69CE8, 0xFFB69CE8, 0xFFE070FF, 0xFFFF6A8A};

    private final long openedAt = System.currentTimeMillis();

    public DragonAltarScreen(DragonAltarMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, DragonAltarMenu.GUI_WIDTH, DragonAltarMenu.GUI_HEIGHT);
    }

    @Override
    public void extractBackground(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, this.leftPos, this.topPos, 0, 0,
                this.imageWidth, this.imageHeight, this.imageWidth, this.imageHeight,
                this.imageWidth, this.imageHeight);
        int panelBottom = Math.max(0, this.topPos + this.imageHeight);
        if (panelBottom < this.height) {
            graphics.fill(RenderPipelines.GUI, this.leftPos, panelBottom,
                    this.leftPos + this.imageWidth, this.height, 0xFF0C071A);
            graphics.fill(RenderPipelines.GUI, this.leftPos, panelBottom,
                    this.leftPos + 1, this.height, 0xFF874CCD);
            graphics.fill(RenderPipelines.GUI, this.leftPos + this.imageWidth - 1, panelBottom,
                    this.leftPos + this.imageWidth, this.height, 0xFF874CCD);
        }

        long now = System.currentTimeMillis();
        long elapsed = now - openedAt;
        int sx = this.leftPos + 12, sy = this.topPos + 28;

        // animated scan line over the "screen"
        int scan = (int) ((now / 25) % 62);
        graphics.fill(RenderPipelines.GUI, sx, sy + scan, sx + 196, sy + scan + 1, 0x40E070FF);
        // pulsing frame glow
        int pulse = 0x20 + (int) (0x18 * (1 + Math.sin(now / 350.0)));
        graphics.fill(RenderPipelines.GUI, sx, sy, sx + 196, sy + 1, (pulse << 24) | 0xE070FF);
        graphics.fill(RenderPipelines.GUI, sx, sy + 62, sx + 196, sy + 63, (pulse << 24) | 0xE070FF);

        graphics.centeredText(this.font, Component.translatable("gui.teromod.altar.title"),
                this.leftPos + this.imageWidth / 2, this.topPos + 14, 0xFFE070FF);

        // typewriter with a glitching cursor
        long chars = Math.max(0, (elapsed - 400) / 28);
        int y = this.topPos + 34;
        for (int i = 0; i < LINES.length; i++) {
            String full = Component.translatable(LINES[i]).getString();
            if (chars <= 0) break;
            String visible = this.font.plainSubstrByWidth(full, 192);
            int shown = (int) Math.min(chars, visible.length());
            String text = visible.substring(0, shown);
            if (shown < visible.length()) {
                text += GLITCH.charAt((int) ((now / 40 + i * 7) % GLITCH.length()));
            }
            graphics.text(this.font, text, this.leftPos + 14, y, COLORS[i], false);
            chars -= full.length();
            y += 9;
        }
        if ((now / 500) % 2 == 0 && chars > 0) {
            graphics.text(this.font, "_", this.leftPos + 14, y, 0xFFE070FF, false);
        }
    }

    @Override
    protected void extractLabels(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(this.font, Component.translatable("container.inventory"),
                30, 148, 0xFFB69CE8, false);
    }
}
