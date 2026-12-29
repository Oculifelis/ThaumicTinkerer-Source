package com.thaumaturgictinkerer.compat.cc;

import com.leclowndu93150.thaumaturge.api.aspect.AspectCapabilities;
import com.leclowndu93150.thaumaturge.api.aspect.IAspectContainer;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaStorage;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaTransport;
import com.leclowndu93150.thaumaturge.registry.TTBlockEntities;
import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import com.thaumaturgictinkerer.transvector.ConnectorItem;
import com.thaumaturgictinkerer.transvector.InterfaceBlockEntity;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.PeripheralCapability;
import dan200.computercraft.api.turtle.ITurtleUpgrade;
import dan200.computercraft.api.upgrades.UpgradeType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;

/**
 * TT's ComputerCraft integration on CC: Tweaked: the device peripherals, peripherals for Thaumaturge's essentia
 * holders, Brain in a Jar and Deconstruction Table, the Golem Connector and the Fume Dissipator turtle tool. Only
 * loaded with CC: Tweaked installed and the computercraft switch on.
 */
public final class TTComputerCraft {
    private static final DeferredRegister<UpgradeType<? extends ITurtleUpgrade>> UPGRADES =
            DeferredRegister.create(ITurtleUpgrade.typeRegistry(), ThaumaturgicTinkerer.MODID);
    public static final DeferredHolder<UpgradeType<? extends ITurtleUpgrade>, UpgradeType<FumeDissipatorUpgrade>> FUME_DISSIPATOR =
            UPGRADES.register("fume_dissipator", () -> UpgradeType.simpleWithCustomItem(FumeDissipatorUpgrade::new));

    private TTComputerCraft() {
    }

    public static void init(IEventBus modBus) {
        UPGRADES.register(modBus);
        modBus.addListener(TTComputerCraft::capabilities);
        NeoForge.EVENT_BUS.addListener(TTComputerCraft::bindGolem);
    }

    private static void bindGolem(PlayerInteractEvent.EntityInteract event) {
        if (event.getItemStack().is(TTKRegistry.CONNECTOR.get())
                && ConnectorItem.bindGolem(event.getEntity(), event.getItemStack(), event.getTarget())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        var cap = PeripheralCapability.get();
        event.registerBlockEntity(cap, TTKRegistry.ANIMATION_TABLET_BE.get(), (be, side) -> new DevicePeripherals.Tablet(be));
        event.registerBlockEntity(cap, TTKRegistry.ASPECT_ANALYZER_BE.get(), (be, side) -> new DevicePeripherals.Analyzer(be));
        event.registerBlockEntity(cap, TTKRegistry.MAGNET_BE.get(), (be, side) -> new DevicePeripherals.Magnet(be));
        event.registerBlockEntity(cap, TTKRegistry.MOB_MAGNET_BE.get(), (be, side) -> new DevicePeripherals.Magnet(be));
        event.registerBlockEntity(cap, TTKRegistry.GOLEM_CONNECTOR_BE.get(), (be, side) -> new DevicePeripherals.Golem(be));
        // The Transvector Interface hands the bound block's peripheral through, as it does every other capability.
        event.registerBlockEntity(cap, TTKRegistry.INTERFACE_BE.get(), (InterfaceBlockEntity be, @Nullable Direction side) -> be.proxy(cap, side));
        event.registerBlockEntity(cap, TTBlockEntities.JAR_BRAIN.get(), (be, side) -> new DevicePeripherals.Brain(be));
        event.registerBlockEntity(cap, TTBlockEntities.DECONSTRUCTION_TABLE.get(), (be, side) -> new DevicePeripherals.Deconstructor(be));
        Block[] essentia = BuiltInRegistries.BLOCK.stream()
                .filter(b -> b instanceof EntityBlock)
                .filter(b -> {
                    String ns = BuiltInRegistries.BLOCK.getKey(b).getNamespace();
                    return ns.equals("thaumaturge") || ns.equals(ThaumaturgicTinkerer.MODID);
                })
                .toArray(Block[]::new);
        event.registerBlock(cap, TTComputerCraft::essentia, essentia);
    }

    /**
     * TT's order: an aspect container first (jars, alembics, crucibles, nodes; TT checked IAspectContainer, so every side
     * sees it), then essentia storage, then an essentia transport.
     */
    private static @Nullable IPeripheral essentia(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity be, @Nullable Direction side) {
        IAspectContainer container = level.getCapability(AspectCapabilities.CONTAINER, pos, state, be, side);
        if (container != null) return new DevicePeripherals.Container(level, pos, container::getAspects);
        IEssentiaStorage storage = level.getCapability(EssentiaCapabilities.STORAGE, pos, state, be, side);
        if (storage != null) return new DevicePeripherals.Container(level, pos, storage::contents);
        IEssentiaTransport transport = level.getCapability(EssentiaCapabilities.TRANSPORT, pos, state, be, side);
        return transport == null ? null : new DevicePeripherals.Transport(level, pos, transport);
    }

    /** Peripheral for the self-test: what a computer would see at {@code pos}. */
    public static @Nullable TTPeripheral peripheral(Level level, BlockPos pos) {
        return level.getCapability(PeripheralCapability.get(), pos, null) instanceof TTPeripheral p ? p : null;
    }

    /** What a computer on the {@code side} face of the block at {@code pos} would see: for the self-test. */
    public static Object sideProbe(Level level, BlockPos pos, Direction side) {
        return level.getCapability(PeripheralCapability.get(), pos, side);
    }
}
