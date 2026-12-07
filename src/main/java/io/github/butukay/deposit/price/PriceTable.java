package io.github.butukay.deposit.price;

import java.util.BitSet;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public final class PriceTable {
    private final long[] baseCents;
    private final BitSet eligible;

    public PriceTable(long[] baseCents, BitSet eligible) {
        this.baseCents = baseCents.clone();
        this.eligible = (BitSet) eligible.clone();
    }

    public long baseCents(Item item) {
        int id = BuiltInRegistries.ITEM.getId(item);
        return id >= 0 && id < baseCents.length ? baseCents[id] : 0;
    }

    public long unitCents(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if (stack.is(Items.ENCHANTED_BOOK)) {
            long bookCents = enchantedBookCents(EnchantmentHelper.deserializeEnchantments(
                    EnchantedBookItem.getEnchantments(stack)));
            if (bookCents > 0) {
                long base = baseCents(Items.ENCHANTED_BOOK);
                return base > 0 ? Math.max(1L, bookCents * base / 6_000L) : bookCents;
            }
        }
        return adjustForDurability(baseCents(stack.getItem()), stack.getDamageValue(), stack.getMaxDamage());
    }

    static long enchantedBookCents(Map<Enchantment, Integer> enchants) {
        if (enchants.isEmpty()) return 0;
        long total = 0;
        for (Map.Entry<Enchantment, Integer> entry : enchants.entrySet()) {
            Enchantment ench = entry.getKey();
            int level = Math.max(1, entry.getValue());
            long base = switch (ench.getRarity()) {
                case COMMON -> 12_000L;      // $120 per level
                case UNCOMMON -> 25_000L;    // $250 per level
                case RARE -> 50_000L;        // $500 per level
                case VERY_RARE -> 100_000L;  // $1000 per level
            };
            long value = base * level;
            if (ench.isTreasureOnly()) {
                value = value * 3 / 2;       // e.g. Mending I -> $750
            }
            if (ench.isCurse()) {
                value = Math.max(1_000L, value / 4);
            }
            total += value;
        }
        return total;
    }

    static long adjustForDurability(long base, int damage, int maxDamage) {
        if (base == 0 || maxDamage <= 0) return base;
        return Math.max(1, base * (maxDamage - damage) / maxDamage);
    }

    long baseCentsById(int id) {
        return id >= 0 && id < baseCents.length ? baseCents[id] : 0;
    }

    boolean eligibleById(int id) {
        return id >= 0 && eligible.get(id);
    }

    public long stackCents(ItemStack stack) {
        return unitCents(stack) * stack.getCount();
    }

    public boolean eligible(Item item) {
        int id = BuiltInRegistries.ITEM.getId(item);
        return id >= 0 && eligible.get(id);
    }
}
