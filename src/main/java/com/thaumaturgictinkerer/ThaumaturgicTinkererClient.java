package com.thaumaturgictinkerer;

import com.thaumaturgictinkerer.client.ItemDisplayRenderer;
import com.thaumaturgictinkerer.client.ResearchBackground;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import com.thaumaturgictinkerer.kami.KamiData;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import com.thaumaturgictinkerer.kami.KamiSwingPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Client-only entry point: block entity renderers, and telling the server when a Thousand-Yard or Sharp Eye weapon is swung at nothing. */
@Mod(value = ThaumaturgicTinkerer.MODID, dist = Dist.CLIENT)
public final class ThaumaturgicTinkererClient {
    private boolean jumpHeld;

    public ThaumaturgicTinkererClient(IEventBus modBus) {
        modBus.addListener((AddClientReloadListenersEvent e) ->
                ResearchBackground.register(Minecraft.getInstance().getTextureManager()));
        var still = net.minecraft.resources.Identifier.withDefaultNamespace("block/water_still");
        var flowing = net.minecraft.resources.Identifier.withDefaultNamespace("block/water_flow");
        modBus.addListener((net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent e) -> {
            if (TTConfig.ichoriumCasting()) e.registerFluidType(new net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions() {
                    public net.minecraft.resources.Identifier getStillTexture() { return still; }
                    public net.minecraft.resources.Identifier getFlowingTexture() { return flowing; }
                    public int getTintColor() { return 0xffffbb36; }
                }, com.thaumaturgictinkerer.compat.IchoriumFoundry.TYPE.get());
        });
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterFluidModelsEvent e) -> {
            if (TTConfig.ichoriumCasting()) e.register(new net.minecraft.client.renderer.block.FluidModel.Unbaked(
                        new net.minecraft.client.resources.model.sprite.Material(still), new net.minecraft.client.resources.model.sprite.Material(flowing),
                        null, net.neoforged.neoforge.client.fluid.FluidTintSources.constant(0xffffbb36), null),
                        com.thaumaturgictinkerer.compat.IchoriumFoundry.STILL, com.thaumaturgictinkerer.compat.IchoriumFoundry.FLOW);
        });
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.ItemTintSources e) ->
                e.register(ThaumaturgicTinkerer.id("crop_aspect"), com.thaumaturgictinkerer.client.SeedTint.CODEC));
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterBlockStateModels e) ->
                e.registerModel(ThaumaturgicTinkerer.id("connected"), com.thaumaturgictinkerer.client.ConnectedBlockModel.Unbaked.CODEC));
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent e) ->
                e.registerPipeline(com.thaumaturgictinkerer.client.NichorRenderer.PIPELINE));
        // Both cowls are worn as a crystal circlet.
        modBus.addListener((net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent e) -> {
            if (TTConfig.kami()) e.registerItem(new net.neoforged.neoforge.client.extensions.common.IClientItemExtensions() {
                    @Override
                    public net.minecraft.client.model.Model getHumanoidArmorModel(ItemStack stack,
                            net.minecraft.client.resources.model.EquipmentClientInfo.LayerType type, net.minecraft.client.model.Model original) {
                        return com.thaumaturgictinkerer.client.CircletModel.WORN;
                    }

                    @Override
                    public net.minecraft.resources.Identifier getArmorTexture(ItemStack stack,
                            net.minecraft.client.resources.model.EquipmentClientInfo.LayerType type,
                            net.minecraft.client.resources.model.EquipmentClientInfo.Layer layer, net.minecraft.resources.Identifier original) {
                        return ThaumaturgicTinkerer.id(stack.is(TTKRegistry.AWAKENED_ICHORCLOTH_HELM.get())
                                ? "textures/entity/ichorcloth_circlet_awakened.png" : "textures/entity/ichorcloth_circlet.png");
                    }
                }, TTKRegistry.ICHORCLOTH_HELM.get(), TTKRegistry.AWAKENED_ICHORCLOTH_HELM.get());
        });
        // The other three pieces are worn as a crystal cloak, its leggings and boots.
        modBus.addListener((net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent e) -> {
            if (TTConfig.kami()) e.registerItem(new net.neoforged.neoforge.client.extensions.common.IClientItemExtensions() {
                    @Override
                    public net.minecraft.client.model.Model getHumanoidArmorModel(ItemStack stack,
                            net.minecraft.client.resources.model.EquipmentClientInfo.LayerType type, net.minecraft.client.model.Model original) {
                        if (!(original instanceof net.minecraft.client.model.HumanoidModel<?> worn)) return original;
                        var equippable = stack.get(net.minecraft.core.component.DataComponents.EQUIPPABLE);
                        return equippable == null ? original : com.thaumaturgictinkerer.client.IchorCloakModel.of(worn, equippable.slot(), false);
                    }

                    @Override
                    public net.minecraft.resources.Identifier getArmorTexture(ItemStack stack,
                            net.minecraft.client.resources.model.EquipmentClientInfo.LayerType type,
                            net.minecraft.client.resources.model.EquipmentClientInfo.Layer layer, net.minecraft.resources.Identifier original) {
                        return ThaumaturgicTinkerer.id(stack.is(TTKRegistry.AWAKENED_ICHORCLOTH_CHEST.get()) || stack.is(TTKRegistry.AWAKENED_ICHORCLOTH_LEGS.get())
                                || stack.is(TTKRegistry.AWAKENED_ICHORCLOTH_BOOTS.get())
                                ? "textures/entity/ichorcloth_cloak_awakened.png" : "textures/entity/ichorcloth_cloak.png");
                    }
                }, TTKRegistry.ICHORCLOTH_CHEST.get(), TTKRegistry.ICHORCLOTH_LEGS.get(), TTKRegistry.ICHORCLOTH_BOOTS.get(),
                        TTKRegistry.AWAKENED_ICHORCLOTH_CHEST.get(), TTKRegistry.AWAKENED_ICHORCLOTH_LEGS.get(), TTKRegistry.AWAKENED_ICHORCLOTH_BOOTS.get());
        });
        // A player's own cape would hang through the cloak.
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderPlayerEvent.Pre<?> e) -> {
            ItemStack chest = e.getRenderState().chestEquipment;
            if (TTConfig.kami() && (chest.is(TTKRegistry.ICHORCLOTH_CHEST.get()) || chest.is(TTKRegistry.AWAKENED_ICHORCLOTH_CHEST.get()))) e.getRenderState().showCape = false;
        });
        modBus.addListener((EntityRenderersEvent.AddLayers e) -> {
            if (TTConfig.kami()) com.thaumaturgictinkerer.client.CircletGlowLayer.addTo(e);
            if (TTConfig.kami()) com.thaumaturgictinkerer.client.IchorCloakGlowLayer.addTo(e);
        });
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerBlockEntityRenderer(TTKRegistry.FUNNEL_BE.get(), ItemDisplayRenderer::new);
            e.registerBlockEntityRenderer(TTKRegistry.REPAIRER_BE.get(), ItemDisplayRenderer::new);
            e.registerBlockEntityRenderer(TTKRegistry.MOB_MAGNET_BE.get(), ItemDisplayRenderer::new);
            e.registerBlockEntityRenderer(TTKRegistry.ANIMATION_TABLET_BE.get(), ItemDisplayRenderer::new);
            e.registerBlockEntityRenderer(TTKRegistry.REMOTE_PLACER_BE.get(), ItemDisplayRenderer::new);
            e.registerBlockEntityRenderer(TTKRegistry.ASPECT_ANALYZER_BE.get(), ItemDisplayRenderer::new);
            e.registerBlockEntityRenderer(TTKRegistry.ENCHANTER_BE.get(), ItemDisplayRenderer::new);
            if (!TTConfig.kami()) return;
            e.registerBlockEntityRenderer(TTKRegistry.NICHOR_BE.get(), com.thaumaturgictinkerer.client.NichorRenderer::new);
            e.registerEntityRenderer(com.thaumaturgictinkerer.kami.KamiRifts.STORMBREAKER.get(), com.thaumaturgictinkerer.client.StormbreakerRenderer::new);
            e.registerEntityRenderer(com.thaumaturgictinkerer.kami.KamiRifts.PORTAL_RIFT.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        });
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterSpriteSourcesEvent e) -> e.register(
                net.minecraft.resources.Identifier.fromNamespaceAndPath(ThaumaturgicTinkerer.MODID, "recolour"),
                com.thaumaturgictinkerer.client.RecolourSource.CODEC));
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterMenuScreensEvent e) -> {
            e.register(TTKRegistry.DEVICE_MENU.get(), com.thaumaturgictinkerer.client.DeviceScreen::new);
            if (!TTConfig.kami()) return;
            e.register(com.thaumaturgictinkerer.kami.KamiGear.POUCH_MENU.get(), com.thaumaturgictinkerer.client.IchorPouchScreen::new);
            e.register(com.thaumaturgictinkerer.kami.KamiGear.GATE_MENU.get(), com.thaumaturgictinkerer.client.WarpGateScreen::new);
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post event) -> {
            var mc = net.minecraft.client.Minecraft.getInstance();
            boolean pressed = mc.options.keyJump.isDown();
            if (pressed && !jumpHeld && mc.screen == null && mc.player != null && !mc.player.onGround()
                    && TTConfig.kami() && com.thaumaturgictinkerer.kami.IchorArmorItem.activeIn(mc.player, net.minecraft.world.entity.EquipmentSlot.LEGS))
                ClientPacketDistributor.sendToServer(com.thaumaturgictinkerer.kami.KamiJumpPayload.INSTANCE);
            jumpHeld = pressed;
        });
        // Registered only on the client; an integrated server's own chunks are left alone.
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.ChunkEvent.Load e) -> {
            if (TTConfig.kami() && e.getLevel().isClientSide()) com.thaumaturgictinkerer.kami.NichorBlock.addMissing(e.getChunk());
        });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.LeftClickEmpty e) -> {
            ItemStack stack = e.getItemStack();
            if (TTConfig.kami() && (stack.has(KamiData.THOUSAND_YARD.get()) || stack.has(KamiData.SHARP_EYE.get()))) {
                ClientPacketDistributor.sendToServer(KamiSwingPayload.INSTANCE);
            }
        });
    }
}
