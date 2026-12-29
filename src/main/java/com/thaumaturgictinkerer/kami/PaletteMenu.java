package com.thaumaturgictinkerer.kami;

import com.thaumaturgictinkerer.device.DeviceChoiceMenu;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

final class PaletteMenu extends DeviceChoiceMenu {
    private final ItemStack tool;
    private final boolean mirror;
    private List<Block> visible = List.of();
    private int page;

    static void open(Player player, InteractionHand hand) {
        ItemStack tool = player.getItemInHand(hand);
        player.openMenu(new SimpleMenuProvider((id, inventory, user) -> new PaletteMenu(id, inventory, tool, hand),
                Component.translatable("menu.thaumaturgictinkerer.palette")));
    }

    PaletteMenu(int id, Inventory inventory, ItemStack tool, InteractionHand hand) {
        super(id, inventory, user -> user.getItemInHand(hand) == tool, 3);
        this.tool = tool;
        mirror = tool.getItem() instanceof PlacementMirrorItem;
        refresh(inventory.player);
    }

    private Map<Block, Long> materials(Player player) {
        Map<Block, Long> materials = new LinkedHashMap<>();
        var banks = new ArrayList<ItemStack>();
        banks.add(tool);
        if (mirror) banks.addAll(BlockTalismanItem.carried(player));
        for (ItemStack bank : banks) {
            if (BlockTalismanItem.bound(bank) != null)
                materials.merge(BlockTalismanItem.bound(bank), (long) BlockTalismanItem.stored(bank), Long::sum);
            BlockTalismanItem.reserves(bank).forEach((block, n) -> materials.merge(block, n.longValue(), Long::sum));
        }
        if (mirror && BlockTalismanItem.bound(tool) != null) materials.putIfAbsent(BlockTalismanItem.bound(tool), 0L);
        return materials;
    }

    private void refresh(Player player) {
        board.clearContent();
        var amounts = materials(player);
        var all = new ArrayList<>(amounts.keySet());
        all.sort(java.util.Comparator.comparing(block -> BuiltInRegistries.BLOCK.getKey(block).toString()));
        page = Math.min(page, Math.max(0, all.size() - 1) / 18);
        visible = all.subList(page * 18, Math.min((page + 1) * 18, all.size()));
        for (int i = 0; i < visible.size(); i++) {
            Block block = visible.get(i);
            long available = amounts.get(block);
            if (mirror) {
                var inv = player.getInventory();
                for (int j = 0; j < inv.getContainerSize(); j++)
                    if (inv.getItem(j).is(block.asItem())) available += inv.getItem(j).getCount();
            }
            board.setItem(i, icon(block.asItem(), Component.translatable("menu.thaumaturgictinkerer.palette.count",
                    block.getName(), available)));
        }
        int side = PlacementMirrorItem.size(tool);
        board.setItem(22, icon(Items.PAPER, mirror ? Component.translatable("menu.thaumaturgictinkerer.palette.square",
                side, side, side * side) : Component.translatable("menu.thaumaturgictinkerer.palette.bind")));
        if (page > 0) board.setItem(18, icon(Items.ARROW, Component.translatable("spectatorMenu.previous_page")));
        if ((page + 1) * 18 < all.size()) board.setItem(26, icon(Items.ARROW, Component.translatable("spectatorMenu.next_page")));
    }

    @Override
    protected void choose(int slot, Player player) {
        if (slot < visible.size() && materials(player).containsKey(visible.get(slot))) {
            if (mirror) tool.set(KamiGear.BOUND_BLOCK.get(), visible.get(slot));
            else BlockTalismanItem.select(tool, visible.get(slot));
            player.closeContainer();
            return;
        }
        if (slot == 18 && page > 0) page--;
        if (slot == 26 && !board.getItem(26).isEmpty()) page++;
        refresh(player);
    }
}
