package io.github.butukay.deposit.breed;

import io.github.butukay.deposit.item.DepositItems;
import java.util.function.IntUnaryOperator;
import net.minecraft.ChatFormatting;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;

public enum EggRarity implements StringRepresentable {
    RARE("rare", ChatFormatting.AQUA, 65, 15, 500),
    EPIC("epic", ChatFormatting.LIGHT_PURPLE, 25, 35, 1200),
    LEGENDARY("legendary", ChatFormatting.GOLD, 8, 32, 2200),
    MYTHIC("mythic", ChatFormatting.RED, 2, 18, 3333);

    public static final int HATCH_BPS = 10_000;
    public static final int LAYING_TOTAL_WEIGHT = 100;
    public static final int MYTHIC_TOTAL_WEIGHT = 100;

    private final String id;
    private final ChatFormatting color;
    private final int layingWeight;
    private final int mythicLayingWeight;
    private final int mythicHatchBps;

    EggRarity(String id, ChatFormatting color, int layingWeight, int mythicLayingWeight, int mythicHatchBps) {
        this.id = id;
        this.color = color;
        this.layingWeight = layingWeight;
        this.mythicLayingWeight = mythicLayingWeight;
        this.mythicHatchBps = mythicHatchBps;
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

    public int layingWeight(boolean mythicParent) {
        return mythicParent ? mythicLayingWeight : layingWeight;
    }

    public int mythicHatchBps() {
        return mythicHatchBps;
    }

    public String hatchPercentText() {
        return mythicHatchBps == 3333 ? "33.3%" : (mythicHatchBps / 100) + "%";
    }

    public Item item() {
        return switch (this) {
            case RARE -> DepositItems.RARE_EGG.get();
            case EPIC -> DepositItems.EPIC_EGG.get();
            case LEGENDARY -> DepositItems.LEGENDARY_EGG.get();
            case MYTHIC -> DepositItems.MYTHIC_EGG.get();
        };
    }

    public static EggRarity rollEgg(boolean mythicParent, IntUnaryOperator nextInt) {
        int total = 0;
        for (EggRarity r : values()) total += r.layingWeight(mythicParent);
        int roll = nextInt.applyAsInt(total);
        int cursor = 0;
        for (EggRarity r : values()) {
            cursor += r.layingWeight(mythicParent);
            if (roll < cursor) return r;
        }
        return RARE;
    }

    public boolean rollsMythicHatch(IntUnaryOperator nextInt) {
        return nextInt.applyAsInt(HATCH_BPS) < mythicHatchBps;
    }
}
