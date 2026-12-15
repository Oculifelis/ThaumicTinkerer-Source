package com.thaumaturgictinkerer.kami;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;
import net.minecraft.core.component.DataComponentType;

/**
 * Kamitesque's state, kept modern: item data components (set by infusion {@code catalyst_patch} and by use),
 * entity attachments, and a block data map. The tuning numbers live in the components, so a datapack recipe
 * can change them without code.
 */
public final class KamiData {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ThaumaturgicTinkerer.MODID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, ThaumaturgicTinkerer.MODID);

    // ---- infusion enchantments (Kamitesque KT_THOUSANDYARD / KT_SHARPEYE / KT_ALLFRONTS) ----

    /** Swinging at air hits the living thing you look at up to {@code range} blocks away. */
    public record ThousandYard(float range) {
        public static final Codec<ThousandYard> CODEC = RecordCodecBuilder.create(i -> i.group(
                ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("range", 20f).forGetter(ThousandYard::range)).apply(i, ThousandYard::new));
        public static final StreamCodec<io.netty.buffer.ByteBuf, ThousandYard> STREAM =
                ByteBufCodecs.FLOAT.map(ThousandYard::new, ThousandYard::range);
    }

    /** A hit marks the target for {@code markTicks}; swinging at air then strikes marked targets within {@code radius}. */
    public record SharpEye(float radius, int markTicks) {
        public static final Codec<SharpEye> CODEC = RecordCodecBuilder.create(i -> i.group(
                ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("radius", 5f).forGetter(SharpEye::radius),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("mark_ticks", 1200).forGetter(SharpEye::markTicks)).apply(i, SharpEye::new));
        public static final StreamCodec<io.netty.buffer.ByteBuf, SharpEye> STREAM = StreamCodec.composite(
                ByteBufCodecs.FLOAT, SharpEye::radius, ByteBufCodecs.VAR_INT, SharpEye::markTicks, SharpEye::new);
    }

    /** Every hit also strikes everything within {@code radius}; while carried, it strikes a lone hostile once per cooldown. */
    public record AllFronts(float radius, int guardCooldown) {
        public static final Codec<AllFronts> CODEC = RecordCodecBuilder.create(i -> i.group(
                ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("radius", 2f).forGetter(AllFronts::radius),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("guard_cooldown", 1200).forGetter(AllFronts::guardCooldown)).apply(i, AllFronts::new));
        public static final StreamCodec<io.netty.buffer.ByteBuf, AllFronts> STREAM = StreamCodec.composite(
                ByteBufCodecs.FLOAT, AllFronts::radius, ByteBufCodecs.VAR_INT, AllFronts::guardCooldown, AllFronts::new);
    }

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ThousandYard>> THOUSAND_YARD =
            COMPONENTS.registerComponentType("thousand_yard", b -> b.persistent(ThousandYard.CODEC).networkSynchronized(ThousandYard.STREAM));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SharpEye>> SHARP_EYE =
            COMPONENTS.registerComponentType("sharp_eye", b -> b.persistent(SharpEye.CODEC).networkSynchronized(SharpEye.STREAM));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<AllFronts>> ALL_FRONTS =
            COMPONENTS.registerComponentType("all_fronts", b -> b.persistent(AllFronts.CODEC).networkSynchronized(AllFronts.STREAM));

    // ---- Seal of Persistence ----

    /** Stamped by the Seal of Persistence: the item cannot be destroyed and only its owner may pick it up. */
    public record Persistent(UUID owner, String ownerName) {
        public static final Codec<Persistent> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("owner").forGetter(Persistent::owner),
                Codec.STRING.optionalFieldOf("owner_name", "").forGetter(Persistent::ownerName)).apply(i, Persistent::new));
        public static final StreamCodec<io.netty.buffer.ByteBuf, Persistent> STREAM = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, Persistent::owner, ByteBufCodecs.STRING_UTF8, Persistent::ownerName, Persistent::new);
    }

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Persistent>> PERSISTENT =
            COMPONENTS.registerComponentType("persistent", b -> b.persistent(Persistent.CODEC).networkSynchronized(Persistent.STREAM));

    // ---- Hoe of the Conjurer ----

    public enum HoeMode implements StringRepresentable {
        NORMAL, MUTATE, GALVANIZE, ELIMINATE;

        public static final Codec<HoeMode> CODEC = StringRepresentable.fromEnum(HoeMode::values);
        public static final StreamCodec<io.netty.buffer.ByteBuf, HoeMode> STREAM =
                ByteBufCodecs.VAR_INT.map(i -> values()[Math.floorMod(i, values().length)], HoeMode::ordinal);

        public HoeMode next() {
            return values()[(ordinal() + 1) % values().length];
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<HoeMode>> HOE_MODE =
            COMPONENTS.registerComponentType("hoe_mode", b -> b.persistent(HoeMode.CODEC).networkSynchronized(HoeMode.STREAM));

    // ---- entity attachments ----

    /** A creature struck by the Voidbanisher claw: frozen and sinking; {@code sunk} is how far it has gone down. */
    public record Banished(float sunk) {
        public static final MapCodec<Banished> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.FLOAT.fieldOf("sunk").forGetter(Banished::sunk)).apply(i, Banished::new));
    }

    /** Present only on banished creatures ({@code hasData}); saved with the entity. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Banished>> BANISHED = ATTACHMENTS.register("banished",
            () -> AttachmentType.builder(() -> new Banished(0)).serialize(Banished.CODEC.codec()).build());

    /** The thrown axe remains recoverable across player saves and respawns. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<AxeFlight>> AXE_FLIGHT =
            ATTACHMENTS.register("axe_flight", () -> AttachmentType.builder(() -> AxeFlight.EMPTY)
                    .serialize(AxeFlight.CODEC.codec()).copyOnDeath().build());

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<com.thaumaturgictinkerer.spell.Expedition>> EXPEDITION =
            ATTACHMENTS.register("expedition", () -> AttachmentType.builder(() -> com.thaumaturgictinkerer.spell.Expedition.EMPTY)
                    .serialize(com.thaumaturgictinkerer.spell.Expedition.CODEC.codec()).build());

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<GatePassage>> GATE_PASSAGE =
            ATTACHMENTS.register("gate_passage", () -> AttachmentType.builder(() -> GatePassage.EMPTY)
                    .serialize(GatePassage.CODEC.codec()).build());

    /** Game time until which a creature carries a Sharp Eye mark (0 = unmarked); not saved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> SHARP_EYE_MARK = ATTACHMENTS.register("sharp_eye_mark",
            () -> AttachmentType.builder(() -> 0L).build());

    // ---- data map: Galvanize drops for the Hoe of the Conjurer ----

    /** Breaking the block in Galvanize mode replaces its drops with {@code min..max} of {@code item}, with {@code chance}. */
    public record Galvanize(Item item, float chance, int min, int max) {
        public static final Codec<Galvanize> CODEC = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(Galvanize::item),
                Codec.floatRange(0, 1).fieldOf("chance").forGetter(Galvanize::chance),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("min", 1).forGetter(Galvanize::min),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("max", 1).forGetter(Galvanize::max)).apply(i, Galvanize::new));
    }

    public static final DataMapType<net.minecraft.world.level.block.Block, Galvanize> GALVANIZE =
            DataMapType.builder(ThaumaturgicTinkerer.id("galvanize"), Registries.BLOCK, Galvanize.CODEC).build();

    private KamiData() {
    }

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
        ATTACHMENTS.register(bus);
        bus.addListener((RegisterDataMapTypesEvent e) -> e.register(GALVANIZE));
    }
}
