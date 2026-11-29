package com.thaumaturgictinkerer.kami;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Ichor Pouch (TT ContainerIchorPouch): a 13x9 grid over the player's inventory. The contents live in the pouch's
 * {@code minecraft:container} component and are written back on every change; the hotbar slot holding the pouch is
 * locked while it is open, and pouches do not go inside pouches.
 */
public class IchorPouchMenu extends AbstractContainerMenu {
    public static final int COLUMNS = 13, ROWS = 9, SIZE = COLUMNS * ROWS;
    public static final int INV_X = 48, INV_Y = 177;

    private final ItemStack pouch;
    private final SimpleContainer contents;

    public static IchorPouchMenu client(int id, Inventory inventory) {
        return new IchorPouchMenu(id, inventory, ItemStack.EMPTY);
    }

    public IchorPouchMenu(int id, Inventory inventory, ItemStack pouch) {
        super(KamiGear.POUCH_MENU.get(), id);
        this.pouch = pouch;
        this.contents = new SimpleContainer(SIZE) {
            @Override
            public void setChanged() {
                super.setChanged();
                save();
            }
        };
        if (!pouch.isEmpty()) {
            NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
            pouch.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
            for (int i = 0; i < SIZE; i++) {
                contents.setItem(i, items.get(i));
            }
        }
        for (int y = 0; y < ROWS; y++) {
            for (int x = 0; x < COLUMNS; x++) {
                addSlot(new Slot(contents, y * COLUMNS + x, 12 + x * 18, 8 + y * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return !(stack.getItem() instanceof IchorPouchItem) && stack.getItem().canFitInsideContainerItems();
                    }
                });
            }
        }
        int held = inventory.getSelectedSlot();
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 9; x++) {
                addSlot(new Slot(inventory, x + y * 9 + 9, INV_X + x * 18, INV_Y + y * 18));
            }
        }
        for (int x = 0; x < 9; x++) {
            boolean locked = x == held;
            addSlot(new Slot(inventory, x, INV_X + x * 18, INV_Y + 58) {
                @Override
                public boolean mayPickup(Player player) {
                    return !locked;
                }
            });
        }
    }

    private void save() {
        if (!pouch.isEmpty()) {
            pouch.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(contents.getItems()));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return pouch.isEmpty() || player.getMainHandItem() == pouch || player.getOffhandItem() == pouch;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < SIZE) {
            if (!moveItemStackTo(stack, SIZE, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!slots.get(0).mayPlace(stack) || !moveItemStackTo(stack, 0, SIZE, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        save();
    }
}
