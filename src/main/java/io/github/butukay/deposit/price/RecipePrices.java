package io.github.butukay.deposit.price;

import io.github.butukay.deposit.DepositMod;
import io.github.butukay.deposit.config.DodepConfig;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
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

        Map<ResourceLocation, Long> overrides = DodepConfig.valueOverrideCents();
        Map<ResourceLocation, Double> multipliers = DodepConfig.valueMultipliers();
        Set<ResourceLocation> blacklist = DodepConfig.blacklist();
        double globalMult = DodepConfig.globalMultiplier();

        for (Item item : registry) {
            int id = registry.getId(item);
            ResourceLocation key = registry.getKey(item);
            if (item == Items.AIR) continue;
            Rarity rarity = item.getRarity(new ItemStack(item));
            // Slightly boosted base COMMON ($6) so skyblock basic/junk blocks feel rewarding to gamble up
            fallback[id] = 100L * switch (rarity) {
                case COMMON -> 6;
                case UNCOMMON -> 60;
                case RARE -> 400;
                case EPIC -> 4000;
            };
            if ("minecraft".equals(key.getNamespace())) {
                long anchorDollars = vanillaAnchorDollars(key.getPath());
                if (anchorDollars > 0) {
                    initial[id] = 100L * anchorDollars;
                    fixed.set(id);
                }
            }
            Long override = overrides.get(key);
            if (override != null && override > 0) {
                initial[id] = Math.min(MAX_PRICE, override);
                fixed.set(id);
            }
            if (!(item instanceof SpawnEggItem) && item.isEnabled(enabled)
                    && !item.builtInRegistryHolder().is(excluded)
                    && !blacklist.contains(key)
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
        long[] solved = solve(initial, fallback, fixed, recipes);
        if (globalMult != 1.0 || !multipliers.isEmpty()) {
            for (Item item : registry) {
                int id = registry.getId(item);
                if (id < 0 || id >= solved.length || solved[id] <= 0) continue;
                double m = globalMult * multipliers.getOrDefault(registry.getKey(item), 1.0);
                if (m != 1.0) {
                    solved[id] = Math.max(1L, Math.min(MAX_PRICE, Math.round(solved[id] * m)));
                }
            }
        }
        return new PriceTable(solved, eligible);
    }

    /**
     * Vanilla base prices in dollars.
     * Includes boosted junk/basic blocks for skyblock progression and restores 1.21+ rarities
     * for endgame items that were still COMMON/UNCOMMON in 1.20.1 (elytra, nether_star, trident, totem, etc.).
     */
    static long vanillaAnchorDollars(String path) {
        return switch (path) {
            // Basic / skyblock building & junk blocks (slightly elevated over raw $1)
            case "cobblestone" -> 2;
            case "cobbled_deepslate", "netherrack", "basalt", "blackstone", "tuff", "calcite", "dripstone_block" -> 4;
            case "dirt", "coarse_dirt", "rooted_dirt", "sand", "red_sand", "gravel", "clay_ball", "moss_block" -> 6;

            // Core ores & raw materials
            case "coal", "coal_ore", "deepslate_coal_ore" -> 12;
            case "raw_copper", "copper_ore", "deepslate_copper_ore", "copper_ingot",
                 "redstone", "redstone_ore", "deepslate_redstone_ore",
                 "lapis_lazuli", "lapis_ore", "deepslate_lapis_ore",
                 "quartz", "nether_quartz_ore", "amethyst_shard" -> 15;
            case "raw_iron", "iron_ore", "deepslate_iron_ore", "iron_ingot" -> 40;
            case "raw_gold", "gold_ore", "deepslate_gold_ore", "gold_ingot" -> 60;
            case "emerald", "emerald_ore", "deepslate_emerald_ore" -> 80;
            case "diamond", "diamond_ore", "deepslate_diamond_ore" -> 400;
            case "ancient_debris" -> 1200;

            // Mid/late-game mob drops & rare items (fixing 1.20.1 pre-1.20.5 Rarity values)
            case "ender_pearl", "phantom_membrane" -> 40;
            case "blaze_rod", "scute" -> 80;
            case "ghast_tear", "disc_fragment_5" -> 100;
            case "nautilus_shell" -> 120;
            case "shulker_shell", "echo_shard", "sniffer_egg" -> 400;
            case "wither_skeleton_skull" -> 600;
            case "totem_of_undying", "heart_of_the_sea" -> 800;
            case "trident", "netherite_upgrade_smithing_template" -> 1200;
            case "elytra", "nether_star", "dragon_head", "dragon_egg", "enchanted_golden_apple" -> 4000;
            default -> 0;
        };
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
