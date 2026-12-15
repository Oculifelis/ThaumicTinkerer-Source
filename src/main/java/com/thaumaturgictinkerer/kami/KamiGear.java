package com.thaumaturgictinkerer.kami;

import com.thaumaturgictinkerer.compat.Inv;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thaumaturgictinkerer.TTCurios;
import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.component.DataComponentType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * The KAMI gear's state and game hooks (TT's kami package): item components, the two menus, the dimension-shard
 * data map, and the per-tick effects of the awakened armour, the Cat Amulet and the Protoclay.
 */
public final class KamiGear {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ThaumaturgicTinkerer.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ThaumaturgicTinkerer.MODID);

    /** Awakened tool mode, 0-2 (TT kept it in the item damage). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SPECIAL_MODE =
            COMPONENTS.registerComponentType("special_mode", b -> b.persistent(Codec.intRange(0, 4)).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> AXE_IMPACT =
            COMPONENTS.registerComponentType("axe_impact", b -> b.persistent(Codec.intRange(0, 3)).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> TOOL_MODE =
            COMPONENTS.registerComponentType("tool_mode", b -> b.persistent(Codec.intRange(0, 2)).networkSynchronized(ByteBufCodecs.VAR_INT));
    /** Sky Pearl: the warp gate it is bound to. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GlobalPos>> GATE_LINK =
            COMPONENTS.registerComponentType("gate_link", b -> b.persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC));
    /** Block Talisman and Placement Mirror: the block they work with. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Block>> BOUND_BLOCK =
            COMPONENTS.registerComponentType("bound_block", b -> b.persistent(BuiltInRegistries.BLOCK.byNameCodec())
                    .networkSynchronized(ByteBufCodecs.registry(Registries.BLOCK)));
    // The selected material stays in BOUND_BLOCK/STORED so single-material talismans migrate without conversion.
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Map<Block, Integer>>> PALETTE =
            COMPONENTS.registerComponentType("palette", b -> b.persistent(
                    Codec.unboundedMap(BuiltInRegistries.BLOCK.byNameCodec(), ExtraCodecs.NON_NEGATIVE_INT)));
    /** Block Talisman: how many of the bound block it holds. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> STORED =
            COMPONENTS.registerComponentType("stored", b -> b.persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    /** Placement Mirror: the side of the square it places, 3 to 11. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> MIRROR_SIZE =
            COMPONENTS.registerComponentType("mirror_size", b -> b.persistent(Codec.intRange(1, 11)).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final Supplier<MenuType<IchorPouchMenu>> POUCH_MENU = MENUS.register("ichor_pouch",
            () -> IMenuTypeExtension.create((id, inv, buf) -> IchorPouchMenu.client(id, inv)));
    public static final Supplier<MenuType<WarpGateMenu>> GATE_MENU = MENUS.register("warp_gate",
            () -> IMenuTypeExtension.create((id, inv, buf) -> WarpGateMenu.client(id, inv, buf)));

    /** A creature that may drop a dimension shard when a player kills it in {@code dimension}: 1 in {@code chance}. */
    public record DimensionShard(Item item, ResourceKey<Level> dimension, int chance) {
        public static final Codec<DimensionShard> CODEC = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(DimensionShard::item),
                ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(DimensionShard::dimension),
                ExtraCodecs.POSITIVE_INT.fieldOf("chance").forGetter(DimensionShard::chance)).apply(i, DimensionShard::new));
    }

    public static final DataMapType<net.minecraft.world.entity.EntityType<?>, DimensionShard> DIMENSION_SHARD =
            DataMapType.builder(ThaumaturgicTinkerer.id("dimension_shard"), Registries.ENTITY_TYPE, DimensionShard.CODEC).build();

    /** The face a player last started breaking, for the awakened tools' area modes. */
    static final Map<UUID, Direction> LAST_FACE = new HashMap<>();
    private static final Set<UUID> SNEAKING = new HashSet<>();

    private KamiGear() {
    }

    public static void register(IEventBus modBus) {
        COMPONENTS.register(modBus);
        MENUS.register(modBus);
        modBus.addListener((RegisterDataMapTypesEvent e) -> e.register(DIMENSION_SHARD));
        IEventBus game = NeoForge.EVENT_BUS;
        game.addListener(KamiGear::onPlayerTick);
        game.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent event) ->
                event.getEntity().removeData(KamiData.EXPEDITION.get()));
        game.addListener(KamiGear::onLeftClick);
        game.addListener(KamiGear::onFall);
        game.addListener(IchorArmorItem::rejectDebuff);
        game.addListener(AwakenedArts::incoming);
        game.addListener(AwakenedArts::swing);
        game.addListener(KamiGear::onChangeTarget);
        game.addListener(KamiGear::onDrops);
    }

    public static boolean has(Player player, Item item) {
        for (ItemStack stack : Inv.all(player.getInventory())) {
            if (stack.is(item)) {
                return true;
            }
        }
        for (ItemStack stack : TTCurios.worn(player)) {
            if (stack.is(item)) {
                return true;
            }
        }
        return false;
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        com.thaumaturgictinkerer.spell.Expedition.tick(player, level);
        if (player instanceof ServerPlayer owner) AxeFlight.recover(owner, level);
        IchorArmorItem.tick(player, level);
        if (player.tickCount % 10 == 0 && has(player, TTKRegistry.CAT_AMULET.get())) {
            calm(player, level);
        }
        if (player.tickCount % 20 == 0) {
            BlockTalismanItem.tickInventory(player);
        }
        // Worn baubles get no inventoryTick; tick the cleansing talisman from its Curios slot here.
        for (ItemStack worn : TTCurios.worn(player)) {
            if (worn.getItem() instanceof com.thaumaturgictinkerer.item.CleansingTalismanItem) {
                worn.getItem().inventoryTick(worn, level, player, -1, false);
            }
        }
        // Sneaking on top of a warp gate opens its destinations (TT GuiWarpGateDestinations).
        boolean sneaking = player.isShiftKeyDown();
        if (sneaking && !SNEAKING.contains(player.getUUID()) && player instanceof ServerPlayer sp
                && level.getBlockState(player.getOnPos()).is(TTKRegistry.WARP_GATE.get())) {
            WarpGateBlock.open(sp, level, player.getOnPos(), true);
        }
        if (sneaking) {
            SNEAKING.add(player.getUUID());
        } else {
            SNEAKING.remove(player.getUUID());
        }
    }

    /** Cat Amulet: creepers within 10 blocks forget to explode, and nothing hostile keeps you as its target. */
    private static void calm(Player player, ServerLevel level) {
        AABB area = player.getBoundingBox().inflate(10, 4, 10);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, area, m -> m instanceof Enemy)) {
            if (mob instanceof Creeper creeper) {
                creeper.setSwellDir(-1);
            }
            if (mob.getTarget() == player) {
                mob.setTarget(null);
            }
        }
    }

    private static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof Enemy && event.getNewAboutToBeSetTarget() instanceof Player player
                && !player.level().isClientSide() && has(player, TTKRegistry.CAT_AMULET.get())) {
            event.setCanceled(true);
        }
    }

    private static void onLeftClick(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getFace() != null) {
            LAST_FACE.put(event.getEntity().getUUID(), event.getFace());
        }
        if (!event.getLevel().isClientSide() && event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START) {
            AwakenedTools.protoclaySwap(event.getEntity(), event.getLevel().getBlockState(event.getPos()));
        }
    }

    /** Awakened boots: no fall damage while active. */
    private static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player && (IchorArmorItem.activeIn(player, net.minecraft.world.entity.EquipmentSlot.FEET)
                || IchorArmorItem.activeIn(player, net.minecraft.world.entity.EquipmentSlot.CHEST))) {
            event.setDistance(0);
            event.setCanceled(true);
        }
    }

    /** Dimension shards (TT DimensionalShardDropHandler), read from the {@code dimension_shard} data map. */
    private static void onDrops(LivingDropsEvent event) {
        LivingEntity mob = event.getEntity();
        if (!(mob.level() instanceof ServerLevel level) || !(event.getSource().getEntity() instanceof Player)) {
            return;
        }
        DimensionShard shard = mob.getType().builtInRegistryHolder().getData(DIMENSION_SHARD);
        if (shard != null && level.dimension().equals(shard.dimension()) && level.getRandom().nextInt(shard.chance()) == 0) {
            event.getDrops().add(new ItemEntity(level, mob.getX(), mob.getY(), mob.getZ(), new ItemStack(shard.item())));
        }
    }

    static boolean breakable(Level level, BlockPos pos, BlockState state) {
        return !state.isAir() && state.getDestroySpeed(level, pos) >= 0;
    }
}
