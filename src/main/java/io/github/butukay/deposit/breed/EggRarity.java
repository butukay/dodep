package io.github.butukay.deposit.breed;

import io.github.butukay.deposit.item.DepositItems;
import java.util.function.IntUnaryOperator;
import net.minecraft.ChatFormatting;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

public enum EggRarity implements StringRepresentable {
    // baseTier, upgradeTier, upgradeChanceBps (out of 10,000)
    RARE("rare", ChatFormatting.AQUA, ChickenTier.RARE, ChickenTier.EPIC, 500),
    EPIC("epic", ChatFormatting.LIGHT_PURPLE, ChickenTier.EPIC, ChickenTier.LEGENDARY, 500),
    LEGENDARY("legendary", ChatFormatting.GOLD, ChickenTier.LEGENDARY, ChickenTier.MYTHIC, 500),
    MYTHIC("mythic", ChatFormatting.RED, ChickenTier.MYTHIC, ChickenTier.CLASSIFIED, 100),
    CLASSIFIED("classified", ChatFormatting.DARK_RED, ChickenTier.CLASSIFIED, null, 0);

    public static final int HATCH_BPS = 10_000;
    public static final int LAY_TOTAL_WEIGHT = 100;

    private final String id;
    private final ChatFormatting color;
    private final ChickenTier baseTier;
    private final @Nullable ChickenTier upgradeTier;
    private final int upgradeChanceBps;

    EggRarity(String id, ChatFormatting color, ChickenTier baseTier, @Nullable ChickenTier upgradeTier, int upgradeChanceBps) {
        this.id = id;
        this.color = color;
        this.baseTier = baseTier;
        this.upgradeTier = upgradeTier;
        this.upgradeChanceBps = upgradeChanceBps;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public String id() {
        return id;
    }

    public ChatFormatting color() {
        return color;
    }

    public ChickenTier baseTier() {
        return baseTier;
    }

    public @Nullable ChickenTier upgradeTier() {
        return upgradeTier;
    }

    public int upgradeChanceBps() {
        return upgradeChanceBps;
    }

    public int baseChancePercent() {
        return (HATCH_BPS - upgradeChanceBps) / 100;
    }

    public int upgradeChancePercent() {
        return upgradeChanceBps / 100;
    }

    public Item item() {
        return switch (this) {
            case RARE -> DepositItems.RARE_EGG.get();
            case EPIC -> DepositItems.EPIC_EGG.get();
            case LEGENDARY -> DepositItems.LEGENDARY_EGG.get();
            case MYTHIC -> DepositItems.MYTHIC_EGG.get();
            case CLASSIFIED -> DepositItems.CLASSIFIED_EGG.get();
        };
    }

    /**
     * Egg drop weights (summing to 100) for a given parent chicken tier.
     */
    public int layingWeight(ChickenTier parent) {
        return switch (parent) {
            case LAYING -> switch (this) {
                case RARE -> 70;
                case EPIC -> 22;
                case LEGENDARY -> 6;
                case MYTHIC -> 2;
                case CLASSIFIED -> 0;
            };
            case RARE -> switch (this) {
                case RARE -> 90;
                case EPIC -> 10;
                default -> 0;
            };
            case EPIC -> switch (this) {
                case EPIC -> 90;
                case LEGENDARY -> 10;
                default -> 0;
            };
            case LEGENDARY -> switch (this) {
                case LEGENDARY -> 90;
                case MYTHIC -> 10;
                default -> 0;
            };
            case MYTHIC -> switch (this) {
                case MYTHIC -> 99;
                case CLASSIFIED -> 1;
                default -> 0;
            };
            case CLASSIFIED -> this == CLASSIFIED ? 100 : 0;
        };
    }

    public static EggRarity rollEgg(ChickenTier parent, IntUnaryOperator nextInt) {
        int total = 0;
        for (EggRarity r : values()) total += r.layingWeight(parent);
        int roll = nextInt.applyAsInt(total);
        int cursor = 0;
        for (EggRarity r : values()) {
            cursor += r.layingWeight(parent);
            if (roll < cursor) return r;
        }
        return RARE;
    }

    public ChickenTier rollHatchedTier(IntUnaryOperator nextInt) {
        if (upgradeTier != null && upgradeChanceBps > 0 && nextInt.applyAsInt(HATCH_BPS) < upgradeChanceBps) {
            return upgradeTier;
        }
        return baseTier;
    }
}
