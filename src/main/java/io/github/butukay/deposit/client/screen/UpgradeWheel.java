package io.github.butukay.deposit.client.screen;

import static io.github.butukay.deposit.upgrader.UpgradeRules.FULL_TURN;

import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

final class UpgradeWheel {
    private static final int OUTER_BEZEL = 45;
    private static final int TICK_OUT = 43;
    private static final int TICK_IN = 39;
    private static final int TRACK_OUT = 38;
    private static final int TRACK_IN = 28;
    private static final int DISC_RADIUS = 27;
    private static final int RADIUS = OUTER_BEZEL;
    private static final int WIDTH = 2 * RADIUS + 1;
    private static final int TICKS = 60;
    private static final int[] ANGLES = angles();

    private List<Run> runs = List.of();
    private int cachedKey = Integer.MIN_VALUE;

    void draw(GuiGraphics graphics, int x, int y, int chance, double angle, int flashState) {
        int key = (chance << 2) | (flashState & 3);
        if (key != cachedKey) {
            cachedKey = key;
            runs = raster(chance, flashState);
        }
        for (Run run : runs) {
            graphics.fill(x + run.x1, y + run.y, x + run.x2, y + run.y + 1, run.color);
        }
        drawPointer(graphics, x, y, angle, flashState);
    }

    private static void drawPointer(GuiGraphics graphics, int x, int y, double angle, int flashState) {
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.mulPose(Axis.ZP.rotation((float) (angle * 2 * Math.PI / FULL_TURN)));
        int outer = flashState > 0 ? 0xff165424 : flashState < 0 ? 0xff6e1818 : 0xff5c3806;
        int body = flashState > 0 ? 0xff5ce679 : flashState < 0 ? 0xfff05959 : 0xffffcf44;
        int bright = flashState > 0 ? 0xffc7ffd4 : flashState < 0 ? 0xffffb8b8 : 0xfffff4c2;

        graphics.fill(-5, -RADIUS - 2, 6, -RADIUS, outer);
        graphics.fill(-4, -RADIUS - 1, 5, -RADIUS + 1, body);
        graphics.fill(-3, -RADIUS, 4, -RADIUS + 2, body);
        graphics.fill(-2, -RADIUS + 1, 3, -TICK_IN + 1, outer);
        graphics.fill(-1, -RADIUS + 1, 2, -TICK_IN + 1, body);
        graphics.fill(-1, -TRACK_OUT, 2, -TRACK_IN + 1, 0xff222226);
        graphics.fill(0, -RADIUS, 1, -TRACK_IN, bright);
        pose.popPose();
    }

    private static int[] angles() {
        int[] angles = new int[WIDTH * WIDTH];
        for (int dy = -RADIUS; dy <= RADIUS; dy++) {
            for (int dx = -RADIUS; dx <= RADIUS; dx++) {
                int sq = dx * dx + dy * dy;
                int i = dx + RADIUS + (dy + RADIUS) * WIDTH;
                angles[i] = sq > RADIUS * RADIUS ? -1
                        : Math.floorMod((int) Math.floor(Math.atan2(dx, -dy) * FULL_TURN / (2 * Math.PI)), FULL_TURN);
            }
        }
        return angles;
    }

    private static List<Run> raster(int chance, int flashState) {
        List<Run> strips = new ArrayList<>();
        for (int row = 0; row < WIDTH; row++) {
            int start = 0, last = 0;
            for (int col = 0; col <= WIDTH; col++) {
                int value = col == WIDTH ? -1 : ANGLES[row * WIDTH + col];
                int color = value < 0 ? 0 : colorAt(col - RADIUS, row - RADIUS, value, chance, flashState);
                if (color == last) continue;
                if (last != 0) strips.add(new Run(start - RADIUS, col - RADIUS, row - RADIUS, last));
                start = col;
                last = color;
            }
        }
        return strips;
    }

    private static int colorAt(int x, int y, int angle, int chance, int flashState) {
        int sq = x * x + y * y;
        boolean topLeft = (x + y) < 0;

        if (sq < (DISC_RADIUS - 2) * (DISC_RADIUS - 2)) {
            return y < -10 ? 0xffcfcfcf : y > 10 ? 0xffbebebe : 0xffc6c6c6;
        }
        if (sq < (DISC_RADIUS - 1) * (DISC_RADIUS - 1)) {
            return topLeft ? 0xffe8e8e8 : 0xff7b7b7b;
        }
        if (sq < DISC_RADIUS * DISC_RADIUS) {
            return 0xff3d3d42;
        }
        if (sq < TRACK_IN * TRACK_IN) {
            return 0xff2b2b30;
        }
        if (sq < TRACK_OUT * TRACK_OUT) {
            boolean inWin = angle < chance;
            if (sq < (TRACK_IN + 1) * (TRACK_IN + 1) || sq >= (TRACK_OUT - 1) * (TRACK_OUT - 1)) {
                if (inWin) return flashState > 0 ? 0xff288a3e : flashState < 0 ? 0xff912828 : 0xffb36c0c;
                return 0xff303036;
            }
            if (inWin) {
                if (flashState > 0) return sq < 33 * 33 ? 0xff5ce679 : 0xff38b853;
                if (flashState < 0) return sq < 33 * 33 ? 0xfff05e5e : 0xffc73636;
                float t = chance > 0 ? Mth.clamp((float) angle / chance, 0f, 1f) : 0f;
                int base = lerpColor(0xffffd84d, 0xffe68a14, t);
                if (sq >= 32 * 32 && sq < 34 * 34) return lerpColor(base, 0xfffff4c2, 0.35f);
                return base;
            }
            return (sq >= 32 * 32 && sq < 34 * 34) ? 0xff46464d : 0xff3c3c42;
        }
        if (sq < TICK_IN * TICK_IN) return 0xff29292e;
        if (sq < TICK_OUT * TICK_OUT) {
            int tick = (angle * TICKS + FULL_TURN / 2) / FULL_TURN;
            int difference = Math.abs(angle - tick * FULL_TURN / TICKS);
            boolean major = tick % 5 == 0;
            int tickStart = major ? TICK_IN : TICK_IN + 2;
            if (difference <= FULL_TURN / (TICKS * (major ? 4 : 7)) && sq >= tickStart * tickStart) {
                boolean tickInWin = angle < chance;
                if (major) return tickInWin ? 0xffffe070 : 0xffe0e0e4;
                return tickInWin ? 0xffcca343 : 0xff95959c;
            }
            return 0xff48484f;
        }
        if (sq < (OUTER_BEZEL - 1) * (OUTER_BEZEL - 1)) return 0xff35353a;
        return topLeft ? 0xff5e5e5e : 0xfff0f0f0;
    }

    private static int lerpColor(int a, int b, float t) {
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        int r = Math.round(ar + (br - ar) * t);
        int g = Math.round(ag + (bg - ag) * t);
        int bl = Math.round(ab + (bb - ab) * t);
        return 0xff000000 | (r << 16) | (g << 8) | bl;
    }

    private record Run(int x1, int x2, int y, int color) {}
}
