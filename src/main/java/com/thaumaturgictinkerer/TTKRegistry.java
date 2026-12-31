package com.thaumaturgictinkerer;

import com.leclowndu93150.thaumaturge.api.wands.WandCap;
import com.leclowndu93150.thaumaturge.api.wands.WandRod;
import com.leclowndu93150.thaumaturge.content.wands.ItemWandCap;
import com.leclowndu93150.thaumaturge.content.wands.ItemWandRod;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.thaumaturgictinkerer.kami.AwakenedAxeItem;
import com.thaumaturgictinkerer.kami.AwakenedPickItem;
import com.thaumaturgictinkerer.kami.AwakenedShovelItem;
import com.thaumaturgictinkerer.kami.AwakenedSwordItem;
import com.thaumaturgictinkerer.kami.BedrockPortalBlock;
import com.thaumaturgictinkerer.kami.BlockTalismanItem;
import com.thaumaturgictinkerer.kami.IchorArmorItem;
import com.thaumaturgictinkerer.kami.IchorPouchItem;
import com.thaumaturgictinkerer.kami.PlacementMirrorItem;
import com.thaumaturgictinkerer.kami.SkyPearlItem;
import com.thaumaturgictinkerer.kami.WarpGateBlock;
import com.thaumaturgictinkerer.kami.WarpGateBlockEntity;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.core.Holder;
import net.neoforged.neoforge.common.SimpleTier;
import com.thaumaturgictinkerer.block.GasBlock;
import com.thaumaturgictinkerer.block.ImbuedFireBlock;
import com.thaumaturgictinkerer.block.NitorGasBlock;
import com.thaumaturgictinkerer.device.AnimationTabletBlockEntity;
import com.thaumaturgictinkerer.device.AspectAnalyzerBlockEntity;
import com.thaumaturgictinkerer.device.DeviceBlock;
import com.thaumaturgictinkerer.device.RemotePlacerBlockEntity;
import com.thaumaturgictinkerer.block.SpectralPlatformBlock;
import com.thaumaturgictinkerer.magnet.MagnetBlock;
import com.thaumaturgictinkerer.magnet.MagnetBlockEntity;
import com.thaumaturgictinkerer.magnet.SoulMouldItem;
import com.thaumaturgictinkerer.mobilizer.MobilizerBlockEntity;
import com.thaumaturgictinkerer.mobilizer.RelayBlockEntity;
import com.thaumaturgictinkerer.transvector.ConnectorItem;
import com.thaumaturgictinkerer.transvector.DislocatorBlock;
import com.thaumaturgictinkerer.transvector.DislocatorBlockEntity;
import com.thaumaturgictinkerer.transvector.InterfaceBlockEntity;
import com.thaumaturgictinkerer.transvector.TransvectorBlock;
import net.neoforged.neoforge.capabilities.Capabilities;
import com.thaumaturgictinkerer.device.FunnelBlock;
import com.thaumaturgictinkerer.device.FunnelBlockEntity;
import com.thaumaturgictinkerer.device.RepairerBlock;
import com.thaumaturgictinkerer.device.RepairerBlockEntity;
import com.thaumaturgictinkerer.item.BrightNitorItem;
import com.thaumaturgictinkerer.item.ImbuedFireItem;
import com.thaumaturgictinkerer.item.XpTalismanItem;
import com.thaumaturgictinkerer.enchant.EnchanterBlock;
import com.thaumaturgictinkerer.enchant.EnchanterBlockEntity;
import com.thaumaturgictinkerer.enchant.SpellClothRecipe;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.level.material.PushReaction;
import com.thaumaturgictinkerer.item.GasItem;
import com.thaumaturgictinkerer.item.GasRemoverItem;
import com.thaumaturgictinkerer.kami.ConjurerHoeItem;
import com.thaumaturgictinkerer.kami.NichorBlock;
import com.thaumaturgictinkerer.kami.NichorBlockEntity;
import com.thaumaturgictinkerer.kami.PersistenceSealItem;
import com.thaumaturgictinkerer.kami.RawBedrockBlock;
import com.thaumaturgictinkerer.kami.RootCrystalBlock;
import com.thaumaturgictinkerer.kami.RootCrystalBlockEntity;
import com.thaumaturgictinkerer.kami.VoidbanisherClawItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TTKRegistry {
    private static final String MODID = ThaumaturgicTinkerer.MODID;

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final DeferredRegister<net.minecraft.world.item.crafting.RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);

    // Kami (phases 7 and 8) has its own registers: with the kami switch off they never register.
    public static final DeferredRegister.Blocks KAMI_BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items KAMI_ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<BlockEntityType<?>> KAMI_BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    /** ComputerCraft content: registered only with CC: Tweaked installed and its switch on. */
    public static final DeferredRegister.Blocks CC_BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items CC_ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<BlockEntityType<?>> CC_BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);

    private static final List<Supplier<? extends Item>> TAB_ITEMS = new ArrayList<>();
    private static final List<Supplier<? extends Item>> KAMI_TAB_ITEMS = new ArrayList<>();
    private static final List<Supplier<? extends Item>> CC_TAB_ITEMS = new ArrayList<>();

    // Smokey Quartz: the vanilla quartz set in black (TC4 hardness 0.8, resistance 10).
    private static final UnaryOperator<BlockBehaviour.Properties> QUARTZ = p -> p.mapColor(MapColor.COLOR_BLACK)
            .instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(0.8f, 10f);

    public static final DeferredItem<Item> DARK_QUARTZ = item("dark_quartz", Item::new, p -> p);
    public static final DeferredBlock<Block> ICHOR_BLOCK = kBlock("ichor_block", Block::new, p -> p.strength(5, 8).requiresCorrectToolForDrops().sound(net.minecraft.world.level.block.SoundType.METAL));
    public static final DeferredBlock<Block> ICHORIUM_BLOCK = kBlock("ichorium_block", Block::new, p -> p.strength(5, 8).requiresCorrectToolForDrops().sound(net.minecraft.world.level.block.SoundType.METAL));
    public static final DeferredBlock<Block> DARK_QUARTZ_BLOCK = block("dark_quartz_block", Block::new, QUARTZ);
    public static final DeferredBlock<Block> CHISELED_DARK_QUARTZ = block("chiseled_dark_quartz_block", Block::new, QUARTZ);
    public static final DeferredBlock<RotatedPillarBlock> DARK_QUARTZ_PILLAR = block("dark_quartz_pillar", RotatedPillarBlock::new, QUARTZ);
    public static final DeferredBlock<SlabBlock> DARK_QUARTZ_SLAB = block("dark_quartz_slab", SlabBlock::new, QUARTZ);
    public static final DeferredBlock<StairBlock> DARK_QUARTZ_STAIRS = block("dark_quartz_stairs",
            p -> new StairBlock(DARK_QUARTZ_BLOCK.get().defaultBlockState(), p), QUARTZ);

    public static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, ThaumaturgicTinkerer.MODID);
    /** TT's device GUIs: Animation Tablet, Remote Placer, Aspect Analyzer and Mob Magnet. */
    public static final java.util.function.Supplier<net.minecraft.world.inventory.MenuType<com.thaumaturgictinkerer.device.DeviceMenu>> DEVICE_MENU =
            MENUS.register("device", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(com.thaumaturgictinkerer.device.DeviceMenu::client));

    // TT's Golem Connector (BlockGolemConnector): wood, only with ComputerCraft.
    public static final DeferredBlock<com.thaumaturgictinkerer.device.GolemConnectorBlock> GOLEM_CONNECTOR = ccBlock("golem_connector",
            com.thaumaturgictinkerer.device.GolemConnectorBlock::new, p -> p.mapColor(MapColor.WOOD).strength(2f).sound(SoundType.WOOD));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.thaumaturgictinkerer.device.GolemConnectorBlockEntity>> GOLEM_CONNECTOR_BE =
            CC_BLOCK_ENTITIES.register("golem_connector", () -> BlockEntityType.Builder.of(com.thaumaturgictinkerer.device.GolemConnectorBlockEntity::new, GOLEM_CONNECTOR.get()).build(null));

    // TT's paving slabs and stairs (BlockTravelSlab, BlockTravelStairs, BlockWardSlab): rock, hardness 0.8, resistance 10.
    private static final UnaryOperator<BlockBehaviour.Properties> PAVING = p -> p.mapColor(MapColor.STONE)
            .instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(0.8f, 10f).sound(SoundType.STONE);
    public static final DeferredBlock<com.thaumaturgictinkerer.block.PavingSlabBlock> TRAVEL_SLAB = block("travel_slab",
            p -> new com.thaumaturgictinkerer.block.PavingSlabBlock(false, p), PAVING);
    public static final DeferredBlock<com.thaumaturgictinkerer.block.TravelStairsBlock> TRAVEL_STAIRS = block("travel_stairs",
            p -> new com.thaumaturgictinkerer.block.TravelStairsBlock(
                    com.leclowndu93150.thaumaturge.registry.TTBlocks.PAVING_STONE_TRAVEL.get().defaultBlockState(), p), PAVING);
    public static final DeferredBlock<com.thaumaturgictinkerer.block.PavingSlabBlock> WARD_SLAB = block("ward_slab",
            p -> new com.thaumaturgictinkerer.block.PavingSlabBlock(true, p), PAVING);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.thaumaturgictinkerer.block.WardSlabBlockEntity>> WARD_SLAB_BE =
            BLOCK_ENTITIES.register("ward_slab", () -> BlockEntityType.Builder.of(com.thaumaturgictinkerer.block.WardSlabBlockEntity::new, WARD_SLAB.get()).build(null));

    // Gases have no block item: their phials place them.
    public static final DeferredBlock<GasBlock> GASEOUS_LIGHT = rawBlock("gaseous_light",
            p -> new GasBlock(p, 0, ParticleTypes.END_ROD), p -> GasBlock.properties(p).lightLevel(s -> 13));
    public static final DeferredBlock<GasBlock> GASEOUS_SHADOW = rawBlock("gaseous_shadow",
            p -> new GasBlock(p, 13, ParticleTypes.SQUID_INK), GasBlock::properties);

    public static final DeferredItem<GasItem> GASEOUS_LIGHT_ITEM = item("gaseous_light", p -> new GasItem(p, GASEOUS_LIGHT), p -> p);
    public static final DeferredItem<GasItem> GASEOUS_SHADOW_ITEM = item("gaseous_shadow", p -> new GasItem(p, GASEOUS_SHADOW), p -> p);
    public static final DeferredItem<GasRemoverItem> GAS_REMOVER = item("gas_remover", GasRemoverItem::new,
            p -> p.stacksTo(1).rarity(Rarity.UNCOMMON));

    // ---- phase 2: nitor, imbued fires, essentia devices ----

    public static final DeferredItem<BrightNitorItem> BRIGHT_NITOR = item("bright_nitor", BrightNitorItem::new,
            p -> p.stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final DeferredBlock<NitorGasBlock> NITOR_GAS = rawBlock("nitor_gas", NitorGasBlock::new,
            p -> p.replaceable().noCollission().noLootTable().air().lightLevel(s -> 15).pushReaction(PushReaction.DESTROY));

    /** The six imbued fires, keyed by aspect; each has a bottle item that lights it. */
    public static final String[] FIRE_ASPECTS = {"ignis", "aer", "aqua", "terra", "ordo", "perditio"};
    public static final Map<String, DeferredBlock<ImbuedFireBlock>> FIRES = new LinkedHashMap<>();
    public static final Map<String, DeferredItem<ImbuedFireItem>> FIRE_ITEMS = new LinkedHashMap<>();

    static {
        // The fires group: off, no fire block or bottle registers (its data lives in resourcepacks/fires).
        for (String aspect : TTConfig.fires() ? FIRE_ASPECTS : new String[0]) {
            DeferredBlock<ImbuedFireBlock> fire = rawBlock("fire_" + aspect, p -> new ImbuedFireBlock(p, aspect),
                    p -> p.mapColor(MapColor.FIRE).replaceable().noCollission().instabreak().lightLevel(s -> 15)
                            .sound(SoundType.WOOL).pushReaction(PushReaction.DESTROY).noLootTable());
            FIRES.put(aspect, fire);
            FIRE_ITEMS.put(aspect, item("fire_" + aspect, p -> new ImbuedFireItem(p, fire), p -> p));
        }
    }

    public static final DeferredBlock<FunnelBlock> FUNNEL = block("essentia_funnel", FunnelBlock::new,
            p -> p.mapColor(MapColor.STONE).strength(1.5f, 6f).noOcclusion());
    public static final DeferredBlock<RepairerBlock> REPAIRER = block("repairer", RepairerBlock::new,
            p -> p.mapColor(MapColor.WOOD).strength(2f, 6f).noOcclusion());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FunnelBlockEntity>> FUNNEL_BE =
            BLOCK_ENTITIES.register("essentia_funnel", () -> BlockEntityType.Builder.of(FunnelBlockEntity::new, FUNNEL.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RepairerBlockEntity>> REPAIRER_BE =
            BLOCK_ENTITIES.register("repairer", () -> BlockEntityType.Builder.of(RepairerBlockEntity::new, REPAIRER.get()).build(null));

    // ---- Transvector, magnets, mobilizer and other devices (phase 3) ----

    public static final DeferredItem<ConnectorItem> CONNECTOR = item("connector", ConnectorItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<SoulMouldItem> SOUL_MOULD = item("soul_mould", SoulMouldItem::new, p -> p.stacksTo(1));

    public static final DeferredBlock<TransvectorBlock> INTERFACE = block("transvector_interface", TransvectorBlock::new,
            p -> p.mapColor(MapColor.COLOR_PURPLE).strength(3f, 10f).sound(SoundType.METAL));
    public static final DeferredBlock<DislocatorBlock> DISLOCATOR = block("transvector_dislocator", DislocatorBlock::new,
            p -> p.mapColor(MapColor.COLOR_PURPLE).strength(3f, 10f).sound(SoundType.METAL));
    public static final DeferredBlock<MagnetBlock> MAGNET = block("kinetic_magnet", MagnetBlock::new,
            p -> p.mapColor(MapColor.METAL).strength(3f, 10f).sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<MagnetBlock> MOB_MAGNET = block("mob_magnet", MagnetBlock::new,
            p -> p.mapColor(MapColor.METAL).strength(3f, 10f).sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<DeviceBlock<RelayBlockEntity>> RELAY = block("mobilizer_relay",
            p -> new DeviceBlock<>(p, () -> TTKRegistry.RELAY_BE.get(), RelayBlockEntity::serverTick, false),
            p -> p.mapColor(MapColor.WOOD).strength(2f, 6f).noOcclusion());
    public static final DeferredBlock<DeviceBlock<MobilizerBlockEntity>> MOBILIZER = block("mobilizer",
            p -> new DeviceBlock<>(p, () -> TTKRegistry.MOBILIZER_BE.get(), MobilizerBlockEntity::serverTick, false),
            p -> p.mapColor(MapColor.WOOD).strength(2f, 6f));
    public static final DeferredBlock<DeviceBlock<AnimationTabletBlockEntity>> ANIMATION_TABLET = block("animation_tablet",
            p -> new DeviceBlock<>(p, () -> TTKRegistry.ANIMATION_TABLET_BE.get(), AnimationTabletBlockEntity::serverTick, true),
            p -> p.mapColor(MapColor.METAL).strength(3f, 10f).sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<DeviceBlock<RemotePlacerBlockEntity>> REMOTE_PLACER = block("remote_placer",
            p -> new DeviceBlock<>(p, () -> TTKRegistry.REMOTE_PLACER_BE.get(), RemotePlacerBlockEntity::serverTick, true),
            p -> p.mapColor(MapColor.STONE).strength(3f, 10f));
    public static final DeferredBlock<DeviceBlock<AspectAnalyzerBlockEntity>> ASPECT_ANALYZER = block("aspect_analyzer",
            p -> new DeviceBlock<>(p, () -> TTKRegistry.ASPECT_ANALYZER_BE.get(), null, false),
            p -> p.mapColor(MapColor.WOOD).strength(2f, 6f));
    public static final DeferredBlock<SpectralPlatformBlock> PLATFORM = block("spectral_platform", SpectralPlatformBlock::new,
            p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.5f).sound(SoundType.GLASS).noOcclusion()
                    .isViewBlocking((s, l, pos) -> false).isSuffocating((s, l, pos) -> false));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<InterfaceBlockEntity>> INTERFACE_BE =
            BLOCK_ENTITIES.register("transvector_interface", () -> BlockEntityType.Builder.of(InterfaceBlockEntity::new, INTERFACE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DislocatorBlockEntity>> DISLOCATOR_BE =
            BLOCK_ENTITIES.register("transvector_dislocator", () -> BlockEntityType.Builder.of(DislocatorBlockEntity::new, DISLOCATOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MagnetBlockEntity>> MAGNET_BE =
            BLOCK_ENTITIES.register("kinetic_magnet", () -> BlockEntityType.Builder.of(MagnetBlockEntity::new, MAGNET.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MagnetBlockEntity>> MOB_MAGNET_BE =
            BLOCK_ENTITIES.register("mob_magnet", () -> BlockEntityType.Builder.of(MagnetBlockEntity::new, MOB_MAGNET.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RelayBlockEntity>> RELAY_BE =
            BLOCK_ENTITIES.register("mobilizer_relay", () -> BlockEntityType.Builder.of(RelayBlockEntity::new, RELAY.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MobilizerBlockEntity>> MOBILIZER_BE =
            BLOCK_ENTITIES.register("mobilizer", () -> BlockEntityType.Builder.of(MobilizerBlockEntity::new, MOBILIZER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AnimationTabletBlockEntity>> ANIMATION_TABLET_BE =
            BLOCK_ENTITIES.register("animation_tablet", () -> BlockEntityType.Builder.of(AnimationTabletBlockEntity::new, ANIMATION_TABLET.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RemotePlacerBlockEntity>> REMOTE_PLACER_BE =
            BLOCK_ENTITIES.register("remote_placer", () -> BlockEntityType.Builder.of(RemotePlacerBlockEntity::new, REMOTE_PLACER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AspectAnalyzerBlockEntity>> ASPECT_ANALYZER_BE =
            BLOCK_ENTITIES.register("aspect_analyzer", () -> BlockEntityType.Builder.of(AspectAnalyzerBlockEntity::new, ASPECT_ANALYZER.get()).build(null));

    // ---- Foci (phase 4) ----

    // ---- Enchanting and research (phase 5) ----

    public static final DeferredItem<Item> SPELL_CLOTH = item("spell_cloth", Item::new,
            p -> p.durability(35).rarity(Rarity.UNCOMMON).setNoRepair());
    public static final DeferredItem<XpTalismanItem> XP_TALISMAN = item("xp_talisman", XpTalismanItem::new,
            p -> p.stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final DeferredBlock<EnchanterBlock> ENCHANTER = block("enchanter", EnchanterBlock::new,
            p -> p.mapColor(MapColor.COLOR_BLACK).strength(5f, 1200f).sound(SoundType.STONE).noOcclusion().lightLevel(s -> 7));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EnchanterBlockEntity>> ENCHANTER_BE =
            BLOCK_ENTITIES.register("enchanter", () -> BlockEntityType.Builder.of(EnchanterBlockEntity::new, ENCHANTER.get()).build(null));
    public static final DeferredHolder<net.minecraft.world.item.crafting.RecipeSerializer<?>, net.minecraft.world.item.crafting.RecipeSerializer<SpellClothRecipe>> SPELL_CLOTH_RECIPE =
            SERIALIZERS.register("spell_cloth", () -> SpellClothRecipe.SERIALIZER);

    // ---- Necromancy, talismans and infused crops (phase 6) ----

    public static final DeferredRegister<net.minecraft.world.effect.MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, MODID);
    public static final DeferredHolder<net.minecraft.world.effect.MobEffect, net.minecraft.world.effect.MobEffect> EFFECT_AER =
            EFFECTS.register("aer", () -> new com.thaumaturgictinkerer.crops.InfusedEffects.Infusion(0xFFFF7E));
    public static final DeferredHolder<net.minecraft.world.effect.MobEffect, net.minecraft.world.effect.MobEffect> EFFECT_IGNIS =
            EFFECTS.register("ignis", () -> new com.thaumaturgictinkerer.crops.InfusedEffects.Infusion(0xFF5A01));
    public static final DeferredHolder<net.minecraft.world.effect.MobEffect, net.minecraft.world.effect.MobEffect> EFFECT_TERRA =
            EFFECTS.register("terra", () -> new com.thaumaturgictinkerer.crops.InfusedEffects.Infusion(0x56C000));
    public static final DeferredHolder<net.minecraft.world.effect.MobEffect, net.minecraft.world.effect.MobEffect> EFFECT_AQUA =
            EFFECTS.register("aqua", () -> new com.thaumaturgictinkerer.crops.InfusedEffects.Infusion(0x3CD4FC));

    public static final DeferredItem<com.thaumaturgictinkerer.item.CleansingTalismanItem> CLEANSING_TALISMAN = item("cleansing_talisman",
            com.thaumaturgictinkerer.item.CleansingTalismanItem::new, p -> p.durability(100).rarity(Rarity.UNCOMMON));
    public static final TagKey<Item> BLOOD_REPAIR = TagKey.create(Registries.ITEM, ThaumaturgicTinkerer.id("blood_sword_repair"));
    /** The Cursed Spirit's Blade's own material: 950 uses and thaumium's enchantability, like TT's TT_BLOOD. */
    public static final Tier BLOOD = new SimpleTier(BlockTags.INCORRECT_FOR_IRON_TOOL, 950, 6f, 0f, 22, () -> Ingredient.of(BLOOD_REPAIR));
    public static final DeferredItem<com.thaumaturgictinkerer.summon.BloodSwordItem> BLOOD_SWORD = item("blood_sword",
            com.thaumaturgictinkerer.summon.BloodSwordItem::new,
            p -> p.attributes(bloodSwordAttributes()).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> INFUSED_INKWELL = item("infused_inkwell", Item::new,
            p -> p.durability(800).rarity(Rarity.UNCOMMON).component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));

    /** Soul aspects by kind and grade; see {@link #mobAspect}. */
    public static final Map<String, DeferredItem<com.thaumaturgictinkerer.summon.MobAspectItem>> MOB_ASPECTS = new LinkedHashMap<>();

    static {
        for (String kind : com.thaumaturgictinkerer.summon.MobAspectItem.KINDS) {
            for (com.thaumaturgictinkerer.summon.MobAspectItem.Grade grade : com.thaumaturgictinkerer.summon.MobAspectItem.Grade.values()) {
                String suffix = grade == com.thaumaturgictinkerer.summon.MobAspectItem.Grade.PLAIN ? "" : "_" + grade.name().toLowerCase(java.util.Locale.ROOT);
                MOB_ASPECTS.put(kind + "/" + grade, item("soul_aspect_" + kind + suffix,
                        p -> new com.thaumaturgictinkerer.summon.MobAspectItem(p, kind, grade),
                        p -> p.stacksTo(16).rarity(grade == com.thaumaturgictinkerer.summon.MobAspectItem.Grade.INFUSED ? Rarity.RARE : Rarity.COMMON)));
            }
        }
    }

    public static final DeferredBlock<com.thaumaturgictinkerer.summon.SummonBlock> SUMMON = block("summon_tablet",
            com.thaumaturgictinkerer.summon.SummonBlock::new, p -> p.mapColor(MapColor.COLOR_BLACK).strength(3f, 50f).sound(SoundType.STONE));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.thaumaturgictinkerer.summon.SummonBlockEntity>> SUMMON_BE =
            BLOCK_ENTITIES.register("summon_tablet", () -> BlockEntityType.Builder.of(com.thaumaturgictinkerer.summon.SummonBlockEntity::new, SUMMON.get()).build(null));

    public static final DeferredBlock<com.thaumaturgictinkerer.crops.InfusedFarmlandBlock> INFUSED_FARMLAND = rawBlock("infused_farmland",
            com.thaumaturgictinkerer.crops.InfusedFarmlandBlock::new, p -> p.mapColor(MapColor.DIRT).strength(0.6f).sound(SoundType.GRAVEL));
    public static final DeferredBlock<com.thaumaturgictinkerer.crops.InfusedGrainBlock> INFUSED_GRAIN = rawBlock("infused_grain",
            com.thaumaturgictinkerer.crops.InfusedGrainBlock::new,
            p -> p.mapColor(MapColor.PLANT).noCollission().instabreak().sound(SoundType.CROP).pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<com.thaumaturgictinkerer.crops.ForcefieldBlock> FORCEFIELD = rawBlock("forcefield",
            com.thaumaturgictinkerer.crops.ForcefieldBlock::new,
            p -> p.strength(-1f, 3600000f).noLootTable().noOcclusion().pushReaction(PushReaction.BLOCK));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.thaumaturgictinkerer.crops.InfusedFarmlandBlockEntity>> INFUSED_FARMLAND_BE =
            BLOCK_ENTITIES.register("infused_farmland", () -> BlockEntityType.Builder.of(com.thaumaturgictinkerer.crops.InfusedFarmlandBlockEntity::new, INFUSED_FARMLAND.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.thaumaturgictinkerer.crops.InfusedGrainBlockEntity>> INFUSED_GRAIN_BE =
            BLOCK_ENTITIES.register("infused_grain", () -> BlockEntityType.Builder.of(com.thaumaturgictinkerer.crops.InfusedGrainBlockEntity::new, INFUSED_GRAIN.get()).build(null));
    /** Not in TAB_ITEMS: the tab lists one per primal instead. */
    public static final DeferredItem<com.thaumaturgictinkerer.crops.InfusedSeedsItem> INFUSED_SEEDS = rawItem("infused_seeds",
            com.thaumaturgictinkerer.crops.InfusedSeedsItem::new, p -> p.rarity(Rarity.RARE));
    public static final DeferredItem<Item> GRAIN_AER = item("infused_grain_aer", Item::new, p -> p);
    public static final DeferredItem<Item> GRAIN_IGNIS = item("infused_grain_ignis", Item::new, p -> p);
    public static final DeferredItem<Item> GRAIN_TERRA = item("infused_grain_terra", Item::new, p -> p);
    public static final DeferredItem<Item> GRAIN_AQUA = item("infused_grain_aqua", Item::new, p -> p);
    public static final DeferredItem<com.thaumaturgictinkerer.crops.InfusedPotionItem> POTION_AER = potion("infused_potion_aer", () -> EFFECT_AER);
    public static final DeferredItem<com.thaumaturgictinkerer.crops.InfusedPotionItem> POTION_IGNIS = potion("infused_potion_ignis", () -> EFFECT_IGNIS);
    public static final DeferredItem<com.thaumaturgictinkerer.crops.InfusedPotionItem> POTION_TERRA = potion("infused_potion_terra", () -> EFFECT_TERRA);
    public static final DeferredItem<com.thaumaturgictinkerer.crops.InfusedPotionItem> POTION_AQUA = potion("infused_potion_aqua", () -> EFFECT_AQUA);

    public static Item mobAspect(String kind, com.thaumaturgictinkerer.summon.MobAspectItem.Grade grade) {
        return MOB_ASPECTS.get(kind + "/" + grade).get();
    }

    private static net.minecraft.world.item.component.ItemAttributeModifiers bloodSwordAttributes() {
        var slot = net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND;
        var add = net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;
        return net.minecraft.world.item.component.ItemAttributeModifiers.builder()
                .add(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE,
                        new net.minecraft.world.entity.ai.attributes.AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 10, add), slot)
                .add(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED,
                        new net.minecraft.world.entity.ai.attributes.AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -2.4, add), slot)
                .add(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED,
                        new net.minecraft.world.entity.ai.attributes.AttributeModifier(ThaumaturgicTinkerer.id("blood_sword_speed"), 0.25,
                                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slot)
                .build();
    }

    private static DeferredItem<com.thaumaturgictinkerer.crops.InfusedPotionItem> potion(String name,
            Supplier<? extends net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect>> effect) {
        return item(name, p -> new com.thaumaturgictinkerer.crops.InfusedPotionItem(p, effect), p -> p.stacksTo(1));
    }

    // ---- KAMI materials (phase 7 groundwork, needed by the Kamitesque phase) ----

    public static final TagKey<Item> ICHORIUM_REPAIR = TagKey.create(Registries.ITEM, ThaumaturgicTinkerer.id("ichorium_tool_materials"));
    /** Ichorium: netherite-class harvest, the original's high speed; KAMI tools are unbreakable anyway. */
    public static final Tier ICHORIUM = new SimpleTier(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2500, 10f, 4f, 25, () -> Ingredient.of(ICHORIUM_REPAIR));

    public static final DeferredItem<Item> ICHOR = kItem("ichor", Item::new, p -> p.rarity(Rarity.RARE));
    public static final DeferredItem<Item> ICHORIUM_INGOT = kItem("ichorium_ingot", Item::new, p -> p.rarity(Rarity.RARE));
    public static final DeferredItem<Item> ICHORIUM_NUGGET = kItem("ichorium_nugget", Item::new, p -> p.rarity(Rarity.RARE));


    // ---- KAMI (phase 7) ----

    public static final DeferredRegister<WandCap> WAND_CAPS = DeferredRegister.create(WandCap.REGISTRY_KEY, MODID);
    public static final DeferredRegister<WandRod> WAND_RODS = DeferredRegister.create(WandRod.REGISTRY_KEY, MODID);
    /** TT's ichorium cap: 0.7 vis cost multiplier; the ichorcloth rod: 1000 vis, glowing. */
    public static final DeferredHolder<WandCap, WandCap> CAP_ICHORIUM = WAND_CAPS.register("ichorium",
            () -> new WandCap(0.7f, List.of(), 0f, 10, ThaumaturgicTinkerer.id("textures/models/wand_cap_ichorium.png")));
    public static final DeferredHolder<WandCap, WandCap> ASCENDED_CAP = WAND_CAPS.register("ascended",
            () -> new WandCap(0.6f, List.of(), 0f, 10, ThaumaturgicTinkerer.id("textures/models/wand_cap_ichorium.png")));
    public static final DeferredHolder<WandRod, WandRod> ROD_ICHORCLOTH = WAND_RODS.register("ichorcloth",
            () -> new WandRod(1000, 10, ThaumaturgicTinkerer.id("textures/models/wand_rod_ichorcloth.png"), null, true, false, false,
                    ThaumaturgicTinkerer.id("ichorcloth_rod")));

    public static final DeferredItem<Item> ICHOR_CLOTH = kItem("ichor_cloth", Item::new, p -> p.rarity(Rarity.RARE));
    public static final DeferredItem<Item> SHARD_NETHER = kItem("shard_nether", Item::new, p -> p.rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> SHARD_END = kItem("shard_end", Item::new, p -> p.rarity(Rarity.UNCOMMON));
    public static final DeferredItem<ItemWandCap> ICHORIUM_CAP = kItem("ichorium_cap", p -> new ItemWandCap(p, CAP_ICHORIUM),
            p -> p.rarity(Rarity.EPIC));
    public static final DeferredItem<ItemWandRod> ICHORCLOTH_ROD = kItem("ichorcloth_rod", p -> new ItemWandRod(p, ROD_ICHORCLOTH),
            p -> p.rarity(Rarity.EPIC));

    public static final TagKey<Item> ICHORCLOTH_REPAIR = TagKey.create(Registries.ITEM, ThaumaturgicTinkerer.id("ichorcloth_armor_materials"));
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, MODID);
    /** TT's ichor armour material: diamond defence, enchantability 20, never wears out. */
    public static final Holder<ArmorMaterial> ICHORCLOTH = ARMOR_MATERIALS.register("ichorcloth", () -> ichorcloth("ichorcloth"));
    public static final Holder<ArmorMaterial> ICHORCLOTH_AWAKENED = ARMOR_MATERIALS.register("ichorcloth_awakened",
            () -> ichorcloth("ichorcloth_awakened"));

    private static ArmorMaterial ichorcloth(String layer) {
        return new ArmorMaterial(java.util.Map.of(ArmorItem.Type.BOOTS, 3, ArmorItem.Type.LEGGINGS, 6, ArmorItem.Type.CHESTPLATE, 8,
                ArmorItem.Type.HELMET, 3, ArmorItem.Type.BODY, 11), 20, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(ICHORCLOTH_REPAIR),
                List.of(new ArmorMaterial.Layer(ThaumaturgicTinkerer.id(layer), "", true)), 2f, 0f);
    }

    public static final DeferredItem<IchorArmorItem> ICHORCLOTH_HELM = armor("ichorcloth_helm", ArmorItem.Type.HELMET, false);
    public static final DeferredItem<IchorArmorItem> ICHORCLOTH_CHEST = armor("ichorcloth_chest", ArmorItem.Type.CHESTPLATE, false);
    public static final DeferredItem<IchorArmorItem> ICHORCLOTH_LEGS = armor("ichorcloth_legs", ArmorItem.Type.LEGGINGS, false);
    public static final DeferredItem<IchorArmorItem> ICHORCLOTH_BOOTS = armor("ichorcloth_boots", ArmorItem.Type.BOOTS, false);
    public static final DeferredItem<IchorArmorItem> AWAKENED_ICHORCLOTH_HELM = armor("awakened_ichorcloth_helm", ArmorItem.Type.HELMET, true);
    public static final DeferredItem<IchorArmorItem> AWAKENED_ICHORCLOTH_CHEST = armor("awakened_ichorcloth_chest", ArmorItem.Type.CHESTPLATE, true);
    public static final DeferredItem<IchorArmorItem> AWAKENED_ICHORCLOTH_LEGS = armor("awakened_ichorcloth_legs", ArmorItem.Type.LEGGINGS, true);
    public static final DeferredItem<IchorArmorItem> AWAKENED_ICHORCLOTH_BOOTS = armor("awakened_ichorcloth_boots", ArmorItem.Type.BOOTS, true);

    public static final DeferredItem<PickaxeItem> ICHORIUM_PICKAXE = kItem("ichorium_pickaxe", p -> new PickaxeItem(ICHORIUM, p),
            p -> unbreakable(p.attributes(PickaxeItem.createAttributes(ICHORIUM, 1f, -2.8f))));
    public static final DeferredItem<ShovelItem> ICHORIUM_SHOVEL = kItem("ichorium_shovel", p -> new ShovelItem(ICHORIUM, p),
            p -> unbreakable(p.attributes(ShovelItem.createAttributes(ICHORIUM, 1.5f, -3f))));
    public static final DeferredItem<AxeItem> ICHORIUM_AXE = kItem("ichorium_axe", p -> new AxeItem(ICHORIUM, p),
            p -> unbreakable(p.attributes(AxeItem.createAttributes(ICHORIUM, 5f, -3f))));
    public static final DeferredItem<SwordItem> ICHORIUM_SWORD = kItem("ichorium_sword", p -> new SwordItem(ICHORIUM, p),
            p -> unbreakable(p.attributes(SwordItem.createAttributes(ICHORIUM, 3, -2.4f))));
    public static final DeferredItem<AwakenedPickItem> AWAKENED_ICHORIUM_PICKAXE = kItem("awakened_ichorium_pickaxe", AwakenedPickItem::new,
            p -> unbreakable(p.attributes(PickaxeItem.createAttributes(ICHORIUM, 1f, -2.8f))));
    public static final DeferredItem<AwakenedShovelItem> AWAKENED_ICHORIUM_SHOVEL = kItem("awakened_ichorium_shovel",
            p -> new AwakenedShovelItem(ICHORIUM, 1.5f, -3f, p), TTKRegistry::unbreakable);
    public static final DeferredItem<AwakenedAxeItem> AWAKENED_ICHORIUM_AXE = kItem("awakened_ichorium_axe",
            p -> new AwakenedAxeItem(ICHORIUM, 5f, -3f, p), TTKRegistry::unbreakable);
    public static final DeferredItem<AwakenedSwordItem> AWAKENED_ICHORIUM_SWORD = kItem("awakened_ichorium_sword", AwakenedSwordItem::new,
            p -> unbreakable(p.attributes(awakenedSwordAttributes())));

    public static final DeferredItem<Item> CAT_AMULET = kItem("cat_amulet", Item::new, p -> p.stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<Item> PROTOCLAY = kItem("protoclay", Item::new, p -> p.stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<IchorPouchItem> ICHOR_POUCH = kItem("ichor_pouch", IchorPouchItem::new,
            p -> p.stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<BlockTalismanItem> BLOCK_TALISMAN = kItem("block_talisman", BlockTalismanItem::new,
            p -> p.stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<PlacementMirrorItem> PLACEMENT_MIRROR = kItem("placement_mirror", PlacementMirrorItem::new,
            p -> p.stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<SkyPearlItem> SKY_PEARL = kItem("sky_pearl", SkyPearlItem::new, p -> p.stacksTo(16).rarity(Rarity.RARE));

    public static final DeferredBlock<WarpGateBlock> WARP_GATE = kBlock("warp_gate", WarpGateBlock::new,
            p -> p.mapColor(MapColor.COLOR_PURPLE).strength(5f, 1200f).sound(SoundType.METAL).lightLevel(s -> 9));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WarpGateBlockEntity>> WARP_GATE_BE =
            KAMI_BLOCK_ENTITIES.register("warp_gate", () -> BlockEntityType.Builder.of(WarpGateBlockEntity::new, WARP_GATE.get()).build(null));
    // The bedrock portal has no item: the awakened pick makes it.
    public static final DeferredBlock<BedrockPortalBlock> BEDROCK_PORTAL = kRawBlock("bedrock_portal", BedrockPortalBlock::new,
            p -> p.mapColor(MapColor.COLOR_BLACK).strength(-1f, 3600000f).noCollission().noLootTable().lightLevel(s -> 11)
                    .pushReaction(PushReaction.BLOCK));

    // ---- Kamitesque (phase 8) ----

    public static final DeferredItem<Item> PURE_SHARD = kItem("pure_shard", Item::new, p -> p);
    public static final DeferredItem<Item> CRYSTAL_CLUSTER = kItem("crystal_cluster", Item::new, p -> p);
    public static final DeferredItem<Item> ROOT_SEED = kItem("root_seed", Item::new, p -> p.rarity(Rarity.UNCOMMON));
    public static final DeferredItem<VoidbanisherClawItem> ICHORIUM_CLAW = kItem("ichorium_claw", VoidbanisherClawItem::new,
            p -> p.stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<PersistenceSealItem> PERSISTENCE_SEAL = kItem("persistence_seal", PersistenceSealItem::new,
            p -> p.stacksTo(16).rarity(Rarity.EPIC));
    public static final DeferredItem<HoeItem> ICHORIUM_HOE = kItem("ichorium_hoe", p -> new HoeItem(ICHORIUM, p),
            p -> p.attributes(HoeItem.createAttributes(ICHORIUM, -4f, 0f)).rarity(Rarity.EPIC).component(DataComponents.UNBREAKABLE, new Unbreakable(true)));
    public static final DeferredItem<ConjurerHoeItem> AWAKENED_ICHORIUM_HOE = kItem("awakened_ichorium_hoe",
            p -> new ConjurerHoeItem(ICHORIUM, p),
            p -> p.attributes(net.minecraft.world.item.HoeItem.createAttributes(ICHORIUM, -4f, 0f)).rarity(Rarity.EPIC).component(DataComponents.UNBREAKABLE, new Unbreakable(true)));
    public static final DeferredItem<com.thaumaturgictinkerer.kami.AscendedGauntletItem> ASCENDED_GAUNTLET = kItem("ascended_gauntlet",
            com.thaumaturgictinkerer.kami.AscendedGauntletItem::new, p -> p.stacksTo(1).rarity(Rarity.EPIC));

    public static final DeferredItem<com.thaumaturgictinkerer.kami.CastingShieldItem> CASTING_SHIELD = kItem("casting_shield",
            com.thaumaturgictinkerer.kami.CastingShieldItem::new, p -> p.stacksTo(1).rarity(Rarity.EPIC)
                    .component(DataComponents.UNBREAKABLE, new Unbreakable(true)));

    public static final DeferredItem<com.thaumaturgictinkerer.kami.HarvesterSickleItem> HARVESTER_SICKLE = kItem("harvester_sickle",
            p -> new com.thaumaturgictinkerer.kami.HarvesterSickleItem(ICHORIUM, p),
            p -> p.attributes(net.minecraft.world.item.HoeItem.createAttributes(ICHORIUM, -4f, 0f)).rarity(Rarity.EPIC).component(DataComponents.UNBREAKABLE, new Unbreakable(true)));

    public static final DeferredBlock<NichorBlock> NICHOR = kBlock("ichorflame_nitor", NichorBlock::new,
            p -> p.mapColor(MapColor.COLOR_MAGENTA).lightLevel(s -> 15).instabreak().noCollission().noOcclusion()
                    .pushReaction(PushReaction.DESTROY).sound(SoundType.AMETHYST));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NichorBlockEntity>> NICHOR_BE =
            KAMI_BLOCK_ENTITIES.register("ichorflame_nitor", () -> BlockEntityType.Builder.of(NichorBlockEntity::new, NICHOR.get()).build(null));
    public static final DeferredBlock<RootCrystalBlock> ROOT_CRYSTAL = kBlock("root_crystal", RootCrystalBlock::new,
            p -> p.mapColor(MapColor.COLOR_RED).strength(0.25f).sound(SoundType.AMETHYST_CLUSTER).noOcclusion().lightLevel(s -> 5));
    public static final DeferredBlock<RawBedrockBlock> RAW_BEDROCK = kRawBlock("bedrock_raw", RawBedrockBlock::new,
            p -> p.mapColor(MapColor.STONE).strength(-1f, 3600000f).noLootTable().randomTicks());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RootCrystalBlockEntity>> ROOT_CRYSTAL_BE =
            KAMI_BLOCK_ENTITIES.register("root_crystal", () -> BlockEntityType.Builder.of(RootCrystalBlockEntity::new, ROOT_CRYSTAL.get()).build(null));

    // ---- Kamitesque 8b: Dimensional Cutter, phials, localized portals, lost knowledge ----

    public static final DeferredItem<Item> AIDED_EYE = kItem("augment_eye", Item::new, p -> p.stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<com.thaumaturgictinkerer.kami.GlyphTabletItem> GLYPH_TABLET = kItem("glyph_tablet",
            com.thaumaturgictinkerer.kami.GlyphTabletItem::new, p -> p.stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<com.thaumaturgictinkerer.kami.DimensionalCutterItem> DIMENSIONAL_CUTTER = kItem("dimensional_cutter",
            com.thaumaturgictinkerer.kami.DimensionalCutterItem::new, p -> p.stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<com.thaumaturgictinkerer.kami.ReinforcedPhialItem> REINFORCED_PHIAL = phial("reinforced_phial", null);
    public static final DeferredItem<com.thaumaturgictinkerer.kami.ReinforcedPhialItem> REINFORCED_PHIAL_NETHER =
            phial("reinforced_phial_nether", com.thaumaturgictinkerer.kami.DimensionHop.Kind.NETHER);
    public static final DeferredItem<com.thaumaturgictinkerer.kami.ReinforcedPhialItem> REINFORCED_PHIAL_END =
            phial("reinforced_phial_end", com.thaumaturgictinkerer.kami.DimensionHop.Kind.END);
    public static final DeferredItem<com.thaumaturgictinkerer.kami.UnstablePhialItem> UNSTABLE_PHIAL_NETHER = kItem("unstable_phial_nether",
            p -> new com.thaumaturgictinkerer.kami.UnstablePhialItem(p, com.thaumaturgictinkerer.kami.DimensionHop.Kind.NETHER), p -> p.rarity(Rarity.RARE));
    public static final DeferredItem<com.thaumaturgictinkerer.kami.UnstablePhialItem> UNSTABLE_PHIAL_END = kItem("unstable_phial_end",
            p -> new com.thaumaturgictinkerer.kami.UnstablePhialItem(p, com.thaumaturgictinkerer.kami.DimensionHop.Kind.END), p -> p.rarity(Rarity.RARE));
    public static final DeferredBlock<com.thaumaturgictinkerer.kami.CutPortalBlock> PORTAL_NETHER_CUT = kBlock("portal_nether_cut",
            p -> new com.thaumaturgictinkerer.kami.CutPortalBlock(p, com.thaumaturgictinkerer.kami.DimensionHop.Kind.NETHER),
            p -> p.mapColor(MapColor.COLOR_PURPLE).instabreak().noCollission().noOcclusion().noLootTable().randomTicks()
                    .lightLevel(s -> 11).sound(SoundType.GLASS).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));
    public static final DeferredBlock<com.thaumaturgictinkerer.kami.CutPortalBlock> PORTAL_END_CUT = kBlock("portal_end_cut",
            p -> new com.thaumaturgictinkerer.kami.CutPortalBlock(p, com.thaumaturgictinkerer.kami.DimensionHop.Kind.END),
            p -> p.mapColor(MapColor.COLOR_BLACK).instabreak().noCollission().noOcclusion().noLootTable()
                    .lightLevel(s -> 15).sound(SoundType.GLASS).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));
    /** Raw Bedrock's block item, so the block has the item definition and model every block gets. */
    public static final DeferredItem<net.minecraft.world.item.BlockItem> RAW_BEDROCK_ITEM = KAMI_ITEMS.registerSimpleBlockItem(RAW_BEDROCK);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB =TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.thaumaturgictinkerer"))
            .icon(() -> new ItemStack(DARK_QUARTZ.get()))
            .displayItems((params, out) -> {
                TAB_ITEMS.forEach(i -> out.accept(i.get()));
                if (TTConfig.kami()) KAMI_TAB_ITEMS.forEach(i -> out.accept(i.get()));
                if (TTConfig.computerCraft()) CC_TAB_ITEMS.forEach(i -> out.accept(i.get()));
                for (String primal : com.thaumaturgictinkerer.crops.CropGenes.PRIMALS) {
                    out.accept(com.thaumaturgictinkerer.crops.InfusedSeedsItem.write(new ItemStack(INFUSED_SEEDS.get()),
                            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("thaumaturge", primal), Map.of()));
                }
            })
            .build());

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(EssentiaCapabilities.TRANSPORT, FUNNEL_BE.get(), (be, side) -> be.transport());
        event.registerBlockEntity(EssentiaCapabilities.TRANSPORT, REPAIRER_BE.get(), (be, side) -> be.sink());
        // The Interface hands every capability through to the block it is bound to.
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, INTERFACE_BE.get(), (be, side) -> be.proxy(Capabilities.ItemHandler.BLOCK, side));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, INTERFACE_BE.get(), (be, side) -> be.proxy(Capabilities.FluidHandler.BLOCK, side));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, INTERFACE_BE.get(), (be, side) -> be.proxy(Capabilities.EnergyStorage.BLOCK, side));
        event.registerBlockEntity(EssentiaCapabilities.TRANSPORT, INTERFACE_BE.get(), (be, side) -> be.proxy(EssentiaCapabilities.TRANSPORT, side));
        event.registerBlockEntity(EssentiaCapabilities.STORAGE, INTERFACE_BE.get(), (be, side) -> be.proxy(EssentiaCapabilities.STORAGE, side));
    }

    private TTKRegistry() {
    }

    private static DeferredItem<com.thaumaturgictinkerer.kami.ReinforcedPhialItem> phial(String name, com.thaumaturgictinkerer.kami.DimensionHop.Kind kind) {
        return kItem(name, p -> new com.thaumaturgictinkerer.kami.ReinforcedPhialItem(p, kind), p -> kind == null ? p : p.rarity(Rarity.UNCOMMON));
    }

    private static DeferredItem<IchorArmorItem> armor(String name, ArmorItem.Type type, boolean awakened) {
        return kItem(name, p -> new IchorArmorItem(awakened ? ICHORCLOTH_AWAKENED : ICHORCLOTH, p, type, awakened), p -> {
            // Durability only so vanilla counts it as enchantable, single-stack gear; it still never wears.
            Item.Properties props = unbreakable(p.durability(type.getDurability(40))).component(DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(0xffffff, false));
            // The awakened helm doubles as Goggles of Revealing, as TT's did.
            return awakened && type == ArmorItem.Type.HELMET ? props.component(TTDataComponents.GOGGLES_UPGRADE.get(), Unit.INSTANCE) : props;
        });
    }

    private static Item.Properties unbreakable(Item.Properties p) {
        return p.rarity(Rarity.EPIC).component(DataComponents.UNBREAKABLE, new Unbreakable(true));
    }

    /** Ichorium sword damage and speed, plus room for the ten soul hearts of the awakened sword's third mode. */
    private static net.minecraft.world.item.component.ItemAttributeModifiers awakenedSwordAttributes() {
        var slot = net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND;
        var add = net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;
        return net.minecraft.world.item.component.ItemAttributeModifiers.builder()
                .add(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE,
                        new net.minecraft.world.entity.ai.attributes.AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 3 + ICHORIUM.getAttackDamageBonus(), add), slot)
                .add(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED,
                        new net.minecraft.world.entity.ai.attributes.AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -2.4, add), slot)
                .add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_ABSORPTION,
                        new net.minecraft.world.entity.ai.attributes.AttributeModifier(ThaumaturgicTinkerer.id("soul_hearts"),
                                AwakenedSwordItem.SOUL_HEARTS_MAX, add), slot)
                .build();
    }

    public static void addTabItem(Supplier<? extends Item> item) {
        TAB_ITEMS.add(item);
    }

    private static <I extends Item> DeferredItem<I> item(String name, Function<Item.Properties, I> factory,
                                                         UnaryOperator<Item.Properties> props) {
        // Properties are built inside the supplier: some read other registries (data components) that bind later.
        DeferredItem<I> item = ITEMS.register(name, () -> factory.apply(props.apply(new Item.Properties())));
        TAB_ITEMS.add(item);
        return item;
    }

    private static <B extends Block> DeferredBlock<B> block(String name, Function<BlockBehaviour.Properties, B> factory,
                                                           UnaryOperator<BlockBehaviour.Properties> props) {
        DeferredBlock<B> block = BLOCKS.registerBlock(name, factory, props.apply(BlockBehaviour.Properties.of()));
        TAB_ITEMS.add(ITEMS.registerSimpleBlockItem(block));
        return block;
    }

    private static <B extends Block> DeferredBlock<B> rawBlock(String name, Function<BlockBehaviour.Properties, B> factory,
                                                              UnaryOperator<BlockBehaviour.Properties> props) {
        return BLOCKS.registerBlock(name, factory, props.apply(BlockBehaviour.Properties.of()));
    }

    private static <I extends Item> DeferredItem<I> rawItem(String name, Function<Item.Properties, I> factory,
                                                           UnaryOperator<Item.Properties> props) {
        return ITEMS.register(name, () -> factory.apply(props.apply(new Item.Properties())));
    }

    private static <B extends Block> DeferredBlock<B> ccBlock(String name, Function<BlockBehaviour.Properties, B> factory,
                                                             UnaryOperator<BlockBehaviour.Properties> props) {
        DeferredBlock<B> block = CC_BLOCKS.registerBlock(name, factory, props.apply(BlockBehaviour.Properties.of()));
        CC_TAB_ITEMS.add(CC_ITEMS.registerSimpleBlockItem(block));
        return block;
    }

    private static <I extends Item> DeferredItem<I> kItem(String name, Function<Item.Properties, I> factory,
                                                          UnaryOperator<Item.Properties> props) {
        DeferredItem<I> item = KAMI_ITEMS.register(name, () -> factory.apply(props.apply(new Item.Properties())));
        KAMI_TAB_ITEMS.add(item);
        return item;
    }

    private static <B extends Block> DeferredBlock<B> kBlock(String name, Function<BlockBehaviour.Properties, B> factory,
                                                            UnaryOperator<BlockBehaviour.Properties> props) {
        DeferredBlock<B> block = KAMI_BLOCKS.registerBlock(name, factory, props.apply(BlockBehaviour.Properties.of()));
        KAMI_TAB_ITEMS.add(KAMI_ITEMS.registerSimpleBlockItem(block));
        return block;
    }

    private static <B extends Block> DeferredBlock<B> kRawBlock(String name, Function<BlockBehaviour.Properties, B> factory,
                                                               UnaryOperator<BlockBehaviour.Properties> props) {
        return KAMI_BLOCKS.registerBlock(name, factory, props.apply(BlockBehaviour.Properties.of()));
    }

    private static <I extends Item> DeferredItem<I> kRawItem(String name, Function<Item.Properties, I> factory,
                                                            UnaryOperator<Item.Properties> props) {
        return KAMI_ITEMS.register(name, () -> factory.apply(props.apply(new Item.Properties())));
    }

    static void register(IEventBus bus) {
        bus.addListener(TTKRegistry::registerCapabilities);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
        SERIALIZERS.register(bus);
        EFFECTS.register(bus);
        TABS.register(bus);
        if (TTConfig.kami()) {
            KAMI_BLOCKS.register(bus);
            KAMI_ITEMS.register(bus);
            KAMI_BLOCK_ENTITIES.register(bus);
            WAND_CAPS.register(bus);
            WAND_RODS.register(bus);
            ARMOR_MATERIALS.register(bus);
        }
        if (TTConfig.computerCraft()) {
            CC_BLOCKS.register(bus);
            CC_ITEMS.register(bus);
            CC_BLOCK_ENTITIES.register(bus);
            com.thaumaturgictinkerer.compat.cc.TTComputerCraft.init(bus);
        }
    }
}
