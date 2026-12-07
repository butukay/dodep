package io.github.butukay.deposit.price;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.BitSet;
import org.junit.jupiter.api.Test;

class PriceTableTest {
    @Test
    void pricesExactStacksAndFloorsDurabilityWithoutMutatingTheSnapshot() {
        long[] base = new long[16];
        BitSet eligible = new BitSet();
        base[3] = 1001;
        base[7] = 40_000;
        eligible.set(3);
        PriceTable table = new PriceTable(base, eligible);
        base[3] = 0;
        eligible.clear();

        assertEquals(1001, table.baseCentsById(3));
        assertEquals(40_000, table.baseCentsById(7));
        assertTrue(table.eligibleById(3));
        assertFalse(table.eligibleById(7));
        assertEquals(500, PriceTable.adjustForDurability(1001, 50, 100));
        assertEquals(1, PriceTable.adjustForDurability(1001, 100, 100));
        assertEquals(40_000, PriceTable.adjustForDurability(40_000, 0, 0));
    }
}
