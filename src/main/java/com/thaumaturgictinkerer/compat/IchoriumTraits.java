package com.thaumaturgictinkerer.compat;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

public final class IchoriumTraits {
    private static final boolean NEOTINKERS_LOADED = net.neoforged.fml.ModList.get().isLoaded("tconstruct");
    private static final boolean MODERNFOUNDRY_LOADED = net.neoforged.fml.ModList.get().isLoaded("modernfoundry");
    public static int parts(ItemStack stack) {
        String namespace = BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace();
        if (namespace.equals("tconstruct") && NEOTINKERS_LOADED) return NeoTinkersIchorium.parts(stack);
        if (namespace.equals("modernfoundry") && MODERNFOUNDRY_LOADED) return ModernFoundryIchorium.parts(stack);
        return 0;
    }

    public static void harvest(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof Player player)) return;
        ItemStack tool = event.getTool();
        boolean awakened = tool.getItem() instanceof com.thaumaturgictinkerer.kami.AwakenedTools.Awakened
                || tool.getItem() instanceof com.thaumaturgictinkerer.kami.HarvesterSickleItem;
        if (!awakened && parts(tool) == 0) return;
        for (var drop : event.getDrops()) {
            drop.setPos(player.getX(), player.getY() + 0.5, player.getZ());
            drop.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            drop.setNoPickUpDelay();
        }
    }

    public static void speed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        ItemStack stack = player.getMainHandItem();
        if (player.isShiftKeyDown() && parts(stack) >= 2 && stack.isCorrectToolForDrops(event.getState()))
            event.setNewSpeed(event.getNewSpeed() * 1000f);
    }

    /** The ichorium tool traits stay on with KAMI, whether or not the casting group is on. */
    public static void register() {
        var game = net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        game.addListener(net.neoforged.bus.api.EventPriority.LOWEST, IchoriumTraits::harvest);
        game.addListener(IchoriumTraits::speed);
    }

    private IchoriumTraits() {}
}
