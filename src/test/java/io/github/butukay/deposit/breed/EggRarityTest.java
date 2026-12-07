package io.github.butukay.deposit.breed;

import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class EggRarityTest {
    @Test
    void layingAndMythicDistributionsMatchWeights() {
        Map<EggRarity, Integer> laying = countRolls(false);
        assertEquals(65, laying.get(EggRarity.RARE));
        assertEquals(25, laying.get(EggRarity.EPIC));
        assertEquals(8, laying.get(EggRarity.LEGENDARY));
        assertEquals(2, laying.get(EggRarity.MYTHIC));

        Map<EggRarity, Integer> mythic = countRolls(true);
        assertEquals(15, mythic.get(EggRarity.RARE));
        assertEquals(35, mythic.get(EggRarity.EPIC));
        assertEquals(32, mythic.get(EggRarity.LEGENDARY));
        assertEquals(18, mythic.get(EggRarity.MYTHIC));

        assertTrue(mythic.get(EggRarity.LEGENDARY) > laying.get(EggRarity.LEGENDARY));
        assertTrue(mythic.get(EggRarity.MYTHIC) > laying.get(EggRarity.MYTHIC));
    }

    @Test
    void mythicHatchScalesWithRarityAndNeverExceedsOneThird() {
        int prev = 0;
        for (EggRarity rarity : EggRarity.values()) {
            int bps = rarity.mythicHatchBps();
            assertTrue(bps > prev, "Hatch chance should increase with rarity");
            assertTrue(bps * 3 <= EggRarity.HATCH_BPS, "Hatch chance must be <= 1/3");
            assertTrue(rarity.rollsMythicHatch(bound -> bps - 1));
            assertFalse(rarity.rollsMythicHatch(bound -> bps));
            prev = bps;
        }
    }

    private static Map<EggRarity, Integer> countRolls(boolean mythicParent) {
        Map<EggRarity, Integer> counts = new EnumMap<>(EggRarity.class);
        for (EggRarity r : EggRarity.values()) counts.put(r, 0);
        for (int i = 0; i < 100; i++) {
            final int roll = i;
            EggRarity r = EggRarity.rollEgg(mythicParent, bound -> roll);
            counts.merge(r, 1, Integer::sum);
        }
        return counts;
    }
}
