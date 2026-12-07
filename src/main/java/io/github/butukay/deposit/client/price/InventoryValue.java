package io.github.butukay.deposit.client.price;

import io.github.butukay.deposit.price.PriceTable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;

public final class InventoryValue {
    private static final int CREATIVE_BOTTOM_TABS = 28;

    private InventoryValue() {}

    public static void register() {
        MinecraftForge.EVENT_BUS.addListener((ScreenEvent.Render.Post event) -> {
            var screen = event.getScreen();
            if (!(screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen)) return;
            var client = Minecraft.getInstance();
            var player = client.player;
            if (player == null) return;
            var container = (AbstractContainerScreen<?>) screen;
            int bottomTabs = screen instanceof CreativeModeInventoryScreen ? CREATIVE_BOTTOM_TABS : 0;
            var prices = ClientPrices.current();
            Component text = prices == null ? Component.translatable("deposit.price.loading").withStyle(ChatFormatting.GRAY)
                    : Component.translatable("deposit.inventory.total",
                            Component.literal(PriceFormat.value(cents(player.getInventory(), prices),
                                    client.getLanguageManager().getSelected())).withStyle(ChatFormatting.GOLD));
            GuiGraphics graphics = event.getGuiGraphics();
            int textWidth = client.font.width(text);
            int center = container.getGuiLeft() + container.getXSize() / 2;
            int left = Mth.clamp(center - textWidth / 2, 2, Math.max(2, graphics.guiWidth() - textWidth - 2));
            int bottom = container.getGuiTop() + container.getYSize() + bottomTabs;
            int top = Math.min(bottom + 4, graphics.guiHeight() - client.font.lineHeight - 2);
            graphics.drawString(client.font, text, left, top, 0xffffffff, true);
        });
    }

    public static long cents(Inventory inventory, PriceTable prices) {
        long value = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            value += prices.stackCents(inventory.getItem(slot));
        }
        return value;
    }
}
