package com.thaumaturgictinkerer.compat.cc;

import com.thaumaturgictinkerer.item.GasRemoverItem;
import dan200.computercraft.api.turtle.AbstractTurtleUpgrade;
import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.TurtleCommandResult;
import dan200.computercraft.api.turtle.TurtleSide;
import dan200.computercraft.api.turtle.TurtleUpgradeType;
import dan200.computercraft.api.turtle.TurtleVerb;
import dan200.computercraft.api.upgrades.UpgradeType;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStackTemplate;

/**
 * TT's Fume Dissipator turtle tool (FumeTool, "Dissipating"): digging clears the gas in the Fume Dissipator's box
 * around the block in front of the turtle.
 */
public class FumeDissipatorUpgrade extends AbstractTurtleUpgrade {
    public FumeDissipatorUpgrade(ItemStackTemplate item) {
        super(TurtleUpgradeType.TOOL, "upgrade.thaumaturgictinkerer.fume_dissipator.adjective", item);
    }

    @Override
    public UpgradeType<FumeDissipatorUpgrade> getType() {
        return TTComputerCraft.FUME_DISSIPATOR.get();
    }

    @Override
    public TurtleCommandResult useTool(ITurtleAccess turtle, TurtleSide side, TurtleVerb verb, Direction direction) {
        if (verb != TurtleVerb.DIG || !(turtle.getLevel() instanceof ServerLevel level)) {
            return TurtleCommandResult.failure();
        }
        GasRemoverItem.clear(level, turtle.getPosition().relative(direction));
        return TurtleCommandResult.success();
    }
}
