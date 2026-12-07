package io.github.butukay.deposit.client.price;

import io.github.butukay.deposit.client.screen.CasinoScreen;
import io.github.butukay.deposit.menu.CasinoMenu;
import io.github.butukay.deposit.price.PriceTable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.client.event.ContainerScreenEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;

public final class InventoryValue {
    private static final int LABEL_COLOR = 0x404040;
    private static final int VALUE_COLOR = 0xFFAA00;
    private static final int LOADING_COLOR = 0x707070;

    private InventoryValue() {}

    public static void register() {
        MinecraftForge.EVENT_BUS.addListener((ContainerScreenEvent.Render.Foreground event) -> {
            AbstractContainerScreen<?> screen = event.getContainerScreen();
            Placement placement = placementFor(screen);
            if (placement == null) return;
            var client = Minecraft.getInstance();
            var player = client.player;
            if (player == null) return;
            GuiGraphics graphics = event.getGuiGraphics();
            Font font = client.font;
            PriceTable prices = ClientPrices.current();

            if (placement.inline()) {
                Component valueText = prices == null
                        ? Component.literal("…").withStyle(ChatFormatting.GRAY)
                        : Component.literal(fitValue(font, cents(player.getInventory(), prices),
                                client.getLanguageManager().getSelected(), placement.maxWidth()))
                                .withStyle(ChatFormatting.GOLD);
                int x = placement.rightX() - font.width(valueText);
                graphics.drawString(font, valueText, x, placement.y(), VALUE_COLOR, true);
            } else {
                Component title = Component.translatable("deposit.inventory.short_label");
                int titleX = placement.rightX() - font.width(title);
                graphics.drawString(font, title, titleX, placement.y(), LABEL_COLOR, false);

                String raw = prices == null ? "…"
                        : fitValue(font, cents(player.getInventory(), prices),
                                client.getLanguageManager().getSelected(), placement.maxWidth());
                int valX = placement.rightX() - font.width(raw);
                graphics.drawString(font, raw, valX, placement.y() + 10, prices == null ? LOADING_COLOR : VALUE_COLOR, prices != null);
            }
        });

        MinecraftForge.EVENT_BUS.addListener((ScreenEvent.Render.Post event) -> {
            if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen)) return;
            Placement placement = placementFor(screen);
            if (placement == null) return;
            var client = Minecraft.getInstance();
            var player = client.player;
            if (player == null || !screen.getMenu().getCarried().isEmpty()) return;

            int relX = event.getMouseX() - screen.getGuiLeft();
            int relY = event.getMouseY() - screen.getGuiTop();
            int hitLeft = placement.rightX() - placement.maxWidth();
            int hitHeight = placement.inline() ? 10 : 20;
            if (relX < hitLeft || relX > placement.rightX() + 2 || relY < placement.y() - 1 || relY > placement.y() + hitHeight) {
                return;
            }
            PriceTable prices = ClientPrices.current();
            Component tooltip = prices == null
                    ? Component.translatable("deposit.price.loading").withStyle(ChatFormatting.GRAY)
                    : Component.translatable("deposit.inventory.total",
                            Component.literal(PriceFormat.value(cents(player.getInventory(), prices),
                                    client.getLanguageManager().getSelected())).withStyle(ChatFormatting.GOLD));
            event.getGuiGraphics().renderTooltip(client.font, tooltip, event.getMouseX(), event.getMouseY());
        });
    }

    private static Placement placementFor(AbstractContainerScreen<?> screen) {
        if (screen instanceof InventoryScreen) {
            // Right of recipe book button (x=104..124, y=61..79) on the survival inventory panel itself
            return new Placement(169, 60, 43, false);
        }
        if (screen instanceof CreativeModeInventoryScreen creative && creative.isInventoryOpen()) {
            // Open gray area on the top-right of the creative survival-inventory tab
            return new Placement(187, 16, 56, false);
        }
        if (screen instanceof CasinoScreen<?> casino && !casino.isPickerVisible()) {
            // Right-aligned in the inventory panel title bar opposite "Inventory"
            return new Placement(CasinoMenu.INV_PANEL_X + CasinoMenu.INV_PANEL_W - 8, CasinoMenu.INV_PANEL_Y + 5, 90, true);
        }
        return null;
    }

    private static String fitValue(Font font, long cents, String language, int maxWidth) {
        String full = PriceFormat.value(cents, language);
        if (font.width(full) <= maxWidth) return full;
        return PriceFormat.compact(cents);
    }

    public static long cents(Inventory inventory, PriceTable prices) {
        long value = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            value += prices.stackCents(inventory.getItem(slot));
        }
        return value;
    }

    private record Placement(int rightX, int y, int maxWidth, boolean inline) {}
}
