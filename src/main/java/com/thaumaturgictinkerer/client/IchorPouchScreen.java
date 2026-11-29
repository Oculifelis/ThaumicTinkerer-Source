package com.thaumaturgictinkerer.client;

import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import com.thaumaturgictinkerer.kami.IchorPouchMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** TT's Ichor Pouch GUI on its own 256x256 texture; no labels, as in TT (the grid fills the top). */
public class IchorPouchScreen extends AbstractContainerScreen<IchorPouchMenu> {
    private static final ResourceLocation BACKGROUND = ThaumaturgicTinkerer.id("textures/gui/ichor_pouch.png");

    public IchorPouchScreen(IchorPouchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 256;
        this.imageHeight = 256;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
    }
}
