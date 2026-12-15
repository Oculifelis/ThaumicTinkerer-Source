package com.thaumaturgictinkerer.golem;

import com.leclowndu93150.thaumaturge.api.golems.parts.GolemMaterial;
import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import com.leclowndu93150.thaumaturge.registry.TTGolemTraits;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * The Ichor golem material and its three switchable roles. Base stats and traits come from the material and are the
 * same in every mode; the mode lives on the golem as a saved, synced attachment. Every number a mode uses is read from
 * the {@code thaumaturgictinkerer:ichor_golem} data map on the golem material registry, so datapacks can retune it.
 */
public final class IchorGolems {
    private IchorGolems() {
    }

    public enum Mode {
        PARAGON, CHAMPION, SOVEREIGN;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        public Component title() {
            return Component.translatable("golem.mode.thaumaturgictinkerer." + key());
        }

        public Mode next() {
            return values()[(ordinal() + 1) % values().length];
        }

        public static Mode of(int i) {
            return i >= 0 && i < values().length ? values()[i] : PARAGON;
        }
    }

    public record Paragon(double workSpeed, double sideReach) {
        static final Paragon DEFAULT = new Paragon(2.0, 6.0);
        static final Codec<Paragon> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.doubleRange(1.0, 8.0).optionalFieldOf("work_speed", DEFAULT.workSpeed).forGetter(Paragon::workSpeed),
                Codec.doubleRange(0.0, 32.0).optionalFieldOf("second_seal_reach", DEFAULT.sideReach).forGetter(Paragon::sideReach)
        ).apply(i, Paragon::new));
    }

    public record Champion(double damage, double cleaveRange, double cleaveArc, double cleaveShare, double guardRadius,
                           double regen, int regenDelay) {
        static final Champion DEFAULT = new Champion(10.0, 3.0, 120.0, 1.0, 16.0, 2.0, 100);
        static final Codec<Champion> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.doubleRange(0.0, 1000.0).optionalFieldOf("damage", DEFAULT.damage).forGetter(Champion::damage),
                Codec.doubleRange(0.0, 16.0).optionalFieldOf("cleave_range", DEFAULT.cleaveRange).forGetter(Champion::cleaveRange),
                Codec.doubleRange(0.0, 360.0).optionalFieldOf("cleave_arc_degrees", DEFAULT.cleaveArc).forGetter(Champion::cleaveArc),
                Codec.doubleRange(0.0, 4.0).optionalFieldOf("cleave_share", DEFAULT.cleaveShare).forGetter(Champion::cleaveShare),
                Codec.doubleRange(1.0, 64.0).optionalFieldOf("guard_radius", DEFAULT.guardRadius).forGetter(Champion::guardRadius),
                Codec.doubleRange(0.0, 100.0).optionalFieldOf("regen_per_second", DEFAULT.regen).forGetter(Champion::regen),
                Codec.intRange(0, 72000).optionalFieldOf("regen_delay_ticks", DEFAULT.regenDelay).forGetter(Champion::regenDelay)
        ).apply(i, Champion::new));
    }

    public record Sovereign(double radius, double workBonus, double heal) {
        static final Sovereign DEFAULT = new Sovereign(16.0, 0.5, 1.0);
        static final Codec<Sovereign> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.doubleRange(1.0, 64.0).optionalFieldOf("radius", DEFAULT.radius).forGetter(Sovereign::radius),
                Codec.doubleRange(0.0, 8.0).optionalFieldOf("work_bonus", DEFAULT.workBonus).forGetter(Sovereign::workBonus),
                Codec.doubleRange(0.0, 100.0).optionalFieldOf("heal_per_second", DEFAULT.heal).forGetter(Sovereign::heal)
        ).apply(i, Sovereign::new));
    }

    public record Tuning(Paragon paragon, Champion champion, Sovereign sovereign) {
        public static final Tuning DEFAULT = new Tuning(Paragon.DEFAULT, Champion.DEFAULT, Sovereign.DEFAULT);
        public static final Codec<Tuning> CODEC = RecordCodecBuilder.create(i -> i.group(
                Paragon.CODEC.optionalFieldOf("paragon", Paragon.DEFAULT).forGetter(Tuning::paragon),
                Champion.CODEC.optionalFieldOf("champion", Champion.DEFAULT).forGetter(Tuning::champion),
                Sovereign.CODEC.optionalFieldOf("sovereign", Sovereign.DEFAULT).forGetter(Tuning::sovereign)
        ).apply(i, Tuning::new));
    }

    public static final DeferredRegister<GolemMaterial> MATERIALS = DeferredRegister.create(GolemMaterial.REGISTRY_KEY, ThaumaturgicTinkerer.MODID);
    public static final DeferredHolder<GolemMaterial, GolemMaterial> ICHOR = MATERIALS.register("ichor", () -> new GolemMaterial(
            List.of(ThaumaturgicTinkerer.id("golem_ichor")), ThaumaturgicTinkerer.id("textures/block/golem_ichor.png"), 0xF2C14A,
            50, 20, 10, () -> new ItemStack(TTKRegistry.ICHORIUM_INGOT.get()), () -> new ItemStack(TTItems.MECHANISM_COMPLEX.get()),
            List.of(TTGolemTraits.FIREPROOF, TTGolemTraits.BLASTPROOF, TTGolemTraits.REPAIR)));

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, ThaumaturgicTinkerer.MODID);
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> MODE = ATTACHMENTS.register("golem_mode",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT.fieldOf("mode")).sync(ByteBufCodecs.VAR_INT).build());
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ItemStack>> PACK = ATTACHMENTS.register("golem_pack",
            () -> AttachmentType.builder(() -> ItemStack.EMPTY).serialize(ItemStack.OPTIONAL_CODEC.fieldOf("pack"), s -> !s.isEmpty()).build());

    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ThaumaturgicTinkerer.MODID);
    /** The mode a picked-up Ichor golem had, kept on the golem item so placing it again restores it. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ITEM_MODE =
            COMPONENTS.registerComponentType("golem_mode", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DataMapType<GolemMaterial, Tuning> TUNING = DataMapType.builder(
            ThaumaturgicTinkerer.id("ichor_golem"), GolemMaterial.REGISTRY_KEY, Tuning.CODEC).build();

    /** Damage the Champion turns aside: arrows and other projectiles, and spells. */
    public static final TagKey<DamageType> CHAMPION_BLOCKS = TagKey.create(Registries.DAMAGE_TYPE, ThaumaturgicTinkerer.id("champion_blocks"));

    public static void register(IEventBus modBus) {
        MATERIALS.register(modBus);
        ATTACHMENTS.register(modBus);
        COMPONENTS.register(modBus);
        modBus.addListener((RegisterDataMapTypesEvent e) -> e.register(TUNING));
        IchorGolemEvents.register();
        IchorGolemSelfTest.register();
    }

    public static boolean isIchor(EntityThaumaturgeGolem golem) {
        if (!com.thaumaturgictinkerer.TTConfig.kami()) return false;
        try {
            return golem.properties() != null && golem.properties().material() == ICHOR.get();
        } catch (RuntimeException e) {
            return false;
        }
    }

    public static Mode mode(EntityThaumaturgeGolem golem) {
        return Mode.of(golem.getData(MODE));
    }

    public static void setMode(EntityThaumaturgeGolem golem, Mode mode) {
        golem.setData(MODE, mode.ordinal());
    }

    /** The golem's name with its mode added, or null when it is not an Ichor golem. */
    public static Component withMode(EntityThaumaturgeGolem golem, Component base) {
        if (base == null || !isIchor(golem)) {
            return null;
        }
        try {
            return Component.translatable("golem.mode.thaumaturgictinkerer.name", base, mode(golem).title());
        } catch (RuntimeException e) {
            return null;
        }
    }

    public static Tuning tuning() {
        Tuning t = ICHOR.getData(TUNING);
        return t == null ? Tuning.DEFAULT : t;
    }

    public static Identifier id(String path) {
        return ThaumaturgicTinkerer.id(path);
    }
}
