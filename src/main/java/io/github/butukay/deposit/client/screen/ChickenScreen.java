package io.github.butukay.deposit.client.screen;

import io.github.butukay.deposit.DepositMod;
import io.github.butukay.deposit.chicken.ChickenMenu;
import io.github.butukay.deposit.chicken.ChickenRules;
import io.github.butukay.deposit.client.price.ClientPrices;
import io.github.butukay.deposit.menu.CasinoAction;
import io.github.butukay.deposit.menu.CasinoMenu;
import io.github.butukay.deposit.menu.CasinoState;
import io.github.butukay.deposit.menu.CasinoState.Error;
import io.github.butukay.deposit.menu.CasinoState.Phase;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

public final class ChickenScreen extends CasinoScreen<ChickenMenu> {
    private static final ResourceLocation CHICKEN = new ResourceLocation(DepositMod.MOD_ID, "textures/gui/chicken.png");
    private static final ResourceLocation CAR = new ResourceLocation(DepositMod.MOD_ID, "textures/gui/car.png");
    private static final ResourceLocation BARRIER = new ResourceLocation(DepositMod.MOD_ID, "textures/gui/barrier.png");
    private static final ResourceLocation MANHOLE = new ResourceLocation(DepositMod.MOD_ID, "textures/gui/manhole.png");

    private static final int CENTER = 144;
    private static final int ARENA_X = 8, ARENA_Y = 18, ARENA_W = 272, ARENA_H = 87;
    private static final int SIDEWALK_END = 41;
    private static final int STEP = 27;
    private static final int FINISH_X = SIDEWALK_END + STEP * ChickenRules.LANES;
    private static final int ROAD_TOP = 31, ROAD_BOTTOM = 104;
    private static final int START_X = 24, CHICKEN_Y = 65;

    private static final int CTRL_X = 8, CTRL_Y = 109, CTRL_W = 272, CTRL_H = 31;
    private static final int INFO_X = 269, INFO_Y = 5, INFO_SIZE = 10;

    private static final long TICK_NS = 50_000_000L;
    private static final long AMBIENT_PASS_NS = 18 * TICK_NS;
    private static final long IMPACT_NS = 5 * TICK_NS, HIT_EXIT_NS = 7 * TICK_NS;
    private static final int CAR_W = 18, CAR_H = 24, CAR_HALF_W = CAR_W / 2, CAR_HALF_H = CAR_H / 2, CAR_COLORS = 5;
    private static final int ABOVE_ROAD = ROAD_TOP - CAR_HALF_H, BELOW_ROAD = ROAD_BOTTOM + CAR_HALF_H;

    private final LaneLabel[] laneLabels = new LaneLabel[ChickenRules.LANES];
    private DepositButton start, cross, cash;
    private int wagerCount;
    private int ambientLane = -1, ambientColor;
    private long ambientStartsAt;
    private int crossingRevision = -1, crossingTicks;
    private long crossingStartsAt;
    private int impactRevision = -1, impactSoundRevision = -1;
    private long impactStartsAt;
    private int lastSoundRevision = -1;

    public ChickenScreen(ChickenMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        for (int lane = 0; lane < laneLabels.length; lane++) {
            String text = "×" + price(ChickenRules.multiplier(lane + 1));
            int width = font.width(text);
            laneLabels[lane] = new LaneLabel(text, width, Math.min(1f, 23.0f / Math.max(1, width)));
        }
        start = styledButton(tr("chicken.start"), 166, 114, 110, 21, DepositButton.Style.PRIMARY_GREEN, b -> {
            if (canStart() && send(CasinoAction.START_CHICKEN, true)) {
                playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, 1.1f);
            }
        });
        cross = styledButton(tr("chicken.cross"), 166, 114, 53, 21, DepositButton.Style.PRIMARY_GREEN, b -> {
            if (canCross()) send(CasinoAction.CROSS, false);
        });
        cash = styledButton(tr("chicken.cash_out"), 223, 114, 53, 21, DepositButton.Style.ACCENT_GOLD, b -> {
            if (canCross() && menu.state().gameValue() > 0) send(CasinoAction.CASH_OUT, false);
        });
        refresh();
    }

    private boolean canStart() {
        return !waiting() && menu.state().phase().stakeUnlocked() && ClientPrices.current() != null && !menu.stake().isEmpty();
    }

    private boolean canCross() {
        return !waiting() && menu.state().phase() == Phase.BETWEEN_LANES;
    }

    @Override
    protected void refresh() {
        if (start == null) return;
        var state = menu.state();
        if (state.phase().stakeUnlocked() && !menu.stake().isEmpty()) {
            wagerCount = menu.stake().getCount();
        } else if (state.phase() == Phase.BETWEEN_LANES || state.phase() == Phase.CASHED) {
            int multiplier = ChickenRules.multiplier(state.gameValue());
            wagerCount = (state.detail() * 100 + multiplier - 1) / multiplier;
        } else if (state.phase() == Phase.READY || state.phase() == Phase.LOST) {
            wagerCount = menu.stake().getCount();
        }
        start.visible = state.phase().stakeUnlocked();
        start.active = canStart();
        cross.visible = cash.visible = !start.visible;
        cross.active = canCross();
        cash.active = canCross() && state.gameValue() > 0;
        handlePhaseSound(state);
    }

    private void handlePhaseSound(CasinoState state) {
        if (state.revision() == lastSoundRevision) return;
        lastSoundRevision = state.revision();
        if (state.revision() == 0) return;
        switch (state.phase()) {
            case ANIMATING -> playSound(SoundEvents.CHICKEN_EGG, 0.4f, 1.25f);
            case BETWEEN_LANES -> {
                if (state.gameValue() > 0) {
                    playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.45f, 0.95f + state.gameValue() * 0.08f);
                }
            }
            case CASHED -> {
                playSound(SoundEvents.ANVIL_USE, 0.45f, 1.25f);
                playSound(SoundEvents.PLAYER_LEVELUP, 0.5f, 1.4f);
            }
            default -> {}
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        Component heading = title;
        int titleW = font.width(heading);
        UiArt.headerDivider(graphics, 12, imageWidth - 24, 9, CENTER - titleW / 2 - 4, CENTER + titleW / 2 + 4);
        graphics.drawString(font, heading, CENTER - titleW / 2, 6, TEXT, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT, false);
    }

    @Override
    protected void drawGame(GuiGraphics graphics, int mouseX, int mouseY) {
        var state = menu.state();
        int lanes = state.gameValue();
        Phase phase = state.phase();
        boolean hasStake = !menu.stake().isEmpty();
        boolean preview = hasStake && (phase == Phase.READY || phase == Phase.LOST && animationProgress(12) >= 1);
        Phase displayPhase = preview ? Phase.READY : phase;
        boolean idle = phase.stakeUnlocked() && !hasStake && !waiting() && menu.getCarried().isEmpty();
        int shown = preview ? 0 : lanes;

        drawHighway(graphics, state, shown, displayPhase, idle);
        drawControlBar(graphics, state, shown, displayPhase, hasStake, preview);
        drawInfoBadge(graphics, mouseX, mouseY);
    }

    private void drawHighway(GuiGraphics graphics, CasinoState state, int completed, Phase phase, boolean idle) {
        int x = leftPos + ARENA_X, y = topPos + ARENA_Y;
        UiArt.recessedCard(graphics, x, y, ARENA_W, ARENA_H, 0);

        int innerTop = y + 1;
        int innerBottom = topPos + ROAD_BOTTOM;
        int roadTop = topPos + ROAD_TOP;

        // 1. Left Start Sidewalk
        int swLeft = x + 1;
        int swRight = leftPos + SIDEWALK_END - 2;
        graphics.fill(swLeft, innerTop, swRight, innerBottom, 0xffb3b3ac);
        for (int ty = innerTop; ty < innerBottom; ty += 12) {
            graphics.fill(swLeft, ty, swRight, ty + 1, 0xff94948d);
            graphics.fill(swLeft, ty + 1, swRight, ty + 2, 0xffc9c9c2);
            int mid = swLeft + ((ty / 12) % 2 == 0 ? 14 : 7);
            graphics.fill(mid, ty, mid + 1, Math.min(innerBottom, ty + 12), 0xff94948d);
        }
        graphics.fill(swLeft + 2, topPos + CHICKEN_Y - 10, swRight - 3, topPos + CHICKEN_Y + 10, 0x3036a84c);
        for (int cy = innerTop; cy < innerBottom; cy += 6) {
            int stripe = ((cy - innerTop) / 6) % 2 == 0 ? 0xffe0ad28 : 0xff2b2d33;
            graphics.fill(swRight, cy, leftPos + SIDEWALK_END, Math.min(innerBottom, cy + 6), stripe);
        }

        // 2. Right Finish Sidewalk
        int finLeft = leftPos + FINISH_X;
        int finRight = x + ARENA_W - 1;
        graphics.fill(finLeft + 4, innerTop, finRight, innerBottom, 0xffd1bd8a);
        for (int ty = innerTop; ty < innerBottom; ty += 12) {
            graphics.fill(finLeft + 4, ty, finRight, ty + 1, 0xffad9866);
            graphics.fill(finLeft + 4, ty + 1, finRight, ty + 2, 0xffe6d4a3);
        }
        for (int cy = innerTop; cy < innerBottom; cy += 4) {
            boolean even = ((cy - innerTop) / 4) % 2 == 0;
            int yEnd = Math.min(innerBottom, cy + 4);
            graphics.fill(finLeft, cy, finLeft + 2, yEnd, even ? 0xfff0f0ec : 0xff24262b);
            graphics.fill(finLeft + 2, cy, finLeft + 4, yEnd, even ? 0xff24262b : 0xfff0f0ec);
        }

        // 3. 8 Wide Asphalt Lanes
        long now = System.nanoTime();
        boolean activeRun = phase == Phase.BETWEEN_LANES || phase == Phase.ANIMATING;
        for (int lane = 0; lane < ChickenRules.LANES; lane++) {
            int laneLeft = leftPos + SIDEWALK_END + lane * STEP;
            int laneRight = laneLeft + STEP;
            int middle = leftPos + laneX(lane);

            graphics.fill(laneLeft, roadTop, laneRight, innerBottom, 0xff3a3d45);
            graphics.fill(laneLeft + 4, roadTop, laneLeft + 8, innerBottom, 0xff34373e);
            graphics.fill(laneRight - 8, roadTop, laneRight - 4, innerBottom, 0xff34373e);
            for (int gy = roadTop + 4; gy < innerBottom - 3; gy += 11) {
                int gx = laneLeft + 3 + ((lane * 7 + gy * 3) % (STEP - 6));
                graphics.fill(gx, gy, gx + 1, gy + 1, 0xff494d57);
            }

            boolean cleared = lane < completed;
            boolean nextTarget = activeRun && lane == completed;
            int headerBg = cleared ? 0xff264a30 : nextTarget ? 0xff4d3c16 : 0xff26282f;
            int headerAccent = cleared ? 0xff4ad468 : nextTarget ? 0xffe8b738 : 0xff4c505c;
            graphics.fill(laneLeft, innerTop, laneRight, roadTop, headerBg);
            graphics.fill(laneLeft, roadTop - 1, laneRight, roadTop, headerAccent);
            if (lane > 0) {
                graphics.fill(laneLeft, innerTop, laneLeft + 1, roadTop, 0xff1c1e24);
                for (int dy = roadTop + 4; dy < innerBottom - 3; dy += 10) {
                    graphics.fill(laneLeft, dy, laneLeft + 1, Math.min(innerBottom - 1, dy + 5), 0xffd6d7d2);
                }
            }

            var lbl = laneLabels[lane];
            int lblColor = cleared ? 0xff82f59a : nextTarget ? 0xffffdf66 : 0xffe6e6e6;
            var pose = graphics.pose();
            pose.pushPose();
            pose.translate(middle, innerTop + 2.5f, 0);
            pose.scale(lbl.scale, lbl.scale, 1f);
            graphics.drawString(font, lbl.text, -lbl.width / 2, 0, lblColor, true);
            pose.popPose();

            int mhState = cleared ? 2 : nextTarget ? 1 : 0;
            graphics.blit(MANHOLE, middle - 9, topPos + CHICKEN_Y - 9, mhState * 18, 0, 18, 18, 54, 18);

            if (cleared) {
                graphics.blit(BARRIER, middle - 8, topPos + 37, 0, 0, 16, 12, 16, 12);
            }
        }

        // 4. Cars & Chicken animation
        ChickenPos chickenPos = drawTraffic(graphics, state, completed, phase, idle, now);
        boolean impacted = phase == Phase.LOST && now - impactStartsAt >= IMPACT_NS;
        int cx = leftPos + chickenPos.x;
        int cy = topPos + CHICKEN_Y + chickenPos.hopY;
        if (!impacted) {
            int shadowW = chickenPos.hopY < -2 ? 4 : 6;
            graphics.fill(cx - shadowW, topPos + CHICKEN_Y + 5, cx + shadowW, topPos + CHICKEN_Y + 8, 0x5514151a);
        }
        int frame = impacted ? 2 : chickenPos.hopping ? 1 : 0;
        graphics.blit(CHICKEN, cx - 8, cy - 8, frame * 16, 0, 16, 16, 48, 16);

        if (impacted && now - impactStartsAt < IMPACT_NS + 4 * TICK_NS) {
            graphics.renderOutline(cx - 10, topPos + CHICKEN_Y - 10, 20, 20, 0xffffcf40);
        }
    }

    private void drawControlBar(GuiGraphics graphics, CasinoState state, int shown, Phase displayPhase,
                                boolean hasStake, boolean preview) {
        UiArt.recessedCard(graphics, leftPos + CTRL_X, topPos + CTRL_Y, CTRL_W, CTRL_H, 0);

        int slotX = leftPos + CasinoMenu.STAKE_X - 1;
        int slotY = topPos + CasinoMenu.STAKE_Y - 1;
        boolean goldenTrim = hasStake || displayPhase == Phase.CASHED;
        UiArt.featuredSlot(graphics, slotX, slotY,
                goldenTrim ? 0xffffdb70 : 0xffd0d0d0, goldenTrim ? 0xff8c5d0b : 0xff6e6e6e);

        int infoX = 42, infoW = 120;
        String nowMult = "×" + price(ChickenRules.multiplier(shown));
        String nextMult = shown < ChickenRules.LANES ? "×" + price(ChickenRules.multiplier(shown + 1)) : "MAX";

        Component topLine;
        int topColor;
        if (displayPhase == Phase.BETWEEN_LANES || displayPhase == Phase.ANIMATING || preview) {
            topLine = tr("chicken.hud_progress", shown, ChickenRules.LANES, nowMult, nextMult);
            topColor = TEXT;
        } else {
            topLine = Component.empty().append(tr("stake")).append(Component.literal(": ")).append(stakePrice());
            topColor = hasStake ? UiArt.TEXT_GOLD : TEXT;
        }
        clipped(graphics, topLine, infoX, CTRL_Y + 4, infoW, topColor);

        Component bottomLine;
        int bottomColor;
        if (state.error() != Error.NONE) {
            bottomLine = error();
            bottomColor = UiArt.TEXT_LOSS;
        } else if (ClientPrices.current() == null) {
            bottomLine = tr("price.loading");
            bottomColor = UiArt.TEXT_MUTED;
        } else if (displayPhase == Phase.LOST) {
            bottomLine = tr("chicken.lost");
            bottomColor = UiArt.TEXT_LOSS;
        } else if (displayPhase == Phase.CASHED) {
            bottomLine = tr(hasStake ? "chicken.reward_short" : "chicken.cashed", state.detail());
            bottomColor = UiArt.TEXT_WIN;
        } else if (displayPhase == Phase.ANIMATING) {
            bottomLine = tr("chicken.crossing");
            bottomColor = UiArt.TEXT_GOLD;
        } else if (displayPhase == Phase.BETWEEN_LANES && shown > 0) {
            bottomLine = tr("chicken.safe", state.detail());
            bottomColor = UiArt.TEXT_WIN;
        } else if (shown < ChickenRules.LANES && (preview || displayPhase == Phase.BETWEEN_LANES)) {
            bottomLine = tr("chicken.forecast", ChickenRules.payout(wagerCount, shown + 1));
            bottomColor = UiArt.TEXT_GOLD;
        } else {
            bottomLine = tr("chicken.place_hint");
            bottomColor = UiArt.TEXT_MUTED;
        }
        clipped(graphics, bottomLine, infoX, CTRL_Y + 15, infoW, bottomColor);

        int pipY = topPos + CTRL_Y + 25;
        for (int i = 0; i < ChickenRules.LANES; i++) {
            int px = leftPos + infoX + i * 15;
            int fill = i < shown ? 0xff3cb854 : (i == shown && (displayPhase == Phase.BETWEEN_LANES || displayPhase == Phase.ANIMATING))
                    ? 0xffe8b22e : 0xff888888;
            graphics.fill(px, pipY, px + 13, pipY + 3, 0xff525252);
            graphics.fill(px + 1, pipY + 1, px + 12, pipY + 2, fill);
        }
    }

    private void drawInfoBadge(GuiGraphics graphics, int mouseX, int mouseY) {
        int bx = leftPos + INFO_X, by = topPos + INFO_Y;
        boolean hover = inInfoBadge(mouseX, mouseY);
        graphics.fill(bx, by, bx + INFO_SIZE, by + INFO_SIZE, hover ? 0xffd8d8d8 : 0xffb8b8b8);
        graphics.renderOutline(bx, by, INFO_SIZE, INFO_SIZE, hover ? 0xff404040 : 0xff707070);
        graphics.drawString(font, "?", bx + 3, by + 1, TEXT, false);
    }

    private boolean inInfoBadge(double mouseX, double mouseY) {
        return mouseX >= leftPos + INFO_X && mouseX < leftPos + INFO_X + INFO_SIZE
                && mouseY >= topPos + INFO_Y && mouseY < topPos + INFO_Y + INFO_SIZE;
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        if (inInfoBadge(mouseX, mouseY)) {
            graphics.renderTooltip(font, font.split(tr("chicken.close"), 170), mouseX, mouseY);
        }
    }

    private ChickenPos drawTraffic(GuiGraphics graphics, CasinoState state, int lane, Phase phase, boolean idle, long now) {
        int startX = lane == 0 ? START_X : laneX(lane - 1);
        int chickenX = startX;
        int hopY = 0;
        boolean hopping = false;
        boolean hitInMotion = false;

        if (phase == Phase.ANIMATING) {
            if (crossingRevision != state.revision()) {
                crossingRevision = state.revision();
                crossingStartsAt = menu.receivedAt();
                crossingTicks = state.animationTicks();
            }
            float hop = progress(now - crossingStartsAt, crossingTicks * TICK_NS);
            chickenX = Math.round(Mth.lerp(hop, startX, laneX(lane)));
            hopY = -Math.round((float) Math.sin(hop * Math.PI) * 8.0f);
            hopping = true;
        } else if (phase == Phase.LOST) {
            if (impactRevision != state.revision()) {
                impactRevision = state.revision();
                impactStartsAt = menu.receivedAt();
            }
            long elapsed = now - impactStartsAt;
            chickenX = laneX(lane);
            if (elapsed >= IMPACT_NS && impactSoundRevision != state.revision()) {
                impactSoundRevision = state.revision();
                playSound(SoundEvents.ANVIL_LAND, 0.65f, 0.7f);
                playSound(SoundEvents.CHICKEN_HURT, 0.5f, 0.9f);
            }
            hitInMotion = elapsed < IMPACT_NS + HIT_EXIT_NS;
            if (hitInMotion) {
                float y = elapsed < IMPACT_NS
                        ? Mth.lerp(progress(elapsed, IMPACT_NS), ABOVE_ROAD, CHICKEN_Y)
                        : Mth.lerp(progress(elapsed - IMPACT_NS, HIT_EXIT_NS), CHICKEN_Y, BELOW_ROAD);
                car(graphics, lane, lane % CAR_COLORS, y);
            }
        } else if (phase == Phase.BETWEEN_LANES) {
            hopY = ((now / 350_000_000L) & 1L) == 0 ? 0 : -1;
        }

        if (idle && !hitInMotion) {
            drawAmbient(graphics, now);
        } else {
            ambientLane = -1;
        }
        return new ChickenPos(chickenX, hopY, hopping);
    }

    private void drawAmbient(GuiGraphics graphics, long now) {
        if (ambientLane < 0 || now - ambientStartsAt >= AMBIENT_PASS_NS) {
            var random = ThreadLocalRandom.current();
            ambientLane = random.nextInt(ChickenRules.LANES);
            ambientColor = random.nextInt(CAR_COLORS);
            ambientStartsAt = now + random.nextLong(3_500_000_000L, 9_000_000_000L);
        }
        long elapsed = now - ambientStartsAt;
        if (elapsed >= 0) {
            car(graphics, ambientLane, ambientColor, Mth.lerp(progress(elapsed, AMBIENT_PASS_NS), ABOVE_ROAD, BELOW_ROAD));
        }
    }

    private static float progress(long elapsed, long duration) {
        return Mth.clamp((float) elapsed / duration, 0f, 1f);
    }

    static int laneX(int lane) {
        return SIDEWALK_END + lane * STEP + STEP / 2;
    }

    private void car(GuiGraphics graphics, int lane, int color, float centerY) {
        int y = Math.round(centerY) - CAR_HALF_H;
        int x = leftPos + laneX(lane) - CAR_HALF_W;

        int beamTop = y + CAR_H;
        int beamBottom = y + CAR_H + 9;
        int cBeamTop = Math.max(beamTop, ROAD_TOP);
        int cBeamBottom = Math.min(beamBottom, ROAD_BOTTOM);
        if (cBeamBottom > cBeamTop) {
            graphics.fill(x + 2, topPos + cBeamTop, x + 7, topPos + cBeamBottom, 0x38fff099);
            graphics.fill(x + CAR_W - 7, topPos + cBeamTop, x + CAR_W - 2, topPos + cBeamBottom, 0x38fff099);
        }

        int top = Math.max(y, ROAD_TOP);
        int height = Math.min(y + CAR_H, ROAD_BOTTOM) - top;
        if (height > 0) {
            graphics.blit(CAR, x, topPos + top, color * CAR_W, top - y, CAR_W, height, CAR_W * CAR_COLORS, CAR_H * 2);
        }
    }

    private record LaneLabel(String text, int width, float scale) {}
    private record ChickenPos(int x, int hopY, boolean hopping) {}
}
