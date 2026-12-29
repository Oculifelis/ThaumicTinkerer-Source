package com.thaumaturgictinkerer;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * Datapack tables behind the phase 2+ devices; every value the original hard-coded lives here instead. The fire,
 * crop and soul tables are synced so the optional JEI plugin can show them on a server too.
 */
public final class TTDataMaps {
    /** Imbued fires: for a block, what each fire (by aspect name, e.g. "ignis") turns it into. */
    public static final DataMapType<Block, Map<String, Block>> FIRE_TRANSMUTATION = DataMapType.builder(
            ThaumaturgicTinkerer.id("fire_transmutation"), Registries.BLOCK,
            Codec.unboundedMap(Codec.STRING, BuiltInRegistries.BLOCK.byNameCodec()))
            .synced(Codec.unboundedMap(Codec.STRING, BuiltInRegistries.BLOCK.byNameCodec()), false).build();

    /** Tool Repairer: durability restored by one essentia of an aspect (instrumentum 8, fabrico 5, ordo 3). */
    public static final DataMapType<IAspect, Integer> REPAIR_VALUE = DataMapType.builder(
            ThaumaturgicTinkerer.id("repair_value"), IAspect.REGISTRY_KEY, ExtraCodecs.POSITIVE_INT).synced(ExtraCodecs.POSITIVE_INT, false).build();

    private static final Codec<ResourceKey<IAspect>> ENCHANTER_ASPECT = Codec.STRING.comapFlatMap(name -> {
        var id = ResourceLocation.tryParse(name.contains(":") ? name : "thaumaturge:" + name);
        return id == null || id.getPath().isEmpty() ? DataResult.error(() -> "Invalid aspect ID: " + name)
                : DataResult.success(ResourceKey.create(IAspect.REGISTRY_KEY, id));
    }, key -> key.location().toString());

    /** Osmotic Enchanter: level-1 vis cost by aspect ID; bare names use the thaumaturge namespace. */
    public static final DataMapType<net.minecraft.world.item.enchantment.Enchantment, Map<ResourceKey<IAspect>, Integer>> ENCHANTER_COST = DataMapType.builder(
            ThaumaturgicTinkerer.id("enchanter_cost"), Registries.ENCHANTMENT,
            Codec.unboundedMap(ENCHANTER_ASPECT, ExtraCodecs.POSITIVE_INT)).build();

    /** Necromancy: the three soul aspects (TT names) a creature drops and is summoned from. */
    public static final DataMapType<net.minecraft.world.entity.EntityType<?>, java.util.List<String>> MOB_ASPECTS = DataMapType.builder(
            ThaumaturgicTinkerer.id("mob_aspects"), Registries.ENTITY_TYPE, Codec.STRING.listOf())
            .synced(Codec.STRING.listOf(), false).build();

    /**
     * Infused crops: what a fully grown crop of an aspect yields, one weighted pick per harvest. Item and count, not an
     * ItemStack: data maps load before item components are bound, so stacks cannot be decoded here. A
     * {@code crystal_aspect} makes the pick a Thaumaturge vis crystal of that aspect instead of {@code item}.
     */
    public record CropLoot(net.minecraft.world.item.Item item, int count, int weight, java.util.Optional<ResourceLocation> crystalAspect) {
        public static final Codec<CropLoot> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.create(i -> i.group(
                net.minecraft.core.registries.BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(CropLoot::item),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(CropLoot::count),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("weight", 1).forGetter(CropLoot::weight),
                ResourceLocation.CODEC.optionalFieldOf("crystal_aspect").forGetter(CropLoot::crystalAspect)).apply(i, CropLoot::new));

        public net.minecraft.world.item.ItemStack stack(net.minecraft.world.level.Level level) {
            if (crystalAspect.isPresent()) {
                return com.thaumaturgictinkerer.crops.CropGenes.aspect(level, crystalAspect.get())
                        .map(a -> com.leclowndu93150.thaumaturge.api.essentia.EssentiaCrystalAccess.create(a, count))
                        .orElse(net.minecraft.world.item.ItemStack.EMPTY);
            }
            return new net.minecraft.world.item.ItemStack(item, count);
        }

        public static net.minecraft.world.item.ItemStack pick(java.util.List<CropLoot> loot, net.minecraft.world.level.Level level,
                                                              net.minecraft.util.RandomSource random) {
            long total = loot.stream().mapToLong(CropLoot::weight).sum();
            if (total == 0) {
                return net.minecraft.world.item.ItemStack.EMPTY;
            }
            java.util.random.RandomGenerator generator = random::nextLong;
            long roll = total <= Integer.MAX_VALUE ? random.nextInt((int) total) : generator.nextLong(total);
            for (CropLoot entry : loot) {
                if (roll < entry.weight()) {
                    return entry.stack(level);
                }
                roll -= entry.weight();
            }
            return net.minecraft.world.item.ItemStack.EMPTY;
        }
    }

    public static final DataMapType<IAspect, java.util.List<CropLoot>> CROP_LOOT = DataMapType.builder(
            ThaumaturgicTinkerer.id("crop_loot"), IAspect.REGISTRY_KEY, CropLoot.CODEC.listOf())
            .synced(CropLoot.CODEC.listOf(), false).build();

    /**
     * Kamitesque gaze: sneak-using a Thaumometer with this item in the inventory withers the creature looked at. Sets
     * the hotbar wand vis it costs (centivis), the reach in blocks, and the Wither effect's ticks and amplifier. An item
     * with no entry gives no gaze.
     */
    public record Gaze(Map<net.minecraft.resources.ResourceKey<IAspect>, Integer> cost, double range, int ticks, int amplifier) {
        public static final Codec<Gaze> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.create(i -> i.group(
                Codec.unboundedMap(net.minecraft.resources.ResourceKey.codec(IAspect.REGISTRY_KEY), Codec.intRange(0, 1000000))
                        .fieldOf("cost").forGetter(Gaze::cost),
                Codec.doubleRange(1, 64).fieldOf("range").forGetter(Gaze::range),
                Codec.intRange(1, 72000).fieldOf("ticks").forGetter(Gaze::ticks),
                Codec.intRange(0, 9).fieldOf("amplifier").forGetter(Gaze::amplifier)).apply(i, Gaze::new));
    }

    public static final DataMapType<net.minecraft.world.item.Item, Gaze> GAZE = DataMapType.builder(
            ThaumaturgicTinkerer.id("gaze"), Registries.ITEM, Gaze.CODEC).synced(Gaze.CODEC, false).build();

    private TTDataMaps() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterDataMapTypesEvent e) -> {
            e.register(FIRE_TRANSMUTATION);
            e.register(REPAIR_VALUE);
            e.register(ENCHANTER_COST);
            e.register(MOB_ASPECTS);
            e.register(CROP_LOOT);
            e.register(GAZE);
        });
    }
}
