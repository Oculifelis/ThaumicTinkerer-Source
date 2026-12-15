package com.thaumaturgictinkerer.spell;

import com.thaumaturgictinkerer.TTCurios;
import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.device.DeviceChoiceMenu;
import com.thaumaturgictinkerer.kami.IchorPouchItem;
import com.thaumaturgictinkerer.kami.KamiGear;
import com.thaumaturgictinkerer.kami.WarpGateBlockEntity;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.phys.Vec3;

final class RecallMenu extends DeviceChoiceMenu {
    private final ServerLevel origin;
    private final Optional<Holder<SoundEvent>> sound;
    private List<GlobalPos> visible = List.of();
    private int page;

    static void cast(Player player, ServerLevel level, Optional<Holder<SoundEvent>> sound) {
        var links = destinations(player);
        if (links.isEmpty()) {
            player.sendOverlayMessage(Component.translatable("message.thaumaturgictinkerer.focus_recall.no_pearl"));
        } else if (links.size() == 1) {
            travel(player, level, links.keySet().iterator().next(), sound);
        } else {
            player.openMenu(new SimpleMenuProvider((id, inventory, user) -> new RecallMenu(id, inventory, level, sound),
                    Component.translatable("menu.thaumaturgictinkerer.recall")));
        }
    }

    private RecallMenu(int id, Inventory inv, ServerLevel level, Optional<Holder<SoundEvent>> sound) {
        super(id, inv, user -> user.level() == level && user.isAlive(), 3);
        origin = level;
        this.sound = sound;
        refresh(inv.player);
    }

    static Map<GlobalPos, Component> destinations(Player player) {
        Map<GlobalPos, Component> links = new LinkedHashMap<>();
        Inventory inv = player.getInventory();
        for (int i = 0; i < 9; i++) add(links, inv.getItem(i));
        for (int i = 0; i < inv.getContainerSize(); i++) readPouch(links, inv.getItem(i));
        for (ItemStack stack : TTCurios.worn(player)) readPouch(links, stack);
        return links;
    }

    private static void readPouch(Map<GlobalPos, Component> links, ItemStack pouch) {
        if (pouch.getItem() instanceof IchorPouchItem) {
            pouch.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemCopyStream()
                    .forEach(stack -> add(links, stack));
        }
    }

    private static void add(Map<GlobalPos, Component> links, ItemStack pearl) {
        var link = pearl.get(KamiGear.GATE_LINK.get());
        if (pearl.is(TTKRegistry.SKY_PEARL.get()) && link != null) links.putIfAbsent(link, pearl.getHoverName());
    }

    private static void travel(Player player, ServerLevel level, GlobalPos link, Optional<Holder<SoundEvent>> sound) {
        if (player instanceof net.minecraft.server.level.ServerPlayer sp && com.thaumaturgictinkerer.kami.GatePassage.enter(sp, link))
            sound.ifPresent(s -> player.level().playSound(null, player.blockPosition(), s.value(), SoundSource.PLAYERS, 1f, 1f));
    }

    private void refresh(Player player) {
        board.clearContent();
        var links = destinations(player);
        var all = new ArrayList<>(links.keySet());
        page = Math.min(page, Math.max(0, all.size() - 1) / 18);
        visible = all.subList(page * 18, Math.min(all.size(), (page + 1) * 18));
        for (int i = 0; i < visible.size(); i++) {
            var link = visible.get(i);
            board.setItem(i, icon(TTKRegistry.SKY_PEARL.get(), Component.translatable("menu.thaumaturgictinkerer.recall.link",
                    links.get(link), link.dimension().identifier(), link.pos().toShortString())));
        }
        if (page > 0) board.setItem(18, icon(Items.ARROW, Component.translatable("spectatorMenu.previous_page")));
        if ((page + 1) * 18 < all.size()) board.setItem(26, icon(Items.ARROW, Component.translatable("spectatorMenu.next_page")));
    }

    @Override
    protected void choose(int slot, Player player) {
        if (slot < visible.size()) {
            var link = visible.get(slot);
            if (destinations(player).containsKey(link)) {
                player.closeContainer();
                travel(player, origin, link, sound);
                return;
            }
        }
        if (slot == 18 && page > 0) page--;
        if (slot == 26 && !board.getItem(26).isEmpty()) page++;
        refresh(player);
    }
}
