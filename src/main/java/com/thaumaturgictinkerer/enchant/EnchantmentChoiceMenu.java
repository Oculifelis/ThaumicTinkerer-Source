package com.thaumaturgictinkerer.enchant;

import com.thaumaturgictinkerer.device.DeviceChoiceMenu;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;

final class EnchantmentChoiceMenu extends DeviceChoiceMenu {
    private static final int PER_PAGE = 18;
    private final EnchanterBlockEntity enchanter;
    private List<Holder.Reference<Enchantment>> visible;
    private int page;
    private final Player viewer;

    EnchantmentChoiceMenu(int id, Inventory inventory, EnchanterBlockEntity enchanter) {
        super(id, inventory, enchanter, 3);
        this.enchanter = enchanter;
        this.viewer = inventory.player;
        refresh();
    }

    private void refresh() {
        board.clearContent();
        var options = enchanter.options(viewer);
        int last = Math.max(0, options.size() - 1) / PER_PAGE;
        page = Math.clamp(page, 0, last);
        visible = options.subList(page * PER_PAGE, Math.min(options.size(), (page + 1) * PER_PAGE));
        for (int i = 0; i < visible.size(); i++) {
            board.setItem(i, icon(Items.ENCHANTED_BOOK, enchanter.describe(visible.get(i))));
        }
        if (visible.isEmpty()) board.setItem(22, icon(Items.PAPER,
                Component.translatable("message.thaumaturgictinkerer.enchanter.nothing")));
        if (page > 0) board.setItem(18, icon(Items.ARROW, Component.translatable("spectatorMenu.previous_page")));
        if (page < last) board.setItem(26, icon(Items.ARROW, Component.translatable("spectatorMenu.next_page")));
    }

    @Override
    protected void choose(int slot, Player player) {
        if (slot < visible.size()) {
            var choice = visible.get(slot);
            if (enchanter.select(choice.key(), player)) {
                player.displayClientMessage(enchanter.describe(choice), true);
                player.closeContainer();
                return;
            }
        } else if (slot == 18 && page > 0) {
            page--;
        } else if (slot == 26 && !board.getItem(26).isEmpty()) {
            page++;
        }
        refresh();
    }
}
