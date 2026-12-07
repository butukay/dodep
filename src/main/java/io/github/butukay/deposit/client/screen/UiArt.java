package io.github.butukay.deposit.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;

final class UiArt {
    static final int PANEL = 0xffc6c6c6;
    static final int PANEL_LIGHT = 0xffd6d6d6;
    static final int PANEL_SHADE = 0xffb8b8b8;
    static final int BORDER_DARK = 0xff212121;
    static final int BEVEL_LIGHT = 0xffffffff;
    static final int BEVEL_DARK = 0xff555555;
    static final int BEVEL_MID = 0xff8b8b8b;
    static final int TEXT = 0xff363636;
    static final int TEXT_MUTED = 0xff5e5e5e;
    static final int TEXT_GOLD = 0xff8f5c00;
    static final int TEXT_WIN = 0xff1e7a34;
    static final int TEXT_LOSS = 0xffa82424;

    private UiArt() {}

    static void panel(GuiGraphics g, int x, int y, int w, int h) {
        int x2 = x + w;
        int y2 = y + h;
        g.fill(x + 2, y, x2 - 2, y + 1, BORDER_DARK);
        g.fill(x + 2, y2 - 1, x2 - 2, y2, BORDER_DARK);
        g.fill(x, y + 2, x + 1, y2 - 2, BORDER_DARK);
        g.fill(x2 - 1, y + 2, x2, y2 - 2, BORDER_DARK);
        g.fill(x + 1, y + 1, x + 2, y + 2, BORDER_DARK);
        g.fill(x2 - 2, y + 1, x2 - 1, y + 2, BORDER_DARK);
        g.fill(x + 1, y2 - 2, x + 2, y2 - 1, BORDER_DARK);
        g.fill(x2 - 2, y2 - 2, x2 - 1, y2 - 1, BORDER_DARK);

        g.fill(x + 1, y + 2, x2 - 1, y2 - 2, PANEL);
        g.fill(x + 2, y + 1, x2 - 2, y2 - 1, PANEL);

        g.fill(x + 2, y + 1, x2 - 3, y + 3, BEVEL_LIGHT);
        g.fill(x + 1, y + 2, x + 3, y2 - 3, BEVEL_LIGHT);
        g.fill(x + 3, y + 3, x2 - 4, y + 4, PANEL_LIGHT);
        g.fill(x + 3, y + 4, x + 4, y2 - 4, PANEL_LIGHT);

        g.fill(x + 3, y2 - 3, x2 - 2, y2 - 1, BEVEL_DARK);
        g.fill(x2 - 3, y + 3, x2 - 1, y2 - 2, BEVEL_DARK);
        g.fill(x + 4, y2 - 4, x2 - 3, y2 - 3, PANEL_SHADE);
        g.fill(x2 - 4, y + 4, x2 - 3, y2 - 3, PANEL_SHADE);

        g.fill(x2 - 3, y + 2, x2 - 2, y + 3, PANEL);
        g.fill(x + 2, y2 - 3, x + 3, y2 - 2, PANEL);

        rivet(g, x + 5, y + 5);
        rivet(g, x2 - 7, y + 5);
        rivet(g, x + 5, y2 - 7);
        rivet(g, x2 - 7, y2 - 7);
    }

    static void rivet(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 2, y + 2, 0xff9a9a9a);
        g.fill(x, y, x + 1, y + 1, 0xff777777);
        g.fill(x + 1, y + 1, x + 2, y + 2, 0xffe0e0e0);
    }

    static void headerDivider(GuiGraphics g, int x1, int x2, int y, int gapLeft, int gapRight) {
        if (gapLeft > x1 + 4) etchedLine(g, x1, gapLeft - 4, y);
        if (x2 > gapRight + 4) etchedLine(g, gapRight + 4, x2, y);
    }

    static void etchedLine(GuiGraphics g, int x1, int x2, int y) {
        g.fill(x1, y, x2, y + 1, 0xff8c8c8c);
        g.fill(x1, y + 1, x2, y + 2, 0xffe6e6e6);
    }

    static void recessedCard(GuiGraphics g, int x, int y, int w, int h, int accentBorder) {
        int x2 = x + w;
        int y2 = y + h;
        g.fillGradient(x + 1, y + 1, x2 - 1, y2 - 1, 0xffbababa, 0xffaeaeae);
        g.fill(x + 1, y + 1, x2 - 1, y + 2, 0xff9e9e9e);
        g.fill(x, y, x2 - 1, y + 1, BEVEL_DARK);
        g.fill(x, y + 1, x + 1, y2 - 1, BEVEL_DARK);
        g.fill(x + 1, y2 - 1, x2, y2, BEVEL_LIGHT);
        g.fill(x2 - 1, y + 1, x2, y2 - 1, BEVEL_LIGHT);
        g.fill(x2 - 1, y, x2, y + 1, BEVEL_MID);
        g.fill(x, y2 - 1, x + 1, y2, BEVEL_MID);
        if (accentBorder != 0) {
            g.renderOutline(x + 1, y + 1, w - 2, h - 2, accentBorder);
        }
    }

    static void slot(GuiGraphics g, int sx, int sy) {
        g.fill(sx, sy, sx + 18, sy + 18, BEVEL_MID);
        g.fill(sx, sy, sx + 17, sy + 1, 0xff373737);
        g.fill(sx, sy + 1, sx + 1, sy + 17, 0xff373737);
        g.fill(sx + 1, sy + 17, sx + 18, sy + 18, BEVEL_LIGHT);
        g.fill(sx + 17, sy + 1, sx + 18, sy + 17, BEVEL_LIGHT);
    }

    static void featuredSlot(GuiGraphics g, int sx, int sy, int trimLight, int trimDark) {
        g.fill(sx - 2, sy - 2, sx + 20, sy + 20, trimDark);
        g.fill(sx - 2, sy - 2, sx + 19, sy - 1, trimLight);
        g.fill(sx - 2, sy - 1, sx - 1, sy + 19, trimLight);
        g.fill(sx - 1, sy - 1, sx + 19, sy + 19, 0xff6e6e6e);
        slot(g, sx, sy);
    }

    static void meterBar(GuiGraphics g, int x, int y, int w, int h, float ratio, int fillLeft, int fillRight) {
        g.fill(x, y, x + w, y + h, 0xff707070);
        g.fill(x, y, x + w - 1, y + 1, 0xff464646);
        g.fill(x, y + 1, x + 1, y + h - 1, 0xff464646);
        g.fill(x + 1, y + h - 1, x + w, y + h, 0xffe4e4e4);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, 0xffe4e4e4);
        int inner = Math.max(0, w - 2);
        int filled = Math.round(inner * Mth.clamp(ratio, 0f, 1f));
        if (filled > 0) {
            g.fill(x + 1, y + 1, x + 1 + filled, y + h - 1, fillLeft);
            if (h >= 4) g.fill(x + 1, y + 1, x + 1 + filled, y + 2, fillRight);
        }
    }

    static void scrollbar(GuiGraphics g, int x, int y, int w, int h, int scroll, int maxScroll) {
        g.fill(x, y, x + w, y + h, 0xff8b8b8b);
        g.fill(x, y, x + w - 1, y + 1, 0xff444444);
        g.fill(x, y + 1, x + 1, y + h - 1, 0xff444444);
        g.fill(x + 1, y + h - 1, x + w, y + h, BEVEL_LIGHT);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, BEVEL_LIGHT);
        if (maxScroll <= 0) return;
        int trackH = h - 2;
        int thumbH = Math.max(14, trackH / (maxScroll + 1));
        int thumbY = y + 1 + (trackH - thumbH) * scroll / maxScroll;
        g.fill(x + 1, thumbY, x + w - 1, thumbY + thumbH, PANEL);
        g.fill(x + 1, thumbY, x + w - 2, thumbY + 1, BEVEL_LIGHT);
        g.fill(x + 1, thumbY + 1, x + 2, thumbY + thumbH - 1, BEVEL_LIGHT);
        g.fill(x + 1, thumbY + thumbH - 1, x + w - 1, thumbY + thumbH, BEVEL_DARK);
        g.fill(x + w - 2, thumbY + 1, x + w - 1, thumbY + thumbH - 1, BEVEL_DARK);
    }

    static void playSound(Minecraft mc, SoundEvent sound, float volume, float pitch) {
        if (mc != null && mc.getSoundManager() != null && sound != null) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
        }
    }
}
