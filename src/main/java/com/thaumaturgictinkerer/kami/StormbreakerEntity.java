package com.thaumaturgictinkerer.kami;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class StormbreakerEntity extends Display.ItemDisplay {
    private ServerPlayer owner;
    private Vec3 velocity = Vec3.ZERO;
    private float damage;
    private float charge;
    private ItemEntity cargo;
    private int impact;
    private boolean returning;
    private BlockPos markedLog;
    private BlockState markedState;

    public StormbreakerEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    void launch(ServerPlayer player, ItemStack stack, float strength, float attack) {
        owner = player;
        charge = strength;
        setGlowingTag(true);
        damage = Math.max(1f, attack) * (0.5f + strength * 0.5f);
        impact = stack.getOrDefault(KamiGear.AXE_IMPACT.get(), 0);
        getSlot(0).set(stack.copy());
        velocity = player.getLookAngle().scale(0.65 + strength * 1.55);
        setPos(player.getEyePosition());
        setYRot(player.getYRot());
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        if (owner == null || owner.isRemoved() || !owner.isAlive() || owner.level() != server || !owner.hasData(KamiData.AXE_FLIGHT.get())) {
            discard();
            return;
        }
        AxeFlight flight = owner.getData(KamiData.AXE_FLIGHT.get());
        if (!getUUID().equals(flight.projectile()) || server.getGameTime() >= flight.deadline()) {
            discard();
            return;
        }
        gatherDrop(server);
        setXRot(getXRot() + 48f);
        if (returning) {
            Vec3 home = owner.getEyePosition().subtract(position());
            if (home.lengthSqr() <= 2.5 * 2.5) {
                discard();
                flight.restore(owner);
                if (cargo != null && cargo.isAlive()) {
                    cargo.setPos(owner.position());
                    cargo.playerTouch(owner);
                }
                if (markedLog != null && owner.getMainHandItem() == flight.axe() && !owner.isSpectator()
                        && owner.distanceToSqr(Vec3.atCenterOf(markedLog)) <= 48 * 48
                        && server.hasChunkAt(markedLog) && server.getBlockState(markedLog) == markedState && server.mayInteract(owner, markedLog)) {
                    AwakenedTools.cutMarkedLog(owner, markedLog);
                }
            } else {
                setPos(position().add(home.normalize().scale(2.5)));
            }
            return;
        }
        Vec3 from = position();
        Vec3 to = from.add(velocity);
        if (tickCount > 18 || !server.hasChunkAt(BlockPos.containing(to))) {
            returning = true;
            return;
        }
        BlockHitResult wall = server.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        Vec3 end = wall.getLocation();
        AABB path = new AABB(from, end).inflate(0.35);
        LivingEntity hit = null;
        double closest = from.distanceToSqr(end);
        Vec3 contact = end;
        for (LivingEntity other : server.getEntitiesOfClass(LivingEntity.class, path, this::canHit)) {
            AABB box = other.getBoundingBox().inflate(0.15);
            Vec3 point = box.contains(from) ? from : box.clip(from, end).orElse(null);
            if (point != null && from.distanceToSqr(point) <= closest) {
                hit = other;
                contact = point;
                closest = from.distanceToSqr(point);
            }
        }
        setPos(contact);
        if (hit == null && wall.getType() == HitResult.Type.MISS) return;
        returning = true;
        if (impact == 0 && hit != null) {
            var source = damageSources().thrown(this, owner);
            float dealt = EnchantmentHelper.modifyDamage(server, flight.axe(), hit, source, damage);
            hit.hurtServer(server, source, dealt);
        } else if (impact == 0) {
            BlockState state = server.getBlockState(wall.getBlockPos());
            if (state.is(BlockTags.LOGS)) {
                markedLog = wall.getBlockPos().immutable();
                markedState = state;
            }
        } else if (impact == 1) {
            if (hit != null && damage > 5f) {
                hit.hurtServer(server, damageSources().lightningBolt(), damage - 5f);
            }
            LightningBolt bolt = new LightningBolt(EntityType.LIGHTNING_BOLT, server);
            bolt.setPos(contact);
            bolt.setCause(owner);
            server.addFreshEntity(bolt);
        } else {
            boolean rupture = impact == 3;
            float radius = charge * (rupture ? 5f : 2f);
            server.explode(owner, getX(), getY(), getZ(), radius, rupture,
                    rupture ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE);
        }
    }

    /** Move the live drop so it remains countable and independently saved if flight is interrupted. */
    private void gatherDrop(ServerLevel server) {
        if (cargo == null) {
            for (ItemEntity item : server.getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(1.5))) {
                if (!item.hasPickUpDelay() && !item.isPassenger() && (item.getTarget() == null || item.getTarget().equals(owner.getUUID()))) {
                    cargo = item;
                    break;
                }
            }
        }
        if (cargo != null && cargo.isAlive() && cargo.level() == server && cargo.distanceToSqr(this) < 16
                && (cargo.getTarget() == null || cargo.getTarget().equals(owner.getUUID()))) {
            cargo.setDeltaMovement(Vec3.ZERO);
            cargo.setPos(position());
        } else {
            cargo = null;
        }
    }

    private boolean canHit(LivingEntity entity) {
        return entity != owner && entity.isAlive() && !entity.isSpectator() && (!(entity instanceof Player player) || owner.canHarmPlayer(player));
    }
}
