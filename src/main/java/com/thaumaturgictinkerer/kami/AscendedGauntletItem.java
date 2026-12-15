package com.thaumaturgictinkerer.kami;

import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import java.util.ArrayList;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class AscendedGauntletItem extends ItemWand implements com.leclowndu93150.thaumaturge.api.items.IWarpingGear {
    @Override
    public int warp(ItemStack stack, LivingEntity wearer) { return 3; }
    public AscendedGauntletItem(Properties properties) { super(properties); }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.thaumaturgictinkerer.ascended_gauntlet");
    }

    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!socketedFocus(stack).isEmpty()) return super.use(level, player, hand);
        player.startUsingItem(hand);
        return net.minecraft.world.InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (!socketedFocus(stack).isEmpty()) {
            super.onUseTick(level, user, stack, remaining);
            return;
        }
        if (!(level instanceof ServerLevel server) || remaining % 5 != 0) return;
        var aspect = TTAspects.PRIMALS.stream().min(Comparator.comparingInt(a -> WandVisHelper.getVis(stack, a))).orElseThrow();
        int room = WandVisHelper.getMaxVis(stack) - WandVisHelper.getVis(stack, aspect);
        if (room <= 0) return;
        var sources = new ArrayList<BlockPos>(25);
        BlockPos center = user.blockPosition();
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            BlockPos at = center.offset(x * 16, 0, z * 16);
            if (server.hasChunkAt(at) && AuraHelper.getVis(server, at) > 0) sources.add(at);
        }
        int remainingRoom = Math.min(room, 100);
        for (int i = 0; i < sources.size() && remainingRoom > 0; i++) {
            int share = (remainingRoom + sources.size() - i - 1) / (sources.size() - i);
            float raw = AuraHelper.drainVis(server, sources.get(i), share * 0.03f, false);
            int gained = Math.min(share, Math.round(raw / 0.03f));
            if (gained > 0) {
                WandVisHelper.addRealVis(stack, aspect, gained, true);
                remainingRoom -= gained;
            }
        }
    }
}
