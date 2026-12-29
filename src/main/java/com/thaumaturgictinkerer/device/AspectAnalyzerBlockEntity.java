package com.thaumaturgictinkerer.device;

import com.leclowndu93150.thaumaturge.api.aspect.AspectIndexAccess;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.thaumaturgictinkerer.TTKRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Aspect Analyzer (TT ASPECT_ANALYZER): put an item on it to read its aspects. Sneak-use with an empty hand lists
 * them; a comparator reads how many different aspects it has. (TC4 read it out to ComputerCraft.)
 */
public class AspectAnalyzerBlockEntity extends DisplayBlockEntity implements Configurable {
    public AspectAnalyzerBlockEntity(BlockPos pos, BlockState state) {
        super(TTKRegistry.ASPECT_ANALYZER_BE.get(), pos, state);
    }

    @Override
    public boolean accepts(ItemStack stack) {
        return DeviceMenu.Kind.ASPECT_ANALYZER.accepts(stack);
    }

    @Override
    public DeviceMenu.Kind menuKind() {
        return DeviceMenu.Kind.ASPECT_ANALYZER;
    }

    public AspectList aspects() {
        return held.isEmpty() ? AspectList.EMPTY : AspectIndexAccess.of(held);
    }

    @Override
    public int comparatorSignal() {
        return Math.min(15, aspects().size());
    }

    @Override
    public void setHeld(ItemStack stack) {
        super.setHeld(stack);
        if (level != null) {
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    public Component cycle() {
        AspectList list = aspects();
        if (list.isEmpty()) {
            return Component.translatable("message.thaumaturgictinkerer.aspect_analyzer.none");
        }
        MutableComponent out = Component.empty();
        for (AspectInstance a : list.sortedByAmount()) {
            String name = a.aspect().value().tag();
            if (!out.getSiblings().isEmpty()) {
                out.append(", ");
            }
            out.append(Component.literal(Character.toUpperCase(name.charAt(0)) + name.substring(1) + " " + a.amount())
                    .withColor(a.aspect().value().color()));
        }
        return out.withStyle(ChatFormatting.BOLD);
    }
}
