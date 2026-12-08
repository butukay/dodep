package io.github.butukay.deposit.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

final class DepositButton extends Button {
    enum Style {
        PRIMARY_GOLD(
                0xffe0a122, 0xffc47d12, 0xffffdd75, 0xff7a4805, 0xff4a2a02,
                0xfff0b438, 0xffd68e1c, 0xffffea9c, 0xff8a5308,
                0xffffffff, true
        ),
        PRIMARY_GREEN(
                0xff3ea64b, 0xff2b7d36, 0xff7be088, 0xff1b5223, 0xff113316,
                0xff4cb859, 0xff359141, 0xff9cf0a6, 0xff21632b,
                0xffffffff, true
        ),
        ACCENT_GOLD(
                0xffd69820, 0xffb37210, 0xfffce07c, 0xff6e4306, 0xff422602,
                0xffe8aa32, 0xffc7831a, 0xffffeda3, 0xff7d4d08,
                0xffffffff, true
        ),
        NEUTRAL(
                0xffcbcbcb, 0xffb6b6b6, 0xfff5f5f5, 0xff6b6b6b, 0xff363636,
                0xffdadada, 0xffc6c6c6, 0xffffffff, 0xff5a5a5a,
                0xff2e2e2e, false
        ),
        TOGGLE_OFF(
                0xff9c9c9c, 0xff8d8d8d, 0xff707070, 0xffb8b8b8, 0xff454545,
                0xffa9a9a9, 0xff9a9a9a, 0xff7c7c7c, 0xffc4c4c4,
                0xff4a4a4a, false
        );

        final int top, bottom, hi, lo, outline;
        final int hoverTop, hoverBottom, hoverHi, hoverLo;
        final int textColor;
        final boolean textShadow;

        Style(int top, int bottom, int hi, int lo, int outline,
              int hoverTop, int hoverBottom, int hoverHi, int hoverLo,
              int textColor, boolean textShadow) {
            this.top = top;
            this.bottom = bottom;
            this.hi = hi;
            this.lo = lo;
            this.outline = outline;
            this.hoverTop = hoverTop;
            this.hoverBottom = hoverBottom;
            this.hoverHi = hoverHi;
            this.hoverLo = hoverLo;
            this.textColor = textColor;
            this.textShadow = textShadow;
        }
    }

    private Style style;

    DepositButton(int x, int y, int width, int height, Component message, Style style, OnPress onPress) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        this.style = style;
    }

    void setStyle(Style style) {
        this.style = style;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        int x = getX();
        int y = getY();
        int w = getWidth();
        int h = getHeight();
        int x2 = x + w;
        int y2 = y + h;

        int fillTop, fillBottom, hi, lo, outline, fg;
        boolean shadow;
        if (!active) {
            fillTop = 0xffababab;
            fillBottom = 0xff9c9c9c;
            hi = 0xffc0c0c0;
            lo = 0xff757575;
            outline = 0xff525252;
            fg = 0xff4d4d4d;
            shadow = false;
        } else if (isHoveredOrFocused()) {
            fillTop = style.hoverTop;
            fillBottom = style.hoverBottom;
            hi = style.hoverHi;
            lo = style.hoverLo;
            outline = style.outline;
            fg = style.textColor;
            shadow = style.textShadow;
        } else {
            fillTop = style.top;
            fillBottom = style.bottom;
            hi = style.hi;
            lo = style.lo;
            outline = style.outline;
            fg = style.textColor;
            shadow = style.textShadow;
        }

        graphics.fill(x + 1, y, x2 - 1, y + 1, outline);
        graphics.fill(x + 1, y2 - 1, x2 - 1, y2, outline);
        graphics.fill(x, y + 1, x + 1, y2 - 1, outline);
        graphics.fill(x2 - 1, y + 1, x2, y2 - 1, outline);

        graphics.fillGradient(x + 1, y + 1, x2 - 1, y2 - 1, fillTop, fillBottom);
        graphics.fill(x + 1, y + 1, x2 - 2, y + 2, hi);
        graphics.fill(x + 1, y + 2, x + 2, y2 - 2, hi);
        graphics.fill(x + 1, y2 - 2, x2 - 1, y2 - 1, lo);
        graphics.fill(x2 - 2, y + 1, x2 - 1, y2 - 2, lo);

        Font font = Minecraft.getInstance().font;
        String text = getMessage().getString();
        int maxW = Math.max(4, w - 3);
        int textW = font.width(text);
        int ty = y + (h - font.lineHeight) / 2 + 1;
        if (textW > maxW) {
            text = font.plainSubstrByWidth(text, Math.max(2, maxW - font.width("…"))) + "…";
            textW = font.width(text);
        }
        int tx = x + (w - textW) / 2;
        if (!active) {
            graphics.drawString(font, text, tx, ty + 1, 0xffc8c8c8, false);
            graphics.drawString(font, text, tx, ty, fg, false);
        } else {
            graphics.drawString(font, text, tx, ty, fg, shadow);
        }
    }
}
