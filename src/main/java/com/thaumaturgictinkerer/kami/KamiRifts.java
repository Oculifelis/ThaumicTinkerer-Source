package com.thaumaturgictinkerer.kami;

import com.thaumaturgictinkerer.TTDataMaps;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.thaumaturgictinkerer.TTKRegistry;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Kamitesque phase 8b glue: the Portal Rift entity type and the Aided Eye's gaze. */
public final class KamiRifts {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, ThaumaturgicTinkerer.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<StormbreakerEntity>> STORMBREAKER = ENTITY_TYPES.register("stormbreaker",
            () -> EntityType.Builder.<StormbreakerEntity>of(StormbreakerEntity::new, MobCategory.MISC).sized(0.35f, 0.35f)
                    .noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(1)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, ThaumaturgicTinkerer.id("stormbreaker"))));

    public static final DeferredHolder<EntityType<?>, EntityType<PortalRiftEntity>> PORTAL_RIFT = ENTITY_TYPES.register("portal_rift",
            () -> EntityType.Builder.<PortalRiftEntity>of(PortalRiftEntity::new, MobCategory.MISC).sized(1f, 1.5f).fireImmune()
                    .clientTrackingRange(8).build(ResourceKey.create(Registries.ENTITY_TYPE, ThaumaturgicTinkerer.id("portal_rift"))));

    private static final Identifier THAUMOMETER = Identifier.fromNamespaceAndPath("thaumaturge", "thaumometer");

    private KamiRifts() {
    }

    public static void register(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
        NeoForge.EVENT_BUS.addListener(KamiRifts::onRightClickItem);
    }

    /**
     * Sneak-use a Thaumometer with an Aided Eye in the inventory: the creature looked at withers. Cost, reach and effect
     * come from the {@code thaumaturgictinkerer:gaze} item data map (shipped: 20 perditio vis, 15 blocks, Wither II for
     * 10 s, where Kamitesque's gaze cost 20 Impetus).
     */
    private static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (!player.isShiftKeyDown() || !event.getItemStack().is(BuiltInRegistries.ITEM.getValue(THAUMOMETER))
                || !player.getInventory().contains(new net.minecraft.world.item.ItemStack(TTKRegistry.AIDED_EYE.get()))) {
            return;
        }
        net.minecraft.world.item.Item eyeItem = TTKRegistry.AIDED_EYE.get();
        TTDataMaps.Gaze gaze = eyeItem.builtInRegistryHolder().getData(TTDataMaps.GAZE);
        if (gaze == null) {
            return;
        }
        double range = gaze.range();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(range));
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, end,
                player.getBoundingBox().expandTowards(player.getLookAngle().scale(range)).inflate(1),
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator(), range * range);
        if (hit == null || !(hit.getEntity() instanceof LivingEntity target)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (player.level().isClientSide()) {
            return;
        }
        if (!player.hasInfiniteMaterials() && !WandVisHelper.consumeSpecificFromHotbar(player, gaze.cost(), true)) {
            player.sendOverlayMessage(Component.translatable("message.thaumaturgictinkerer.focus.no_vis"));
            return;
        }
        target.addEffect(new MobEffectInstance(MobEffects.WITHER, gaze.ticks(), gaze.amplifier()), player);
        player.level().playSound(null, player.blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1f, 1.4f);
        player.sendOverlayMessage(Component.translatable("message.thaumaturgictinkerer.gaze").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
    }
}
