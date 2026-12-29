package com.thaumaturgictinkerer;

import com.mojang.authlib.GameProfile;
import com.thaumaturgictinkerer.kami.KamiGear;
import com.thaumaturgictinkerer.kami.WarpGateMenu;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import com.thaumaturgictinkerer.compat.CropHarvest;
import com.thaumaturgictinkerer.crops.CropGenes;
import com.thaumaturgictinkerer.crops.InfusedGrainBlockEntity;
import com.thaumaturgictinkerer.device.AnimationTabletBlockEntity;
import com.thaumaturgictinkerer.enchant.EnchanterBlockEntity;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * Save/load round trips of the Enchanter work cycle and the Dynamism Tablet mode, plus Vein drops, run once the dev server has started
 * when the JVM has {@code -Dthaumaturgictinkerer.selftest=true} (only the Gradle server run sets it). Logs one
 * {@code SELFTEST PASS} or {@code SELFTEST FAIL} line per check.
 */
final class SelfTest {
    private static final BlockPos POS = new BlockPos(0, 64, 0);

    private SelfTest() {
    }

    static void register() {
        if (Boolean.getBoolean("thaumaturgictinkerer.selftest")) {
            NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> {
                run(e.getServer().overworld());
                vein(e.getServer());
                if (Boolean.getBoolean("thaumaturgictinkerer.selftest.exit")) {
                    ThaumaturgicTinkerer.LOG.info("SELFTEST DONE, stopping the server");
                    e.getServer().halt(false);
                }
            });
        }
    }

    private static void skyPearl(ServerLevel level) {
        BlockPos first = new BlockPos(2, 290, 2);
        BlockPos second = first.east();
        if (!level.isEmptyBlock(first) || !level.isEmptyBlock(second)) {
            check("sky_pearl_setup", false, "test positions occupied");
            return;
        }
        try {
            level.setBlockAndUpdate(first, TTKRegistry.WARP_GATE.get().defaultBlockState());
            level.setBlockAndUpdate(second, TTKRegistry.WARP_GATE.get().defaultBlockState());
            // FakePlayer skips menu opening. Capture the server menu without a network client.
            var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "PearlTester")) {
                @Override
                public OptionalInt openMenu(MenuProvider provider, Consumer<RegistryFriendlyByteBuf> extraData) {
                    containerMenu = provider.createMenu(1, getInventory(), this);
                    return OptionalInt.of(1);
                }
            };
            player.setGameMode(GameType.SURVIVAL);
            player.setPos(Vec3.atCenterOf(first.above()));
            var hand = InteractionHand.MAIN_HAND;
            var pearl = new ItemStack(TTKRegistry.SKY_PEARL.get());
            player.setItemInHand(hand, pearl);
            var hitA = new BlockHitResult(Vec3.atCenterOf(first), Direction.UP, first, false);
            var hitB = new BlockHitResult(Vec3.atCenterOf(second), Direction.UP, second, false);
            var link = KamiGear.GATE_LINK.get();
            GlobalPos destination = GlobalPos.of(level.dimension(), first);
            player.setShiftKeyDown(true);
            player.gameMode.useItemOn(player, level, pearl, hand, hitA);
            check("sky_pearl_sneak_binds", destination.equals(pearl.get(link))
                    && player.containerMenu == player.inventoryMenu, "link=" + pearl.get(link));
            player.setShiftKeyDown(false);
            player.gameMode.useItemOn(player, level, pearl, hand, hitB);
            check("sky_pearl_open_preserves_link", destination.equals(pearl.get(link))
                    && player.containerMenu instanceof WarpGateMenu menu && !menu.travel() && menu.getSlot(0).mayPlace(pearl),
                    "menu=" + player.containerMenu + " link=" + pearl.get(link));
            player.closeContainer();
            player.setShiftKeyDown(true);
            player.gameMode.useItemOn(player, level, pearl, hand, hitB);
            check("sky_pearl_bound_sneak_preserves_link", destination.equals(pearl.get(link)), "link=" + pearl.get(link));
            player.gameMode.useItem(player, level, pearl, hand);
            check("sky_pearl_clear_in_air", !pearl.has(link), "link=" + pearl.get(link));
            player.gameMode.useItemOn(player, level, pearl, hand, hitB);
            check("sky_pearl_rebind_after_clear", GlobalPos.of(level.dimension(), second).equals(pearl.get(link)), "link=" + pearl.get(link));
        } catch (Exception ex) {
            ThaumaturgicTinkerer.LOG.error("SELFTEST FAIL sky_pearl interaction", ex);
        } finally {
            level.removeBlock(first, false);
            level.removeBlock(second, false);
        }
    }

    /**
     * Vein breaks each block as the casting player. The wand in hand is no pickaxe, so ores must still drop their
     * pickaxe loot; logs drop as before; a silk touch pickaxe in hand keeps its enchantment.
     */
    private static void vein(net.minecraft.server.MinecraftServer server) {
        try {
            net.minecraft.server.level.ServerLevel level = server.overworld();
            var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
            var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
            veinCase(level, player, "vein_iron_ore", net.minecraft.world.level.block.Blocks.IRON_ORE,
                    new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK), net.minecraft.world.item.Items.RAW_IRON);
            veinCase(level, player, "vein_coal_ore", net.minecraft.world.level.block.Blocks.COAL_ORE,
                    new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK), net.minecraft.world.item.Items.COAL);
            veinCase(level, player, "vein_deepslate_iron_ore", net.minecraft.world.level.block.Blocks.DEEPSLATE_IRON_ORE,
                    net.minecraft.world.item.ItemStack.EMPTY, net.minecraft.world.item.Items.RAW_IRON);
            veinCase(level, player, "vein_oak_log", net.minecraft.world.level.block.Blocks.OAK_LOG,
                    new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK), net.minecraft.world.item.Items.OAK_LOG);
            var silk = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE);
            silk.enchant(level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                    .getOrThrow(Enchantments.SILK_TOUCH), 1);
            veinCase(level, player, "vein_silk_touch", net.minecraft.world.level.block.Blocks.IRON_ORE, silk,
                    net.minecraft.world.item.Items.IRON_ORE);
            player.setItemInHand(hand, net.minecraft.world.item.ItemStack.EMPTY);
        } catch (Exception ex) {
            ThaumaturgicTinkerer.LOG.error("SELFTEST FAIL vein crashed", ex);
        }
    }

    private static void veinCase(net.minecraft.server.level.ServerLevel level, net.minecraft.server.level.ServerPlayer player,
            String name, net.minecraft.world.level.block.Block block, net.minecraft.world.item.ItemStack held,
            net.minecraft.world.item.Item expected) {
        BlockPos pos = new BlockPos(0, 250, 0);
        var box = new net.minecraft.world.phys.AABB(pos).inflate(3);
        level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box).forEach(net.minecraft.world.entity.Entity::discard);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, held.copy());
        level.setBlock(pos, block.defaultBlockState(), 3);
        boolean broken = com.thaumaturgictinkerer.spell.VeinEffect.breakVeinBlock(level, pos, player);
        var drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box);
        int count = drops.stream().filter(e -> e.getItem().is(expected)).mapToInt(e -> e.getItem().getCount()).sum();
        boolean gone = level.getBlockState(pos).isAir();
        check(name, broken && gone && count > 0, "broken=" + broken + " air=" + gone + " " + expected + " x" + count
                + " drops=" + drops.stream().map(e -> e.getItem().toString()).toList());
        drops.forEach(net.minecraft.world.entity.Entity::discard);
        level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
    }

    static void check(String name, boolean ok, String detail) {
        ThaumaturgicTinkerer.LOG.info("SELFTEST {} {}: {}", ok ? "PASS" : "FAIL", name, detail);
    }

    private static <T extends BlockEntity> T roundTrip(HolderLookup.Provider registries, T be, Function<BlockPos, T> fresh) {
        CompoundTag tag = be.saveWithoutMetadata(registries);
        T loaded = fresh.apply(POS);
        loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag));
        return loaded;
    }

    private static EnchanterBlockEntity enchanter(BlockPos pos) {
        return new EnchanterBlockEntity(pos, TTKRegistry.ENCHANTER.get().defaultBlockState());
    }

    private static AnimationTabletBlockEntity tablet(BlockPos pos) {
        return new AnimationTabletBlockEntity(pos, TTKRegistry.ANIMATION_TABLET.get().defaultBlockState());
    }

    /** The shipped Kamitesque gaze, or the value the test datapack in tools/selftest_datapack sets. */
    private static void gaze() {
        TTDataMaps.Gaze g = TTKRegistry.AIDED_EYE.get().builtInRegistryHolder().getData(TTDataMaps.GAZE);
        if (g != null && g.ticks() == 77) {
            check("gaze_override", g.amplifier() == 0 && g.range() == 15, g.toString());
        } else {
            check("gaze_default", g != null && g.ticks() == 200 && g.amplifier() == 1 && g.range() == 15
                    && g.cost().size() == 1, g + " (test pack not loaded)");
        }
    }

    private static void harvestAndAltar(ServerLevel level) {
        CompoundTag genes = new CompoundTag();
        genes.putInt("aer", -1);
        genes.putInt("ignis", 3);
        genes.putInt("ordo", Integer.MAX_VALUE);
        genes.putInt("extra", 10);
        var normalized = CropGenes.TENDENCIES_CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, genes).getOrThrow();
        check("crop_gene_budget", normalized.equals(Map.of("ignis", 3, "ordo", 47)), normalized.toString());

        var aer = CropGenes.aspect(level, InfusedGrainBlockEntity.DEFAULT).orElseThrow();
        var entry = new TTDataMaps.CropLoot(Items.WHEAT, 2, Integer.MAX_VALUE, Optional.empty());
        List<CropHarvest> pages = CropHarvest.pages(level, aer, Collections.nCopies(6, entry));
        check("harvest_page_overflow", pages.size() == 2 && pages.get(0).loot().size() == 5
                && pages.get(1).loot().size() == 1 && pages.get(1).loot().get(0).getCount() == 2
                && pages.stream().allMatch(page -> page.totalWeight() == 6L * Integer.MAX_VALUE),
                "pages=" + pages.size());
        var shape = TTKRegistry.SUMMON.get().defaultBlockState().getRenderShape();
        check("summon_render", shape == RenderShape.MODEL, shape.toString());
    }

    private static void run(ServerLevel level) {
        if (TTConfig.kami()) skyPearl(level);
        HolderLookup.Provider registries = level.registryAccess();
        try {
            EnchanterBlockEntity idle = enchanter(POS);
            EnchanterBlockEntity idleBack = roundTrip(registries, idle, SelfTest::enchanter);
            check("enchanter_roundtrip_idle", idleBack.phase() == EnchanterBlockEntity.Phase.IDLE
                    && idle.snapshot().equals(idleBack.snapshot()), idleBack.snapshot());

            EnchanterBlockEntity working = enchanter(POS);
            working.selfTestWorking(Enchantments.SHARPNESS);
            EnchanterBlockEntity workingBack = roundTrip(registries, working, SelfTest::enchanter);
            check("enchanter_roundtrip_working", workingBack.phase() == EnchanterBlockEntity.Phase.WORKING
                    && working.snapshot().equals(workingBack.snapshot()), workingBack.snapshot());

            for (AnimationTabletBlockEntity.Mode m : AnimationTabletBlockEntity.Mode.values()) {
                AnimationTabletBlockEntity t = tablet(POS);
                t.selfTestSet(m, m.ordinal() % 2 == 1);
                AnimationTabletBlockEntity back = roundTrip(registries, t, SelfTest::tablet);
                check("tablet_roundtrip_" + m.serialName(), t.snapshot().equals(back.snapshot()), back.snapshot());
            }
            legacy(registries);
            if (TTConfig.kami()) gaze();
            harvestAndAltar(level);
            SelfTest171.run(level, SelfTest::check);
        } catch (Exception ex) {
            ThaumaturgicTinkerer.LOG.error("SELFTEST FAIL crashed", ex);
        }
    }

    /** Pre-1.0 saves use the "thaumictinkerer" ids: each must still decode the way a chunk or inventory load does. */
    private static void legacy(HolderLookup.Provider registries) throws Exception {
        int entries = 0, resolved = 0;
        for (net.minecraft.core.Registry<?> r : net.minecraft.core.registries.BuiltInRegistries.REGISTRY) {
            for (net.minecraft.resources.Identifier id : r.keySet()) {
                if (id.getNamespace().equals(ThaumaturgicTinkerer.MODID)) {
                    entries++;
                    Object old = r.getValue(ThaumaturgicTinkerer.legacyId(id.getPath()));
                    if (old != null && old == r.getValue(id)) {
                        resolved++;
                    }
                }
            }
        }
        check("legacy_aliases", entries > 0 && entries == resolved, resolved + "/" + entries + " old ids resolve");

        var ops = registries.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
        var state = net.minecraft.world.level.block.state.BlockState.CODEC.parse(ops,
                net.minecraft.nbt.TagParser.parseCompoundFully("{Name:\"thaumictinkerer:dark_quartz_block\"}"));
        check("legacy_block", state.result().map(b -> b.getBlock() == TTKRegistry.DARK_QUARTZ_BLOCK.get()).orElse(false),
                String.valueOf(state));

        var be = BlockEntity.loadStatic(POS, TTKRegistry.REPAIRER.get().defaultBlockState(),
                net.minecraft.nbt.TagParser.parseCompoundFully("{id:\"thaumictinkerer:repairer\"}"), registries);
        check("legacy_block_entity", be != null, String.valueOf(be));

        // KAMI items, foci and the Bedrock dimension exist only with the kami switch on.
        if (TTConfig.kami()) {
            var hoe = net.minecraft.world.item.ItemStack.CODEC.parse(ops, net.minecraft.nbt.TagParser.parseCompoundFully(
                    "{id:\"thaumictinkerer:ichorium_hoe\",count:1,components:{\"thaumictinkerer:hoe_mode\":\"mutate\","
                            + "\"minecraft:enchantments\":{\"thaumictinkerer:vampirism\":2}}}"));
            check("legacy_item", hoe.result().map(st -> st.getItem() == TTKRegistry.ICHORIUM_HOE.get()
                    && st.get(com.thaumaturgictinkerer.kami.KamiData.HOE_MODE.get()) == com.thaumaturgictinkerer.kami.KamiData.HoeMode.MUTATE
                    && !st.getEnchantments().isEmpty()).orElse(false), String.valueOf(hoe.result().map(st -> st.getComponents()).orElse(null)) + " " + hoe.error().map(Object::toString).orElse(""));

            var focus = net.minecraft.world.item.ItemStack.CODEC.parse(ops, net.minecraft.nbt.TagParser.parseCompoundFully(
                    "{id:\"thaumaturge:focus_2\",count:1,components:{\"thaumaturge:spell\":{style:\"instant\","
                            + "root:{part:\"thaumaturge:origin\",children:[{part:\"thaumictinkerer:shadowbeam\"}]}}}}"));
            check("legacy_focus", focus.result().map(st -> st.getComponents().keySet().stream()
                    .anyMatch(t -> String.valueOf(net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(t)).equals("thaumaturge:spell")))
                    .orElse(false), focus.error().map(Object::toString).orElse("decoded"));

            check("legacy_dimension", registries.lookupOrThrow(net.minecraft.core.registries.Registries.LEVEL_STEM)
                    .get(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LEVEL_STEM,
                            ThaumaturgicTinkerer.legacyId("bedrock"))).isPresent(), "thaumictinkerer:bedrock");
        }

        // Research saved under the old ids moves to the new ones on login (LegacyIds.migrate).
        var k = new com.leclowndu93150.thaumaturge.content.research.PlayerKnowledge();
        var flag = com.leclowndu93150.thaumaturge.api.capability.ResearchFlag.values()[0];
        var type = com.leclowndu93150.thaumaturge.api.capability.KnowledgeType.values()[0];
        var catKey = com.leclowndu93150.thaumaturge.api.research.IResearchCategory.REGISTRY_KEY;
        var oldCat = net.minecraft.resources.ResourceKey.create(catKey, ThaumaturgicTinkerer.legacyId(ThaumaturgicTinkerer.LEGACY_MODID));
        var newCat = net.minecraft.resources.ResourceKey.create(catKey, ThaumaturgicTinkerer.id(ThaumaturgicTinkerer.MODID));
        var oldStaged = ThaumaturgicTinkerer.legacyId("ichor");
        var oldDone = ThaumaturgicTinkerer.legacyId("kami");
        k.addResearch(oldStaged);
        k.setResearchStage(oldStaged, 2);
        k.setResearchFlag(oldStaged, flag);
        k.addResearch(oldDone);
        k.markComplete(oldDone);
        boolean doneBefore = k.isResearchComplete(oldDone);
        k.addKnowledge(type, oldCat, 7);
        int moved = LegacyIds.migrate(k);
        var nowStaged = ThaumaturgicTinkerer.id("ichor");
        var nowDone = ThaumaturgicTinkerer.id("kami");
        String detail = "moved=" + moved + " list=" + k.researchList() + " stage=" + k.researchStage(nowStaged)
                + " flag=" + k.hasResearchFlag(nowStaged, flag) + " done=" + doneBefore + "->" + k.isResearchComplete(nowDone)
                + " points=" + k.rawKnowledge(type, oldCat) + "->" + k.rawKnowledge(type, newCat);
        check("legacy_research", !k.researchList().contains(oldStaged) && !k.researchList().contains(oldDone)
                && k.researchList().contains(nowStaged) && k.researchList().contains(nowDone)
                && k.researchStage(nowStaged) == 2 && k.hasResearchFlag(nowStaged, flag)
                && k.isResearchComplete(nowDone) == doneBefore
                && k.rawKnowledge(type, oldCat) == 0 && k.rawKnowledge(type, newCat) == 7, detail);
    }
}
