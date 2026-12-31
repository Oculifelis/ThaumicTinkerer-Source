package com.thaumaturgictinkerer.client;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

/** One worn piece of the Ichorcloth cloak set. */
public final class IchorCloakModel extends HumanoidModel<LivingEntity> {
    private static final Map<EquipmentSlot, IchorCloakModel> WORN = new EnumMap<>(EquipmentSlot.class), GLOW = new EnumMap<>(EquipmentSlot.class);

    private IchorCloakModel(EquipmentSlot slot, boolean glowOnly) {
        super(IchorCloakMesh.bake(slot, glowOnly));
    }

    /** @param glowOnly only the lit crystals */
    public static IchorCloakModel of(EquipmentSlot slot, boolean glowOnly) {
        return (glowOnly ? GLOW : WORN).computeIfAbsent(slot, s -> new IchorCloakModel(s, glowOnly));
    }

    /** Call after the wearer's pose has been copied here. */
    public void swing(float speed, float ageInTicks) {
        IchorCloakMesh.swing(body, rightLeg, leftLeg, speed, ageInTicks);
    }
}
