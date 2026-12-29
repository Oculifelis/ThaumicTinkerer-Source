package com.thaumaturgictinkerer.compat.cc;

import dan200.computercraft.api.client.turtle.RegisterTurtleModellersEvent;
import dan200.computercraft.api.client.turtle.TurtleUpgradeModeller;
import net.neoforged.bus.api.IEventBus;

/** Draws the Fume Dissipator on a turtle as its flat item, like CC's own tools. */
public final class TTComputerCraftClient {
    private TTComputerCraftClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterTurtleModellersEvent e) -> e.register(TTComputerCraft.FUME_DISSIPATOR.get(), TurtleUpgradeModeller.flatItem()));
    }
}
