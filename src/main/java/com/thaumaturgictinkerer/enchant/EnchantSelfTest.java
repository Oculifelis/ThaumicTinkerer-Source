package com.thaumaturgictinkerer.enchant;

import com.mojang.authlib.GameProfile;
import com.thaumaturgictinkerer.TTConfig;
import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.util.FakePlayer;

/** Every sword, tool and armor piece takes a fitting enchantment from the table, an anvil book and the Osmotic Enchanter. */
public final class EnchantSelfTest {
    public interface Check {
        void check(String name, boolean ok, String detail);
    }

    private static final BlockPos BASE = new BlockPos(24, 290, 40);
    private static final int[][] PILLARS = {{-3, -3}, {-3, 0}, {-3, 3}, {3, -3}, {3, 0}, {3, 3}};

    private EnchantSelfTest() {
    }

    public static void run(ServerLevel level, Check out) {
        Map<String, ResourceKey<Enchantment>> gear = new LinkedHashMap<>();
        gear.put("blood_sword", Enchantments.SHARPNESS);
        if (TTConfig.kami()) {
            for (String tier : new String[] {"", "awakened_"}) {
                gear.put(tier + "ichorium_sword", Enchantments.SHARPNESS);
                for (String tool : new String[] {"pickaxe", "axe", "shovel", "hoe"}) {
                    gear.put(tier + "ichorium_" + tool, Enchantments.EFFICIENCY);
                }
                for (String piece : new String[] {"helm", "chest", "legs", "boots"}) {
                    gear.put(tier + "ichorcloth_" + piece, Enchantments.PROTECTION);
                }
            }
            gear.put("harvester_sickle", Enchantments.EFFICIENCY);
        }
        Block tile = BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("thaumaturge", "obsidian_tile"));
        Block nitor = BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("thaumaturge", "nitor_white"));
        try {
            level.setBlockAndUpdate(BASE, TTKRegistry.ENCHANTER.get().defaultBlockState());
            for (int[] p : PILLARS) {
                level.setBlockAndUpdate(BASE.offset(p[0], 0, p[1]), tile.defaultBlockState());
                level.setBlockAndUpdate(BASE.offset(p[0], 1, p[1]), tile.defaultBlockState());
                level.setBlockAndUpdate(BASE.offset(p[0], 2, p[1]), nitor.defaultBlockState());
            }
            gear.forEach((name, key) -> {
                try {
                    one(level, name, key, out);
                } catch (RuntimeException e) {
                    out.check("enchant_" + name, false, e.toString());
                }
            });
        } finally {
            level.removeBlockEntity(BASE);
            for (int[] p : PILLARS) {
                for (int y = 2; y >= 0; y--) {
                    level.setBlockAndUpdate(BASE.offset(p[0], y, p[1]), Blocks.AIR.defaultBlockState());
                }
            }
            level.setBlockAndUpdate(BASE, Blocks.AIR.defaultBlockState());
        }
    }

    private static void one(ServerLevel level, String name, ResourceKey<Enchantment> key, Check out) {
        ItemStack fresh = new ItemStack(BuiltInRegistries.ITEM.getValue(ThaumaturgicTinkerer.id(name)));
        Holder.Reference<Enchantment> fitting = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
        FakePlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "EnchantTester"));
        player.setGameMode(GameType.SURVIVAL);
        player.experienceLevel = 60;
        ContainerLevelAccess access = ContainerLevelAccess.create(level, BASE.above(4));

        EnchantmentMenu table = new EnchantmentMenu(1, player.getInventory(), access);
        table.getSlot(0).set(fresh.copy());
        table.getSlot(1).set(new ItemStack(Items.LAPIS_LAZULI, 64));
        boolean clicked = table.clickMenuButton(player, 0);
        ItemStack fromTable = table.getSlot(0).getItem();
        out.check("table_enchants_" + name, clicked && fromTable.isEnchanted() && fresh.isPrimaryItemFor(fitting),
                "clicked=" + clicked + " cost=" + table.costs[0] + " got=" + fromTable.getTagEnchantments());

        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        book.enchant(fitting, 1);
        AnvilMenu anvil = new AnvilMenu(2, player.getInventory(), access);
        anvil.getSlot(0).set(fresh.copy());
        anvil.getSlot(1).set(book);
        ItemStack fromAnvil = anvil.getSlot(2).getItem();
        out.check("anvil_book_" + name, fromAnvil.is(fresh.getItem()) && EnchantmentHelper.getItemEnchantmentLevel(fitting, fromAnvil) == 1,
                "got=" + fromAnvil + " " + fromAnvil.getTagEnchantments());

        boolean started = false;
        ItemStack fromEnchanter = ItemStack.EMPTY;
        if (level.getBlockEntity(BASE) instanceof EnchanterBlockEntity enchanter && enchanter.accepts(fresh)) {
            player.setGameMode(GameType.CREATIVE); // the wand's vis cost is not under test
            enchanter.setHeld(fresh.copy());
            if (enchanter.select(key, player)) {
                enchanter.start(player, ItemStack.EMPTY);
                started = enchanter.phase() == EnchanterBlockEntity.Phase.WORKING;
                for (int i = 0; i < 100 && enchanter.phase() == EnchanterBlockEntity.Phase.WORKING; i++) {
                    EnchanterBlockEntity.serverTick(level, BASE, level.getBlockState(BASE), enchanter);
                }
            }
            fromEnchanter = enchanter.held().copy();
            enchanter.setHeld(ItemStack.EMPTY);
        }
        out.check("osmotic_enchanter_" + name, started && EnchantmentHelper.getItemEnchantmentLevel(fitting, fromEnchanter) == 1,
                "started=" + started + " got=" + fromEnchanter.getTagEnchantments());

        if (!name.equals("blood_sword") && !name.equals("harvester_sickle")) {
            out.check("unbreakable_" + name, fresh.has(DataComponents.UNBREAKABLE) && !fresh.isDamageableItem() && fresh.getMaxStackSize() == 1,
                    "stack=" + fresh.getMaxStackSize());
        }
    }
}
