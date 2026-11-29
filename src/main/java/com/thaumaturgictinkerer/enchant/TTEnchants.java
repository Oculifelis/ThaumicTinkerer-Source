package com.thaumaturgictinkerer.enchant;

import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * Thaumic Tinkerer's fourteen enchantments. Their definitions (what they go on, max level, what they clash with) are
 * datapack JSON under data/thaumaturgictinkerer/enchantment; they are kept off the enchanting table, villagers and loot
 * by tags, so only the Osmotic Enchanter gives them. What they do is in {@link TTEnchantEvents}.
 */
public final class TTEnchants {
    public static final ResourceKey<Enchantment> ASCENT_BOOST = key("ascent_boost");
    public static final ResourceKey<Enchantment> SLOW_FALL = key("slow_fall");
    public static final ResourceKey<Enchantment> FLAMING_TOUCH = key("flaming_touch");
    public static final ResourceKey<Enchantment> DISINTEGRATE = key("disintegrate");
    public static final ResourceKey<Enchantment> QUICK_DRAW = key("quick_draw");
    public static final ResourceKey<Enchantment> VAMPIRISM = key("vampirism");
    public static final ResourceKey<Enchantment> DISPERSED_STRIKE = key("dispersed_strike");
    public static final ResourceKey<Enchantment> FINAL_STRIKE = key("final_strike");
    public static final ResourceKey<Enchantment> FOCUSED_STRIKE = key("focused_strike");
    public static final ResourceKey<Enchantment> POUNCE = key("pounce");
    public static final ResourceKey<Enchantment> TUNNEL = key("tunnel");
    public static final ResourceKey<Enchantment> SHOCKWAVE = key("shockwave");
    public static final ResourceKey<Enchantment> SHATTER = key("shatter");
    public static final ResourceKey<Enchantment> VALIANCE = key("valiance");

    private static ResourceKey<Enchantment> key(String name) {
        return ResourceKey.create(Registries.ENCHANTMENT, ThaumaturgicTinkerer.legacyId(name));
    }

    /** Level on one stack. */
    public static int level(LivingEntity holder, ResourceKey<Enchantment> key, ItemStack stack) {
        return holder.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(key)
                .map(h -> EnchantmentHelper.getItemEnchantmentLevel(h, stack)).orElse(0);
    }

    /** Highest level across the slots the enchantment works in (armour pieces, held item). */
    public static int level(LivingEntity holder, ResourceKey<Enchantment> key) {
        return holder.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(key)
                .map(h -> EnchantmentHelper.getEnchantmentLevel(h, holder)).orElse(0);
    }

    private TTEnchants() {
    }
}
