package com.thaumaturgictinkerer.kami;

import com.leclowndu93150.thaumaturge.registry.TTSounds;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Game-bus hooks for the Kamitesque phase: banishing, persistence, Galvanize drops, combat infusions, tooltips. */
public final class KamiEvents {
    private KamiEvents() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) ->
                e.registrar("1").playToServer(KamiSwingPayload.TYPE, KamiSwingPayload.CODEC, KamiSwingPayload::handle)
                        .playToServer(KamiJumpPayload.TYPE, KamiJumpPayload.CODEC, KamiJumpPayload::handle));
        IEventBus game = NeoForge.EVENT_BUS;
        game.addListener(KamiEvents::onEntityTick);
        game.addListener(KamiEvents::onJoin);
        game.addListener(KamiEvents::onPickup);
        game.addListener(KamiEvents::onBlockDrops);
        game.addListener(net.neoforged.bus.api.EventPriority.LOWEST, HarvesterSickleItem::recordDrops);
        game.addListener(KamiEvents::onTooltip);
        game.addListener(KamiCombat::onAttack);
        game.addListener(KamiCombat::onDamage);
        game.addListener(KamiCombat::onPlayerTick);
    }

    private static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        if (entity instanceof LivingEntity living && living.hasData(KamiData.BANISHED.get())) {
            sinkBanished(level, living);
        } else if (entity instanceof ItemEntity item && item.getItem().has(KamiData.PERSISTENT.get())
                && item.getY() < level.getMinBuildHeight() + 1) {
            // The void would still delete it (out-of-world damage bypasses invulnerability): hold it above.
            item.setDeltaMovement(Vec3.ZERO);
            item.setNoGravity(true);
            item.setPos(item.getX(), level.getMinBuildHeight() + 1, item.getZ());
        }
    }

    /** Kamitesque's banish: the creature sinks 0.001 blocks more each tick until it is inside a block, then is gone. */
    private static void sinkBanished(ServerLevel level, LivingEntity living) {
        if (living.isInWall()) {
            level.playSound(null, living.getX(), living.getY(), living.getZ(), TTSounds.EGDEATH.get(), SoundSource.HOSTILE, 1f, 1f);
            living.discard(); // removed, not killed: no drops, no experience, no kill credit
            return;
        }
        KamiData.Banished banished = living.getData(KamiData.BANISHED.get());
        float sunk = banished.sunk() + 0.001f;
        living.setData(KamiData.BANISHED.get(), new KamiData.Banished(sunk));
        living.setDeltaMovement(Vec3.ZERO);
        living.setPos(living.getX(), living.getY() - sunk, living.getZ());
        if (level.getGameTime() % 40 == 0) {
            level.playSound(null, living.getX(), living.getY(), living.getZ(), TTSounds.TENTACLE.get(), SoundSource.HOSTILE, 1f, 1f);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()),
                    living.getX(), living.getY(), living.getZ(), 30, living.getBbWidth() / 2, 0.05, living.getBbWidth() / 2, 0.05);
        }
    }

    private static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof ItemEntity item
                && item.getItem().has(KamiData.PERSISTENT.get())) {
            item.setInvulnerable(true); // fire, lava, cactus, explosions
            item.setUnlimitedLifetime(); // never despawns
        }
    }

    /** Anyone but the owner who touches a sealed item is refused, blinded and set alight. */
    private static void onPickup(ItemEntityPickupEvent.Pre event) {
        KamiData.Persistent seal = event.getItemEntity().getItem().get(KamiData.PERSISTENT.get());
        Player player = event.getPlayer();
        if (seal == null || seal.owner().equals(player.getUUID()) || player.isCreative()) {
            return;
        }
        event.setCanPickup(TriState.FALSE);
        if (!player.level().isClientSide() && player.tickCount % 20 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100));
            player.addEffect(new MobEffectInstance(MobEffects.WITHER, 60));
            player.igniteForSeconds(5);
        }
    }

    /** Hoe of the Conjurer in Galvanize mode: blocks in the galvanize data map drop their gilded counterpart instead. */
    private static void onBlockDrops(BlockDropsEvent event) {
        ItemStack tool = event.getTool();
        if (!(tool.getItem() instanceof ConjurerHoeItem) || ConjurerHoeItem.mode(tool) != KamiData.HoeMode.GALVANIZE) {
            return;
        }
        KamiData.Galvanize galvanize = event.getState().getBlockHolder().getData(KamiData.GALVANIZE);
        ServerLevel level = event.getLevel();
        if (galvanize == null || level.getRandom().nextFloat() >= galvanize.chance()) {
            return;
        }
        int count = galvanize.min() + level.getRandom().nextInt(Math.max(1, galvanize.max() - galvanize.min() + 1));
        List<ItemEntity> drops = event.getDrops();
        drops.clear();
        var pos = event.getPos();
        drops.add(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(galvanize.item(), count)));
        level.playSound(null, pos, TTSounds.CRYSTAL.get(), SoundSource.BLOCKS, 1f, 1f);
    }

    private static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        List<Component> lines = event.getToolTip();
        if (stack.has(KamiData.THOUSAND_YARD.get())) {
            lines.add(Component.translatable("tooltip.thaumaturgictinkerer.thousand_yard").withStyle(ChatFormatting.GOLD));
        }
        if (stack.has(KamiData.SHARP_EYE.get())) {
            lines.add(Component.translatable("tooltip.thaumaturgictinkerer.sharp_eye").withStyle(ChatFormatting.GOLD));
        }
        if (stack.has(KamiData.ALL_FRONTS.get())) {
            lines.add(Component.translatable("tooltip.thaumaturgictinkerer.all_fronts").withStyle(ChatFormatting.GOLD));
        }
        KamiData.Persistent seal = stack.get(KamiData.PERSISTENT.get());
        if (seal != null) {
            lines.add(Component.translatable("tooltip.thaumaturgictinkerer.persistent", seal.ownerName()).withStyle(ChatFormatting.DARK_PURPLE));
        }
        if (stack.getItem() instanceof ConjurerHoeItem) {
            lines.add(ConjurerHoeItem.modeName(ConjurerHoeItem.mode(stack)));
        }
    }
}
