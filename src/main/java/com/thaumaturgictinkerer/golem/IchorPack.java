package com.thaumaturgictinkerer.golem;

import com.thaumaturgictinkerer.kami.IchorPouchItem;
import com.thaumaturgictinkerer.kami.IchorPouchMenu;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * The Ichor Pouch a Paragon golem carries on its back. The pouch keeps its items in its own container component, so
 * the pouch item itself is the whole pack: it drops intact when the golem dies or is picked up, and opens as normal.
 */
public final class IchorPack {
    private IchorPack() {
    }

    public static boolean accepts(ItemStack stack) {
        return !stack.isEmpty() && !(stack.getItem() instanceof IchorPouchItem) && stack.getItem().canFitInsideContainerItems();
    }

    private static NonNullList<ItemStack> read(ItemStack pouch) {
        NonNullList<ItemStack> items = NonNullList.withSize(IchorPouchMenu.SIZE, ItemStack.EMPTY);
        pouch.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
        return items;
    }

    private static void write(ItemStack pouch, NonNullList<ItemStack> items) {
        pouch.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
    }

    /** Puts as much of {@code stack} into the pouch as fits; returns what is left. */
    public static ItemStack insert(ItemStack pouch, ItemStack stack) {
        if (pouch.isEmpty() || !accepts(stack)) {
            return stack;
        }
        NonNullList<ItemStack> items = read(pouch);
        ItemStack left = stack.copy();
        for (int i = 0; i < items.size() && !left.isEmpty(); i++) {
            ItemStack slot = items.get(i);
            if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, left)) {
                int moved = Math.min(left.getCount(), slot.getMaxStackSize() - slot.getCount());
                if (moved > 0) {
                    slot.grow(moved);
                    left.shrink(moved);
                }
            }
        }
        for (int i = 0; i < items.size() && !left.isEmpty(); i++) {
            if (items.get(i).isEmpty()) {
                items.set(i, left.split(left.getMaxStackSize()));
            }
        }
        if (left.getCount() != stack.getCount()) {
            write(pouch, items);
        }
        return left.isEmpty() ? ItemStack.EMPTY : left;
    }

    /** Takes up to {@code max} of that item, limited to one legal stack (the first item kind when {@code wanted} is empty). */
    public static ItemStack extract(ItemStack pouch, ItemStack wanted, int max) {
        if (pouch.isEmpty() || max <= 0) {
            return ItemStack.EMPTY;
        }
        NonNullList<ItemStack> items = read(pouch);
        ItemStack out = ItemStack.EMPTY;
        for (int i = 0; i < items.size(); i++) {
            ItemStack slot = items.get(i);
            if (slot.isEmpty()) {
                continue;
            }
            if (out.isEmpty() && (wanted.isEmpty() || ItemStack.isSameItemSameComponents(slot, wanted))) {
                max = Math.min(max, slot.getMaxStackSize());
                out = slot.split(max);
            } else if (!out.isEmpty() && ItemStack.isSameItemSameComponents(slot, out) && out.getCount() < max) {
                out.grow(slot.split(Math.min(max - out.getCount(), slot.getCount())).getCount());
            }
            if (!out.isEmpty() && out.getCount() >= max) {
                break;
            }
        }
        if (!out.isEmpty()) {
            write(pouch, items);
        }
        return out;
    }

    public static int room(ItemStack pouch, ItemStack kind) {
        if (pouch.isEmpty() || !accepts(kind)) {
            return 0;
        }
        int room = 0;
        for (ItemStack slot : read(pouch)) {
            if (slot.isEmpty()) {
                room += kind.getMaxStackSize();
            } else if (ItemStack.isSameItemSameComponents(slot, kind)) {
                room += Math.max(0, slot.getMaxStackSize() - slot.getCount());
            }
        }
        return room;
    }

    public static boolean holds(ItemStack pouch, ItemStack kind) {
        if (pouch.isEmpty() || kind.isEmpty()) {
            return false;
        }
        for (ItemStack slot : read(pouch)) {
            if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, kind)) {
                return true;
            }
        }
        return false;
    }
}
