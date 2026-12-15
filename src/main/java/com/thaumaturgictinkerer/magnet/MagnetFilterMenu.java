package com.thaumaturgictinkerer.magnet;

import com.thaumaturgictinkerer.device.DeviceChoiceMenu;
import java.util.List;
import java.util.Optional;
import java.util.Comparator;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

final class MagnetFilterMenu extends DeviceChoiceMenu {
    private final MagnetBlockEntity magnet;
    private List<MagnetBlockEntity.Sample> shown = List.of();
    private MagnetBlockEntity.Sample editing;
    private List<TagKey<Item>> tags = List.of();
    private int page;
    private boolean shownDeny;
    private boolean shownExact;

    MagnetFilterMenu(int id, Inventory inventory, MagnetBlockEntity magnet) {
        super(id, inventory, magnet, 2);
        this.magnet = magnet;
        refresh();
    }

    private void refresh() {
        board.clearContent();
        shown = List.copyOf(magnet.samples());
        for (int i = 0; i < shown.size(); i++) {
            var entry = shown.get(i);
            var icon = entry.stack().copy();
            entry.tag().ifPresent(tag -> icon.set(DataComponents.CUSTOM_NAME, tagName(tag)));
            board.setItem(i, icon);
        }
        shownDeny = magnet.deny();
        shownExact = magnet.exact();
        board.setItem(15, icon(Items.HOPPER, Component.translatable(shownDeny
                ? "menu.thaumaturgictinkerer.filter.deny" : "menu.thaumaturgictinkerer.filter.allow")));
        board.setItem(16, icon(Items.COMPARATOR, Component.translatable(shownExact
                ? "menu.thaumaturgictinkerer.filter.exact" : "menu.thaumaturgictinkerer.filter.item")));
        board.setItem(17, icon(Items.PAPER, Component.translatable("menu.thaumaturgictinkerer.filter.help")));
    }

    private static Component tagName(TagKey<Item> tag) {
        return Component.literal("#" + tag.location());
    }

    @Override
    protected void alternate(int slot) {
        if (editing != null || slot >= shown.size()) return;
        editing = shown.get(slot);
        tags = editing.stack().typeHolder().tags().sorted(Comparator.comparing(t -> t.location().toString())).toList();
        page = 0;
        showTags();
    }

    private void showTags() {
        board.clearContent();
        for (int i = 0; i < 12 && page * 12 + i < tags.size(); i++) {
            board.setItem(i, icon(Items.NAME_TAG, tagName(tags.get(page * 12 + i))));
        }
        if (page > 0) board.setItem(13, icon(Items.ARROW, Component.translatable("spectatorMenu.previous_page")));
        if ((page + 1) * 12 < tags.size()) board.setItem(14, icon(Items.ARROW, Component.translatable("spectatorMenu.next_page")));
        board.setItem(16, icon(Items.COMPARATOR, Component.translatable("menu.thaumaturgictinkerer.filter.clear_tag")));
        board.setItem(17, icon(Items.BARRIER, Component.translatable("gui.back")));
    }

    private void chooseTag(int slot) {
        if (slot < 12 && page * 12 + slot < tags.size()) {
            magnet.setTag(editing, Optional.of(tags.get(page * 12 + slot)));
        } else if (slot == 16) {
            magnet.setTag(editing, Optional.empty());
        } else if ((slot == 13 || slot == 14) && !board.getItem(slot).isEmpty()) {
            page += slot == 13 ? -1 : 1;
            showTags();
            return;
        } else if (slot != 17) {
            return;
        }
        editing = null;
        refresh();
    }

    @Override
    protected void choose(int slot, Player player) {
        if (editing != null) {
            chooseTag(slot);
            return;
        }
        if (slot >= board.getContainerSize()) {
            magnet.addSample(slots.get(slot).getItem());
        } else if (slot < shown.size()) {
            magnet.removeSample(shown.get(slot));
        } else if (slot == 15) {
            magnet.setDeny(!shownDeny);
        } else if (slot == 16) {
            magnet.setExact(!shownExact);
        }
        refresh();
    }
}
