package com.thaumaturgictinkerer.compat.enderstorage;

import codechicken.enderstorage.api.Frequency;
import codechicken.enderstorage.manager.EnderStorageManager;
import codechicken.enderstorage.storage.EnderItemStorage;
import codechicken.enderstorage.tile.TileEnderChest;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * TT's EnderStorage hook for the Ender Chest focus (EnderStorageFunctions): sneak-cast at an EnderStorage chest to tie
 * the focus to that chest's frequency, sneak-cast at obsidian to go back to the vanilla ender chest. A tied cast opens
 * the EnderStorage chest instead. The tie is kept on the player. Only loaded when EnderStorage is installed.
 */
public final class EnderStorageHook {
    private static final String KEY = ThaumaturgicTinkerer.MODID + ":ender_frequency";

    private EnderStorageHook() {
    }

    /** True when the cast was handled here (tied, untied, or an EnderStorage chest opened). */
    public static boolean cast(ServerPlayer player, SpellTarget target) {
        CompoundTag persisted = player.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
        var ops = player.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        if (player.isShiftKeyDown()) {
            BlockPos pos = target.block().map(BlockHitResult::getBlockPos).orElse(null);
            if (pos == null) {
                HitResult hit = player.pick(player.blockInteractionRange(), 1f, false);
                if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) pos = block.getBlockPos();
            }
            if (pos != null && player.level().getBlockEntity(pos) instanceof TileEnderChest chest) {
                Frequency.CODEC.encodeStart(ops, chest.getFrequency()).result().ifPresent(tag -> {
                    persisted.put(KEY, tag);
                    player.getPersistentData().put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG, persisted);
                });
                player.displayClientMessage(Component.translatable("message.thaumaturgictinkerer.ender_chest.bound"), true);
                return true;
            }
            if (pos != null && player.level().getBlockState(pos).is(Blocks.OBSIDIAN)) {
                persisted.remove(KEY);
                player.getPersistentData().put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG, persisted);
                player.displayClientMessage(Component.translatable("message.thaumaturgictinkerer.ender_chest.unbound"), true);
                return true;
            }
        }
        if (!persisted.contains(KEY)) return false;
        Frequency freq = Frequency.CODEC.parse(ops, persisted.get(KEY)).result().orElse(null);
        if (freq == null) return false;
        EnderStorageManager.instance(false).getStorage(freq, EnderItemStorage.TYPE)
                .openContainer(player, Component.translatable("container.enderchest"));
        return true;
    }
}
