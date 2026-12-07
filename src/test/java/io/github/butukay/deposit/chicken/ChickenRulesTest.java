package io.github.butukay.deposit.chicken;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ChickenRulesTest {
    @Test
    void compoundsPayoutFromOriginalStakeAndRoundsDown() {
        assertEquals(7600, ChickenRules.chanceBps(0));
        assertEquals(8333, ChickenRules.chanceBps(1));
        assertEquals(12, ChickenRules.payout(10, 1));
        assertEquals(15, ChickenRules.payout(10, 2));
        assertEquals(288, ChickenRules.payout(64, 8));
    }
}
