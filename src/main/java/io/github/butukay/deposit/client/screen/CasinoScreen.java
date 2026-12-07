package io.github.butukay.deposit.client.screen;

import io.github.butukay.deposit.client.price.ClientPrices;
import io.github.butukay.deposit.client.price.PriceFormat;
import io.github.butukay.deposit.menu.CasinoAction;
import io.github.butukay.deposit.menu.CasinoMenu;
import io.github.butukay.deposit.menu.CasinoState;
import io.github.butukay.deposit.network.DepositNetwork;
import io.github.butukay.deposit.upgrader.UpgradeTargets;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public abstract class CasinoScreen<M extends CasinoMenu> extends AbstractContainerScreen<M> {
    protected static final int TEXT = UiArt.TEXT;
    protected static final int PANEL = UiArt.PANEL;
    private CasinoState pending;

    CasinoScreen(M menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = CasinoMenu.WIDTH;
        this.imageHeight = CasinoMenu.HEIGHT;
        this.inventoryLabelX = CasinoMenu.INVENTORY_X - 1;
        this.inventoryLabelY = CasinoMenu.INV_PANEL_Y + 5;
        menu.bindClientEligibility(item -> ClientPrices.current() != null && ClientPrices.current().eligible(item));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refresh();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        refresh();
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        refresh();
        renderBackground(graphics);
        if (hideContainerSlots()) {
            // Render only the picker background + widgets + custom tooltips without underlying inventory slots
            renderBg(graphics, partialTick, mouseX, mouseY);
            for (var r : this.renderables) r.render(graphics, mouseX, mouseY, partialTick);
            graphics.pose().pushPose();
            graphics.pose().translate(leftPos, topPos, 0);
            renderLabels(graphics, mouseX, mouseY);
            graphics.pose().popPose();
            renderTooltip(graphics, mouseX, mouseY);
            return;
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    public final void syncState() {
        refresh();
    }

    protected abstract void refresh();

    protected boolean hideContainerSlots() {
        return false;
    }

    public boolean isPickerVisible() {
        return hideContainerSlots();
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        if (hideContainerSlots()) {
            return super.hasClickedOutside(mouseX, mouseY, left, top, button);
        }
        boolean inTop = mouseX >= left && mouseX < left + CasinoMenu.WIDTH
                && mouseY >= top && mouseY < top + CasinoMenu.TOP_HEIGHT;
        boolean inInv = mouseX >= left + CasinoMenu.INV_PANEL_X
                && mouseX < left + CasinoMenu.INV_PANEL_X + CasinoMenu.INV_PANEL_W
                && mouseY >= top + CasinoMenu.INV_PANEL_Y
                && mouseY < top + CasinoMenu.INV_PANEL_Y + CasinoMenu.INV_PANEL_H;
        return !inTop && !inInv;
    }

    @Override
    protected final void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        if (hideContainerSlots()) {
            UiArt.panel(graphics, x, y, imageWidth, imageHeight);
        } else {
            UiArt.panel(graphics, x, y, CasinoMenu.WIDTH, CasinoMenu.TOP_HEIGHT);
            UiArt.panel(graphics, x + CasinoMenu.INV_PANEL_X, y + CasinoMenu.INV_PANEL_Y,
                    CasinoMenu.INV_PANEL_W, CasinoMenu.INV_PANEL_H);
            for (var slot : menu.slots) {
                if (slot.index == 0) continue;
                UiArt.slot(graphics, x + slot.x - 1, y + slot.y - 1);
            }
        }
        drawGame(graphics, mouseX, mouseY);
    }

    protected abstract void drawGame(GuiGraphics graphics, int mouseX, int mouseY);

    protected final DepositButton styledButton(Component text, int x, int y, int width, int height,
                                               DepositButton.Style style, Button.OnPress click) {
        return addRenderableWidget(new DepositButton(leftPos + x, topPos + y, width, height, text, style, click));
    }

    protected final boolean waiting() {
        return pending == menu.state();
    }

    protected final boolean send(byte verb, boolean useStake, int targetRawId, int count, int variantId, int level) {
        if (waiting()) return false;
        CasinoState state = menu.state();
        ItemStack stake = useStake ? menu.stake() : ItemStack.EMPTY;
        pending = state;
        DepositNetwork.sendToServer(new CasinoAction(menu.containerId, state.sessionId(), state.revision(), verb,
                stake.isEmpty() ? -1 : Item.getId(stake.getItem()), stake.getCount(), stake.getDamageValue(),
                targetRawId, count, variantId, level));
        return true;
    }

    protected final boolean send(byte verb, boolean useStake) {
        return send(verb, useStake, -1, 0, UpgradeTargets.NO_VARIANT, 0);
    }

    protected final Component error() {
        return switch (menu.state().error()) {
            case NONE -> Component.empty();
            case INVALID_STAKE -> tr("error.invalid_stake");
            case INVALID_TARGET -> tr("error.invalid_target");
        };
    }

    protected final void label(GuiGraphics graphics, Component text, int x, int y) {
        graphics.drawString(font, text, leftPos + x, topPos + y, TEXT, false);
    }

    protected final void label(GuiGraphics graphics, Component text, int x, int y, int color) {
        graphics.drawString(font, text, leftPos + x, topPos + y, color, false);
    }

    protected final void clipped(GuiGraphics graphics, Component text, int x, int y, int width) {
        clipped(graphics, text, x, y, width, TEXT);
    }

    protected final void clipped(GuiGraphics graphics, Component text, int x, int y, int width, int color) {
        if (font.width(text) <= width) graphics.drawString(font, text, leftPos + x, topPos + y, color, false);
        else graphics.drawString(font, font.plainSubstrByWidth(text.getString(), Math.max(2, width - font.width("…"))) + "…",
                leftPos + x, topPos + y, color, false);
    }

    protected final void centered(GuiGraphics graphics, Component text, int x, int y) {
        centered(graphics, text, x, y, TEXT);
    }

    protected final void centered(GuiGraphics graphics, Component text, int x, int y, int color) {
        graphics.drawString(font, text, leftPos + x - font.width(text) / 2, topPos + y, color, false);
    }

    protected final void playSound(SoundEvent sound, float volume, float pitch) {
        UiArt.playSound(minecraft, sound, volume, pitch);
    }

    protected final String price(long cents) {
        return PriceFormat.value(cents, minecraft.getLanguageManager().getSelected());
    }

    protected final Component stakePrice() {
        var table = ClientPrices.current();
        return table == null ? tr("price.loading") : Component.literal(price(table.stackCents(menu.stake())));
    }

    protected final float animationProgress(int ticks) {
        return ticks == 0 ? 1 : Mth.clamp((System.nanoTime() - menu.receivedAt()) / (ticks * 50_000_000.0f), 0f, 1f);
    }

    protected static Component tr(String key, Object... args) {
        return Component.translatable("deposit." + key, args);
    }
}
