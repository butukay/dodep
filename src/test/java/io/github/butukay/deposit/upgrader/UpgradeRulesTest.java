package io.github.butukay.deposit.upgrader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class UpgradeRulesTest {
    @Test
    void usesTotalTargetPriceAndAnExclusiveWinningBoundary() {
        assertEquals(900, UpgradeRules.chanceBps(4000, 40_000));
        assertEquals(450, UpgradeRules.chanceBps(4000, 80_000));
        assertEquals(10, UpgradeRules.chanceBps(1, 100_000_000L));
        assertEquals(9000, UpgradeRules.chanceBps(100, 25));
        assertTrue(UpgradeRules.won(899, 900));
        assertFalse(UpgradeRules.won(900, 900));
    }
}
