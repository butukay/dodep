package io.github.butukay.deposit.slot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

final class SlotRulesTest {
    @Test
    void exactWeightsAndRtpAcrossFullDrawSpace() {
        long totalMultiplier = 0;
        int wins = 0;
        for (int draw = 0; draw < SlotRules.BPS; draw++) {
            int fixedDraw = draw;
            AtomicInteger step = new AtomicInteger();
            int packed = SlotRules.roll(bound -> step.getAndIncrement() == 0 ? fixedDraw : 0);
            int mult = SlotRules.multiplier(packed);
            totalMultiplier += mult;
            if (mult > 0) wins++;
        }
        assertEquals(3_523, wins, "Win rate must be 35.23%");
        assertEquals(9_350, totalMultiplier, "Expected return must be 93.50% RTP");
    }

    @Test
    void tierBoundariesMatchExpectedMultipliers() {
        assertEquals(25, rollAt(0));
        assertEquals(25, rollAt(7));
        assertEquals(15, rollAt(8));
        assertEquals(15, rollAt(27));
        assertEquals(10, rollAt(28));
        assertEquals(10, rollAt(72));
        assertEquals(6, rollAt(73));
        assertEquals(6, rollAt(172));
        assertEquals(4, rollAt(173));
        assertEquals(4, rollAt(422));
        assertEquals(3, rollAt(423));
        assertEquals(3, rollAt(1022));
        assertEquals(2, rollAt(1023));
        assertEquals(2, rollAt(3522));
        assertEquals(0, rollAt(3523));
        assertEquals(0, rollAt(9999));
    }

    @Test
    void missAlwaysProducesThreeDistinctSymbols() {
        for (int a = 0; a < SlotRules.SYMBOLS; a++) {
            for (int b = 0; b < SlotRules.SYMBOLS - 1; b++) {
                for (int c = 0; c < SlotRules.SYMBOLS - 2; c++) {
                    int[] seq = {5000, a, b, c};
                    AtomicInteger idx = new AtomicInteger();
                    int packed = SlotRules.roll(bound -> seq[idx.getAndIncrement()]);
                    int r0 = SlotRules.reel(packed, 0);
                    int r1 = SlotRules.reel(packed, 1);
                    int r2 = SlotRules.reel(packed, 2);
                    assertNotEquals(r0, r1);
                    assertNotEquals(r1, r2);
                    assertNotEquals(r0, r2);
                    assertEquals(0, SlotRules.multiplier(packed));
                }
            }
        }
    }

    private static int rollAt(int draw) {
        AtomicInteger step = new AtomicInteger();
        return SlotRules.multiplier(SlotRules.roll(bound -> step.getAndIncrement() == 0 ? draw : 0));
    }
}
