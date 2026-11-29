package com.thaumaturgictinkerer.kami;

import com.leclowndu93150.thaumaturge.api.items.IWarpingGear;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** Kamitesque's Reconstructed Tablet: a lore piece pieced together from eldritch curios. Carrying it costs 5 warp. */
public class GlyphTabletItem extends Item implements IWarpingGear {
    public GlyphTabletItem(Properties properties) {
        super(properties);
    }

    @Override
    public int warp(ItemStack stack, LivingEntity entity) {
        return 5;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.thaumaturgictinkerer.glyph_tablet").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
    }
}
