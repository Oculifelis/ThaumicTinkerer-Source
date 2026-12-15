package com.thaumaturgictinkerer.compat;

import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import com.thaumaturgictinkerer.TTKRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.*;

public final class IchoriumFoundry {
    private static final String NAME = "molten_ichorium";
    private static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, ThaumaturgicTinkerer.MODID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, ThaumaturgicTinkerer.MODID);
    public static final DeferredHolder<FluidType, FluidType> TYPE = TYPES.register(NAME,
            () -> new FluidType(FluidType.Properties.create().temperature(2173).viscosity(4000).density(3000).lightLevel(12)) {});
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> STILL = FLUIDS.register(NAME, () -> new BaseFlowingFluid.Source(properties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOW = FLUIDS.register("flowing_" + NAME, () -> new BaseFlowingFluid.Flowing(properties()));
    private static final DeferredBlock<LiquidBlock> BLOCK = TTKRegistry.BLOCKS.registerBlock(NAME, p -> new LiquidBlock(STILL.get(), p),
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().noCollission().strength(100).noLootTable().replaceable().liquid().lightLevel(s -> 12));
    private static final DeferredItem<BucketItem> BUCKET = TTKRegistry.ITEMS.registerItem(NAME + "_bucket", p -> new BucketItem(STILL.get(), p),
            new net.minecraft.world.item.Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET));

    private static BaseFlowingFluid.Properties properties() {
        return new BaseFlowingFluid.Properties(TYPE, STILL, FLOW).block(BLOCK).bucket(BUCKET).tickRate(20).explosionResistance(100);
    }

    public static void register(IEventBus bus) {
        TTKRegistry.addTabItem(BUCKET);
        var game = net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        game.addListener(net.neoforged.bus.api.EventPriority.LOWEST, IchoriumTraits::harvest);
        game.addListener(IchoriumTraits::speed);
        TYPES.register(bus);
        FLUIDS.register(bus);
        bus.addListener(IchoriumFoundry::packs);
    }

    private static void packs(AddPackFindersEvent event) {
        if (!com.thaumaturgictinkerer.TTConfig.ichoriumCasting()) return;
        for (String id : new String[]{"tconstruct", "modernfoundry"}) {
            if (!ModList.get().isLoaded(id)) continue;
            event.addPackFinders(ThaumaturgicTinkerer.id("resourcepacks/" + id), event.getPackType(),
                    Component.literal("Ichorium – " + id), PackSource.BUILT_IN, true, Pack.Position.TOP);
        }
    }

    private IchoriumFoundry() {}
}
