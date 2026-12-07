package io.github.butukay.deposit.slot;

import io.github.butukay.deposit.breed.LootEggItem;
import java.util.function.IntUnaryOperator;
import net.minecraft.world.item.ItemStack;

public final class SlotRules {
    public static final int CHERRY = 0, GOLD = 1, EMERALD = 2, DIAMOND = 3, BAR = 4, SEVEN = 5;
    public static final int SYMBOLS = 6;
    public static final int SPIN_TICKS = 44;
    public static final int BPS = 10_000;

    // Exact outcome weights summing to 10,000 BPS -> 35.23% win rate, 93.50% RTP:
    // 777 (0.08% * 25 = 2.0%), BARx3 (0.20% * 15 = 3.0%), Diamondx3 (0.45% * 10 = 4.5%),
    // Emeraldx3 (1.00% * 6 = 6.0%), Goldx3 (2.50% * 4 = 10.0%), Cherryx3 (6.00% * 3 = 18.0%),
    // Any Pair (25.00% * 2 = 50.0%), Miss (64.77% * 0 = 0%).
    public static final int[] TRIPLE_MULTIPLIERS = {3, 4, 6, 10, 15, 25};
    public static final int[] TRIPLE_WEIGHTS_BPS = {600, 250, 100, 45, 20, 8};
    public static final int PAIR_WEIGHT_BPS = 2_500;
    public static final int PAIR_MULTIPLIER = 2;

    private SlotRules() {}

    public static boolean validStake(ItemStack stack) {
        return stack.getMaxStackSize() > 1 && !stack.hasTag() && !(stack.getItem() instanceof LootEggItem);
    }

    public static int pack(int r0, int r1, int r2) {
        return ((r0 & 0xf) << 8) | ((r1 & 0xf) << 4) | (r2 & 0xf);
    }

    public static int reel(int packed, int index) {
        return (packed >> ((2 - index) * 4)) & 0xf;
    }

    public static int multiplier(int packed) {
        if (packed < 0) return 0;
        int r0 = reel(packed, 0), r1 = reel(packed, 1), r2 = reel(packed, 2);
        if (r0 >= SYMBOLS || r1 >= SYMBOLS || r2 >= SYMBOLS) return 0;
        if (r0 == r1 && r1 == r2) return TRIPLE_MULTIPLIERS[r0];
        if (r0 == r1 || r1 == r2 || r0 == r2) return PAIR_MULTIPLIER;
        return 0;
    }

    public static int payout(int stakeCount, int packed) {
        int mult = multiplier(packed);
        return mult <= 0 ? 0 : (int) Math.min(Integer.MAX_VALUE, (long) stakeCount * mult);
    }

    public static int roll(IntUnaryOperator nextInt) {
        int draw = nextInt.applyAsInt(BPS);
        int cursor = 0;
        for (int symbol = SYMBOLS - 1; symbol >= 0; symbol--) {
            cursor += TRIPLE_WEIGHTS_BPS[symbol];
            if (draw < cursor) return pack(symbol, symbol, symbol);
        }
        cursor += PAIR_WEIGHT_BPS;
        if (draw < cursor) {
            int pair = nextInt.applyAsInt(SYMBOLS);
            int other = nextInt.applyAsInt(SYMBOLS - 1);
            if (other >= pair) other++;
            int oddPos = nextInt.applyAsInt(3);
            return switch (oddPos) {
                case 0 -> pack(other, pair, pair);
                case 1 -> pack(pair, other, pair);
                default -> pack(pair, pair, other);
            };
        }
        int a = nextInt.applyAsInt(SYMBOLS);
        int b = nextInt.applyAsInt(SYMBOLS - 1);
        if (b >= a) b++;
        int c = nextInt.applyAsInt(SYMBOLS - 2);
        int low = Math.min(a, b), high = Math.max(a, b);
        if (c >= low) c++;
        if (c >= high) c++;
        return pack(a, b, c);
    }
}
