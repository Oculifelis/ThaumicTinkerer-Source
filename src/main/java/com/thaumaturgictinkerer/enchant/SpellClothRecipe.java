package com.thaumaturgictinkerer.enchant;

import com.mojang.serialization.MapCodec;
import com.thaumaturgictinkerer.TTKRegistry;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;

/** Spell Cloth plus one enchanted item: the item comes back bare, the cloth stays in the grid one use worse. */
public class SpellClothRecipe extends CustomRecipe {
    public static final SpellClothRecipe INSTANCE = new SpellClothRecipe();

    public SpellClothRecipe() {
        super(net.minecraft.world.item.crafting.CraftingBookCategory.MISC);
    }
    public static final MapCodec<SpellClothRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, SpellClothRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);
    public static final RecipeSerializer<SpellClothRecipe> SERIALIZER = new RecipeSerializer<>() {
        @Override
        public MapCodec<SpellClothRecipe> codec() {
            return MAP_CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, SpellClothRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    };

    private static ItemStack enchanted(CraftingInput input) {
        if (input.ingredientCount() != 2) {
            return ItemStack.EMPTY;
        }
        ItemStack found = ItemStack.EMPTY;
        boolean cloth = false;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.is(TTKRegistry.SPELL_CLOTH.get())) {
                cloth = true;
            } else if (!stack.isEmpty() && stack.isEnchanted()) {
                found = stack;
            }
        }
        return cloth ? found : ItemStack.EMPTY;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !enchanted(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, net.minecraft.core.HolderLookup.Provider registries) {
        ItemStack out = enchanted(input).copyWithCount(1);
        out.set(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        return out;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> left = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.is(TTKRegistry.SPELL_CLOTH.get()) && stack.getDamageValue() + 1 < stack.getMaxDamage()) {
                ItemStack worn = stack.copyWithCount(1);
                worn.setDamageValue(stack.getDamageValue() + 1);
                left.set(i, worn);
            }
        }
        return left;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<SpellClothRecipe> getSerializer() {
        return SERIALIZER;
    }
}
