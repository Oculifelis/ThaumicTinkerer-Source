package com.thaumaturgictinkerer.spell;

import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.part.SpellPartKind;
import com.mojang.serialization.MapCodec;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import com.thaumaturgictinkerer.device.BlockMover;
import java.util.List;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Thaumic Tinkerer's foci (and the three KAMI foci) as Thaumaturge spell effects. Each TC4 focus was one fixed spell;
 * here each is an effect part, gated on the focus's research, that the player can also combine with other parts in
 * the focal manipulator. The old recipes craft a Thaumaturge focus with the classic spell already inscribed
 * ({@code origin -> effect}, so it needs no other research). Every number is a field of the behaviour JSON in
 * {@code data/thaumictinkerer/thaumaturge/spell_part/} (old namespace kept, see LegacyIds).
 *
 * <p>Placed straight under the origin, an effect gets the caster as its target and the look as its direction, and
 * does what the TC4 focus did (smelt or lift the block looked at, heal the creature looked at, and so on). Behind a
 * delivery it acts on whatever the delivery reached.
 */
public final class TTSpellBehaviors {
    public static final DeferredRegister<SpellBehaviorType<?>> BEHAVIORS = DeferredRegister.create(SpellBehaviorType.REGISTRY_KEY,
            ThaumaturgicTinkerer.MODID);
    /** The KAMI foci; registered only with the kami switch on. */
    public static final DeferredRegister<SpellBehaviorType<?>> KAMI_BEHAVIORS = DeferredRegister.create(SpellBehaviorType.REGISTRY_KEY,
            ThaumaturgicTinkerer.MODID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES,
            ThaumaturgicTinkerer.MODID);

    /** Smelts a block where it stands (Fiery Smelting). */
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<SmeltEffect>> SMELT = effect("smelt", SmeltEffect.CODEC);
    /** Flings the target along the cast direction and forgives its fall (Updraft). */
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<FlingEffect>> FLING = effect("fling", FlingEffect.CODEC);
    /** Lifts a block with its contents, or sets the lifted one down (Dislocation). */
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<DislocateEffect>> DISLOCATE = effect("dislocate",
            DislocateEffect.CODEC);
    /** Draws items and experience around a point to the caster (Telekinesis). */
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<TelekinesisEffect>> TELEKINESIS = effect("telekinesis",
            TelekinesisEffect.CODEC);
    /** Turns projectiles away from a point (Deflection). */
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<DeflectEffect>> DEFLECT = effect("deflect", DeflectEffect.CODEC);
    /** Heals the creature hit or looked at, else the caster (Healing). */
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<MendEffect>> MEND = effect("mend", MendEffect.CODEC);
    /** Opens the caster's ender chest (Ender Chest). */
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<EnderChestEffect>> ENDER_CHEST = effect("ender_chest",
            EnderChestEffect.CODEC);
    /** A rebounding ray of shadow (KAMI Shadowbeam). */
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<ShadowbeamEffect>> SHADOWBEAM = kamiEffect("shadowbeam",
            ShadowbeamEffect.CODEC);
    /** Turns the caster's experience into wand vis (KAMI Experience Drain). */
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<XpDrainEffect>> XP_DRAIN = kamiEffect("xp_drain", XpDrainEffect.CODEC);
    /** Returns the caster to the warp gate of a hotbar Sky Pearl (KAMI Recall). */
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<RecallEffect>> RECALL = kamiEffect("recall", RecallEffect.CODEC);

    /** Strips harmful effects from allies, beneficial ones from foes. */
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<DispelEffect>> DISPEL = effect("dispel", DispelEffect.CODEC);
    /** Breaks a connected vein of one block kind. */
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<VeinEffect>> VEIN = effect("vein", VeinEffect.CODEC);
    /** A floor rune that fires the rest of the spell at whoever steps on it. */
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<GlyphDelivery>> GLYPH = delivery("glyph", GlyphDelivery.CODEC);
    /** A standing point that fires the rest of the spell at creatures nearby on a beat. */
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<TotemDelivery>> TOTEM = delivery("totem", TotemDelivery.CODEC);

    /** The block a Dislocation spell is carrying for this player (at most one); saved with the player. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<List<BlockMover>>> DISLOCATED = ATTACHMENTS.register("dislocated",
            () -> AttachmentType.<List<BlockMover>>builder(() -> List.of()).serialize(BlockMover.CODEC.listOf().fieldOf("held").codec()).copyOnDeath().build());

    private TTSpellBehaviors() {
    }

    private static <B extends SpellBehavior> DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<B>> effect(String name, MapCodec<B> codec) {
        return BEHAVIORS.register(name, () -> new SpellBehaviorType<>(SpellPartKind.EFFECT, codec));
    }

    private static <B extends SpellBehavior> DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<B>> kamiEffect(String name, MapCodec<B> codec) {
        return KAMI_BEHAVIORS.register(name, () -> new SpellBehaviorType<>(SpellPartKind.EFFECT, codec));
    }

    private static <B extends SpellBehavior> DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<B>> delivery(String name, MapCodec<B> codec) {
        return BEHAVIORS.register(name, () -> new SpellBehaviorType<>(SpellPartKind.DELIVERY, codec));
    }

    public static void register(IEventBus bus) {
        BEHAVIORS.register(bus);
        ATTACHMENTS.register(bus);
        if (com.thaumaturgictinkerer.TTConfig.kami()) KAMI_BEHAVIORS.register(bus);
    }
}
