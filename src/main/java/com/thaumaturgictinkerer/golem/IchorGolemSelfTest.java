package com.thaumaturgictinkerer.golem;

import com.leclowndu93150.thaumaturge.api.golems.parts.GolemMaterial;
import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import com.leclowndu93150.thaumaturge.content.golem.GolemProperties;
import com.leclowndu93150.thaumaturge.registry.TTEntities;
import com.leclowndu93150.thaumaturge.registry.TTGolemTraits;
import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Ichor golem checks for the dev server self test; same PASS/FAIL log lines as the mod's other checks. */
final class IchorGolemSelfTest {
    private IchorGolemSelfTest() {
    }

    static void register() {
        if (Boolean.getBoolean("thaumaturgictinkerer.selftest")) {
            NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> run(e.getServer().overworld()));
        }
    }

    private static void check(String name, boolean ok, String detail) {
        ThaumaturgicTinkerer.LOG.info("SELFTEST {} {}: {}", ok ? "PASS" : "FAIL", name, detail);
    }

    private static EntityThaumaturgeGolem golem(ServerLevel level, GolemMaterial material) {
        EntityThaumaturgeGolem g = TTEntities.THAUMATURGE_GOLEM.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        g.setProperties(GolemProperties.createDefault().withMaterial(material));
        g.setHealth(g.getMaxHealth());
        return g;
    }

    private static EntityThaumaturgeGolem reload(ServerLevel level, EntityThaumaturgeGolem g) {
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        g.saveWithoutId(out);
        CompoundTag tag = out.buildResult();
        EntityThaumaturgeGolem fresh = TTEntities.THAUMATURGE_GOLEM.get().create(level, EntitySpawnReason.LOAD);
        fresh.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        return fresh;
    }

    private static void run(ServerLevel level) {
        try {
            material();
            pack();
            golems(level);
        } catch (RuntimeException e) {
            ThaumaturgicTinkerer.LOG.error("ichor golem self test crashed", e);
            check("ichor_golem_crash", false, e.toString());
        }
    }

    private static void material() {
        GolemMaterial m = IchorGolems.ICHOR.get();
        List<?> traits = m.traits().stream().map(h -> h.value()).toList();
        check("ichor_material", m.healthMod() == 50 && m.armor() == 20 && m.damage() == 10
                && traits.contains(TTGolemTraits.FIREPROOF.get()) && traits.contains(TTGolemTraits.BLASTPROOF.get())
                && traits.contains(TTGolemTraits.REPAIR.get()) && m.base().is(TTKRegistry.ICHORIUM_INGOT.get()),
                "health+" + m.healthMod() + " armor=" + m.armor() + " damage=" + m.damage() + " traits=" + traits.size());
        IchorGolems.Tuning data = IchorGolems.ICHOR.getData(IchorGolems.TUNING);
        check("ichor_tuning", data != null && data.paragon().workSpeed() == 2.0 && data.sovereign().radius() == 16.0
                && data.sovereign().workBonus() == 0.5 && data.champion().guardRadius() == 16.0, String.valueOf(data));
    }

    private static void pack() {
        ItemStack pouch = new ItemStack(TTKRegistry.ICHOR_POUCH.get());
        ItemStack cobble = new ItemStack(Items.COBBLESTONE, 64);
        int empty = IchorPack.room(pouch, cobble);
        ItemStack left = ItemStack.EMPTY;
        for (int i = 0; i < 118; i++) {
            left = IchorPack.insert(pouch, cobble.copy());
        }
        int full = IchorPack.room(pouch, cobble);
        ItemStack out = IchorPack.extract(pouch, cobble.copyWithCount(10), 10);
        boolean refuses = !IchorPack.insert(pouch, new ItemStack(TTKRegistry.ICHOR_POUCH.get())).isEmpty();
        check("ichor_pack_117", empty == 117 * 64 && left.getCount() == 64 && full == 0 && out.getCount() == 10
                && IchorPack.room(pouch, cobble) == 10 && refuses,
                "empty=" + empty + " left=" + left.getCount() + " full=" + full + " out=" + out.getCount());

        ItemStack mixed = new ItemStack(TTKRegistry.ICHOR_POUCH.get());
        IchorPack.insert(mixed, new ItemStack(Items.IRON_PICKAXE));
        IchorPack.insert(mixed, new ItemStack(Items.IRON_PICKAXE));
        ItemStack pick = IchorPack.extract(mixed, ItemStack.EMPTY, 64);
        ItemStack second = IchorPack.extract(mixed, ItemStack.EMPTY, 64);
        IchorPack.insert(mixed, new ItemStack(Items.ENDER_PEARL, 16));
        IchorPack.insert(mixed, new ItemStack(Items.ENDER_PEARL, 16));
        ItemStack pearls = IchorPack.extract(mixed, new ItemStack(Items.ENDER_PEARL), 64);
        ItemStack rest = IchorPack.extract(mixed, new ItemStack(Items.ENDER_PEARL), 64);
        check("ichor_pack_stack_sizes", pick.getCount() == 1 && second.getCount() == 1 && pearls.getCount() == 16 && rest.getCount() == 16
                && !IchorPack.holds(mixed, new ItemStack(Items.ENDER_PEARL)),
                "picks=" + pick.getCount() + "+" + second.getCount() + " pearls=" + pearls.getCount() + "+" + rest.getCount());
    }

    private static void golems(ServerLevel level) {
        EntityThaumaturgeGolem g = golem(level, IchorGolems.ICHOR.get());
        double armor = g.getAttributeValue(Attributes.ARMOR);
        check("ichor_stats", Math.round(g.getMaxHealth()) == 60 && Math.round(armor) == 20,
                "health=" + g.getMaxHealth() + " armor=" + armor);

        boolean paragonDefault = IchorGolems.mode(g) == IchorGolems.Mode.PARAGON;
        double base = g.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
        IchorGolemEvents.applySpeed(g, IchorGolemEvents.workMultiplier(g));
        double sped = g.getAttributeValue(Attributes.MOVEMENT_SPEED);
        check("paragon_double_speed", paragonDefault && IchorGolemEvents.workMultiplier(g) == 2.0
                && Math.abs(sped - base * 2.0) < 1.0E-6, "work=" + IchorGolemEvents.workMultiplier(g) + " speed " + base + "->" + sped);

        g.setData(IchorGolems.PACK, new ItemStack(TTKRegistry.ICHOR_POUCH.get()));
        ItemStack a = g.hands().hold(new ItemStack(Items.COBBLESTONE, 64));
        ItemStack b = g.hands().hold(new ItemStack(Items.DIRT, 64));
        int room = g.hands().room(new ItemStack(Items.DIRT));
        boolean holds = g.hands().holds(new ItemStack(Items.DIRT));
        ItemStack got = g.hands().release(new ItemStack(Items.DIRT, 10));
        check("paragon_pack_hands", a.isEmpty() && b.isEmpty() && room >= 116 * 64 && holds && got.is(Items.DIRT) && got.getCount() == 10,
                "room=" + room + " holds=" + holds + " got=" + got);

        EntityThaumaturgeGolem carrier = golem(level, IchorGolems.ICHOR.get());
        ItemStack pearlPouch = new ItemStack(TTKRegistry.ICHOR_POUCH.get());
        IchorPack.insert(pearlPouch, new ItemStack(Items.ENDER_PEARL, 16));
        IchorPack.insert(pearlPouch, new ItemStack(Items.ENDER_PEARL, 16));
        carrier.setData(IchorGolems.PACK, pearlPouch);
        ItemStack handed = IchorPackHands.release(carrier, new ItemStack(Items.ENDER_PEARL, 32), new ItemStack(Items.ENDER_PEARL, 10));
        ItemStack hand = carrier.getMainHandItem();
        ItemStack back1 = IchorPack.extract(carrier.getData(IchorGolems.PACK), new ItemStack(Items.ENDER_PEARL), 64);
        check("paragon_refill_stack_sizes", handed.getCount() == 16 && hand.getCount() == 16 && back1.getCount() == 10,
                "handed=" + handed.getCount() + " hand=" + hand.getCount() + " pouch=" + back1.getCount() + " of 42");

        IchorGolems.setMode(g, IchorGolems.Mode.CHAMPION);
        EntityThaumaturgeGolem back = reload(level, g);
        boolean named = back.getName().getContents() instanceof TranslatableContents t && t.getKey().equals("golem.mode.thaumaturgictinkerer.name");
        check("mode_saved", IchorGolems.mode(back) == IchorGolems.Mode.CHAMPION && IchorGolems.isIchor(back)
                && back.getData(IchorGolems.PACK).is(TTKRegistry.ICHOR_POUCH.get()) && named,
                "mode=" + IchorGolems.mode(back) + " named=" + named);
        check("champion_blocks", level.damageSources().arrow(null, null).is(IchorGolems.CHAMPION_BLOCKS)
                && level.damageSources().magic().is(IchorGolems.CHAMPION_BLOCKS)
                && !level.damageSources().generic().is(IchorGolems.CHAMPION_BLOCKS), "arrow, magic blocked; generic not");

        IchorGolems.setMode(g, IchorGolems.Mode.SOVEREIGN);
        EntityThaumaturgeGolem crew = golem(level, GolemProperties.createDefault().material());
        crew.setHealth(crew.getMaxHealth() - 3);
        float before = crew.getHealth();
        double crewBefore = IchorGolemEvents.workMultiplier(crew);
        IchorGolemEvents.applyAura(g, List.of(crew));
        check("sovereign_aura", crewBefore == 1.0 && IchorGolemEvents.isBoosted(crew) && IchorGolemEvents.workMultiplier(crew) == 1.5
                && crew.getHealth() > before && IchorGolemEvents.workMultiplier(g) == 1.0,
                "crew work " + crewBefore + "->" + IchorGolemEvents.workMultiplier(crew) + " health " + before + "->" + crew.getHealth());
        g.setData(IchorGolems.PACK, ItemStack.EMPTY);
        back.setData(IchorGolems.PACK, ItemStack.EMPTY);
    }
}
