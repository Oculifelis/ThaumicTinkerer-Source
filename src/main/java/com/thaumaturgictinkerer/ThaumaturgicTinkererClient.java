package com.thaumaturgictinkerer;

import com.thaumaturgictinkerer.client.ItemDisplayRenderer;
import com.thaumaturgictinkerer.client.ResearchBackground;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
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
    private boolean jumpHeld;

    public ThaumaturgicTinkererClient(IEventBus modBus) {
        if (TTConfig.computerCraft()) com.thaumaturgictinkerer.compat.cc.TTComputerCraftClient.init(modBus);
        var still = net.minecraft.resources.ResourceLocation.withDefaultNamespace("block/water_still");
        var flowing = net.minecraft.resources.ResourceLocation.withDefaultNamespace("block/water_flow");
        modBus.addListener((net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent e) -> {
            if (TTConfig.ichoriumCasting()) e.registerFluidType(new net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions() {
                    public net.minecraft.resources.ResourceLocation getStillTexture() { return still; }
                    public net.minecraft.resources.ResourceLocation getFlowingTexture() { return flowing; }
                    public int getTintColor() { return 0xffffbb36; }
                }, com.thaumaturgictinkerer.compat.IchoriumFoundry.TYPE.get());
        });
        // Washed Ichorcloth has no dye component, and the default for worn armour is leather brown.
        class IchorclothLook implements net.neoforged.neoforge.client.extensions.common.IClientItemExtensions {
            @Override
            public int getDefaultDyeColor(ItemStack stack) {
                return net.minecraft.util.FastColor.ARGB32.opaque(net.minecraft.world.item.component.DyedItemColor.getOrDefault(stack, -1));
            }
        }
        modBus.addListener((net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent e) -> {
            if (!TTConfig.kami()) return;
            // Worn as a crystal cloak, its leggings and boots. The textures are picked in IchorArmorItem.
            e.registerItem(new IchorclothLook() {
                        @Override
                        public net.minecraft.client.model.HumanoidModel<?> getHumanoidArmorModel(net.minecraft.world.entity.LivingEntity wearer, ItemStack stack,
                                net.minecraft.world.entity.EquipmentSlot slot, net.minecraft.client.model.HumanoidModel<?> original) {
                            return com.thaumaturgictinkerer.client.IchorCloakModel.of(slot, false);
                        }

                        @Override
                        public void setupModelAnimations(net.minecraft.world.entity.LivingEntity wearer, ItemStack stack, net.minecraft.world.entity.EquipmentSlot slot,
                                net.minecraft.client.model.Model model, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                                float netHeadYaw, float headPitch) {
                            if (model instanceof com.thaumaturgictinkerer.client.IchorCloakModel cloak) cloak.swing(limbSwingAmount, ageInTicks);
                        }
                    },
                    TTKRegistry.ICHORCLOTH_CHEST.get(),
                    TTKRegistry.ICHORCLOTH_LEGS.get(),
                    TTKRegistry.ICHORCLOTH_BOOTS.get(),
                    TTKRegistry.AWAKENED_ICHORCLOTH_CHEST.get(),
                    TTKRegistry.AWAKENED_ICHORCLOTH_LEGS.get(),
                    TTKRegistry.AWAKENED_ICHORCLOTH_BOOTS.get());
            // Both cowls are worn as a crystal circlet. Its textures are picked in IchorArmorItem.
            e.registerItem(new IchorclothLook() {
                @Override
                public net.minecraft.client.model.HumanoidModel<?> getHumanoidArmorModel(net.minecraft.world.entity.LivingEntity wearer, ItemStack stack,
                        net.minecraft.world.entity.EquipmentSlot slot, net.minecraft.client.model.HumanoidModel<?> original) {
                    return com.thaumaturgictinkerer.client.CircletModel.WORN;
                }
            }, TTKRegistry.ICHORCLOTH_HELM.get(), TTKRegistry.AWAKENED_ICHORCLOTH_HELM.get());
        });
        modBus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() -> {
            com.thaumaturgictinkerer.client.ItemSwitches.register();
            ResearchBackground.register(Minecraft.getInstance().getTextureManager());
        }));
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item e) ->
                e.register((stack, layer) -> layer == 0 ? com.thaumaturgictinkerer.crops.CropGenes.seedColor(
                        net.minecraft.client.Minecraft.getInstance().level, stack) : -1, TTKRegistry.INFUSED_SEEDS.get()));
        modBus.addListener((net.neoforged.neoforge.client.event.ModelEvent.RegisterGeometryLoaders e) ->
                e.register(ThaumaturgicTinkerer.id("connected"), new com.thaumaturgictinkerer.client.ConnectedBlockModel.Loader()));
        modBus.addListener((EntityRenderersEvent.AddLayers e) -> {
            if (TTConfig.kami()) com.thaumaturgictinkerer.client.CircletGlowLayer.addTo(e);
            if (TTConfig.kami()) com.thaumaturgictinkerer.client.IchorCloakGlowLayer.addTo(e);
        });
        // A player's own cape would hang through the cloak. The game shows it again at the start of every player it draws.
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderPlayerEvent.Pre e) -> {
            ItemStack chest = e.getEntity().getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST);
            if (TTConfig.kami() && (chest.is(TTKRegistry.ICHORCLOTH_CHEST.get()) || chest.is(TTKRegistry.AWAKENED_ICHORCLOTH_CHEST.get())))
                e.getRenderer().getModel().cloak.visible = false;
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
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterSpriteSourceTypesEvent e) -> e.register(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(ThaumaturgicTinkerer.MODID, "recolour"),
                com.thaumaturgictinkerer.client.RecolourSource.TYPE));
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
                PacketDistributor.sendToServer(com.thaumaturgictinkerer.kami.KamiJumpPayload.INSTANCE);
            jumpHeld = pressed;
        });
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event) -> {
            if (TTConfig.kami()) event.register((stack, layer) -> layer == 0 ? net.minecraft.world.item.component.DyedItemColor.getOrDefault(stack, 0xff7a6e8e) : -1, TTKRegistry.ASCENDED_GAUNTLET.get());
        });
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event) -> {
            if (TTConfig.kami()) event.register((stack, layer) -> net.minecraft.world.item.component.DyedItemColor.getOrDefault(stack, -1),
                        TTKRegistry.ICHORCLOTH_HELM.get(),
                        TTKRegistry.ICHORCLOTH_CHEST.get(),
                        TTKRegistry.ICHORCLOTH_LEGS.get(),
                        TTKRegistry.ICHORCLOTH_BOOTS.get(),
                        TTKRegistry.AWAKENED_ICHORCLOTH_HELM.get(),
                        TTKRegistry.AWAKENED_ICHORCLOTH_CHEST.get(),
                        TTKRegistry.AWAKENED_ICHORCLOTH_LEGS.get(),
                        TTKRegistry.AWAKENED_ICHORCLOTH_BOOTS.get());
        });
        // Registered only on the client; an integrated server's own chunks are left alone.
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.ChunkEvent.Load e) -> {
            if (TTConfig.kami() && e.getLevel().isClientSide() && e.getChunk() instanceof net.minecraft.world.level.chunk.LevelChunk chunk) com.thaumaturgictinkerer.kami.NichorBlock.addMissing(chunk);
        });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.LeftClickEmpty e) -> {
            ItemStack stack = e.getItemStack();
            if (TTConfig.kami() && (stack.has(KamiData.THOUSAND_YARD.get()) || stack.has(KamiData.SHARP_EYE.get()))) {
                PacketDistributor.sendToServer(KamiSwingPayload.INSTANCE);
            }
        });
    }
}
