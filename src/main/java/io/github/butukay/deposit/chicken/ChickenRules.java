package io.github.butukay.deposit.chicken;

import io.github.butukay.deposit.breed.LootEggItem;
import net.minecraft.world.item.ItemStack;

public final class ChickenRules {
    private static final int[] MULTIPLIERS = {100, 125, 150, 180, 215, 260, 310, 375, 450};
    public static final int LANES = MULTIPLIERS.length - 1;
    public static final int CROSS_TICKS = 14;
    public static final int BPS = 10_000;

    private ChickenRules() {}

    public static boolean validStake(ItemStack stack) {
        return stack.getMaxStackSize() > 1 && !stack.hasTag() && !(stack.getItem() instanceof LootEggItem);
    }

    public static int multiplier(int completedLanes) {
        return MULTIPLIERS[completedLanes];
    }

    public static int chanceBps(int completedLanes) {
        return (completedLanes == 0 ? 95 : multiplier(completedLanes)) * BPS / multiplier(completedLanes + 1);
    }

    public static int payout(int count, int completedLanes) {
        return (int) ((long) count * multiplier(completedLanes) / 100);
    }
}
