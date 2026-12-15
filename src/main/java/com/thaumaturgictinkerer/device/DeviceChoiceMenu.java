package com.thaumaturgictinkerer.device;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/** A vanilla chest screen used as a selection board. The server never transfers its display copies. */
public abstract class DeviceChoiceMenu extends ChestMenu {
    protected final SimpleContainer board;
    private final java.util.function.Predicate<Player> valid;

    protected DeviceChoiceMenu(int id, Inventory inventory, BlockEntity device, int rows) {
        this(id, inventory, user -> Container.stillValidBlockEntity(device, user), rows);
    }

    protected DeviceChoiceMenu(int id, Inventory inventory, java.util.function.Predicate<Player> valid, int rows) {
        this(id, inventory, valid, new SimpleContainer(rows * 9), rows);
    }

    private DeviceChoiceMenu(int id, Inventory inventory, java.util.function.Predicate<Player> valid, SimpleContainer board, int rows) {
        super(rows == 2 ? MenuType.GENERIC_9x2 : MenuType.GENERIC_9x3, id, inventory, board, rows);
        this.board = board;
        this.valid = valid;
    }

    protected static ItemStack icon(Item item, Component label) {
        var stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, label);
        return stack;
    }

    @Override
    public final boolean stillValid(Player player) {
        return valid.test(player);
    }

    @Override
    public final void clicked(int slot, int button, ContainerInput input, Player player) {
        if (input == ContainerInput.PICKUP && (button == 0 || button == 1) && slot >= 0 && slot < slots.size()
                && stillValid(player) && !player.isSpectator()) {
            if (button == 0) choose(slot, player);
            else alternate(slot);
        }
        // Vanilla predicts a chest transfer even though these slots are buttons.
        sendAllDataToRemote();
    }

    @Override
    public final ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    protected void alternate(int slot) {}

    protected abstract void choose(int slot, Player player);
}
