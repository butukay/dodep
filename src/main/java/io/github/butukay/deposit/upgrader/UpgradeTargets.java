package io.github.butukay.deposit.upgrader;

import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

public final class UpgradeTargets {
    public static final int NO_VARIANT = -1;
    private static final Variant DEFAULT = new Variant(NO_VARIANT, 0, null);

    private UpgradeTargets() {}

    public static int maxCount(Item item) {
        return Math.min(64, item.getMaxStackSize());
    }

    public static boolean validStake(ItemStack stack) {
        if (stack.is(Items.ENCHANTED_BOOK)) return !EnchantedBookItem.getEnchantments(stack).isEmpty();
        if (isPotion(stack.getItem())) {
            return PotionUtils.getPotion(stack) != Potions.EMPTY || !PotionUtils.getCustomEffects(stack).isEmpty();
        }
        return true;
    }

    public static Stream<Variant> variants(Item item, RegistryAccess registries, FeatureFlagSet enabled) {
        if (item == Items.ENCHANTED_BOOK) {
            var registry = BuiltInRegistries.ENCHANTMENT;
            return registry.stream().flatMap(ench -> {
                int id = registry.getId(ench);
                ResourceLocation key = registry.getKey(ench);
                return IntStream.rangeClosed(ench.getMinLevel(), ench.getMaxLevel())
                        .mapToObj(level -> new Variant(id, level, key));
            });
        }
        if (isPotion(item)) {
            var registry = BuiltInRegistries.POTION;
            return registry.stream()
                    .filter(p -> p != Potions.EMPTY)
                    .map(p -> new Variant(registry.getId(p), 0, registry.getKey(p)));
        }
        return Stream.of(DEFAULT);
    }

    public static ItemStack create(Item item, int count, int variantId, int level,
                                   RegistryAccess registries, FeatureFlagSet enabled) {
        if (count < 1 || count > maxCount(item) || item == Items.AIR) return ItemStack.EMPTY;
        if (item == Items.ENCHANTED_BOOK) {
            if (variantId < 0) return ItemStack.EMPTY;
            Enchantment ench = BuiltInRegistries.ENCHANTMENT.byId(variantId);
            if (ench == null || level < ench.getMinLevel() || level > ench.getMaxLevel()) return ItemStack.EMPTY;
            ItemStack stack = EnchantedBookItem.createForEnchantment(new EnchantmentInstance(ench, level));
            stack.setCount(count);
            return stack;
        }
        if (isPotion(item)) {
            if (variantId < 0 || level != 0) return ItemStack.EMPTY;
            Potion potion = BuiltInRegistries.POTION.byId(variantId);
            if (potion == null || potion == Potions.EMPTY) return ItemStack.EMPTY;
            ItemStack stack = PotionUtils.setPotion(new ItemStack(item, count), potion);
            return stack;
        }
        return variantId == NO_VARIANT && level == 0 ? new ItemStack(item, count) : ItemStack.EMPTY;
    }

    private static boolean isPotion(Item item) {
        return item == Items.POTION || item == Items.SPLASH_POTION || item == Items.LINGERING_POTION;
    }

    public record Variant(int rawId, int level, ResourceLocation key) {}
}
