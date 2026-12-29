package com.thaumaturgictinkerer.summon;

import java.util.List;
import java.util.Set;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Mob essence for TT's necromancy: one of seventeen kinds (TC4 aspect names, kept because they are TT's own items),
 * in three grades. Plain essence drops from mobs killed with the Blood Sword in harvest mode; nine make a condensed
 * one; eight condensed infused around a ninth make an infused one, which a Summoning Altar uses without using up.
 */
public class MobAspectItem extends Item {
    public enum Grade { PLAIN, CONDENSED, INFUSED }

    public static final String[] KINDS = {"aqua", "humanus", "aer", "volatus", "ignis", "praecantatio", "exanimis", "corpus",
            "bestia", "venenum", "terra", "alienis", "iter", "metallum", "limus", "pannus", "messis"};

    private static final Set<String> KNOWN_KINDS = Set.of(KINDS);

    public static boolean validKinds(List<String> kinds) {
        return kinds != null && !kinds.isEmpty() && KNOWN_KINDS.containsAll(kinds);
    }

    private final String kind;
    private final Grade grade;

    public MobAspectItem(Properties properties, String kind, Grade grade) {
        super(properties);
        this.kind = kind;
        this.grade = grade;
    }

    public String kind() {
        return kind;
    }

    public Grade grade() {
        return grade;
    }

    @Override
    public net.minecraft.network.chat.Component getName(ItemStack stack) {
        String key = grade == Grade.PLAIN ? "item.thaumaturgictinkerer.soul_aspect" : "item.thaumaturgictinkerer.soul_aspect." + grade.name().toLowerCase(java.util.Locale.ROOT);
        return net.minecraft.network.chat.Component.translatable(key, net.minecraft.network.chat.Component.translatable("soul_kind.thaumaturgictinkerer." + kind));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return grade == Grade.INFUSED;
    }
}
