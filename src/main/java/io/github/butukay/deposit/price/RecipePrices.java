package io.github.butukay.deposit.price;

import io.github.butukay.deposit.DepositMod;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;

public final class RecipePrices {
    private static final long MAX_PRICE = 100_000_000;

    private RecipePrices() {}

    public static PriceTable build(MinecraftServer server) {
        TagKey<Item> excluded = TagKey.create(Registries.ITEM, new ResourceLocation(DepositMod.MOD_ID, "casino_excluded"));
        var registry = BuiltInRegistries.ITEM;
        int size = registry.size();
        long[] initial = new long[size];
        long[] fallback = new long[size];
        BitSet fixed = new BitSet(size);
        BitSet eligible = new BitSet(size);
        var enabled = server.getWorldData().enabledFeatures();

        for (Item item : registry) {
            int id = registry.getId(item);
            ResourceLocation key = registry.getKey(item);
            if (item == Items.AIR) continue;
            Rarity rarity = item.getRarity(new ItemStack(item));
            fallback[id] = 100L * switch (rarity) {
                case COMMON -> 4;
                case UNCOMMON -> 40;
                case RARE -> 400;
                case EPIC -> 4000;
            };
            if ("minecraft".equals(key.getNamespace())) {
                initial[id] = 100L * switch (key.getPath()) {
                    case "cobblestone" -> 1;
                    case "raw_iron", "iron_ore", "deepslate_iron_ore", "iron_ingot" -> 40;
                    case "raw_gold", "gold_ore", "deepslate_gold_ore" -> 60;
                    case "diamond" -> 400;
                    case "ancient_debris" -> 1200;
                    default -> 0;
                };
                if (initial[id] > 0) fixed.set(id);
            }
            if (!(item instanceof SpawnEggItem) && item.isEnabled(enabled)
                    && !item.builtInRegistryHolder().is(excluded)
                    && !("minecraft".equals(key.getNamespace()) && key.getPath().endsWith("_map"))
                    && !(DepositMod.MOD_ID.equals(key.getNamespace())
                        && (key.getPath().equals("upgrader") || key.getPath().equals("chicken")))) {
                eligible.set(id);
            }
        }

        RegistryAccess access = server.registryAccess();
        List<Cost> recipes = new ArrayList<>();
        for (Recipe<?> recipe : server.getRecipeManager().getRecipes()) {
            normalize(recipe, access, recipes);
        }
        return new PriceTable(solve(initial, fallback, fixed, recipes), eligible);
    }

    static long[] solve(long[] initial, long[] fallback, BitSet fixed, List<Cost> recipes) {
        BitSet crafted = new BitSet(initial.length);
        for (Cost recipe : recipes) crafted.set(recipe.output);
        for (int id = 0; id < initial.length; id++) {
            if (!crafted.get(id) && initial[id] == 0) initial[id] = fallback[id];
        }
        long[] prices = relax(initial, fixed, recipes);
        for (int id = 0; id < prices.length; id++) {
            if (prices[id] == 0) prices[id] = fallback[id];
        }
        return relax(prices, fixed, recipes);
    }

    private static long[] relax(long[] previous, BitSet fixed, List<Cost> recipes) {
        long[] next = new long[previous.length];
        for (int pass = 0; pass < previous.length; pass++) {
            System.arraycopy(previous, 0, next, 0, previous.length);
            boolean changed = false;
            for (Cost recipe : recipes) {
                int output = recipe.output;
                if (fixed.get(output)) continue;
                long total = 0;
                for (int[] slot : recipe.slots) {
                    long minimum = Long.MAX_VALUE;
                    for (int id : slot) {
                        long price = previous[id];
                        if (price > 0 && price < minimum) minimum = price;
                    }
                    if (minimum == Long.MAX_VALUE) {
                        total = 0;
                        break;
                    }
                    total += minimum;
                }
                if (total == 0) continue;
                long candidate = Math.max(1L, Math.min(MAX_PRICE, (total + recipe.count - 1) / recipe.count));
                if (next[output] == 0 || candidate < next[output]) {
                    next[output] = candidate;
                    changed = true;
                }
            }
            if (!changed) break;
            long[] swap = previous;
            previous = next;
            next = swap;
        }
        return previous;
    }

    private static void normalize(Recipe<?> recipe, RegistryAccess access, List<Cost> recipes) {
        RecipeType<?> type = recipe.getType();
        if (type != RecipeType.CRAFTING && type != RecipeType.SMELTING && type != RecipeType.BLASTING
                && type != RecipeType.SMOKING && type != RecipeType.CAMPFIRE_COOKING
                && type != RecipeType.STONECUTTING && type != RecipeType.SMITHING) {
            return;
        }
        if (recipe.isSpecial()) return;
        ItemStack result = recipe.getResultItem(access);
        if (result.isEmpty() || result.getCount() <= 0) return;

        List<int[]> slots = new ArrayList<>();
        for (Ingredient ingredient : recipe.getIngredients()) {
            if (ingredient.isEmpty()) continue;
            int[] ids = alternatives(ingredient);
            if (ids.length == 0) return;
            slots.add(ids);
        }
        if (slots.isEmpty()) return;
        recipes.add(new Cost(Item.getId(result.getItem()), result.getCount(), slots.toArray(int[][]::new)));
    }

    private static int[] alternatives(Ingredient ingredient) {
        ItemStack[] stacks = ingredient.getItems();
        if (stacks.length == 0) return new int[0];
        return java.util.Arrays.stream(stacks)
                .filter(s -> !s.isEmpty() && s.getItem() != Items.AIR)
                .mapToInt(s -> Item.getId(s.getItem()))
                .filter(id -> id >= 0)
                .distinct()
                .toArray();
    }

    record Cost(int output, int count, int[][] slots) {}
}
