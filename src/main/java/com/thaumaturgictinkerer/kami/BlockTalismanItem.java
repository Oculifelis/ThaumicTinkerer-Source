package com.thaumaturgictinkerer.kami;

import net.minecraft.world.InteractionResultHolder;
import com.thaumaturgictinkerer.TTComponents;
import com.thaumaturgictinkerer.TTCurios;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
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
 * Black Hole Ring / Block Talisman (TT ItemBlockTalisman): a five-material construction stockpile. Use it on a
 * block to select a material, then use it to place that block, or on a chest to empty it there. Sneak-use toggles it;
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

    static Map<Block, Integer> reserves(ItemStack stack) {
        return stack.getOrDefault(KamiGear.PALETTE.get(), Map.of());
    }

    static int count(ItemStack stack, Block block) {
        return selectedSlot(stack, block) ? stored(stack) : reserves(stack).getOrDefault(block, 0);
    }

    private static boolean selectedSlot(ItemStack stack, Block block) {
        return stack.getItem() instanceof BlockTalismanItem && block == bound(stack);
    }

    static void setCount(ItemStack stack, Block block, int count) {
        if (selectedSlot(stack, block)) {
            stack.set(KamiGear.STORED.get(), count);
        } else {
            var values = new LinkedHashMap<>(reserves(stack));
            values.put(block, count);
            stack.set(KamiGear.PALETTE.get(), Map.copyOf(values));
        }
    }

    static boolean select(ItemStack stack, Block block) {
        Block current = bound(stack);
        if (current == block) return true;
        var other = new LinkedHashMap<>(reserves(stack));
        if (!other.containsKey(block) && other.size() >= 4 && current != null && stored(stack) > 0) return false;
        int amount = other.getOrDefault(block, 0);
        other.remove(block);
        // When all slots are bound, an empty selected slot can be rebound.
        if (current != null && other.size() < 4) other.put(current, stored(stack));
        stack.set(KamiGear.BOUND_BLOCK.get(), block);
        stack.set(KamiGear.STORED.get(), amount);
        stack.set(KamiGear.PALETTE.get(), Map.copyOf(other));
        return true;
    }

    static List<ItemStack> carried(Player player) {
        List<ItemStack> result = new ArrayList<>(TTCurios.worn(player));
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) result.add(inv.getItem(i));
        return result.stream().filter(s -> s.getItem() instanceof BlockTalismanItem).toList();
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
            if (!level.isClientSide()) PaletteMenu.open(player, hand);
            return InteractionResult.SUCCESS;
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
        if (player == null) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();
        BlockPos pos = context.getClickedPos();
        Block block = bound(stack);
        if (block == null || player.isShiftKeyDown()) {
            Block clicked = level.getBlockState(pos).getBlock();
            if (!(clicked.asItem() instanceof BlockItem)) {
                return InteractionResult.FAIL;
            }
            if (!level.isClientSide() && !select(stack, clicked)) {
                player.displayClientMessage(Component.translatable("message.thaumaturgictinkerer.palette.full"), true);
            }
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
        for (ItemStack talisman : carried(player)) {
            if (bound(talisman) == null || !talisman.getOrDefault(TTComponents.ACTIVE.get(), false)) continue;
            absorb(inv, talisman, bound(talisman));
            for (Block block : reserves(talisman).keySet()) absorb(inv, talisman, block);
        }
    }

    private static void absorb(Inventory inv, ItemStack talisman, Block block) {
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
                int moved = Math.min(stack.getCount(), Integer.MAX_VALUE - count(talisman, block));
                if (moved > 0) {
                    setCount(talisman, block, count(talisman, block) + moved);
                    stack.shrink(moved);
                    inv.setChanged();
                }
            }
        }
        if (keep != null) {
            int want = keep.getMaxStackSize() - keep.getCount();
            int got = Math.min(want, count(talisman, block));
            if (got == 0) return;
            setCount(talisman, block, count(talisman, block) - got);
            keep.grow(got);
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
