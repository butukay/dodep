package io.github.butukay.deposit.breed;

import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class EggRarityTest {
    @Test
    void everyChickenTierLaysExpectedEggDistribution() {
        for (ChickenTier tier : ChickenTier.values()) {
            int sum = 0;
            for (EggRarity r : EggRarity.values()) sum += r.layingWeight(tier);
            assertEquals(100, sum, "Weights must sum to 100 for " + tier);
        }

        Map<EggRarity, Integer> laying = countRolls(ChickenTier.LAYING);
        assertEquals(70, laying.get(EggRarity.RARE));
        assertEquals(22, laying.get(EggRarity.EPIC));
        assertEquals(6, laying.get(EggRarity.LEGENDARY));
        assertEquals(2, laying.get(EggRarity.MYTHIC));
        assertEquals(0, laying.get(EggRarity.CLASSIFIED));

        Map<EggRarity, Integer> rare = countRolls(ChickenTier.RARE);
        assertEquals(90, rare.get(EggRarity.RARE));
        assertEquals(10, rare.get(EggRarity.EPIC));
        assertEquals(0, rare.get(EggRarity.CLASSIFIED));

        Map<EggRarity, Integer> epic = countRolls(ChickenTier.EPIC);
        assertEquals(90, epic.get(EggRarity.EPIC));
        assertEquals(10, epic.get(EggRarity.LEGENDARY));
        assertEquals(0, epic.get(EggRarity.CLASSIFIED));

        Map<EggRarity, Integer> legendary = countRolls(ChickenTier.LEGENDARY);
        assertEquals(90, legendary.get(EggRarity.LEGENDARY));
        assertEquals(10, legendary.get(EggRarity.MYTHIC));
        assertEquals(0, legendary.get(EggRarity.CLASSIFIED));

        Map<EggRarity, Integer> mythic = countRolls(ChickenTier.MYTHIC);
        assertEquals(99, mythic.get(EggRarity.MYTHIC));
        assertEquals(1, mythic.get(EggRarity.CLASSIFIED));

        Map<EggRarity, Integer> classified = countRolls(ChickenTier.CLASSIFIED);
        assertEquals(100, classified.get(EggRarity.CLASSIFIED));
    }

    @Test
    void incubationMatches95And5With1PercentClassifiedOnlyFromMythic() {
        assertEquals(500, EggRarity.RARE.upgradeChanceBps());
        assertEquals(ChickenTier.RARE, EggRarity.RARE.rollHatchedTier(b -> 500));
        assertEquals(ChickenTier.EPIC, EggRarity.RARE.rollHatchedTier(b -> 499));

        assertEquals(500, EggRarity.EPIC.upgradeChanceBps());
        assertEquals(ChickenTier.EPIC, EggRarity.EPIC.rollHatchedTier(b -> 500));
        assertEquals(ChickenTier.LEGENDARY, EggRarity.EPIC.rollHatchedTier(b -> 499));

        assertEquals(500, EggRarity.LEGENDARY.upgradeChanceBps());
        assertEquals(ChickenTier.LEGENDARY, EggRarity.LEGENDARY.rollHatchedTier(b -> 500));
        assertEquals(ChickenTier.MYTHIC, EggRarity.LEGENDARY.rollHatchedTier(b -> 499));

        assertEquals(100, EggRarity.MYTHIC.upgradeChanceBps());
        assertEquals(ChickenTier.MYTHIC, EggRarity.MYTHIC.rollHatchedTier(b -> 100));
        assertEquals(ChickenTier.CLASSIFIED, EggRarity.MYTHIC.rollHatchedTier(b -> 99));

        assertEquals(0, EggRarity.CLASSIFIED.upgradeChanceBps());
        assertEquals(ChickenTier.CLASSIFIED, EggRarity.CLASSIFIED.rollHatchedTier(b -> 0));
    }

    private static Map<EggRarity, Integer> countRolls(ChickenTier parent) {
        Map<EggRarity, Integer> counts = new EnumMap<>(EggRarity.class);
        for (EggRarity r : EggRarity.values()) counts.put(r, 0);
        for (int i = 0; i < 100; i++) {
            final int roll = i;
            EggRarity r = EggRarity.rollEgg(parent, bound -> roll);
            counts.merge(r, 1, Integer::sum);
        }
        return counts;
    }
}
