package com.thaumaturgictinkerer.golem;

import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** What the golem hands mixin calls; does nothing unless the golem is an Ichor Paragon wearing a pouch. */
public final class IchorPackHands {
    private IchorPackHands() {
    }

    static ItemStack pack(EntityThaumaturgeGolem golem) {
        if (golem == null || !IchorGolems.isIchor(golem) || IchorGolems.mode(golem) != IchorGolems.Mode.PARAGON) {
            return ItemStack.EMPTY;
        }
        ItemStack pack = golem.getData(IchorGolems.PACK);
        return pack == null ? ItemStack.EMPTY : pack;
    }

    public static ItemStack hold(EntityThaumaturgeGolem golem, ItemStack leftover) {
        if (leftover == null || leftover.isEmpty()) {
            return leftover;
        }
        ItemStack pack = pack(golem);
        return pack.isEmpty() ? leftover : IchorPack.insert(pack, leftover);
    }

    public static ItemStack release(EntityThaumaturgeGolem golem, ItemStack wanted, ItemStack got) {
        ItemStack pack = pack(golem);
        if (pack.isEmpty() || wanted == null) {
            return got;
        }
        ItemStack result = got == null ? ItemStack.EMPTY : got;
        if (result.isEmpty()) {
            result = IchorPack.extract(pack, wanted, wanted.isEmpty() ? 64 : wanted.getCount());
        } else if (!wanted.isEmpty() && result.getCount() < wanted.getCount()) {
            int missing = Math.min(wanted.getCount(), result.getMaxStackSize()) - result.getCount();
            result.grow(IchorPack.extract(pack, result, missing).getCount());
        }
        if (golem.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty()) {
            ItemStack refill = IchorPack.extract(pack, ItemStack.EMPTY, 64);
            if (!refill.isEmpty()) {
                golem.setItemSlot(EquipmentSlot.MAINHAND, refill);
            }
        }
        return result;
    }

    public static int room(EntityThaumaturgeGolem golem, ItemStack kind, int handRoom) {
        ItemStack pack = pack(golem);
        return pack.isEmpty() || kind == null ? handRoom : handRoom + IchorPack.room(pack, kind);
    }

    public static boolean holds(EntityThaumaturgeGolem golem, ItemStack kind) {
        ItemStack pack = pack(golem);
        return !pack.isEmpty() && kind != null && IchorPack.holds(pack, kind);
    }
}
