package com.thaumaturgictinkerer.kami;

import com.thaumaturgictinkerer.crops.InfusedSeedsItem;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

public final class HarvesterSickleItem extends HoeItem {
    // Only the current player's actual drops can fund automatic replanting.
    private record Harvest(ServerPlayer player, BlockPos pos, List<ItemEntity> drops) {}
    private static final ThreadLocal<Harvest> HARVEST = new ThreadLocal<>();

    public HarvesterSickleItem(net.minecraft.world.item.ToolMaterial material, float damage, float speed, Properties properties) {
        super(material, damage, speed, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display,
                                java.util.function.Consumer<net.minecraft.network.chat.Component> lines, net.minecraft.world.item.TooltipFlag flag) {
        lines.accept(net.minecraft.network.chat.Component.translatable("tooltip.thaumaturgictinkerer.harvester_sickle"));
        lines.accept(AwakenedArts.label(stack, AwakenedArts.Art.SICKLE));
    }

    @Override
    public InteractionResult use(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        return AwakenedArts.use(player, hand, AwakenedArts.Art.SICKLE);
    }

    @Override
    public void onUseTick(net.minecraft.world.level.Level level, net.minecraft.world.entity.LivingEntity user, ItemStack stack, int remaining) {
        AwakenedArts.preview(stack, user, getUseDuration(stack, user) - remaining, AwakenedArts.Art.SICKLE);
    }

    @Override
    public int getUseDuration(ItemStack stack, net.minecraft.world.entity.LivingEntity user) { return 72000; }

    @Override
    public net.minecraft.world.item.ItemUseAnimation getUseAnimation(ItemStack stack) { return net.minecraft.world.item.ItemUseAnimation.BOW; }

    @Override
    public boolean releaseUsing(ItemStack stack, net.minecraft.world.level.Level level, net.minecraft.world.entity.LivingEntity user, int remaining) {
        return AwakenedArts.release(stack, user, getUseDuration(stack,user) - remaining, AwakenedArts.Art.SICKLE);
    }

    static void recordDrops(BlockDropsEvent event) {
        Harvest harvest = HARVEST.get();
        if (harvest != null && event.getBreaker() == harvest.player && event.getPos().equals(harvest.pos))
            harvest.drops.addAll(event.getDrops());
    }

    private static boolean ripe(BlockState state) {
        return state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)
                || state.is(Blocks.NETHER_WART) && state.getValue(NetherWartBlock.AGE) == 3;
    }

    private static boolean foliage(BlockState state) {
        return state.is(net.minecraft.tags.BlockTags.LEAVES) || state.is(Blocks.VINE)
                || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS)
                || state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN);
    }

    private static boolean seed(ItemStack stack) {
        if (stack.getItem() instanceof InfusedSeedsItem) return true;
        if (!(stack.getItem() instanceof BlockItem item)) return false;
        return item.getBlock() instanceof CropBlock || item.getBlock() == Blocks.NETHER_WART;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getHand() != InteractionHand.MAIN_HAND || context.getPlayer() == null) return InteractionResult.PASS;
        BlockPos pos = context.getClickedPos();
        BlockState state = context.getLevel().getBlockState(pos);
        boolean harvesting = ripe(state);
        boolean trimming = foliage(state);
        if (!harvesting && !trimming && !seed(context.getPlayer().getOffhandItem())) return InteractionResult.PASS;
        if (context.getLevel() instanceof ServerLevel level && context.getPlayer() instanceof ServerPlayer player) {
            if (harvesting || trimming) sweep(level, player, pos, state.getBlock(), harvesting);
            else sow(level, player, pos, context.getClickedFace(), player.isShiftKeyDown() ? 0 : 2);
        }
        return InteractionResult.SUCCESS;
    }

    private static void sweep(ServerLevel level, ServerPlayer player, BlockPos origin, Block crop, boolean harvesting) {
        var pending = new ArrayDeque<BlockPos>();
        Set<BlockPos> seen = new HashSet<>();
        pending.add(origin);
        ItemStack selected = player.getOffhandItem().copyWithCount(1);
        int cut = 0;
        while (!pending.isEmpty() && cut < 25) {
            BlockPos pos = pending.removeFirst();
            if (!seen.add(pos) || Math.abs(pos.getX() - origin.getX()) > 2 || Math.abs(pos.getZ() - origin.getZ()) > 2
                    || Math.abs(pos.getY() - origin.getY()) > 2 || !level.hasChunkAt(pos)) continue;
            BlockState state = level.getBlockState(pos);
            if (!state.is(crop) || (harvesting && !ripe(state)) || !level.mayInteract(player, pos)
                    || !player.mayUseItemAt(pos, Direction.UP, player.getMainHandItem())) continue;
            boolean broken = harvesting ? harvestAndReplant(level, player, pos, selected) : player.gameMode.destroyBlock(pos);
            if (!broken) continue;
            cut++;
            if (!player.isShiftKeyDown()) {
                for (Direction face : Direction.Plane.HORIZONTAL) pending.addLast(pos.relative(face));
                if (!harvesting) {
                    pending.addLast(pos.above());
                    pending.addLast(pos.below());
                }
            }
        }
    }

    private static boolean harvestAndReplant(ServerLevel level, ServerPlayer player, BlockPos pos, ItemStack selected) {
        Harvest harvest = new Harvest(player, pos, new ArrayList<>());
        var previous = HARVEST.get();
        HARVEST.set(harvest);
        try {
            if (!player.gameMode.destroyBlock(pos)) return false;
        } finally {
            if (previous == null) HARVEST.remove();
            else HARVEST.set(previous);
        }
        boolean mayPlant = canWorkSoil(player, pos.below());
        if (mayPlant && seed(selected)) {
            plant(level, player, pos.below(), supply(player, selected));
        } else if (mayPlant) {
            for (ItemEntity drop : harvest.drops) {
                if (drop.isRemoved() || level.getEntity(drop.getId()) != drop || !seed(drop.getItem())) continue;
                ItemStack stack = drop.getItem().copy();
                if (plant(level, player, pos.below(), stack)) {
                    if (stack.isEmpty()) drop.discard();
                    else drop.setItem(stack);
                    break;
                }
            }
        }
        return true;
    }

    private static ItemStack supply(ServerPlayer player, ItemStack selected) {
        if (ItemStack.isSameItemSameComponents(player.getOffhandItem(), selected)) return player.getOffhandItem();
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            var stack = inv.getItem(i);
            if (ItemStack.isSameItemSameComponents(stack, selected)) return stack;
        }
        return ItemStack.EMPTY;
    }

    private void sow(ServerLevel level, ServerPlayer player, BlockPos center, Direction face, int radius) {
        if (face != Direction.UP) return;
        ItemStack selected = player.getOffhandItem().copyWithCount(1);
        for (BlockPos pos : BlockPos.withinManhattan(center, radius, 0, radius)) {
            ItemStack stack = supply(player, selected);
            if (stack.isEmpty()) return;
            if (!level.hasChunkAt(pos) || !level.isEmptyBlock(pos.above()) || !level.mayInteract(player, pos)
                    || !player.mayUseItemAt(pos, Direction.UP, player.getMainHandItem())) continue;
            if (!canWorkSoil(player, pos)) continue;
            var ground = level.getBlockState(pos);
            if (!selected.is(net.minecraft.world.item.Items.NETHER_WART) && (ground.is(Blocks.DIRT) || ground.is(Blocks.GRASS_BLOCK))) {
                super.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, top(pos)));
            }
            plant(level, player, pos, stack);
        }
    }

    void workField(ServerLevel level, ServerPlayer player, int mode, int radius) {
        BlockPos center = player.blockPosition();
        if (mode == 3) {
            if (seed(player.getOffhandItem())) sow(level, player, center.below(), Direction.UP, radius);
            return;
        }
        ItemStack selected = player.getOffhandItem().copyWithCount(1);
        int height = mode == 2 ? Math.min(radius, 6) : 1;
        for (BlockPos scan : BlockPos.betweenClosed(center.offset(-radius, -1, -radius), center.offset(radius, height, radius))) {
            int x = scan.getX() - center.getX(), z = scan.getZ() - center.getZ();
            if (x*x + z*z > radius*radius || !level.hasChunkAt(scan)) continue;
            BlockState state = level.getBlockState(scan);
            boolean leaves = state.is(net.minecraft.tags.BlockTags.LEAVES) || state.is(Blocks.VINE);
            if (mode == 4 ? !ripe(state) : mode == 2 ? !leaves : leaves || !foliage(state)) continue;
            BlockPos pos = scan.immutable();
            if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, Direction.UP, player.getMainHandItem())) continue;
            if (mode == 4) harvestAndReplant(level, player, pos, selected);
            else player.gameMode.destroyBlock(pos);
        }
    }

    private static boolean canWorkSoil(ServerPlayer player, BlockPos soil) {
        var event = net.neoforged.neoforge.common.CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, soil, top(soil));
        return !event.isCanceled() && event.getUseItem() != net.minecraft.util.TriState.FALSE;
    }

    private static BlockHitResult top(BlockPos pos) {
        return new BlockHitResult(Vec3.atBottomCenterOf(pos.above()), Direction.UP, pos, false);
    }

    private static boolean plant(ServerLevel level, ServerPlayer player, BlockPos soil, ItemStack seed) {
        if (!seed(seed) || !level.isEmptyBlock(soil.above()) || !level.mayInteract(player, soil.above())
                || !player.mayUseItemAt(soil.above(), Direction.UP, seed)) return false;
        return seed.useOn(new UseOnContext(level, player, InteractionHand.OFF_HAND, seed, top(soil))).consumesAction();
    }
}
