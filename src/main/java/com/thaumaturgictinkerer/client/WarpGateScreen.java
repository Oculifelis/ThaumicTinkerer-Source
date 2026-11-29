package com.thaumaturgictinkerer.client;

import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import com.thaumaturgictinkerer.kami.WarpGateMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** TT's warp gate GUI, on its own texture: the lock box top left, or in travel mode a click on a pearl to go there. */
public class WarpGateScreen extends AbstractContainerScreen<WarpGateMenu> {
    private static final Identifier BACKGROUND = ThaumaturgicTinkerer.id("textures/gui/warp_gate.png");
    private static final int LOCK_X = 5, LOCK_Y = 5, LOCK_SIZE = 13;

    public WarpGateScreen(WarpGateMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 166);
        this.inventoryLabelY = this.imageHeight - 94;
        this.titleLabelX = 20;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        g.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, leftPos, topPos, 0f, 0f, imageWidth, imageHeight, 256, 256);
        if (!menu.travel()) {
            // TT's 13x13 lock button sprites sit at u 176: locked above, open below.
            g.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, leftPos + LOCK_X, topPos + LOCK_Y, 176f, menu.locked() ? 0f : 13f,
                    LOCK_SIZE, LOCK_SIZE, 256, 256);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.extractLabels(g, mouseX, mouseY);
        if (!menu.travel()) {
            g.text(font, Component.translatable(menu.locked() ? "container.thaumaturgictinkerer.warp_gate.locked"
                    : "container.thaumaturgictinkerer.warp_gate.open"), 100, 6, 0xFF999999, true);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double x = event.x() - leftPos, y = event.y() - topPos;
        if (!menu.travel() && x >= LOCK_X && y >= LOCK_Y && x < LOCK_X + LOCK_SIZE && y < LOCK_Y + LOCK_SIZE) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, WarpGateMenu.LOCK_BUTTON);
            return true;
        }
        if (menu.travel()) {
            for (int i = 0; i < 10; i++) {
                Slot slot = menu.slots.get(i);
                if (slot.hasItem() && x >= slot.x && y >= slot.y && x < slot.x + 16 && y < slot.y + 16) {
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, i);
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }
}
