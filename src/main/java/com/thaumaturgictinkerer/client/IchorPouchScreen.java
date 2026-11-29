package com.thaumaturgictinkerer.client;

import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import com.thaumaturgictinkerer.kami.IchorPouchMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** TT's Ichor Pouch GUI on its own 256x256 texture; no labels, as in TT (the grid fills the top). */
public class IchorPouchScreen extends AbstractContainerScreen<IchorPouchMenu> {
    private static final Identifier BACKGROUND = ThaumaturgicTinkerer.id("textures/gui/ichor_pouch.png");

    public IchorPouchScreen(IchorPouchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 256, 256);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        g.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, leftPos, topPos, 0f, 0f, imageWidth, imageHeight, 256, 256);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
    }
}
