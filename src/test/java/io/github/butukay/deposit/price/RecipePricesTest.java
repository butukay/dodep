package io.github.butukay.deposit.price;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class RecipePricesTest {
    @Test
    void anchorsBoostSkyblockBasicsAndRestoreEndgameRarities() {
        assertEquals(2, RecipePrices.vanillaAnchorDollars("cobblestone"));
        assertEquals(6, RecipePrices.vanillaAnchorDollars("dirt"));
        assertEquals(40, RecipePrices.vanillaAnchorDollars("iron_ingot"));
        assertEquals(400, RecipePrices.vanillaAnchorDollars("diamond"));
        assertEquals(800, RecipePrices.vanillaAnchorDollars("totem_of_undying"));
        assertEquals(1200, RecipePrices.vanillaAnchorDollars("trident"));
        assertEquals(4000, RecipePrices.vanillaAnchorDollars("elytra"));
        assertEquals(4000, RecipePrices.vanillaAnchorDollars("nether_star"));
        assertTrue(RecipePrices.vanillaAnchorDollars("elytra") > RecipePrices.vanillaAnchorDollars("diamond"));
    }

    @Test
    void picksCheapestTagAndRecipeAndDoesNotUndercutFixedIngredients() {
        List<RecipePrices.Cost> recipes = new ArrayList<>(List.of(
                cost(0, 9, new int[]{1}),               // block back to fixed diamonds
                cost(1, 1, new int[]{0}, new int[]{0}), // diamond block (simplified)
                cost(3, 4, new int[]{0, 2}),            // cheap tag member
                cost(3, 2, new int[]{0}),               // more expensive alternative recipe
                cost(4, 3, new int[]{2}, new int[]{3}), // round up
                cost(5, 1, new int[]{6}),
                cost(6, 1, new int[]{5})                // unresolved inverse recipes
        ));
        long[] fixedPrices = {40_000, 0, 100, 0, 0, 0, 0};
        long[] rarity = {400, 400, 400, 400, 400, 40_000, 4000};
        BitSet fixed = BitSet.valueOf(new long[]{0b101});
        long[] expected = {40_000, 80_000, 100, 25, 42, 4000, 4000};
        assertArrayEquals(expected, RecipePrices.solve(fixedPrices.clone(), rarity, fixed, recipes));
        Collections.reverse(recipes);
        assertArrayEquals(expected, RecipePrices.solve(fixedPrices.clone(), rarity, fixed, recipes));
    }

    private static RecipePrices.Cost cost(int output, int count, int[]... slots) {
        return new RecipePrices.Cost(output, count, slots);
    }
}
