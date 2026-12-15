package com.thaumaturgictinkerer.crops;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;

/**
 * Infused crop genetics (TT INFUSED_POTIONS). A crop has one aspect and up to 50 points of "primal tendencies", each
 * changing one trait: aqua grows it faster, aer lets it take tendencies from its neighbours, ignis helps it breed into
 * a compound aspect, terra leaves more residue in the soil, ordo gives more harvest, perditio more seeds.
 */
public final class CropGenes {
    public static final String[] PRIMALS = {"aer", "ignis", "aqua", "terra", "ordo", "perditio"};
    public static final int MAX_TENDENCIES = 50;
    public static final int MAX_RESIDUE = 20;

    private static final Codec<Map<String, Integer>> POINTS = Codec.unboundedMap(Codec.STRING, Codec.INT);
    public static final Codec<Map<String, Integer>> TENDENCIES_CODEC = POINTS.xmap(CropGenes::normalizeGenes, CropGenes::normalizeGenes);
    public static final Codec<Map<String, Integer>> RESIDUE_CODEC = POINTS.xmap(CropGenes::normalizeResidue, CropGenes::normalizeResidue);

    static Map<String, Integer> normalizeGenes(Map<String, Integer> values) {
        return bounded(values, List.of(PRIMALS), MAX_TENDENCIES);
    }

    private static Map<String, Integer> normalizeResidue(Map<String, Integer> values) {
        return bounded(values, values.keySet(), MAX_RESIDUE);
    }

    private static Map<String, Integer> bounded(Map<String, Integer> values, Iterable<String> keys, int budget) {
        Map<String, Integer> out = new HashMap<>();
        for (String key : keys) {
            int value = Math.min(values.getOrDefault(key, 0), budget);
            if (value > 0) {
                out.put(key, value);
                budget -= value;
                if (budget == 0) {
                    break;
                }
            }
        }
        return out;
    }

    /** Which crop and seed texture an aspect uses: its own for a primal, the generic one otherwise. */
    public enum Look implements StringRepresentable {
        AER, IGNIS, AQUA, TERRA, ORDO, PERDITIO, GENERIC;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        public static Look of(ResourceLocation aspect) {
            if (aspect != null && aspect.getNamespace().equals("thaumaturge")) {
                for (Look look : values()) {
                    if (look.getSerializedName().equals(aspect.getPath())) {
                        return look;
                    }
                }
            }
            return GENERIC;
        }
    }

    private CropGenes() {
    }

    public static int get(Map<String, Integer> tendencies, String primal) {
        return tendencies.getOrDefault(primal, 0);
    }

    public static Optional<Holder.Reference<IAspect>> aspect(Level level, ResourceLocation id) {
        return level.registryAccess().lookupOrThrow(IAspect.REGISTRY_KEY).get(ResourceKey.create(IAspect.REGISTRY_KEY, id));
    }

    public static int seedColor(Level level, net.minecraft.world.item.ItemStack stack) {
        var aspect = InfusedSeedsItem.aspect(stack);
        if (level == null || Look.of(aspect) != Look.GENERIC) {
            return -1;
        }
        return aspect(level, aspect).map(h -> 0xff000000 | h.value().color()).orElse(-1);
    }

    public static boolean isPrimal(Level level, ResourceLocation id) {
        return aspect(level, id).map(h -> h.value().isPrimal()).orElse(true);
    }

    /** The compound aspect made of exactly these two, if any (TC4's ResearchManager.getCombinationResult). */
    public static Optional<ResourceLocation> combine(Level level, ResourceLocation a, ResourceLocation b) {
        Set<ResourceLocation> want = a.equals(b) ? Set.of(a) : Set.of(a, b);
        for (Holder.Reference<IAspect> holder : level.registryAccess().lookupOrThrow(IAspect.REGISTRY_KEY).listElements().toList()) {
            List<Holder<IAspect>> parts = holder.value().components();
            if (parts.size() != 2) {
                continue;
            }
            Set<ResourceLocation> have = new java.util.HashSet<>();
            parts.forEach(p -> p.unwrapKey().ifPresent(k -> have.add(k.location())));
            if (have.equals(want)) {
                return Optional.of(holder.key().location());
            }
        }
        return Optional.empty();
    }

    /** Trims a tendency or residue map back to {@code max} points by taking random points away. */
    public static Map<String, Integer> saturate(Map<String, Integer> map, int max, RandomSource random) {
        Map<String, Integer> out = new HashMap<>(map);
        out.values().removeIf(v -> v <= 0);
        int over = out.values().stream().mapToInt(Integer::intValue).sum() - max;
        while (over-- > 0 && !out.isEmpty()) {
            List<String> keys = new ArrayList<>(out.keySet());
            String key = keys.get(random.nextInt(keys.size()));
            out.merge(key, -1, Integer::sum);
            out.values().removeIf(v -> v <= 0);
        }
        return out;
    }

    public static Component aspectName(ResourceLocation id) {
        return Component.translatable("aspect." + id.getNamespace() + "." + id.getPath());
    }
}
