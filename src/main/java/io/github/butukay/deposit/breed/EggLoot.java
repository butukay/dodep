package io.github.butukay.deposit.breed;

import io.github.butukay.deposit.item.DepositItems;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;

public final class EggLoot {
    private record Entry(int weight, Supplier<ItemStack> factory) {}

    private EggLoot() {}

    public static List<ItemStack> roll(EggRarity rarity, RandomSource random) {
        List<Entry> pool = poolFor(rarity, random);
        int rolls = switch (rarity) {
            case CLASSIFIED -> 3;
            case MYTHIC -> 2;
            case LEGENDARY -> random.nextInt(3) == 0 ? 2 : 1;
            default -> 1;
        };
        List<ItemStack> rewards = new ArrayList<>(rolls);
        int totalWeight = 0;
        for (Entry e : pool) totalWeight += e.weight();
        for (int i = 0; i < rolls; i++) {
            int pick = random.nextInt(totalWeight);
            int acc = 0;
            for (Entry e : pool) {
                acc += e.weight();
                if (pick < acc) {
                    rewards.add(e.factory().get());
                    break;
                }
            }
        }
        return rewards;
    }

    public static void open(ServerLevel level, ServerPlayer player, EggRarity rarity) {
        List<ItemStack> rewards = roll(rarity, level.getRandom());
        MutableComponent summary = Component.empty();
        for (int i = 0; i < rewards.size(); i++) {
            ItemStack reward = rewards.get(i);
            if (i > 0) summary.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
            summary.append(Component.literal(reward.getCount() + "× ").withStyle(ChatFormatting.WHITE))
                    .append(reward.getHoverName().copy().withStyle(rarity.color()));
            if (!player.getInventory().add(reward) && !reward.isEmpty()) {
                player.drop(reward, false);
            }
        }
        player.inventoryMenu.broadcastChanges();

        double x = player.getX();
        double y = player.getY() + 1.0;
        double z = player.getZ();
        switch (rarity) {
            case RARE -> {
                level.playSound(null, x, y, z, SoundEvents.EGG_THROW, SoundSource.PLAYERS, 0.8f, 1.2f);
                level.playSound(null, x, y, z, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1.15f);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y, z, 12, 0.4, 0.4, 0.4, 0.05);
            }
            case EPIC -> {
                level.playSound(null, x, y, z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.8f, 1.25f);
                level.playSound(null, x, y, z, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 1.35f);
                level.sendParticles(ParticleTypes.ENCHANT, x, y, z, 24, 0.5, 0.5, 0.5, 0.25);
            }
            case LEGENDARY -> {
                level.playSound(null, x, y, z, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.25f);
                level.sendParticles(ParticleTypes.END_ROD, x, y, z, 22, 0.45, 0.45, 0.45, 0.08);
            }
            case MYTHIC -> {
                level.playSound(null, x, y, z, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.75f, 1.15f);
                level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, x, y, z, 36, 0.5, 0.5, 0.5, 0.18);
            }
            case CLASSIFIED -> {
                level.playSound(null, x, y, z, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.9f, 0.9f);
                level.playSound(null, x, y, z, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.55f, 1.2f);
                level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, x, y, z, 48, 0.6, 0.6, 0.6, 0.22);
                level.sendParticles(ParticleTypes.DRAGON_BREATH, x, y, z, 28, 0.5, 0.5, 0.5, 0.12);
            }
        }
        player.displayClientMessage(
                Component.translatable("deposit.breed.loot_opened",
                        Component.translatable("deposit.breed.rarity." + rarity.id()).withStyle(rarity.color()),
                        summary),
                true);
    }

    private static List<Entry> poolFor(EggRarity rarity, RandomSource r) {
        return switch (rarity) {
            case RARE -> List.of(
                    entry(18, Items.IRON_INGOT, 4, 10, r),
                    entry(14, Items.GOLD_INGOT, 3, 7, r),
                    entry(12, Items.LAPIS_LAZULI, 8, 16, r),
                    entry(12, Items.REDSTONE, 10, 20, r),
                    entry(12, Items.EMERALD, 2, 5, r),
                    entry(10, Items.EXPERIENCE_BOTTLE, 6, 12, r),
                    entry(8, Items.ENDER_PEARL, 2, 4, r),
                    entry(8, Items.GOLDEN_APPLE, 1, 2, r),
                    entry(8, Items.BLAZE_POWDER, 3, 6, r),
                    entry(6, Items.AMETHYST_SHARD, 6, 12, r),
                    entry(5, Items.DIAMOND, 1, 2, r),
                    entry(4, Items.NAME_TAG, 1, 1, r),
                    entry(4, Items.SADDLE, 1, 1, r)
            );
            case EPIC -> List.of(
                    entry(18, Items.DIAMOND, 3, 7, r),
                    entry(14, Items.EMERALD, 8, 16, r),
                    entry(12, Items.GOLD_BLOCK, 1, 3, r),
                    entry(12, Items.IRON_BLOCK, 2, 4, r),
                    entry(10, Items.GOLDEN_APPLE, 3, 5, r),
                    entry(10, Items.ENDER_PEARL, 6, 12, r),
                    entry(8, Items.BLAZE_ROD, 4, 8, r),
                    entry(8, Items.GHAST_TEAR, 2, 4, r),
                    entry(8, Items.PHANTOM_MEMBRANE, 4, 8, r),
                    entry(6, Items.SHULKER_SHELL, 1, 2, r),
                    entry(6, DepositItems.GOLDEN_SEEDS.get(), 1, 2, r),
                    bookEntry(6, Enchantments.ALL_DAMAGE_PROTECTION, 3),
                    bookEntry(6, Enchantments.SHARPNESS, 4),
                    bookEntry(6, Enchantments.BLOCK_EFFICIENCY, 4),
                    bookEntry(6, Enchantments.UNBREAKING, 3),
                    bookEntry(5, Enchantments.BLOCK_FORTUNE, 2)
            );
            case LEGENDARY -> List.of(
                    entry(16, Items.DIAMOND, 10, 18, r),
                    entry(14, Items.DIAMOND_BLOCK, 1, 2, r),
                    entry(12, Items.ANCIENT_DEBRIS, 1, 3, r),
                    entry(10, Items.NETHERITE_SCRAP, 2, 4, r),
                    entry(10, Items.TOTEM_OF_UNDYING, 1, 1, r),
                    entry(8, Items.ENCHANTED_GOLDEN_APPLE, 1, 1, r),
                    entry(8, Items.HEART_OF_THE_SEA, 1, 1, r),
                    entry(8, Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 1, 1, r),
                    entry(8, Items.SHULKER_BOX, 1, 1, r),
                    entry(6, Items.TRIDENT, 1, 1, r),
                    entry(6, DepositItems.GOLDEN_SEEDS.get(), 2, 4, r),
                    bookEntry(8, Enchantments.MENDING, 1),
                    bookEntry(7, Enchantments.ALL_DAMAGE_PROTECTION, 4),
                    bookEntry(7, Enchantments.SHARPNESS, 5),
                    bookEntry(7, Enchantments.BLOCK_EFFICIENCY, 5),
                    bookEntry(7, Enchantments.BLOCK_FORTUNE, 3),
                    bookEntry(6, Enchantments.MOB_LOOTING, 3)
            );
            case MYTHIC -> List.of(
                    entry(16, Items.NETHERITE_INGOT, 1, 3, r),
                    entry(14, Items.ANCIENT_DEBRIS, 4, 8, r),
                    entry(14, Items.DIAMOND_BLOCK, 3, 6, r),
                    entry(10, Items.NETHER_STAR, 1, 1, r),
                    entry(9, Items.BEACON, 1, 1, r),
                    entry(9, Items.ELYTRA, 1, 1, r),
                    entry(10, Items.ENCHANTED_GOLDEN_APPLE, 2, 4, r),
                    entry(10, Items.TOTEM_OF_UNDYING, 1, 1, r),
                    entry(8, Items.NETHERITE_PICKAXE, 1, 1, r),
                    entry(8, Items.NETHERITE_SWORD, 1, 1, r),
                    entry(7, Items.NETHERITE_CHESTPLATE, 1, 1, r),
                    entry(6, Items.DRAGON_HEAD, 1, 1, r),
                    entry(8, DepositItems.GOLDEN_SEEDS.get(), 4, 8, r),
                    bookEntry(9, Enchantments.MENDING, 1),
                    bookEntry(7, Enchantments.SILK_TOUCH, 1),
                    bookEntry(7, Enchantments.INFINITY_ARROWS, 1)
            );
            case CLASSIFIED -> List.of(
                    entry(16, Items.NETHERITE_BLOCK, 1, 2, r),
                    entry(16, Items.NETHERITE_INGOT, 4, 8, r),
                    entry(14, Items.DIAMOND_BLOCK, 8, 16, r),
                    entry(12, Items.NETHER_STAR, 2, 4, r),
                    entry(10, Items.BEACON, 1, 2, r),
                    entry(10, Items.ENCHANTED_GOLDEN_APPLE, 4, 8, r),
                    entry(10, Items.SHULKER_BOX, 2, 4, r),
                    entry(8, Items.TOTEM_OF_UNDYING, 1, 1, r),
                    entry(8, DepositItems.GOLDEN_SEEDS.get(), 8, 16, r),
                    enchantedGear(9, Items.ELYTRA, Enchantments.MENDING, 1, Enchantments.UNBREAKING, 3),
                    enchantedGear(8, Items.NETHERITE_SWORD, Enchantments.SHARPNESS, 5, Enchantments.UNBREAKING, 3, Enchantments.MENDING, 1, Enchantments.MOB_LOOTING, 3),
                    enchantedGear(8, Items.NETHERITE_PICKAXE, Enchantments.BLOCK_EFFICIENCY, 5, Enchantments.BLOCK_FORTUNE, 3, Enchantments.UNBREAKING, 3, Enchantments.MENDING, 1),
                    enchantedGear(8, Items.NETHERITE_CHESTPLATE, Enchantments.ALL_DAMAGE_PROTECTION, 4, Enchantments.UNBREAKING, 3, Enchantments.MENDING, 1),
                    entry(4, Items.DRAGON_EGG, 1, 1, r)
            );
        };
    }

    private static Entry entry(int weight, Item item, int min, int max, RandomSource random) {
        return new Entry(weight, () -> new ItemStack(item, min == max ? min : min + random.nextInt(max - min + 1)));
    }

    private static Entry bookEntry(int weight, Enchantment enchantment, int level) {
        return new Entry(weight, () -> EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantment, level)));
    }

    private static Entry enchantedGear(int weight, Item item, Object... enchPairs) {
        return new Entry(weight, () -> {
            ItemStack stack = new ItemStack(item);
            for (int i = 0; i + 1 < enchPairs.length; i += 2) {
                stack.enchant((Enchantment) enchPairs[i], (Integer) enchPairs[i + 1]);
            }
            return stack;
        });
    }
}
