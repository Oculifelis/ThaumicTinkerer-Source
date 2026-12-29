package com.thaumaturgictinkerer;

import com.mojang.authlib.GameProfile;
import com.thaumaturgictinkerer.device.AspectAnalyzerBlockEntity;
import com.thaumaturgictinkerer.device.BlockMover;
import com.thaumaturgictinkerer.kami.KamiData;
import com.thaumaturgictinkerer.kami.KamiGear;
import com.thaumaturgictinkerer.transvector.DislocatorBlock;
import com.thaumaturgictinkerer.transvector.DislocatorBlockEntity;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * Checks that moving, paying for and storing blocks neither copies nor loses anything. The reload check needs two
 * starts of the same world: the first sets the blocks up, the second reads them back.
 */
final class SelfTestMoves {
    private static final BlockPos SWAP = new BlockPos(8, 290, 40);
    private static final BlockPos PLACE = new BlockPos(8, 290, 56);
    // The three blocks of the first Dislocator are in three different chunks.
    private static final BlockPos BORDER = new BlockPos(15, 290, 80);
    private static final BlockPos PENDING = new BlockPos(8, 290, 88);
    private static final BlockPos MARKER = new BlockPos(8, 300, 88);

    private SelfTestMoves() {
    }

    static void run(ServerLevel level, SelfTest171.Check out) {
        wire(level, out);
        chests(level, out);
        if (TTConfig.kami()) {
            mirror(level, out);
            seal(level, out);
        }
        if (level.getBlockState(MARKER).is(Blocks.GOLD_BLOCK)) {
            reloaded(level, out);
        } else {
            beforeReload(level, out);
        }
    }

    private static DislocatorBlockEntity dislocator(ServerLevel level, BlockPos pos, BlockPos target) {
        level.setBlockAndUpdate(pos, TTKRegistry.DISLOCATOR.get().defaultBlockState().setValue(DislocatorBlock.FACING, Direction.EAST));
        var mover = (DislocatorBlockEntity) level.getBlockEntity(pos);
        if (mover.link(target) == null) {
            throw new IllegalStateException("Dislocator could not be linked");
        }
        return mover;
    }

    private static List<ItemEntity> drops(ServerLevel level, BlockPos around) {
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(around).inflate(4));
    }

    private static void clean(ServerLevel level, BlockPos around, BlockPos... blocks) {
        for (BlockPos pos : blocks) {
            BlockMover.clear(level, pos);
        }
        drops(level, around).forEach(ItemEntity::discard);
    }

    /** Redstone wire updates its neighbours while it is being placed, here the spot its own copy came from. */
    private static void wire(ServerLevel level, SelfTest171.Check out) {
        BlockPos lower = SWAP;
        BlockPos upper = lower.above();
        BlockPos floor = lower.below();
        BlockPos power = lower.east();
        BlockPos device = upper.west();
        try {
            level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(lower, Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(upper, Blocks.REDSTONE_WIRE.defaultBlockState());
            level.setBlockAndUpdate(power, Blocks.REDSTONE_BLOCK.defaultBlockState());
            boolean ready = level.getBlockState(upper).is(Blocks.REDSTONE_WIRE);
            dislocator(level, device, lower).pulse();
            boolean swapped = level.getBlockState(lower).is(Blocks.REDSTONE_WIRE) && level.getBlockState(upper).is(Blocks.STONE);
            var dropped = drops(level, lower).stream().map(ItemEntity::getItem).toList();
            out.check("dislocator_redstone_wire", ready && swapped && dropped.isEmpty(),
                    "ready=" + ready + " swapped=" + swapped + " dropped=" + dropped);
        } finally {
            clean(level, lower, power, upper, lower, floor, device);
        }
    }

    private static void chests(ServerLevel level, SelfTest171.Check out) {
        BlockPos device = SWAP.south(5);
        BlockPos front = device.east();
        BlockPos end = front.south(2);
        try {
            level.setBlockAndUpdate(front, Blocks.CHEST.defaultBlockState());
            level.setBlockAndUpdate(end, Blocks.STONE.defaultBlockState());
            var items = new ItemStack(Items.DIAMOND, 7);
            ((ChestBlockEntity) level.getBlockEntity(front)).setItem(4, items.copy());
            dislocator(level, device, end).pulse();
            boolean kept = level.getBlockState(front).is(Blocks.STONE) && level.getBlockEntity(front) == null
                    && level.getBlockEntity(end) instanceof ChestBlockEntity moved && ItemStack.matches(items, moved.getItem(4));
            BlockMover.clear(level, front);
            level.setBlockAndUpdate(front, Blocks.CHEST.defaultBlockState());
            var other = new ItemStack(Items.EMERALD, 3);
            ((ChestBlockEntity) level.getBlockEntity(front)).setItem(9, other.copy());
            boolean same = BlockMover.swap(level, front, end)
                    && level.getBlockEntity(front) instanceof ChestBlockEntity a && level.getBlockEntity(end) instanceof ChestBlockEntity b
                    && ItemStack.matches(items, a.getItem(4)) && a.getItem(9).isEmpty()
                    && ItemStack.matches(other, b.getItem(9)) && b.getItem(4).isEmpty();
            int dropped = drops(level, front).size();
            out.check("dislocator_chest_contents", kept && same && dropped == 0,
                    "with stone=" + kept + " two chests=" + same + " drops=" + dropped);
        } finally {
            clean(level, front, front, end, device);
        }
    }

    private static FakePlayer player(ServerLevel level, String name) {
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), name));
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(PLACE.above(10)));
        return player;
    }

    /** Uses the mirror on top of PLACE, counts the stone it laid and takes that stone away again. */
    private static int lay(ServerLevel level, FakePlayer player) {
        var hit = new BlockHitResult(Vec3.atCenterOf(PLACE), Direction.UP, PLACE, false);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        int laid = 0;
        for (BlockPos pos : BlockPos.betweenClosed(PLACE.offset(-1, 1, -1), PLACE.offset(1, 1, 1))) {
            if (level.getBlockState(pos).is(Blocks.STONE)) {
                laid++;
                level.removeBlock(pos, false);
            }
        }
        return laid;
    }

    private static int stock(ItemStack stack, Block block) {
        Map<Block, Integer> palette = stack.getOrDefault(KamiGear.PALETTE.get(), Map.of());
        return palette.getOrDefault(block, 0);
    }

    private static void mirror(ServerLevel level, SelfTest171.Check out) {
        level.setBlockAndUpdate(PLACE, Blocks.GLASS.defaultBlockState());
        try {
            var player = player(level, "MirrorTester");
            var mirror = new ItemStack(TTKRegistry.PLACEMENT_MIRROR.get());
            mirror.set(KamiGear.BOUND_BLOCK.get(), Blocks.STONE);
            mirror.set(KamiGear.PALETTE.get(), Map.of(Blocks.STONE, 12, Blocks.DIRT, 2));
            var talisman = new ItemStack(TTKRegistry.BLOCK_TALISMAN.get());
            talisman.set(KamiGear.BOUND_BLOCK.get(), Blocks.STONE);
            talisman.set(KamiGear.STORED.get(), 4);
            talisman.set(KamiGear.PALETTE.get(), Map.of(Blocks.DIRT, 3));
            player.setItemInHand(InteractionHand.MAIN_HAND, mirror);
            player.getInventory().setItem(9, talisman);
            player.getInventory().setItem(10, new ItemStack(Items.STONE, 7));
            int first = lay(level, player);
            boolean ownStock = first == 9 && stock(mirror, Blocks.STONE) == 3 && talisman.get(KamiGear.STORED.get()) == 4;
            int second = lay(level, player);
            int left = player.getInventory().getItem(10).getCount();
            boolean allSources = second == 9 && stock(mirror, Blocks.STONE) == 0 && talisman.get(KamiGear.STORED.get()) == 0 && left == 5;
            int third = lay(level, player);
            boolean empty = third == 5 && player.getInventory().getItem(10).isEmpty() && lay(level, player) == 0;
            boolean others = stock(mirror, Blocks.DIRT) == 2 && stock(talisman, Blocks.DIRT) == 3;
            out.check("mirror_spends_each_block_once", ownStock && allSources && empty && others,
                    "laid " + first + ", " + second + ", " + third + " of 23; other materials kept=" + others);

            // As made in 1.7.0: a chosen block and a size, no stock of its own. The stone is a talisman's reserve.
            var old = new ItemStack(TTKRegistry.PLACEMENT_MIRROR.get());
            old.set(KamiGear.BOUND_BLOCK.get(), Blocks.STONE);
            old.set(KamiGear.MIRROR_SIZE.get(), 3);
            var reserve = new ItemStack(TTKRegistry.BLOCK_TALISMAN.get());
            reserve.set(KamiGear.BOUND_BLOCK.get(), Blocks.DIRT);
            reserve.set(KamiGear.STORED.get(), 6);
            reserve.set(KamiGear.PALETTE.get(), Map.of(Blocks.STONE, 11));
            player.setItemInHand(InteractionHand.MAIN_HAND, old);
            player.getInventory().setItem(9, reserve);
            int one = lay(level, player);
            int two = lay(level, player);
            out.check("mirror_from_1_7_0", one == 9 && two == 2 && stock(reserve, Blocks.STONE) == 0
                    && reserve.get(KamiGear.STORED.get()) == 6 && !old.has(KamiGear.PALETTE.get()), "laid " + one + " and " + two + " of 11");
        } finally {
            BlockMover.clear(level, PLACE);
        }
    }

    private static void seal(ServerLevel level, SelfTest171.Check out) {
        var player = player(level, "SealTester");
        var seal = new ItemStack(TTKRegistry.PERSISTENCE_SEAL.get());
        var totem = new ItemStack(Items.TOTEM_OF_UNDYING);
        player.setItemInHand(InteractionHand.MAIN_HAND, seal);
        player.setItemInHand(InteractionHand.OFF_HAND, totem);
        seal.finishUsingItem(level, player);
        boolean refused = seal.getCount() == 1 && totem.getCount() == 1 && !totem.has(KamiData.PERSISTENT.get());
        player.getInventory().setItem(12, new ItemStack(Items.TOTEM_OF_UNDYING));
        seal.finishUsingItem(level, player);
        boolean paid = seal.isEmpty() && totem.getCount() == 1 && totem.has(KamiData.PERSISTENT.get())
                && player.getInventory().getItem(12).isEmpty();
        out.check("persistence_seal_payment", refused && paid, "only the sealed totem refused=" + refused + " second totem paid=" + paid);
    }

    private static AspectAnalyzerBlockEntity analyzer(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof AspectAnalyzerBlockEntity be ? be : null;
    }

    private static boolean holds(ServerLevel level, BlockPos pos, net.minecraft.world.item.Item item) {
        var be = analyzer(level, pos);
        return be != null && be.held().is(item) && be.held().getCount() == 1;
    }

    private static boolean unsaved(ServerLevel level, BlockPos pos) {
        return level.getChunkAt(pos).isUnsaved();
    }

    private static void beforeReload(ServerLevel level, SelfTest171.Check out) {
        BlockPos front = BORDER.east();
        BlockPos end = front.north();
        level.setBlockAndUpdate(front, TTKRegistry.ASPECT_ANALYZER.get().defaultBlockState());
        level.setBlockAndUpdate(end, TTKRegistry.ASPECT_ANALYZER.get().defaultBlockState());
        analyzer(level, front).setHeld(new ItemStack(Items.DIAMOND));
        analyzer(level, end).setHeld(new ItemStack(Items.EMERALD));
        var mover = dislocator(level, BORDER, end);

        level.setBlockAndUpdate(PENDING.east(), Blocks.DIAMOND_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(PENDING.east(3), Blocks.EMERALD_BLOCK.defaultBlockState());
        var pending = dislocator(level, PENDING, PENDING.east(3));
        level.setBlockAndUpdate(MARKER, Blocks.GOLD_BLOCK.defaultBlockState());

        // Everything is on disk now, so only a chunk the swap marks is written again when the server stops.
        level.save(null, true, false);
        boolean clean = !unsaved(level, front) && !unsaved(level, end);
        mover.pulse();
        boolean swapped = holds(level, front, Items.EMERALD) && holds(level, end, Items.DIAMOND);
        boolean marked = unsaved(level, front) && unsaved(level, end);
        out.check("identical_devices_swap", clean && swapped && marked,
                "chunks clean before=" + clean + " swapped=" + swapped + " both chunks marked=" + marked);

        pending.pulse();
        pending.pulse();
        out.check("pulse_waiting_before_save", level.getBlockState(PENDING.east()).is(Blocks.EMERALD_BLOCK)
                && level.getBlockState(PENDING.east(3)).is(Blocks.DIAMOND_BLOCK), "one swap done, one pulse waiting; start this world again");
    }

    private static void reloaded(ServerLevel level, SelfTest171.Check out) {
        BlockPos front = BORDER.east();
        BlockPos end = front.north();
        try {
            boolean kept = holds(level, front, Items.EMERALD) && holds(level, end, Items.DIAMOND);
            out.check("identical_devices_after_reload", kept, "front emerald, end diamond=" + kept);
            boolean before = level.getBlockState(PENDING.east()).is(Blocks.EMERALD_BLOCK)
                    && level.getBlockState(PENDING.east(3)).is(Blocks.DIAMOND_BLOCK);
            var pending = (DislocatorBlockEntity) level.getBlockEntity(PENDING);
            for (int tick = 0; tick < 9; tick++) {
                DislocatorBlockEntity.serverTick(level, PENDING, pending.getBlockState(), pending);
            }
            boolean waited = level.getBlockState(PENDING.east()).is(Blocks.EMERALD_BLOCK);
            DislocatorBlockEntity.serverTick(level, PENDING, pending.getBlockState(), pending);
            boolean ran = level.getBlockState(PENDING.east()).is(Blocks.DIAMOND_BLOCK)
                    && level.getBlockState(PENDING.east(3)).is(Blocks.EMERALD_BLOCK);
            out.check("pulse_waiting_after_reload", before && waited && ran,
                    "saved mid-wait=" + before + " cooldown kept=" + waited + " waiting pulse ran=" + ran);
        } finally {
            clean(level, PENDING, front, end, BORDER, PENDING.east(), PENDING.east(3), PENDING, MARKER);
        }
    }
}
