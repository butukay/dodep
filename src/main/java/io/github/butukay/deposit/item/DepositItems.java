package io.github.butukay.deposit.item;

import io.github.butukay.deposit.DepositMod;
import io.github.butukay.deposit.block.DepositBlocks;
import io.github.butukay.deposit.breed.DepositEntities;
import io.github.butukay.deposit.breed.EggRarity;
import io.github.butukay.deposit.breed.GoldenSeedsItem;
import io.github.butukay.deposit.breed.LootEggItem;
import io.github.butukay.deposit.chicken.ChickenMenu;
import io.github.butukay.deposit.upgrader.UpgraderMenu;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class DepositItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, DepositMod.MOD_ID);

    public static final RegistryObject<Item> UPGRADER = ITEMS.register("upgrader",
            () -> new Launcher(new Item.Properties().stacksTo(1), UpgraderMenu.opener()));

    public static final RegistryObject<Item> CHICKEN = ITEMS.register("chicken",
            () -> new Launcher(new Item.Properties().stacksTo(1), ChickenMenu.opener()));

    public static final RegistryObject<Item> SLOT_MACHINE = ITEMS.register("slot_machine",
            () -> new BlockItem(DepositBlocks.SLOT_MACHINE.get(), new Item.Properties()));

    public static final RegistryObject<Item> GOLDEN_SEEDS = ITEMS.register("golden_seeds",
            () -> new GoldenSeedsItem(new Item.Properties()));

    public static final RegistryObject<Item> RARE_EGG = ITEMS.register("rare_egg",
            () -> new LootEggItem(EggRarity.RARE, new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> EPIC_EGG = ITEMS.register("epic_egg",
            () -> new LootEggItem(EggRarity.EPIC, new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> LEGENDARY_EGG = ITEMS.register("legendary_egg",
            () -> new LootEggItem(EggRarity.LEGENDARY, new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> MYTHIC_EGG = ITEMS.register("mythic_egg",
            () -> new LootEggItem(EggRarity.MYTHIC, new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> LAYING_CHICKEN_SPAWN_EGG = ITEMS.register("laying_chicken_spawn_egg",
            () -> new ForgeSpawnEggItem(DepositEntities.LAYING_CHICKEN, 0xF5C542, 0xD46A1A, new Item.Properties()));

    public static final RegistryObject<Item> MYTHIC_CHICKEN_SPAWN_EGG = ITEMS.register("mythic_chicken_spawn_egg",
            () -> new ForgeSpawnEggItem(DepositEntities.MYTHIC_CHICKEN, 0x7A2BE2, 0xFFD93B, new Item.Properties()));

    private DepositItems() {}

    private static final class Launcher extends Item {
        private final Predicate<ServerPlayer> open;

        private Launcher(Properties properties, Predicate<ServerPlayer> open) {
            super(properties);
            this.open = open;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!player.isAlive() || player.isSpectator() || player.isCreative() || !stack.is(this)) {
                return InteractionResultHolder.pass(stack);
            }
            if (player instanceof ServerPlayer serverPlayer && !open.test(serverPlayer)) {
                return InteractionResultHolder.fail(stack);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
    }
}
