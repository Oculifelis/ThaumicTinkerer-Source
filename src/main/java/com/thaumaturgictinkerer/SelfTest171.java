package com.thaumaturgictinkerer;

import com.leclowndu93150.thaumaturge.api.infusion.InfusionCraftedEvent;
import com.leclowndu93150.thaumaturge.content.casters.FocusPouchItem;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionInput;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionRecipe;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.mojang.authlib.GameProfile;
import com.thaumaturgictinkerer.device.AnimationTabletBlockEntity;
import com.thaumaturgictinkerer.device.BlockMover;
import com.thaumaturgictinkerer.device.DeviceMenu;
import com.thaumaturgictinkerer.device.RemotePlacerBlockEntity;
import com.thaumaturgictinkerer.enchant.EnchanterBlockEntity;
import com.thaumaturgictinkerer.kami.KamiGear;
import com.thaumaturgictinkerer.spell.DislocateEffect;
import com.thaumaturgictinkerer.spell.TTSpellBehaviors;
import com.thaumaturgictinkerer.transvector.DislocatorBlock;
import com.thaumaturgictinkerer.transvector.DislocatorBlockEntity;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;

/** 1.7.1 checks: config groups, paving slabs, the enchantment research gate, the device GUIs and ComputerCraft. */
final class SelfTest171 {
    /** Same as SelfTest's check, for the optional modules in other packages. */
    public interface Check {
        void check(String name, boolean ok, String detail);
    }

    private static final BlockPos BASE = new BlockPos(8, 290, 8);

    private SelfTest171() {
    }

    static void run(ServerLevel level, Check out) {
        groups(out);
        queuedDislocator(level, out);
        failedDislocation(level, out);
        SelfTestMoves.run(level, out);
        com.thaumaturgictinkerer.enchant.EnchantSelfTest.run(level, out::check);
        if (TTConfig.kami()) {
            infusionContents(level, out);
        }
        paving(level, out);
        enchantGate(level, out);
        menus(level, out);
        if (TTConfig.computerCraft()) {
            com.thaumaturgictinkerer.compat.cc.CCSelfTest.run(level, BASE.east(6), out::check);
        } else {
            out.check("computercraft_off_registers_nothing", !TTKRegistry.GOLEM_CONNECTOR.isBound(), "golem connector unbound");
        }
    }

    private static void groups(Check out) {
        Map<String, net.minecraft.world.level.block.Block> water = Blocks.WATER.builtInRegistryHolder().getData(TTDataMaps.FIRE_TRANSMUTATION);
        out.check("fires_group", TTConfig.fires() == (water != null && water.get("aer") == Blocks.CAKE), "water=" + water);
        var molten = ThaumaturgicTinkerer.id("molten_ichorium");
        var bucket = ThaumaturgicTinkerer.id("molten_ichorium_bucket");
        boolean casting = TTConfig.ichoriumCasting();
        out.check("kami_group", TTConfig.kami() == TTKRegistry.ICHOR_POUCH.isBound(), "kami=" + TTConfig.kami());
        boolean fluid = net.minecraft.core.registries.BuiltInRegistries.FLUID.containsKey(molten);
        boolean liquid = net.minecraft.core.registries.BuiltInRegistries.BLOCK.containsKey(molten);
        boolean item = net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(bucket);
        out.check("ichorium_casting_group", fluid == casting && liquid == casting && item == casting,
                "casting=" + casting + " fluid=" + fluid + " block=" + liquid + " bucket=" + item);
        BlockState grain = TTKRegistry.INFUSED_GRAIN.get().defaultBlockState();
        out.check("crops_refuse_bonemeal", TTConfig.cropsAllowBonemeal()
                || !((net.minecraft.world.level.block.BonemealableBlock) grain.getBlock()).isValidBonemealTarget(null, BlockPos.ZERO, grain), "");
    }

    private static void queuedDislocator(ServerLevel level, Check out) {
        BlockPos lower = BASE.south(6);
        BlockPos upper = lower.above();
        BlockPos dislocator = upper.west();
        BlockPos power = dislocator.west();
        BlockPos floor = lower.below();
        AABB area = new AABB(lower).inflate(3);
        var touched = List.of(power, dislocator, upper, lower, floor);
        if (touched.stream().anyMatch(pos -> !level.isEmptyBlock(pos))) {
            out.check("dislocator_queued_torch", false, "test positions occupied");
            return;
        }
        try {
            level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(lower, Blocks.TORCH.defaultBlockState());
            level.setBlockAndUpdate(upper, Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(dislocator, TTKRegistry.DISLOCATOR.get().defaultBlockState()
                    .setValue(DislocatorBlock.FACING, Direction.EAST));
            if (!(level.getBlockEntity(dislocator) instanceof DislocatorBlockEntity mover) || mover.link(lower) == null) {
                out.check("dislocator_queued_torch", false, "dislocator could not be linked");
                return;
            }
            level.setBlockAndUpdate(power, Blocks.REDSTONE_BLOCK.defaultBlockState());
            boolean swapped = level.getBlockState(lower).is(Blocks.STONE) && level.getBlockState(upper).is(Blocks.TORCH);
            level.removeBlock(power, false);
            level.setBlockAndUpdate(power, Blocks.REDSTONE_BLOCK.defaultBlockState());
            for (int tick = 0; tick < 9; tick++) {
                DislocatorBlockEntity.serverTick(level, dislocator, mover.getBlockState(), mover);
            }
            boolean queued = level.getBlockState(lower).is(Blocks.STONE) && level.getBlockState(upper).is(Blocks.TORCH);
            DislocatorBlockEntity.serverTick(level, dislocator, mover.getBlockState(), mover);
            boolean restored = level.getBlockState(lower).is(Blocks.TORCH) && level.getBlockState(upper).is(Blocks.STONE);
            int drops = torchDrops(level, area).stream().mapToInt(drop -> drop.getItem().getCount()).sum();
            out.check("dislocator_queued_torch", swapped && queued && restored && drops == 0,
                    "swapped=" + swapped + " queued=" + queued + " restored=" + restored + " dropped torches=" + drops);
        } finally {
            touched.forEach(pos -> level.removeBlock(pos, false));
            torchDrops(level, area).forEach(ItemEntity::discard);
        }
    }

    private static List<ItemEntity> torchDrops(ServerLevel level, AABB area) {
        return level.getEntitiesOfClass(ItemEntity.class, area, drop -> drop.getItem().is(Items.TORCH));
    }

    private static void failedDislocation(ServerLevel level, Check out) {
        BlockPos source = BASE.south(10);
        BlockPos top = source.atY(level.getMaxBuildHeight() - 1);
        Pig caster = EntityType.PIG.create(level);
        if (caster == null || !level.isEmptyBlock(source) || !level.isEmptyBlock(top)) {
            out.check("dislocation_failed_write", false, "test caster or positions unavailable");
            return;
        }
        try {
            level.setBlockAndUpdate(source, Blocks.CHEST.defaultBlockState());
            if (!(level.getBlockEntity(source) instanceof ChestBlockEntity chest)) {
                out.check("dislocation_failed_write", false, "test chest missing");
                return;
            }
            ItemStack contents = new ItemStack(Items.DIAMOND, 7);
            chest.setItem(4, contents.copy());
            var carried = List.of(BlockMover.take(level, source));
            BlockMover.clear(level, source);
            caster.setData(TTSpellBehaviors.DISLOCATED, carried);
            level.setBlockAndUpdate(top, Blocks.STONE.defaultBlockState());
            var hit = new BlockHitResult(Vec3.atCenterOf(top), Direction.UP, top, false);
            boolean rejected = DislocateEffect.placeCarried(level, caster, hit) == null;
            boolean retained = caster.getData(TTSpellBehaviors.DISLOCATED).equals(carried);
            var retry = new BlockHitResult(Vec3.atCenterOf(source), Direction.UP, source, false);
            boolean restored = source.equals(DislocateEffect.placeCarried(level, caster, retry))
                    && level.getBlockEntity(source) instanceof ChestBlockEntity restoredChest
                    && ItemStack.matches(contents, restoredChest.getItem(4))
                    && caster.getData(TTSpellBehaviors.DISLOCATED).isEmpty();
            out.check("dislocation_failed_write", rejected && retained && restored,
                    "rejected=" + rejected + " retained=" + retained + " restored contents=" + restored);
        } finally {
            BlockMover.clear(level, source);
            level.removeBlock(top, false);
            caster.discard();
        }
    }

    private static void infusionContents(ServerLevel level, Check out) {
        ItemStack pouch = new ItemStack(TTItems.FOCUS_POUCH.get());
        var foci = NonNullList.withSize(FocusPouchItem.SIZE, ItemStack.EMPTY);
        foci.set(1, new ItemStack(TTItems.FOCUS_1.get()));
        foci.set(FocusPouchItem.SIZE - 1, new ItemStack(TTItems.FOCUS_2.get()));
        FocusPouchItem.setInventory(pouch, foci);
        ItemStack ichor = infusionResult(level, "ichor_pouch", pouch);
        var stored = NonNullList.withSize(FocusPouchItem.SIZE, ItemStack.EMPTY);
        ichor.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(stored);
        out.check("infusion_pouch_contents", ichor.is(TTKRegistry.ICHOR_POUCH.get())
                && ItemStack.listMatches(foci, stored), "result=" + ichor + " stored=" + stored);

        ItemStack talisman = new ItemStack(TTKRegistry.BLOCK_TALISMAN.get());
        talisman.set(KamiGear.BOUND_BLOCK.get(), Blocks.STONE);
        talisman.set(KamiGear.STORED.get(), 29);
        talisman.set(KamiGear.PALETTE.get(), Map.of(Blocks.DIRT, 17, Blocks.OAK_PLANKS, 65));
        ItemStack mirror = infusionResult(level, "placement_mirror", talisman);
        var stock = mirror.getOrDefault(KamiGear.PALETTE.get(), Map.of());
        out.check("infusion_talisman_contents", mirror.is(TTKRegistry.PLACEMENT_MIRROR.get())
                && mirror.get(KamiGear.BOUND_BLOCK.get()) == Blocks.STONE
                && stock.equals(Map.of(Blocks.STONE, 29, Blocks.DIRT, 17, Blocks.OAK_PLANKS, 65)), "stock=" + stock);
    }

    private static ItemStack infusionResult(ServerLevel level, String recipePath, ItemStack catalyst) {
        var id = ThaumaturgicTinkerer.id("infusion/" + recipePath);
        var holder = level.getServer().getRecipeManager().byKey(id).orElseThrow();
        if (!(holder.value() instanceof InfusionRecipe recipe)) {
            throw new IllegalStateException("Expected infusion recipe " + id);
        }
        var ingredients = recipe.components().stream().map(ingredient -> ingredient.getItems()[0].copy()).toList();
        var input = new InfusionInput(catalyst, ingredients);
        if (!recipe.matches(input, level)) {
            return ItemStack.EMPTY;
        }
        ItemStack result = recipe.jobResult(input, level.getRandom(), level.registryAccess());
        return NeoForge.EVENT_BUS.post(new InfusionCraftedEvent(level, BASE, null, catalyst, result)).getResult();
    }

    private static void paving(ServerLevel level, Check out) {
        BlockPos slab = BASE;
        level.setBlockAndUpdate(slab, TTKRegistry.WARD_SLAB.get().defaultBlockState());
        out.check("ward_slab_entity", level.getBlockEntity(slab) instanceof com.thaumaturgictinkerer.block.WardSlabBlockEntity,
                String.valueOf(level.getBlockEntity(slab)));
        level.setBlockAndUpdate(slab.above(), com.leclowndu93150.thaumaturge.registry.TTBlocks.BARRIER.get().defaultBlockState());
        level.setBlockAndUpdate(slab, Blocks.AIR.defaultBlockState());
        out.check("ward_slab_clears_barrier", level.getBlockState(slab.above()).isAir(), level.getBlockState(slab.above()).toString());
        Pig pig = EntityType.PIG.create(level);
        if (pig != null) {
            TTKRegistry.TRAVEL_SLAB.get().stepOn(level, slab, TTKRegistry.TRAVEL_SLAB.get().defaultBlockState(), pig);
            out.check("travel_slab_speed", pig.hasEffect(MobEffects.MOVEMENT_SPEED) && pig.hasEffect(MobEffects.JUMP), pig.getActiveEffects().toString());
            pig.discard();
        }
    }

    private static void enchantGate(ServerLevel level, Check out) {
        var vampirism = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .get(ResourceKey.create(Registries.ENCHANTMENT, ThaumaturgicTinkerer.legacyId("vampirism")));
        if (vampirism.isEmpty()) {
            out.check("enchant_research_gate", false, "no vampirism enchantment");
            return;
        }
        FakePlayer novice = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "EnchantTester"));
        out.check("enchant_research_gate", EnchanterBlockEntity.researched(vampirism.get(), null)
                && !EnchanterBlockEntity.researched(vampirism.get(), novice), "unresearched player sees it hidden");
    }

    private static void menus(ServerLevel level, Check out) {
        BlockPos pos = BASE.east(2);
        level.setBlockAndUpdate(pos, TTKRegistry.REMOTE_PLACER.get().defaultBlockState());
        level.setBlockAndUpdate(pos.east(), TTKRegistry.ANIMATION_TABLET.get().defaultBlockState());
        try {
            var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "MenuTester")) {
                @Override
                public OptionalInt openMenu(MenuProvider provider, Consumer<RegistryFriendlyByteBuf> extraData) {
                    containerMenu = provider.createMenu(1, getInventory(), this);
                    return OptionalInt.of(1);
                }
            };
            player.setPos(net.minecraft.world.phys.Vec3.atCenterOf(pos.above()));
            if (!(level.getBlockEntity(pos) instanceof RemotePlacerBlockEntity placer)
                    || !(level.getBlockEntity(pos.east()) instanceof AnimationTabletBlockEntity tablet)) {
                out.check("device_menu_setup", false, "devices missing");
                return;
            }
            DeviceMenu.open(player, placer);
            boolean opened = player.containerMenu instanceof DeviceMenu;
            out.check("device_menu_opens", opened, String.valueOf(player.containerMenu));
            if (!opened) return;
            DeviceMenu menu = (DeviceMenu) player.containerMenu;
            menu.clickMenuButton(player, 2);
            out.check("remote_placer_distance_button", placer.reach() == 3, "reach=" + placer.reach());
            player.getInventory().setItem(0, new ItemStack(Items.STONE, 64));
            int invSlot = menu.slots.size() - 9;
            menu.quickMoveStack(player, invSlot);
            boolean in = placer.held().is(Items.STONE) && placer.held().getCount() == 64 && player.getInventory().countItem(Items.STONE) == 0;
            String afterIn = "held=" + placer.held() + " inv=" + player.getInventory().countItem(Items.STONE);
            menu.quickMoveStack(player, 0);
            // Shift-click out fills the player's slots from the hotbar end, as vanilla containers do, so count the whole inventory.
            boolean back = placer.held().isEmpty() && player.getInventory().countItem(Items.STONE) == 64;
            out.check("device_menu_slot_no_dupe", in && back,
                    "in: " + afterIn + ", out: held=" + placer.held() + " inv=" + player.getInventory().countItem(Items.STONE));
            player.getInventory().clearContent();
            player.getInventory().setItem(0, new ItemStack(Items.DIRT));
            menu.quickMoveStack(player, invSlot);
            out.check("device_menu_placer_accepts_blocks_only", placer.held().is(Items.DIRT), "held=" + placer.held());
            player.closeContainer();
            DeviceMenu.open(player, tablet);
            if (player.containerMenu instanceof DeviceMenu tabletMenu) {
                tabletMenu.clickMenuButton(player, 2);
                tabletMenu.clickMenuButton(player, 0);
                out.check("tablet_menu_buttons", tablet.mode() == AnimationTabletBlockEntity.Mode.RIGHT_REDSTONE, tablet.mode().serialName());
            }
            player.closeContainer();
        } finally {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(pos.east(), Blocks.AIR.defaultBlockState());
            level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(3))
                    .forEach(net.minecraft.world.entity.Entity::discard);
        }
    }
}
