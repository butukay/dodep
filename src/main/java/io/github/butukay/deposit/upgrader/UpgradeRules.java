package io.github.butukay.deposit.upgrader;

public final class UpgradeRules {
    public static final int FULL_TURN = 10_000;
    public static final int ANIMATION_TICKS = 70;

    private UpgradeRules() {}

    public static int chanceBps(long inputCents, long targetCents) {
        if (inputCents >= targetCents) return 9000;
        return (int) Math.max(10, 9000 * inputCents / targetCents);
    }

    public static boolean won(int angleBps, int chanceBps) {
        return angleBps < chanceBps;
    }
}
