package io.github.butukay.deposit.client;

import io.github.butukay.deposit.block.DepositBlocks;
import io.github.butukay.deposit.breed.DepositEntities;
import io.github.butukay.deposit.client.price.ClientPrices;
import io.github.butukay.deposit.client.price.InventoryValue;
import io.github.butukay.deposit.client.price.PriceTooltips;
import io.github.butukay.deposit.client.render.DepositChickenRenderer;
import io.github.butukay.deposit.client.render.SlotMachineRenderer;
import io.github.butukay.deposit.client.screen.CasinoScreen;
import io.github.butukay.deposit.client.screen.ChickenScreen;
import io.github.butukay.deposit.client.screen.UpgraderScreen;
import io.github.butukay.deposit.menu.CasinoMenu;
import io.github.butukay.deposit.menu.CasinoMenus;
import io.github.butukay.deposit.menu.CasinoState;
import io.github.butukay.deposit.price.PriceChunk;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class DepositClient {
    private DepositClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(DepositClient::onClientSetup);
        modBus.addListener(DepositClient::onRegisterRenderers);
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> ClientPrices.clear());
        PriceTooltips.register();
        InventoryValue.register();
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(CasinoMenus.UPGRADER.get(), UpgraderScreen::new);
            MenuScreens.register(CasinoMenus.CHICKEN.get(), ChickenScreen::new);
        });
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(DepositBlocks.SLOT_MACHINE_BE.get(), SlotMachineRenderer::new);
        event.registerEntityRenderer(DepositEntities.LAYING_CHICKEN.get(), DepositChickenRenderer::new);
        event.registerEntityRenderer(DepositEntities.RARE_CHICKEN.get(), DepositChickenRenderer::new);
        event.registerEntityRenderer(DepositEntities.EPIC_CHICKEN.get(), DepositChickenRenderer::new);
        event.registerEntityRenderer(DepositEntities.LEGENDARY_CHICKEN.get(), DepositChickenRenderer::new);
        event.registerEntityRenderer(DepositEntities.MYTHIC_CHICKEN.get(), DepositChickenRenderer::new);
        event.registerEntityRenderer(DepositEntities.CLASSIFIED_CHICKEN.get(), DepositChickenRenderer::new);
    }

    public static void onPriceChunk(PriceChunk chunk) {
        ClientPrices.accept(chunk);
    }

    public static void onCasinoState(CasinoState state) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.containerMenu instanceof CasinoMenu menu) {
            menu.applyState(state);
            if (mc.screen instanceof CasinoScreen<?> screen) {
                screen.syncState();
            }
        }
    }
}
