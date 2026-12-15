package com.thaumaturgictinkerer.client;

import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import java.util.List;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Item model switches: each item model's overrides pick a variant from a component value or the item's use. */
public final class ItemSwitches {
    private ItemSwitches() {
    }

    public static void register() {
        select("blood_sword", "active", "true");
        select("cleansing_talisman", "active", "true");
        select("infused_seeds", "crop_aspect", "\"thaumaturge:aer\"", "\"thaumaturge:ignis\"", "\"thaumaturge:aqua\"",
                "\"thaumaturge:terra\"", "\"thaumaturge:ordo\"", "\"thaumaturge:perditio\"");
        if (com.thaumaturgictinkerer.TTConfig.kami()) {
            select("awakened_ichorium_axe", "tool_mode", "1", "2");
            select("awakened_ichorium_pickaxe", "tool_mode", "1", "2");
            select("awakened_ichorium_shovel", "tool_mode", "1", "2");
            select("awakened_ichorium_sword", "tool_mode", "1", "2");
            select("awakened_ichorium_hoe", "hoe_mode", "\"mutate\"", "\"galvanize\"", "\"eliminate\"");
            select("block_talisman", "active", "true");
            ItemProperties.register(item("dimensional_cutter"), ThaumaturgicTinkerer.id("using"),
                    (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1f : 0f);
            DataComponentType<?> bound = component("bound_block");
            ItemProperties.register(item("placement_mirror"), ThaumaturgicTinkerer.id("has_bound_block"),
                    (stack, level, entity, seed) -> stack.has(bound) ? 1f : 0f);
        }
    }

    /** The property is 1 + the index of the case the component's value matches, or 0 for the fallback model. */
    private static void select(String itemName, String componentName, String... cases) {
        DataComponentType<?> type = component(componentName);
        List<String> values = List.of(cases);
        ItemProperties.register(item(itemName), ThaumaturgicTinkerer.id(componentName),
                (stack, level, entity, seed) -> values.indexOf(encode(stack, type)) + 1f);
    }

    private static <T> String encode(ItemStack stack, DataComponentType<T> type) {
        T value = stack.get(type);
        Codec<T> codec = type.codec();
        if (value == null || codec == null) {
            return "";
        }
        return codec.encodeStart(JsonOps.INSTANCE, value).result().map(Object::toString).orElse("");
    }

    private static Item item(String name) {
        return BuiltInRegistries.ITEM.get(ThaumaturgicTinkerer.id(name));
    }

    private static DataComponentType<?> component(String name) {
        DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(ThaumaturgicTinkerer.id(name));
        if (type == null) {
            throw new IllegalStateException("No component " + name);
        }
        return type;
    }
}
