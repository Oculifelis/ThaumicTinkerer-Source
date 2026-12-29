package com.thaumaturgictinkerer.kami;

import net.minecraft.world.InteractionResultHolder;
import java.util.List;
import java.util.ArrayList;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Placement Mirror (TT ItemPlacementMirror). Sneak-use a block to choose it, sneak-use the air to step the size
 * through 3, 5, 7, 9 and 11; then use it on a face to lay a square of that block against it. Blocks come from its infused stock first, then
 * from carried Block Talismans and the inventory.
 */
public class PlacementMirrorItem extends Item {
    public PlacementMirrorItem(Properties properties) {
        super(properties);
    }

    public static int size(ItemStack stack) {
        return stack.getOrDefault(KamiGear.MIRROR_SIZE.get(), 3);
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
        int next = size(stack) >= 11 ? 3 : size(stack) + 2;
        stack.set(KamiGear.MIRROR_SIZE.get(), next);
        player.displayClientMessage(Component.translatable("tooltip.thaumaturgictinkerer.mirror_size", next, next), true);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (player.isShiftKeyDown()) {
            Block clicked = level.getBlockState(context.getClickedPos()).getBlock();
            if (clicked.asItem() == Items.AIR) {
                return InteractionResult.FAIL;
            }
            stack.set(KamiGear.BOUND_BLOCK.get(), clicked);
            return InteractionResult.SUCCESS;
        }
        Block block = stack.get(KamiGear.BOUND_BLOCK.get());
        if (block == null) {
            return InteractionResult.FAIL;
        }
        if (!(level instanceof ServerLevel server)) {
            return InteractionResult.SUCCESS;
        }
        Direction face = context.getClickedFace();
        BlockPos center = context.getClickedPos().relative(face);
        int r = size(stack) / 2;
        if (!(block.asItem() instanceof BlockItem item)) {
            return InteractionResult.FAIL;
        }
        var banks = new ArrayList<ItemStack>();
        banks.add(stack);
        banks.addAll(BlockTalismanItem.carried(player));
        for (int a = -r; a <= r; a++) {
            for (int b = -r; b <= r; b++) {
                BlockPos at = switch (face.getAxis()) {
                    case Y -> center.offset(a, 0, b);
                    case X -> center.offset(0, a, b);
                    case Z -> center.offset(a, b, 0);
                };
                if (!server.getBlockState(at).canBeReplaced() || !server.mayInteract(player, at)) {
                    continue;
                }
                ItemStack source = material(player, block, banks);
                if (source.isEmpty()) {
                    return InteractionResult.SUCCESS;
                }
                boolean fromBank = source == stack || source.getItem() instanceof BlockTalismanItem;
                ItemStack material = fromBank ? new ItemStack(item) : source;
                BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at), face, at, false);
                BlockPlaceContext placement = new BlockPlaceContext(server, player, context.getHand(), material, hit);
                if (!placement.getClickedPos().equals(at) || !player.mayUseItemAt(at, face, material)) {
                    continue;
                }
                InteractionResult placed = item.place(placement);
                if (fromBank && placed.consumesAction()) {
                    BlockTalismanItem.setCount(source, block, BlockTalismanItem.count(source, block) - 1);
                }
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static ItemStack material(Player player, Block block, java.util.List<ItemStack> banks) {
        if (player.hasInfiniteMaterials()) {
            return new ItemStack(block);
        }
        Inventory inv = player.getInventory();
        for (ItemStack stack : banks) {
            if (BlockTalismanItem.count(stack, block) > 0) return stack;
        }
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.is(block.asItem())) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Block block = stack.get(KamiGear.BOUND_BLOCK.get());
        if (block != null) {
            lines.add(block.getName().withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable("tooltip.thaumaturgictinkerer.mirror_size", size(stack), size(stack)).withStyle(ChatFormatting.DARK_GRAY));
    }
}
