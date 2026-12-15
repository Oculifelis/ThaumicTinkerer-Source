package com.thaumaturgictinkerer.kami;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

/** The player owns the only recoverable axe. Its short-lived flying model never drops an item. */
public record AxeFlight(ItemStack axe, UUID projectile, int slot, long deadline) {
    static final AxeFlight EMPTY = new AxeFlight(ItemStack.EMPTY, new UUID(0, 0), 0, 0);
    public static final MapCodec<AxeFlight> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ItemStack.CODEC.fieldOf("axe").forGetter(AxeFlight::axe),
            UUIDUtil.CODEC.fieldOf("projectile").forGetter(AxeFlight::projectile),
            Codec.intRange(0, 8).fieldOf("slot").forGetter(AxeFlight::slot),
            Codec.LONG.fieldOf("deadline").forGetter(AxeFlight::deadline)).apply(i, AxeFlight::new));

    static boolean launch(ServerPlayer owner, ServerLevel level, ItemStack axe, int ticks) {
        if (ticks < 3 || owner.isSpectator() || owner.getMainHandItem() != axe || owner.hasData(KamiData.AXE_FLIGHT.get())) return false;
        float charge = Math.min(1f, ticks / 20f);
        StormbreakerEntity blade = new StormbreakerEntity(KamiRifts.STORMBREAKER.get(), level);
        blade.launch(owner, axe, charge, (float) owner.getAttributeValue(Attributes.ATTACK_DAMAGE));
        if (!level.addFreshEntity(blade)) return false;
        owner.setData(KamiData.AXE_FLIGHT.get(), new AxeFlight(axe, blade.getUUID(), owner.getInventory().getSelectedSlot(), level.getGameTime() + 100));
        owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return true;
    }

    static void recover(ServerPlayer owner, ServerLevel level) {
        if (!owner.isAlive() || !owner.hasData(KamiData.AXE_FLIGHT.get())) return;
        AxeFlight flight = owner.getData(KamiData.AXE_FLIGHT.get());
        if (level.getGameTime() >= flight.deadline || !(level.getEntity(flight.projectile) instanceof StormbreakerEntity)) {
            flight.restore(owner);
        }
    }

    void restore(ServerPlayer owner) {
        var inventory = owner.getInventory();
        int destination = inventory.getItem(slot).isEmpty() ? slot : inventory.getFreeSlot();
        if (destination < 0) return;
        inventory.setItem(destination, axe);
        owner.removeData(KamiData.AXE_FLIGHT.get());
    }
}
