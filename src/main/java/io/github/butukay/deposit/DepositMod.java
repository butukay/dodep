package io.github.butukay.deposit;

import io.github.butukay.deposit.block.DepositBlocks;
import io.github.butukay.deposit.breed.DepositEntities;
import io.github.butukay.deposit.breed.GoldenSeedsItem;
import io.github.butukay.deposit.client.DepositClient;
import io.github.butukay.deposit.item.DepositItems;
import io.github.butukay.deposit.menu.CasinoMenus;
import io.github.butukay.deposit.network.DepositNetwork;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(DepositMod.MOD_ID)
public final class DepositMod {
    public static final String MOD_ID = "deposit";

    public DepositMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        DepositBlocks.BLOCKS.register(modBus);
        DepositBlocks.BLOCK_ENTITIES.register(modBus);
        DepositItems.ITEMS.register(modBus);
        DepositEntities.register(modBus);
        CasinoMenus.MENUS.register(modBus);
        DepositNetwork.register();
        CasinoMenus.registerEvents();
        GoldenSeedsItem.registerEvents();
        modBus.addListener(this::addCreative);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            DepositClient.init(modBus);
        }
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(DepositItems.UPGRADER);
            event.accept(DepositItems.CHICKEN);
            event.accept(DepositItems.SLOT_MACHINE);
            event.accept(DepositItems.GOLDEN_SEEDS);
            event.accept(DepositItems.RARE_EGG);
            event.accept(DepositItems.EPIC_EGG);
            event.accept(DepositItems.LEGENDARY_EGG);
            event.accept(DepositItems.MYTHIC_EGG);
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(DepositItems.SLOT_MACHINE);
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(DepositItems.GOLDEN_SEEDS);
            event.accept(DepositItems.RARE_EGG);
            event.accept(DepositItems.EPIC_EGG);
            event.accept(DepositItems.LEGENDARY_EGG);
            event.accept(DepositItems.MYTHIC_EGG);
        }
    }
}
