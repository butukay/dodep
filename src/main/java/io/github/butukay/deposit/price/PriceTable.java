package io.github.butukay.deposit.price;

import java.util.BitSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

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
        return adjustForDurability(baseCents(stack.getItem()), stack.getDamageValue(), stack.getMaxDamage());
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
