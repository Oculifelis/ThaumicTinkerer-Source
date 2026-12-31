package com.thaumaturgictinkerer.kami;

import net.minecraft.world.InteractionResultHolder;
import java.util.List;
import com.leclowndu93150.thaumaturge.api.items.IVisDiscountGear;
import com.leclowndu93150.thaumaturge.api.items.IWarpingGear;
import com.thaumaturgictinkerer.TTComponents;
import com.thaumaturgictinkerer.ThaumaturgicTinkerer;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Ichorcloth armour (TT ItemIchorclothArmor / ItemIchorclothArmorAdv). Every piece is unbreakable, takes 6% off vis
 * costs (10% awakened) and carries 3 warp. Awakened pieces are switched on and off by sneak-using them, and while
 * worn and on: the helm keeps you breathing and seeing under water and slowly heals you; the chest lets you fly and
 * turns arrows aside; the leggings keep you from burning and heal you while you do; the boots give Haste II, a
 * full-block step, extra speed, no fall damage, and green the dirt you walk on.
 */
public class IchorArmorItem extends ArmorItem implements IVisDiscountGear, IWarpingGear {
    private static final ResourceLocation STEP = ThaumaturgicTinkerer.id("awakened_boots_step");
    private static final ResourceLocation SPEED = ThaumaturgicTinkerer.id("awakened_boots_speed");
    private static final ResourceLocation FLIGHT = ThaumaturgicTinkerer.id("awakened_chest_flight");

    private final boolean awakened;

    public IchorArmorItem(Holder<ArmorMaterial> material, Properties properties, ArmorItem.Type type, boolean awakened) {
        super(material, type, properties);
        this.awakened = awakened;
    }

    private static final ResourceLocation JUMP = ThaumaturgicTinkerer.id("awakened_boots_jump");
    private static final ResourceLocation SWIM = ThaumaturgicTinkerer.id("awakened_boots_swim");
    private static final java.util.Set<Player> AIR_JUMP_USED = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    public static void airJump(net.minecraft.server.level.ServerPlayer player) {
        if (!activeIn(player, EquipmentSlot.LEGS) || player.onGround() || player.isSpectator() || !player.isAlive()
                || player.getAbilities().flying || player.isPassenger() || player.isInWater() || player.isInLava()
                || player.isFallFlying() || !AIR_JUMP_USED.add(player)) return;
        Vec3 velocity = player.getDeltaMovement();
        player.setDeltaMovement(velocity.x, Math.max(0.52, velocity.y), velocity.z);
        player.fallDistance = 0;
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(player));
    }

    public static boolean active(ItemStack stack) {
        return stack.getItem() instanceof IchorArmorItem armor && armor.awakened && stack.getOrDefault(TTComponents.ACTIVE.get(), true);
    }

    public static boolean activeIn(Player player, EquipmentSlot slot) {
        return active(player.getItemBySlot(slot));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return new InteractionResultHolder<>(use0(level, player, hand), player.getItemInHand(hand));
    }

    private InteractionResult superUse(Level level, Player player, InteractionHand hand) {
        return super.use(level, player, hand).getResult();
    }

    private InteractionResult use0(Level level, Player player, InteractionHand hand) {
        if (!awakened || !player.isShiftKeyDown()) {
            return superUse(level, player, hand);
        }
        ItemStack stack = player.getItemInHand(hand);
        boolean on = !stack.getOrDefault(TTComponents.ACTIVE.get(), true);
        stack.set(TTComponents.ACTIVE.get(), on);
        player.displayClientMessage(Component.translatable(on ? "tooltip.thaumaturgictinkerer.active" : "tooltip.thaumaturgictinkerer.inactive"), true);
        return InteractionResult.SUCCESS;
    }

    /** The cowls are worn as a circlet, the other pieces as a crystal cloak with leggings and boots. */
    @Override
    public ResourceLocation getArmorTexture(ItemStack stack, net.minecraft.world.entity.Entity entity, EquipmentSlot slot, ArmorMaterial.Layer layer,
            boolean innerModel) {
        String model = slot == EquipmentSlot.HEAD ? "circlet" : "cloak";
        return ThaumaturgicTinkerer.id("textures/entity/ichorcloth_" + model + (awakened ? "_awakened.png" : ".png"));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return active(stack);
    }

    @Override
    public int getVisDiscount(ItemStack stack) {
        return awakened ? 10 : 6;
    }

    @Override
    public EquipmentSlotGroup getAppliedSlot(ItemStack stack) {
        return EquipmentSlotGroup.bySlot(type.getSlot());
    }

    @Override
    public int warp(ItemStack stack, LivingEntity entity) {
        return 3;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.thaumaturgictinkerer.vis_discount", getVisDiscount(stack)).withStyle(ChatFormatting.DARK_PURPLE));
        if (awakened) {
            lines.add(Component.translatable(active(stack) ? "tooltip.thaumaturgictinkerer.active" : "tooltip.thaumaturgictinkerer.inactive")
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    static void rejectDebuff(MobEffectEvent.Applicable event) {
        if (!(event.getEntity() instanceof Player player)) return;
        var effect = event.getEffectInstance().getEffect();
        boolean legs = activeIn(player, EquipmentSlot.LEGS) && (effect.equals(MobEffects.POISON) || effect.equals(MobEffects.WITHER));
        boolean boots = activeIn(player, EquipmentSlot.FEET) && effect.equals(MobEffects.MOVEMENT_SLOWDOWN);
        if (legs || boots) event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
    }

    /** Called every player tick on the server. */
    static void tick(Player player, ServerLevel level) {
        boolean helm = activeIn(player, EquipmentSlot.HEAD);
        boolean chest = activeIn(player, EquipmentSlot.CHEST);
        boolean legs = activeIn(player, EquipmentSlot.LEGS);
        boolean boots = activeIn(player, EquipmentSlot.FEET);
        if (player.onGround()) AIR_JUMP_USED.remove(player);
        if (helm) {
            if (level.getMaxLocalRawBrightness(player.blockPosition()) < 8) refresh(player, MobEffects.NIGHT_VISION, 0, 260);
            if (player.isEyeInFluid(FluidTags.WATER)) {
                player.setAirSupply(player.getMaxAirSupply());
                refresh(player, MobEffects.NIGHT_VISION, 0, 260);
            } else if (player.isEyeInFluid(FluidTags.LAVA)) {
                player.setAirSupply(player.getMaxAirSupply());
            }
            int food = player.getFoodData().getFoodLevel();
            if (player.tickCount % 80 == 0 && food > 0 && food < 18 && player.getHealth() < player.getMaxHealth()) {
                player.heal(1);
            }
        }
        modifier(player.getAttribute(net.neoforged.neoforge.common.NeoForgeMod.CREATIVE_FLIGHT), FLIGHT,
                chest && com.thaumaturgictinkerer.TTConfig.flight() ? 1 : 0, AttributeModifier.Operation.ADD_VALUE);
        if (chest) {
            deflect(player, level);
        }
        if (legs) {
            player.removeEffect(MobEffects.POISON);
            player.removeEffect(MobEffects.WITHER);
            refresh(player, MobEffects.FIRE_RESISTANCE, 0, 40);
            if (player.isOnFire() && player.tickCount % 5 == 0) {
                player.heal(0.5f);
            }
        }
        modifier(player.getAttribute(Attributes.STEP_HEIGHT), STEP, boots && !player.isShiftKeyDown() ? 0.4 : 0,
                AttributeModifier.Operation.ADD_VALUE);
        modifier(player.getAttribute(Attributes.MOVEMENT_SPEED), SPEED, boots ? 0.25 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        modifier(player.getAttribute(Attributes.JUMP_STRENGTH), JUMP, boots ? 0.35 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        modifier(player.getAttribute(net.neoforged.neoforge.common.NeoForgeMod.SWIM_SPEED), SWIM, boots ? 1 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        if (boots) {
            player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            refresh(player, MobEffects.DIG_SPEED, 1, 40);
            BlockPos below = player.getOnPos();
            if (player.onGround() && level.getBlockState(below).is(Blocks.DIRT) && level.getBlockState(below.above()).isAir()) {
                level.setBlockAndUpdate(below, Blocks.GRASS_BLOCK.defaultBlockState());
            }
        }
    }

    private static void refresh(Player player, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int amp, int ticks) {
        MobEffectInstance have = player.getEffect(effect);
        if (have == null || have.getDuration() < ticks / 2) {
            player.addEffect(new MobEffectInstance(effect, ticks, amp, true, false));
        }
    }

    private static void modifier(AttributeInstance attribute, ResourceLocation id, double amount, AttributeModifier.Operation op) {
        if (attribute == null) {
            return;
        }
        boolean has = attribute.hasModifier(id);
        if (amount == 0 && has) {
            attribute.removeModifier(id);
        } else if (amount != 0 && !has) {
            attribute.addTransientModifier(new AttributeModifier(id, amount, op));
        }
    }

    /** Projectiles heading for the wearer are turned back (TT ItemFocusDeflect.protectFromProjectiles). */
    private static void deflect(Player player, ServerLevel level) {
        for (Projectile shot : level.getEntitiesOfClass(Projectile.class, player.getBoundingBox().inflate(4), p -> p.getOwner() != player)) {
            Vec3 toPlayer = player.position().subtract(shot.position());
            Vec3 motion = shot.getDeltaMovement();
            if (motion.lengthSqr() > 0.01 && motion.dot(toPlayer) > 0) {
                shot.setDeltaMovement(motion.scale(-1));
                shot.hurtMarked = true;
            }
        }
    }
}
