package com.thaumaturgictinkerer.kami;

import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.thaumaturgictinkerer.TTKRegistry;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Kamitesque's Dimensional Cutter: start using it on a Nether or End portal while carrying an empty Reinforced Phial,
 * keep using it for three seconds, and let go while still aiming at the portal. The portal blows apart (no terrain
 * damage) and one to three empty phials come back charged with that dimension. The frame suffers: Nether frame pieces
 * break or turn to crying obsidian (Kamitesque's soft obsidian is not ported), End frame eyes pop out, some with
 * endermites, and flux leaks into the aura around it.
 */
public class DimensionalCutterItem extends Item {
    public static final int CUT_TICKS = 60;
    private static final float BREAK = 0.3f, CONVERT = 0.5f, POLLUTE = 0.8f;

    public DimensionalCutterItem(Properties properties) {
        super(properties);
    }

    private static DimensionHop.Kind portal(BlockState state) {
        return state.is(Blocks.NETHER_PORTAL) ? DimensionHop.Kind.NETHER : state.is(Blocks.END_PORTAL) ? DimensionHop.Kind.END : null;
    }

    private static int emptyPhialSlot(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(TTKRegistry.REINFORCED_PHIAL.get())) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || portal(context.getLevel().getBlockState(context.getClickedPos())) == null
                || (emptyPhialSlot(player) < 0 && !player.hasInfiniteMaterials())) {
            return InteractionResult.PASS;
        }
        player.startUsingItem(context.getHand());
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 3600;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity user, int timeLeft) {
        if (!(level instanceof ServerLevel server) || !(user instanceof Player player) || getUseDuration(stack, user) - timeLeft < CUT_TICKS) {
            return false;
        }
        BlockHitResult hit = level.clip(new ClipContext(player.getEyePosition(), player.getEyePosition().add(player.getLookAngle().scale(5)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        BlockPos pos = hit.getBlockPos();
        DimensionHop.Kind kind = portal(level.getBlockState(pos));
        int slot = emptyPhialSlot(player);
        if (kind == null || (slot < 0 && !player.hasInfiniteMaterials())) {
            return false;
        }
        server.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2f, Level.ExplosionInteraction.NONE);
        Set<BlockPos> cut = connected(server, pos, kind == DimensionHop.Kind.NETHER ? Blocks.NETHER_PORTAL : Blocks.END_PORTAL);
        cut.forEach(p -> server.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState()));
        for (BlockPos frame : frame(server, cut, kind)) {
            if (kind == DimensionHop.Kind.NETHER) {
                if (server.getRandom().nextFloat() < BREAK) {
                    server.destroyBlock(frame, false);
                } else if (server.getRandom().nextFloat() < CONVERT) {
                    server.setBlockAndUpdate(frame, Blocks.CRYING_OBSIDIAN.defaultBlockState());
                }
            } else {
                BlockState state = server.getBlockState(frame);
                boolean pop = server.getRandom().nextFloat() < BREAK;
                boolean mites = !pop && server.getRandom().nextFloat() < CONVERT;
                if ((pop || mites) && state.getValue(EndPortalFrameBlock.HAS_EYE)) {
                    server.levelEvent(2003, frame, 0);
                    server.setBlockAndUpdate(frame, state.setValue(EndPortalFrameBlock.HAS_EYE, false));
                    if (mites) {
                        for (int i = 0; i < 3; i++) {
                            EntityType.ENDERMITE.spawn(server, frame.above(), EntitySpawnReason.MOB_SUMMONED);
                        }
                    }
                }
            }
            if (server.getRandom().nextFloat() < POLLUTE) {
                AuraHelper.addFlux(server, frame, 20f);
            }
        }
        int count = Math.max(server.getRandom().nextInt(4), 1);
        if (!player.hasInfiniteMaterials()) {
            ItemStack empty = player.getInventory().getItem(slot);
            count = Math.min(count, empty.getCount());
            empty.shrink(count);
        }
        ItemStack charged = new ItemStack(kind == DimensionHop.Kind.NETHER ? TTKRegistry.REINFORCED_PHIAL_NETHER.get()
                : TTKRegistry.REINFORCED_PHIAL_END.get(), count);
        if (!player.getInventory().add(charged)) {
            player.drop(charged, false);
        }
        return true;
    }

    /** The whole portal sheet the cut block belongs to (capped, so a giant sheet cannot stall the server). */
    private static Set<BlockPos> connected(ServerLevel level, BlockPos start, Block portal) {
        Set<BlockPos> seen = new HashSet<>(List.of(start));
        ArrayDeque<BlockPos> queue = new ArrayDeque<>(seen);
        while (!queue.isEmpty() && seen.size() < 512) {
            BlockPos at = queue.poll();
            for (Direction dir : Direction.values()) {
                BlockPos next = at.relative(dir);
                if (!seen.contains(next) && level.getBlockState(next).is(portal)) {
                    seen.add(next);
                    queue.add(next);
                }
            }
        }
        return seen;
    }

    /** Nether: the obsidian touching the sheet. End: the frame blocks in the ring around the 3x3 pool. */
    private static Set<BlockPos> frame(ServerLevel level, Set<BlockPos> sheet, DimensionHop.Kind kind) {
        Set<BlockPos> frame = new HashSet<>();
        for (BlockPos at : sheet) {
            if (kind == DimensionHop.Kind.NETHER) {
                for (Direction dir : Direction.values()) {
                    if (level.getBlockState(at.relative(dir)).is(Blocks.OBSIDIAN)) {
                        frame.add(at.relative(dir).immutable());
                    }
                }
            } else {
                for (BlockPos near : BlockPos.betweenClosed(at.offset(-1, 0, -1), at.offset(1, 0, 1))) {
                    if (level.getBlockState(near).is(Blocks.END_PORTAL_FRAME)) {
                        frame.add(near.immutable());
                    }
                }
            }
        }
        return frame;
    }
}
