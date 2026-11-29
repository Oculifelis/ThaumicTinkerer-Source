package com.thaumaturgictinkerer.kami;

import net.minecraft.world.InteractionResultHolder;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.block.state.BlockState;

/**
 * Placement Mirror (TT ItemPlacementMirror). Sneak-use a block to choose it, sneak-use the air to step the size
 * through 3, 5, 7, 9 and 11; then use it on a face to lay a square of that block against it. Blocks come from a Block
 * Talisman bound to the same block first, then from the inventory.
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
            return InteractionResult.PASS;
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
        BlockState state = block.defaultBlockState();
        int placed = 0;
        for (int a = -r; a <= r; a++) {
            for (int b = -r; b <= r; b++) {
                BlockPos at = switch (face.getAxis()) {
                    case Y -> center.offset(a, 0, b);
                    case X -> center.offset(0, a, b);
                    case Z -> center.offset(a, b, 0);
                };
                if (!server.getBlockState(at).canBeReplaced() || !state.canSurvive(server, at) || !server.mayInteract(player, at)
                        || !server.isUnobstructed(state, at, net.minecraft.world.phys.shapes.CollisionContext.empty())) {
                    continue;
                }
                if (!take(player, block)) {
                    break;
                }
                server.setBlockAndUpdate(at, state);
                placed++;
            }
        }
        if (placed > 0) {
            var sound = state.getSoundType();
            server.playSound(null, center, sound.getPlaceSound(), SoundSource.BLOCKS, 1f, sound.getPitch());
        }
        return InteractionResult.SUCCESS;
    }

    private static boolean take(Player player, Block block) {
        if (player.hasInfiniteMaterials()) {
            return true;
        }
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack talisman = inv.getItem(i);
            if (talisman.getItem() instanceof BlockTalismanItem && BlockTalismanItem.bound(talisman) == block
                    && BlockTalismanItem.take(talisman, 1, player) == 1) {
                return true;
            }
        }
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.is(block.asItem())) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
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
