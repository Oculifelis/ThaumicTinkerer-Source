package com.thaumaturgictinkerer.enchant;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.thaumaturgictinkerer.TTDataMaps;
import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import com.thaumaturgictinkerer.device.Configurable;
import com.thaumaturgictinkerer.device.DisplayBlockEntity;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import com.thaumaturgictinkerer.compat.ValueInput;
import com.thaumaturgictinkerer.compat.ValueOutput;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

/**
 * Osmotic Enchanter (TT ENCHANTER). Put a tool on it, sneak-use with an empty hand to pick the enchantment to add
 * (anything with an {@code thaumaturgictinkerer:enchanter_cost} entry that fits the item and its other enchantments,
 * including TT's own), then use it with a wand: the next level's vis is drawn from that wand, the pillars glow
 * for a few seconds and the level is added. It needs TT's six pillars within four blocks: 2 to 12 obsidian tiles
 * standing on the enchanter's level, each crowned by a nitor.
 */
public class EnchanterBlockEntity extends DisplayBlockEntity implements Configurable {
    public static final TagKey<Block> PILLAR = TagKey.create(Registries.BLOCK, ThaumaturgicTinkerer.id("enchanter_pillar"));
    public static final TagKey<Block> PILLAR_TOP = TagKey.create(Registries.BLOCK, ThaumaturgicTinkerer.id("enchanter_pillar_top"));
    private static final int WORK_TICKS = 60;

    /** IDLE: nothing paid. WORKING: a level was paid for and is being applied. Saved by name. */
    public enum Phase {
        IDLE("idle"),
        WORKING("working");

        private final String serialName;

        Phase(String serialName) {
            this.serialName = serialName;
        }

        public String serialName() {
            return serialName;
        }

        static Phase byName(String name) {
            return WORKING.serialName.equals(name) ? WORKING : IDLE;
        }
    }

    private int selected; // Legacy saves store only a list index.
    private ResourceKey<Enchantment> selectedKey;
    private Phase phase = Phase.IDLE;
    // WORKING only, all saved with the phase (the level is already paid for): ticks left, the enchantment, the pillars.
    private int working;
    private @Nullable ResourceKey<Enchantment> pending;
    private final List<BlockPos> pillarTops = new ArrayList<>();

    public EnchanterBlockEntity(BlockPos pos, BlockState state) {
        super(TTKRegistry.ENCHANTER_BE.get(), pos, state);
    }

    @Override
    public boolean accepts(ItemStack stack) {
        return stack.isEnchantable() || stack.isEnchanted();
    }

    @Override
    public Vec3 displayOffset() {
        return new Vec3(0.5, 1.0, 0.5);
    }

    /** Enchantments that could take one more level on the held item. */
    List<Holder.Reference<Enchantment>> options() {
        return options(null);
    }

    /**
     * TT gates each of its own enchantments behind its own research (TTENCH_*): with a player given, an enchantment of
     * this mod only shows once that player has finished {@code thaumaturgictinkerer:enchant_<name>}.
     */
    public static boolean researched(Holder.Reference<Enchantment> h, @Nullable Player player) {
        if (player == null || !ThaumaturgicTinkerer.LEGACY_MODID.equals(h.key().location().getNamespace())) return true;
        return com.leclowndu93150.thaumaturge.api.capability.KnowledgeAccess.of(player)
                .isResearchComplete(ThaumaturgicTinkerer.id("enchant_" + h.key().location().getPath()));
    }

    List<Holder.Reference<Enchantment>> options(@Nullable Player player) {
        List<Holder.Reference<Enchantment>> out = new ArrayList<>();
        if (level == null || held.isEmpty()) {
            return out;
        }
        var current = EnchantmentHelper.getEnchantmentsForCrafting(held);
        level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements().forEach(h -> {
            if (h.getData(TTDataMaps.ENCHANTER_COST) == null || !h.value().isSupportedItem(held) || !researched(h, player)) {
                return;
            }
            int lvl = current.getLevel(h);
            if (lvl >= h.value().getMaxLevel()) {
                return;
            }
            if (lvl == 0 && !EnchantmentHelper.isEnchantmentCompatible(current.keySet(), h)) {
                return;
            }
            out.add(h);
        });
        out.sort((a, b) -> a.key().location().compareTo(b.key().location()));
        return out;
    }

    /** Vis (centivis, as wands store it) for taking the enchantment from level - 1 to level: TT's l(1 + l/5) curve. */
    private static Map<ResourceKey<IAspect>, Integer> cost(Map<ResourceKey<IAspect>, Integer> base, int level) {
        Map<ResourceKey<IAspect>, Integer> out = new LinkedHashMap<>();
        double step = level * (1 + level * 0.2) - (level - 1) * (1 + (level - 1) * 0.2);
        base.forEach((aspect, amount) -> out.put(aspect, (int) Math.round(amount * step * 100)));
        return out;
    }

    @Nullable private Holder.Reference<Enchantment> choice() {
        return choice(null);
    }

    @Nullable private Holder.Reference<Enchantment> choice(@Nullable Player player) {
        List<Holder.Reference<Enchantment>> options = options(player);
        if (selectedKey != null) {
            return options.stream().filter(h -> h.key().equals(selectedKey)).findFirst().orElse(null);
        }
        return options.isEmpty() ? null : options.get(Math.floorMod(selected, options.size()));
    }

    @Override
    public Component cycle() {
        selectedKey = null;
        selected++;
        setChanged();
        return describe();
    }

    private Component describe() {
        Holder.Reference<Enchantment> h = choice();
        if (h == null) {
            return Component.translatable("message.thaumaturgictinkerer.enchanter.nothing");
        }
        return describe(h);
    }

    boolean select(ResourceKey<Enchantment> key, Player player) {
        if (phase != Phase.IDLE) return false;
        var available = options(player);
        for (int i = 0; i < available.size(); i++) {
            if (available.get(i).key().equals(key)) {
                selected = i;
                selectedKey = key;
                setChanged();
                return true;
            }
        }
        return false;
    }

    Component describe(Holder.Reference<Enchantment> h) {
        int next = EnchantmentHelper.getItemEnchantmentLevel(h, held) + 1;
        MutableComponent out = Enchantment.getFullname(h, next).copy().withStyle(ChatFormatting.LIGHT_PURPLE).append(":");
        cost(h.getData(TTDataMaps.ENCHANTER_COST), next).forEach((k, v) ->
                out.append(Component.literal(" " + k.location().getPath() + " " + String.format("%.1f", v / 100f)).withStyle(ChatFormatting.GRAY)));
        return out;
    }

    /** Wand click: pay for the next level of the selected enchantment and start working. */
    public void start(Player player, ItemStack wand) {
        if (!(level instanceof ServerLevel server) || phase == Phase.WORKING) {
            return;
        }
        Holder.Reference<Enchantment> h = choice(player);
        if (h == null) {
            player.displayClientMessage(Component.translatable(selectedKey != null && !options(player).isEmpty()
                    ? "menu.thaumaturgictinkerer.enchanter" : "message.thaumaturgictinkerer.enchanter.nothing"), true);
            return;
        }
        if (!findPillars()) {
            pillarTops.clear();
            player.displayClientMessage(Component.translatable("message.thaumaturgictinkerer.enchanter.pillars"), true);
            return;
        }
        int next = EnchantmentHelper.getItemEnchantmentLevel(h, held) + 1;
        if (!player.hasInfiniteMaterials() && !WandVisHelper.payCosts(wand, player, cost(h.getData(TTDataMaps.ENCHANTER_COST), next), true, true)) {
            pillarTops.clear();
            player.displayClientMessage(Component.translatable("message.thaumaturgictinkerer.focus.no_vis"), true);
            return;
        }
        enterPhase(Phase.WORKING, h.key());
        server.playSound(null, worldPosition, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1f, 0.8f);
    }

    /**
     * The one place the work cycle changes phase. WORKING starts the countdown for {@code enchantment} (the pillars
     * were just found); IDLE clears every WORKING field.
     */
    private void enterPhase(Phase next, @Nullable ResourceKey<Enchantment> enchantment) {
        phase = next;
        if (next == Phase.WORKING) {
            working = WORK_TICKS;
            pending = enchantment;
        } else {
            working = 0;
            pending = null;
            pillarTops.clear();
        }
        setChanged();
    }

    private boolean findPillars() {
        pillarTops.clear();
        if (level == null) {
            return false;
        }
        for (int dx = -4; dx <= 4 && pillarTops.size() < 6; dx++) {
            for (int dz = -4; dz <= 4 && pillarTops.size() < 6; dz++) {
                BlockPos base = worldPosition.offset(dx, 0, dz);
                int tiles = 0;
                while (tiles < 13 && level.getBlockState(base.above(tiles)).is(PILLAR)) {
                    tiles++;
                }
                if (tiles >= 2 && tiles <= 12 && level.getBlockState(base.above(tiles)).is(PILLAR_TOP)) {
                    pillarTops.add(base.above(tiles));
                }
            }
        }
        return pillarTops.size() == 6;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, EnchanterBlockEntity be) {
        if (be.phase != Phase.WORKING || !(level instanceof ServerLevel server)) {
            return;
        }
        Vec3 centre = Vec3.atCenterOf(pos).add(0, 0.6, 0);
        for (BlockPos top : be.pillarTops) {
            if (level.getGameTime() % 4 == 0) {
                Vec3 from = Vec3.atCenterOf(top);
                Vec3 to = centre.subtract(from);
                server.sendParticles(ParticleTypes.ENCHANT, from.x, from.y, from.z, 0, to.x, to.y, to.z, 1);
            }
        }
        if (--be.working > 0) {
            return;
        }
        var registry = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        ResourceKey<Enchantment> pending = be.pending;
        be.enterPhase(Phase.IDLE, null);
        if (pending != null && !be.held.isEmpty()) {
            registry.get(pending).ifPresent(h -> {
                ItemStack out = be.held.copy();
                EnchantmentHelper.updateEnchantments(out, m -> m.upgrade(h, m.getLevel(h) + 1));
                be.setHeld(out);
            });
            server.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.7f, 1.4f);
            server.sendParticles(ParticleTypes.WITCH, centre.x, centre.y, centre.z, 20, 0.3, 0.3, 0.3, 0.05);
        }
    }

    @Override
    public void setHeld(ItemStack stack) {
        super.setHeld(stack);
        if (phase != Phase.IDLE) {
            enterPhase(Phase.IDLE, null);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag ttTag, HolderLookup.Provider ttRegs) {
        super.loadAdditional(ttTag, ttRegs);
        ValueInput input = new ValueInput(ttTag, ttRegs);
        selectedKey = input.read("selected_key", ResourceKey.codec(Registries.ENCHANTMENT)).orElse(null);
        selected = input.getIntOr("selected", 0);
        phase = Phase.byName(input.getStringOr("phase", Phase.IDLE.serialName()));
        pillarTops.clear();
        if (phase == Phase.WORKING) {
            working = input.getIntOr("working", WORK_TICKS);
            pending = input.read("pending", ResourceKey.codec(Registries.ENCHANTMENT)).orElse(null);
            pillarTops.addAll(input.read("pillars", BlockPos.CODEC.listOf()).orElse(List.of()));
            if (working <= 0) {
                working = 1;
            }
        } else {
            working = 0;
            pending = null;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag ttTag, HolderLookup.Provider ttRegs) {
        super.saveAdditional(ttTag, ttRegs);
        ValueOutput output = new ValueOutput(ttTag, ttRegs);
        output.putInt("selected", selected);
        output.storeNullable("selected_key", ResourceKey.codec(Registries.ENCHANTMENT), selectedKey);
        output.putString("phase", phase.serialName());
        if (phase == Phase.WORKING) {
            output.putInt("working", working);
            output.storeNullable("pending", ResourceKey.codec(Registries.ENCHANTMENT), pending);
            output.store("pillars", BlockPos.CODEC.listOf(), List.copyOf(pillarTops));
        }
    }

    /** Every saved field of the work cycle in one line, for the save/load round-trip self-test. */
    public String snapshot() {
        return "selected=" + selected + " phase=" + phase.serialName() + " working=" + working + " pending="
                + (pending == null ? null : pending.location()) + " pillars=" + pillarTops;
    }

    /** Self-test setup: mid-work on {@code enchantment}, 23 ticks left, with six pillars. */
    public void selfTestWorking(ResourceKey<Enchantment> enchantment) {
        selected = 3;
        for (int i = 0; i < 6; i++) {
            pillarTops.add(worldPosition.offset(i - 3, 4, 2));
        }
        enterPhase(Phase.WORKING, enchantment);
        working = 23;
    }

    public Phase phase() {
        return phase;
    }
}
