package io.github.butukay.deposit;

import io.github.butukay.deposit.block.DepositBlocks;
import io.github.butukay.deposit.breed.DepositEntities;
import io.github.butukay.deposit.breed.GoldenSeedsItem;
import io.github.butukay.deposit.client.DepositClient;
import io.github.butukay.deposit.config.DodepConfig;
import io.github.butukay.deposit.item.DepositItems;
import io.github.butukay.deposit.menu.CasinoMenus;
import io.github.butukay.deposit.network.DepositNetwork;
import io.github.butukay.deposit.price.ServerPrices;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

@Mod(DepositMod.MOD_ID)
public final class DepositMod {
    public static final String MOD_ID = "deposit";

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final RegistryObject<CreativeModeTab> DODEP_TAB = CREATIVE_TABS.register("dodep",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("creativetab.deposit.dodep"))
                    .icon(() -> new ItemStack(DepositItems.SLOT_MACHINE.get()))
                    .displayItems((params, output) -> {
                        output.accept(DepositItems.UPGRADER.get());
                        output.accept(DepositItems.CHICKEN.get());
                        output.accept(DepositItems.SLOT_MACHINE.get());
                        output.accept(DepositItems.GOLDEN_SEEDS.get());
                        output.accept(DepositItems.RARE_EGG.get());
                        output.accept(DepositItems.EPIC_EGG.get());
                        output.accept(DepositItems.LEGENDARY_EGG.get());
                        output.accept(DepositItems.MYTHIC_EGG.get());
                        output.accept(DepositItems.CLASSIFIED_EGG.get());
                        output.accept(DepositItems.LAYING_CHICKEN_SPAWN_EGG.get());
                        output.accept(DepositItems.RARE_CHICKEN_SPAWN_EGG.get());
                        output.accept(DepositItems.EPIC_CHICKEN_SPAWN_EGG.get());
                        output.accept(DepositItems.LEGENDARY_CHICKEN_SPAWN_EGG.get());
                        output.accept(DepositItems.MYTHIC_CHICKEN_SPAWN_EGG.get());
                        output.accept(DepositItems.CLASSIFIED_CHICKEN_SPAWN_EGG.get());
                    })
                    .build());

    public DepositMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, DodepConfig.SPEC, "dodep.toml");
        DepositBlocks.BLOCKS.register(modBus);
        DepositBlocks.BLOCK_ENTITIES.register(modBus);
        DepositItems.ITEMS.register(modBus);
        DepositEntities.register(modBus);
        CasinoMenus.MENUS.register(modBus);
        CREATIVE_TABS.register(modBus);
        DepositNetwork.register();
        CasinoMenus.registerEvents();
        GoldenSeedsItem.registerEvents();
        modBus.addListener(this::addCreative);
        modBus.addListener(this::onConfigReload);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            DepositClient.init(modBus);
        }
    }

    private void onConfigReload(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() == DodepConfig.SPEC) {
            ServerPrices.reloadAll();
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
            event.accept(DepositItems.CLASSIFIED_EGG);
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(DepositItems.SLOT_MACHINE);
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(DepositItems.GOLDEN_SEEDS);
            event.accept(DepositItems.RARE_EGG);
            event.accept(DepositItems.EPIC_EGG);
            event.accept(DepositItems.LEGENDARY_EGG);
            event.accept(DepositItems.MYTHIC_EGG);
            event.accept(DepositItems.CLASSIFIED_EGG);
        } else if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(DepositItems.LAYING_CHICKEN_SPAWN_EGG);
            event.accept(DepositItems.RARE_CHICKEN_SPAWN_EGG);
            event.accept(DepositItems.EPIC_CHICKEN_SPAWN_EGG);
            event.accept(DepositItems.LEGENDARY_CHICKEN_SPAWN_EGG);
            event.accept(DepositItems.MYTHIC_CHICKEN_SPAWN_EGG);
            event.accept(DepositItems.CLASSIFIED_CHICKEN_SPAWN_EGG);
        }
    }
}
