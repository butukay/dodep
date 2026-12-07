package io.github.butukay.deposit.config;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;

public final class DodepConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.DoubleValue GLOBAL_VALUE_MULTIPLIER;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> VALUE_OVERRIDES;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> VALUE_MULTIPLIERS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> BLACKLIST;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.comment("Dodep casino pricing and blacklist settings (inspired by Upgrader Items)");
        b.push("pricing");

        GLOBAL_VALUE_MULTIPLIER = b
                .comment("Global multiplier applied to all item values (e.g. 1.0 = default, 1.5 = +50%).")
                .defineInRange("globalValueMultiplier", 1.0, 0.01, 1000.0);

        VALUE_OVERRIDES = b
                .comment(
                        "Manual fixed item prices in dollars (applied before recipe graph propagation).",
                        "Format: \"namespace:item_id=price\", e.g. \"minecraft:cobblestone=3\" or \"minecraft:dirt=8\".")
                .defineListAllowEmpty(
                        "valueOverrides",
                        Collections::emptyList,
                        DodepConfig::isValidPair);

        VALUE_MULTIPLIERS = b
                .comment(
                        "Per-item final price multipliers applied after recipe calculation.",
                        "Format: \"namespace:item_id=multiplier\", e.g. \"minecraft:diamond=1.5\".")
                .defineListAllowEmpty(
                        "valueMultipliers",
                        Collections::emptyList,
                        DodepConfig::isValidPair);

        BLACKLIST = b
                .comment(
                        "Items forbidden from all casino games (Upgrader, Slot Machine, Mission Uncrossable).",
                        "Format: \"namespace:item_id\", e.g. \"minecraft:bedrock\".")
                .defineListAllowEmpty(
                        "blacklist",
                        Collections::emptyList,
                        DodepConfig::isValidId);

        b.pop();
        SPEC = b.build();
    }

    private DodepConfig() {}

    private static boolean isValidId(Object raw) {
        return raw instanceof String s && ResourceLocation.tryParse(s.trim()) != null;
    }

    private static boolean isValidPair(Object raw) {
        if (!(raw instanceof String s)) return false;
        int eq = s.indexOf('=');
        if (eq <= 0 || eq >= s.length() - 1) return false;
        if (ResourceLocation.tryParse(s.substring(0, eq).trim()) == null) return false;
        try {
            double v = Double.parseDouble(s.substring(eq + 1).trim());
            return Double.isFinite(v) && v > 0;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }

    public static double globalMultiplier() {
        return SPEC.isLoaded() ? GLOBAL_VALUE_MULTIPLIER.get() : 1.0;
    }

    public static Map<ResourceLocation, Long> valueOverrideCents() {
        if (!SPEC.isLoaded()) return Map.of();
        Map<ResourceLocation, Long> out = new HashMap<>();
        for (String entry : VALUE_OVERRIDES.get()) {
            int eq = entry.indexOf('=');
            if (eq <= 0 || eq >= entry.length() - 1) continue;
            ResourceLocation id = ResourceLocation.tryParse(entry.substring(0, eq).trim());
            if (id == null) continue;
            try {
                double dollars = Double.parseDouble(entry.substring(eq + 1).trim());
                if (Double.isFinite(dollars) && dollars > 0) {
                    out.put(id, Math.max(1L, Math.round(dollars * 100.0)));
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return out;
    }

    public static Map<ResourceLocation, Double> valueMultipliers() {
        if (!SPEC.isLoaded()) return Map.of();
        Map<ResourceLocation, Double> out = new HashMap<>();
        for (String entry : VALUE_MULTIPLIERS.get()) {
            int eq = entry.indexOf('=');
            if (eq <= 0 || eq >= entry.length() - 1) continue;
            ResourceLocation id = ResourceLocation.tryParse(entry.substring(0, eq).trim());
            if (id == null) continue;
            try {
                double mult = Double.parseDouble(entry.substring(eq + 1).trim());
                if (Double.isFinite(mult) && mult > 0) {
                    out.put(id, mult);
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return out;
    }

    public static Set<ResourceLocation> blacklist() {
        if (!SPEC.isLoaded()) return Set.of();
        Set<ResourceLocation> out = new HashSet<>();
        for (String entry : BLACKLIST.get()) {
            ResourceLocation id = ResourceLocation.tryParse(entry.trim());
            if (id != null) out.add(id);
        }
        return out;
    }
}
