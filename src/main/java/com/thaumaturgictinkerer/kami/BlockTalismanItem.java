package com.thaumaturgictinkerer.kami;

import net.minecraft.world.InteractionResultHolder;
import com.thaumaturgictinkerer.TTComponents;
import com.thaumaturgictinkerer.TTCurios;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Talisman of Remedium / Block Talisman (TT ItemBlockTalisman): a bottomless bag for one kind of block. Use it on a
 * block to bind it (once), then use it to place that block, or on a chest to empty it there. Sneak-use toggles it;
 * while on, it soaks up every stack of its block in your inventory except one, which it keeps full.
 */
public class BlockTalismanItem extends Item {
    public BlockTalismanItem(Properties properties) {
        super(properties);
    }

    public static Block bound(ItemStack stack) {
        return stack.get(KamiGear.BOUND_BLOCK.get());
    }

    public static int stored(ItemStack stack) {
        return stack.getOrDefault(KamiGear.STORED.get(), 0);
    }

    /** Takes up to {@code count} of the bound block out (creative players take for free). */
    public static int take(ItemStack talisman, int count, Player player) {
        if (player.hasInfiniteMaterials()) {
            return count;
        }
        int got = Math.min(count, stored(talisman));
        talisman.set(KamiGear.STORED.get(), stored(talisman) - got);
        return got;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return new InteractionResultHolder<>(use0(level, player, hand), player.getItemInHand(hand));
    }

    private InteractionResult use0(Level level, Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        ItemStack stack = player.getItemInHand(hand);
        boolean on = !stack.getOrDefault(TTComponents.ACTIVE.get(), false);
        stack.set(TTComponents.ACTIVE.get(), on);
        player.displayClientMessage(Component.translatable(on ? "tooltip.thaumaturgictinkerer.active" : "tooltip.thaumaturgictinkerer.inactive"), true);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();
        BlockPos pos = context.getClickedPos();
        Block block = bound(stack);
        if (block == null) {
            Block clicked = level.getBlockState(pos).getBlock();
            if (clicked.asItem() == Items.AIR) {
                return InteractionResult.FAIL;
            }
            stack.set(KamiGear.BOUND_BLOCK.get(), clicked);
            return InteractionResult.SUCCESS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        IItemHandler inventory = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, context.getClickedFace());
        if (inventory != null) {
            int max = block.asItem().getDefaultMaxStackSize();
            while (stored(stack) > 0) {
                int n = Math.min(max, stored(stack));
                ItemStack left = ItemHandlerHelper.insertItemStacked(inventory, new ItemStack(block, n), false);
                stack.set(KamiGear.STORED.get(), stored(stack) - n + left.getCount());
                if (!left.isEmpty()) {
                    break;
                }
            }
            return InteractionResult.SUCCESS;
        }
        if (!(block.asItem() instanceof BlockItem item) || (stored(stack) <= 0 && !player.hasInfiniteMaterials())) {
            return InteractionResult.FAIL;
        }
        // Place through a throwaway stack so the usual placement rules, sounds and side effects apply.
        ItemStack one = new ItemStack(item);
        InteractionResult placed = item.place(new BlockPlaceContext(level, player, context.getHand(), one,
                new net.minecraft.world.phys.BlockHitResult(context.getClickLocation(), context.getClickedFace(), pos, context.isInside())));
        if (placed.consumesAction()) {
            take(stack, 1, player);
        }
        return placed;
    }

    /** Every 20 ticks: active talismans soak up their block, keeping one stack in the inventory full. */
    static void tickInventory(Player player) {
        Inventory inv = player.getInventory();
        List<ItemStack> talismans = new ArrayList<>(TTCurios.worn(player));
        for (int t = 0; t < inv.getContainerSize(); t++) {
            talismans.add(inv.getItem(t));
        }
        for (ItemStack talisman : talismans) {
            Block block = talisman.getItem() instanceof BlockTalismanItem ? bound(talisman) : null;
            if (block == null || !talisman.getOrDefault(TTComponents.ACTIVE.get(), false)) {
                continue;
            }
            Item item = block.asItem();
            ItemStack keep = null;
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack stack = inv.getItem(i);
                if (!stack.is(item) || !stack.isComponentsPatchEmpty()) {
                    continue;
                }
                if (keep == null) {
                    keep = stack;
                } else {
                    talisman.set(KamiGear.STORED.get(), stored(talisman) + stack.getCount());
                    inv.setItem(i, ItemStack.EMPTY);
                }
            }
            if (keep != null) {
                int want = keep.getMaxStackSize() - keep.getCount();
                int got = Math.min(want, stored(talisman));
                talisman.set(KamiGear.STORED.get(), stored(talisman) - got);
                keep.grow(got);
            }
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.getOrDefault(TTComponents.ACTIVE.get(), false);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Block block = bound(stack);
        if (block != null) {
            lines.add(Component.translatable("tooltip.thaumaturgictinkerer.block_talisman", block.getName(), stored(stack))
                    .withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable(isFoil(stack) ? "tooltip.thaumaturgictinkerer.active" : "tooltip.thaumaturgictinkerer.inactive")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
