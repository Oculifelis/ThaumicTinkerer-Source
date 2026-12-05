package com.thaumaturgictinkerer;

import com.thaumaturgictinkerer.client.ItemDisplayRenderer;
import com.thaumaturgictinkerer.kami.KamiData;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import com.thaumaturgictinkerer.kami.KamiSwingPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Client-only entry point: block entity renderers, and telling the server when a Thousand-Yard or Sharp Eye weapon is swung at nothing. */
@Mod(value = ThaumaturgicTinkerer.MODID, dist = Dist.CLIENT)
public final class ThaumaturgicTinkererClient {
    public ThaumaturgicTinkererClient(IEventBus modBus) {
        modBus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e) -> e.enqueueWork(com.thaumaturgictinkerer.client.ItemSwitches::register));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerBlockEntityRenderer(TTKRegistry.FUNNEL_BE.get(), ItemDisplayRenderer::new);
            e.registerBlockEntityRenderer(TTKRegistry.REPAIRER_BE.get(), ItemDisplayRenderer::new);
            e.registerBlockEntityRenderer(TTKRegistry.MOB_MAGNET_BE.get(), ItemDisplayRenderer::new);
            e.registerBlockEntityRenderer(TTKRegistry.ANIMATION_TABLET_BE.get(), ItemDisplayRenderer::new);
            e.registerBlockEntityRenderer(TTKRegistry.REMOTE_PLACER_BE.get(), ItemDisplayRenderer::new);
            e.registerBlockEntityRenderer(TTKRegistry.ASPECT_ANALYZER_BE.get(), ItemDisplayRenderer::new);
            e.registerBlockEntityRenderer(TTKRegistry.ENCHANTER_BE.get(), ItemDisplayRenderer::new);
            e.registerEntityRenderer(com.thaumaturgictinkerer.kami.KamiRifts.PORTAL_RIFT.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        });
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterSpriteSourceTypesEvent e) -> e.register(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(ThaumaturgicTinkerer.MODID, "recolour"),
                com.thaumaturgictinkerer.client.RecolourSource.TYPE));
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterMenuScreensEvent e) -> {
            e.register(com.thaumaturgictinkerer.kami.KamiGear.POUCH_MENU.get(), com.thaumaturgictinkerer.client.IchorPouchScreen::new);
            e.register(com.thaumaturgictinkerer.kami.KamiGear.GATE_MENU.get(), com.thaumaturgictinkerer.client.WarpGateScreen::new);
        });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.LeftClickEmpty e) -> {
            ItemStack stack = e.getItemStack();
            if (stack.has(KamiData.THOUSAND_YARD.get()) || stack.has(KamiData.SHARP_EYE.get())) {
                PacketDistributor.sendToServer(KamiSwingPayload.INSTANCE);
            }
        });
    }
}
