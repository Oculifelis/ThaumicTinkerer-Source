package com.thaumaturgictinkerer.client;

import com.leclowndu93150.thaumaturge.api.aspect.AspectIndexAccess;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.client.AspectRendering;
import com.thaumaturgictinkerer.TTComponents;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import com.thaumaturgictinkerer.device.DeviceMenu;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** TT's device GUIs on their own textures, with the original 13x13 radio buttons and grey labels. */
public class DeviceScreen extends AbstractContainerScreen<DeviceMenu> {
    private static final ResourceLocation TABLET = ThaumaturgicTinkerer.id("textures/gui/animation_tablet.png");
    private static final ResourceLocation PLACER = ThaumaturgicTinkerer.id("textures/gui/remote_placer.png");
    private static final ResourceLocation MAGNET = ThaumaturgicTinkerer.id("textures/gui/mob_magnet.png");
    private static final ResourceLocation ANALYZER = ThaumaturgicTinkerer.id("textures/gui/aspect_analyzer.png");
    private static final int GREY = 0xFF999999, SIZE = 13;

    public DeviceScreen(DeviceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        if (menu.kind() == DeviceMenu.Kind.ASPECT_ANALYZER) {
            ItemStack stack = menu.slots.get(0).getItem();
            if (stack.isEmpty()) return;
            List<AspectInstance> aspects = AspectIndexAccess.of(stack).sortedByAmount();
            for (int i = 0; i < aspects.size(); i++) {
                AspectInstance a = aspects.get(i);
                int x = leftPos + 20 + i * 18, y = topPos + 58;
                if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
                    String key = "aspect.thaumaturge." + a.aspect().value().tag();
                    g.renderComponentTooltip(font, List.of(Component.translatable(key).withStyle(ChatFormatting.AQUA),
                            Component.translatable(key + ".desc").withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
                }
            }
        }
    }

    /** The buttons of this device: {x, y} relative to the GUI, in button-id order. */
    private int[][] buttons() {
        return switch (menu.kind()) {
            case ANIMATION_TABLET -> new int[][] {{81, 60}, {52, 15}, {111, 15}};
            case REMOTE_PLACER -> new int[][] {{100, 0}, {100, 13}, {100, 26}, {100, 39}};
            case MOB_MAGNET -> new int[][] {{100, 28}, {100, 48}};
            case ASPECT_ANALYZER -> new int[0][];
        };
    }

    private boolean on(int id) {
        int s = menu.setting();
        return switch (menu.kind()) {
            case ANIMATION_TABLET -> id == 0 ? (s & 2) != 0 : (id == 2) == ((s & 1) != 0);
            case REMOTE_PLACER -> s == id + 1;
            case MOB_MAGNET -> (id == 1) == (s == 1);
            case ASPECT_ANALYZER -> false;
        };
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        ResourceLocation back = switch (menu.kind()) {
            case ANIMATION_TABLET -> TABLET;
            case MOB_MAGNET -> MAGNET;
            case REMOTE_PLACER, ASPECT_ANALYZER -> ANALYZER;
        };
        ResourceLocation sprites = menu.kind() == DeviceMenu.Kind.REMOTE_PLACER ? PLACER : back;
        g.blit(back, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
        int[][] b = buttons();
        for (int i = 0; i < b.length; i++) {
            g.blit(sprites, leftPos + b[i][0], topPos + b[i][1], 176, on(i) ? 13 : 0, SIZE, SIZE, 256, 256);
        }
        if (menu.kind() == DeviceMenu.Kind.ASPECT_ANALYZER) {
            ItemStack stack = menu.slots.get(0).getItem();
            if (stack.isEmpty()) return;
            List<AspectInstance> aspects = AspectIndexAccess.of(stack).sortedByAmount();
            for (int i = 0; i < aspects.size(); i++) {
                AspectInstance a = aspects.get(i);
                int x = leftPos + 20 + i * 18, y = topPos + 58;
                AspectRendering.renderGui(g, font, x, y, a.aspect(), a.amount());
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        switch (menu.kind()) {
            case ANIMATION_TABLET -> {
                Component left = Component.translatable("gui.thaumaturgictinkerer.left_click");
                g.drawString(font, left, 48 - font.width(left), 18, GREY, false);
                g.drawString(font, Component.translatable("gui.thaumaturgictinkerer.right_click"), 128, 18, GREY, false);
                Component redstone = Component.translatable("gui.thaumaturgictinkerer.redstone_control");
                g.drawString(font, redstone, imageWidth / 2 - font.width(redstone) / 2, 50, GREY, false);
            }
            case REMOTE_PLACER -> {
                for (int i = 0; i < 4; i++) g.drawString(font, Component.literal(String.valueOf(i + 1)), 120, 2 + i * 13, GREY, false);
            }
            case MOB_MAGNET -> {
                EntityType<?> type = menu.slots.get(0).getItem().get(TTComponents.SOUL_PATTERN.get());
                Component filter = type == null ? Component.translatable("gui.thaumaturgictinkerer.all") : type.getDescription();
                g.drawString(font, filter, imageWidth / 2 - font.width(filter) / 2 - 26, 16, GREY, false);
                g.drawString(font, Component.translatable("gui.thaumaturgictinkerer.adult"), 120, 30, GREY, false);
                g.drawString(font, Component.translatable("gui.thaumaturgictinkerer.child"), 120, 50, GREY, false);
            }
            case ASPECT_ANALYZER -> {
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = mouseX - leftPos, y = mouseY - topPos;
        int[][] b = buttons();
        for (int i = 0; i < b.length; i++) {
            if (x >= b[i][0] && y >= b[i][1] && x < b[i][0] + SIZE && y < b[i][1] + SIZE) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, i);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
