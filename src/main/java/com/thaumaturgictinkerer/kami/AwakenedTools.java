package com.thaumaturgictinkerer.kami;

import com.thaumaturgictinkerer.TTKRegistry;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shared behaviour of the four awakened Ichorium tools (TT ItemIchoriumPickAdv and friends). Sneak-use cycles the
 * {@code tool_mode} component; mode 1 breaks a 5x5 square across the face you dig, mode 2 is the tool's own trick
 * (pick: a ten-block tunnel; shovel: an eight-block column; axe: the whole tree). Extra blocks are broken as the
 * player, so protection, drops and enchantments all apply; the drops are pulled to the player.
 */
public final class AwakenedTools {
    public enum Kind { PICK, SHOVEL, AXE, SWORD }

    /** Implemented by the four awakened tool items. */
    public interface Awakened {
        Kind kind();
    }

    private static final ThreadLocal<Boolean> BREAKING = ThreadLocal.withInitial(() -> false);

    private AwakenedTools() {
    }

    public static int mode(ItemStack stack) {
        return stack.getOrDefault(KamiGear.TOOL_MODE.get(), 0);
    }

    public static void cycle(Player player, ItemStack stack, Kind kind) {
        int next = (mode(stack) + 1) % 3;
        stack.set(KamiGear.TOOL_MODE.get(), next);
        player.sendOverlayMessage(modeName(kind, next));
    }

    public static Component modeName(Kind kind, int mode) {
        return Component.translatable("tooltip.thaumaturgictinkerer.tool_mode." + kind.name().toLowerCase(java.util.Locale.ROOT) + "." + mode)
                .withStyle(mode == 0 ? ChatFormatting.GRAY : ChatFormatting.GOLD);
    }

    public static void tooltip(ItemStack stack, Kind kind, Consumer<Component> lines) {
        lines.accept(modeName(kind, mode(stack)));
    }

    /** Called from {@code mineBlock}: break the rest of the area the current mode covers. */
    public static void mined(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner, Kind kind) {
        int mode = mode(stack);
        if (mode == 0 || BREAKING.get() || !(miner instanceof ServerPlayer player) || !(level instanceof ServerLevel server)
                || player.isShiftKeyDown()) {
            return;
        }
        Direction face = KamiGear.LAST_FACE.getOrDefault(player.getUUID(), Direction.UP);
        List<BlockPos> targets = new ArrayList<>();
        if (mode == 1) {
            square(pos, face, targets);
        } else {
            switch (kind) {
                case PICK -> line(pos, face.getOpposite(), 10, targets);
                case SHOVEL -> column(server, pos, state, targets);
                case AXE -> tree(server, pos, targets);
                default -> {
                }
            }
        }
        BREAKING.set(true);
        try {
            for (BlockPos at : targets) {
                BlockState there = server.getBlockState(at);
                if (KamiGear.breakable(server, at, there) && stack.isCorrectToolForDrops(there)) {
                    player.gameMode.destroyBlock(at);
                }
            }
        } finally {
            BREAKING.set(false);
        }

    }

    /** A returning axe cuts one marked log with its real stack and the normal player break hooks. */
    static void cutMarkedLog(ServerPlayer owner, BlockPos at) {
        boolean alreadyBreaking = BREAKING.get();
        BREAKING.set(true);
        try {
            owner.gameMode.destroyBlock(at);
        } finally {
            BREAKING.set(alreadyBreaking);
        }
    }

    static void tunnel(ServerPlayer player, int width, int depth) {
        if (!(player.pick(16, 1, false) instanceof net.minecraft.world.phys.BlockHitResult hit)
                || hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) return;
        ServerLevel level = (ServerLevel) player.level();
        Direction forward = hit.getDirection().getOpposite();
        Direction u = forward.getAxis().isVertical() ? Direction.EAST : forward.getClockWise();
        Direction v = forward.getAxis().isVertical() ? Direction.SOUTH : Direction.UP;
        ItemStack tool = player.getMainHandItem();
        BREAKING.set(true);
        try {
            for (int x = -width / 2; x <= width / 2; x++) for (int y = -width / 2; y <= width / 2; y++) {
                BlockPos start = hit.getBlockPos().relative(u, x).relative(v, y);
                for (int z = 0; z < depth; z++) {
                    BlockPos pos = start.relative(forward, z);
                    if (!level.hasChunkAt(pos) || !level.mayInteract(player, pos) || player.getMainHandItem() != tool) break;
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir()) continue;
                    if (!KamiGear.breakable(level, pos, state) || !state.is(BlockTags.MINEABLE_WITH_PICKAXE)
                            || !tool.isCorrectToolForDrops(state) || !player.gameMode.destroyBlock(pos)) break;
                }
            }
        } finally {
            BREAKING.set(false);
        }
    }

    /** 5x5 across the face: flat for top and bottom, one block down to three up for a wall (TT's layout). */
    private static void square(BlockPos pos, Direction face, List<BlockPos> out) {
        for (int a = -2; a <= 2; a++) {
            for (int b = -2; b <= 2; b++) {
                if (a == 0 && b == 0) {
                    continue;
                }
                out.add(switch (face.getAxis()) {
                    case Y -> pos.offset(a, 0, b);
                    case X -> pos.offset(0, b + 1, a);
                    case Z -> pos.offset(a, b + 1, 0);
                });
            }
        }
    }

    private static void line(BlockPos pos, Direction into, int length, List<BlockPos> out) {
        for (int i = 1; i < length; i++) {
            out.add(pos.relative(into, i));
        }
    }

    /** Down through the same block, up to eight deep. */
    private static void column(ServerLevel level, BlockPos pos, BlockState state, List<BlockPos> out) {
        for (int i = 1; i < 8; i++) {
            BlockPos at = pos.below(i);
            if (!level.getBlockState(at).is(state.getBlock())) {
                break;
            }
            out.add(at);
        }
    }

    /** Every log touching this one (diagonals too), up to 256. */
    private static void tree(ServerLevel level, BlockPos start, List<BlockPos> out) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        open.add(start);
        seen.add(start);
        while (!open.isEmpty() && out.size() < 256) {
            BlockPos at = open.poll();
            for (BlockPos next : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                BlockPos n = next.immutable();
                if (seen.add(n) && level.getBlockState(n).is(BlockTags.LOGS)) {
                    out.add(n);
                    open.add(n);
                }
            }
        }
    }

    /** Protoclay: starting to dig with an awakened tool that is wrong for the block swaps in the right one. */
    static void protoclaySwap(Player player, BlockState state) {
        Inventory inv = player.getInventory();
        ItemStack held = player.getMainHandItem();
        if (!(held.getItem() instanceof Awakened) || held.isCorrectToolForDrops(state)
                || !KamiGear.has(player, TTKRegistry.PROTOCLAY.get())) {
            return;
        }
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack other = inv.getItem(i);
            if (other != held && other.getItem() instanceof Awakened && other.isCorrectToolForDrops(state)) {
                int selected = inv.getSelectedSlot();
                inv.setItem(i, held);
                inv.setItem(selected, other);
                player.setItemInHand(InteractionHand.MAIN_HAND, other);
                return;
            }
        }
    }
}
