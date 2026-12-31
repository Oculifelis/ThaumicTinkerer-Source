package com.thaumaturgictinkerer.client;

import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.object.armorstand.ArmorStandModel;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;

/** One worn piece of the Ichorcloth cloak set. It takes its pose from the model it replaces, so mobs and armor stands fit too. */
public final class IchorCloakModel extends HumanoidModel<HumanoidRenderState> {
    private static final Map<HumanoidModel<?>, Map<EquipmentSlot, IchorCloakModel>> WORN = new IdentityHashMap<>(), GLOW = new IdentityHashMap<>();

    private final HumanoidModel<?> source;

    private IchorCloakModel(HumanoidModel<?> source, EquipmentSlot slot, boolean glowOnly) {
        super(IchorCloakMesh.bake(slot, glowOnly));
        this.source = source;
    }

    /** @param glowOnly only the lit crystals, posed from the wearer's own model instead of its armor model */
    public static IchorCloakModel of(HumanoidModel<?> source, EquipmentSlot slot, boolean glowOnly) {
        return (glowOnly ? GLOW : WORN).computeIfAbsent(source, m -> new EnumMap<>(EquipmentSlot.class))
                .computeIfAbsent(slot, s -> new IchorCloakModel(source, s, glowOnly));
    }

    /** Entity models are made anew on every resource reload. */
    public static void clear() {
        WORN.clear();
        GLOW.clear();
    }

    @Override
    @SuppressWarnings("unchecked")
    public void setupAnim(HumanoidRenderState state) {
        resetPose();
        ((HumanoidModel<HumanoidRenderState>) source).setupAnim(state);
        copy(source.head, head);
        copy(source.body, body);
        copy(source.rightArm, rightArm);
        copy(source.leftArm, leftArm);
        copy(source.rightLeg, rightLeg);
        copy(source.leftLeg, leftLeg);
        if (source instanceof ArmorStandModel && state instanceof ArmorStandRenderState stand) {
            // Armor sits one pixel higher on a stand's legs than the legs themselves.
            float lift = stand.isSmall ? 0.5F : 1F;
            rightLeg.y -= lift;
            leftLeg.y -= lift;
        }
        IchorCloakMesh.swing(body, rightLeg, leftLeg, state.walkAnimationSpeed, state.ageInTicks);
    }

    private static void copy(ModelPart from, ModelPart to) {
        to.setPos(from.x, from.y, from.z);
        to.setRotation(from.xRot, from.yRot, from.zRot);
        to.xScale = from.xScale;
        to.yScale = from.yScale;
        to.zScale = from.zScale;
    }
}
