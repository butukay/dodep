package io.github.butukay.deposit.breed;

import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.EntityType;

public enum ChickenTier {
    LAYING("laying", ChatFormatting.YELLOW, 3600, 2400),
    RARE("rare", ChatFormatting.AQUA, 3400, 2200),
    EPIC("epic", ChatFormatting.LIGHT_PURPLE, 3200, 2000),
    LEGENDARY("legendary", ChatFormatting.GOLD, 3000, 1900),
    MYTHIC("mythic", ChatFormatting.RED, 2800, 1800),
    CLASSIFIED("classified", ChatFormatting.DARK_RED, 2600, 1600);

    private final String id;
    private final ChatFormatting color;
    private final int minLayTicks;
    private final int layJitterTicks;

    ChickenTier(String id, ChatFormatting color, int minLayTicks, int layJitterTicks) {
        this.id = id;
        this.color = color;
        this.minLayTicks = minLayTicks;
        this.layJitterTicks = layJitterTicks;
    }

    public String id() {
        return id;
    }

    public ChatFormatting color() {
        return color;
    }

    public int minLayTicks() {
        return minLayTicks;
    }

    public int layJitterTicks() {
        return layJitterTicks;
    }

    public String entityTranslationKey() {
        return "entity.deposit." + id + "_chicken";
    }

    public EntityType<DepositChickenEntity> entityType() {
        return switch (this) {
            case LAYING -> DepositEntities.LAYING_CHICKEN.get();
            case RARE -> DepositEntities.RARE_CHICKEN.get();
            case EPIC -> DepositEntities.EPIC_CHICKEN.get();
            case LEGENDARY -> DepositEntities.LEGENDARY_CHICKEN.get();
            case MYTHIC -> DepositEntities.MYTHIC_CHICKEN.get();
            case CLASSIFIED -> DepositEntities.CLASSIFIED_CHICKEN.get();
        };
    }

    public static ChickenTier fromEntityType(EntityType<?> type) {
        if (type == DepositEntities.RARE_CHICKEN.get()) return RARE;
        if (type == DepositEntities.EPIC_CHICKEN.get()) return EPIC;
        if (type == DepositEntities.LEGENDARY_CHICKEN.get()) return LEGENDARY;
        if (type == DepositEntities.MYTHIC_CHICKEN.get()) return MYTHIC;
        if (type == DepositEntities.CLASSIFIED_CHICKEN.get()) return CLASSIFIED;
        return LAYING;
    }
}
