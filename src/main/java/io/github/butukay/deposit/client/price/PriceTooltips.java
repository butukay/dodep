package io.github.butukay.deposit.client.price;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;

public final class PriceTooltips {
    private PriceTooltips() {}

    public static void register() {
        MinecraftForge.EVENT_BUS.addListener((ItemTooltipEvent event) -> {
            ItemStack stack = event.getItemStack();
            if (stack.isEmpty()) return;
            var client = Minecraft.getInstance();
            var prices = ClientPrices.current();
            if (prices == null) {
                var connection = client.getConnection();
                if (connection != null && connection.getConnection().isConnected()) {
                    event.getToolTip().add(Component.translatable("deposit.price.loading").withStyle(ChatFormatting.GRAY));
                }
                return;
            }
            String language = client.getLanguageManager().getSelected();
            long unit = prices.unitCents(stack);
            event.getToolTip().add(Component.translatable("deposit.price.unit",
                    Component.literal(PriceFormat.value(unit, language)).withStyle(ChatFormatting.GOLD))
                    .withStyle(ChatFormatting.GRAY));
            if (stack.getCount() > 1) {
                event.getToolTip().add(Component.translatable("deposit.price.stack",
                        Component.literal(PriceFormat.value(unit * stack.getCount(), language)).withStyle(ChatFormatting.GOLD))
                        .withStyle(ChatFormatting.GRAY));
            }
        });
    }
}
