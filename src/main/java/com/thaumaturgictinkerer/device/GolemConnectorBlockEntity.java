package com.thaumaturgictinkerer.device;

import com.leclowndu93150.thaumaturge.api.golems.IGolemAPI;
import com.thaumaturgictinkerer.TTKRegistry;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Holds the golem a Golem Connector is tied to (TT TileGolemConnector). */
public class GolemConnectorBlockEntity extends BlockEntity {
    /** TT's reach between the connector and its golem. */
    public static final double RANGE = 30;
    private @Nullable UUID golem;

    public GolemConnectorBlockEntity(BlockPos pos, BlockState state) {
        super(TTKRegistry.GOLEM_CONNECTOR_BE.get(), pos, state);
    }

    public static boolean inRange(BlockPos pos, Entity entity) {
        return entity.position().distanceToSqr(Vec3.atCenterOf(pos)) <= RANGE * RANGE;
    }

    /** Ties this connector to {@code entity}; false when it is no golem or is too far away. */
    public boolean bind(Entity entity) {
        if (!(entity instanceof IGolemAPI) || !inRange(worldPosition, entity)) return false;
        golem = entity.getUUID();
        setChanged();
        return true;
    }

    /** The tied golem while it is loaded, alive, in this world and in range. */
    public @Nullable IGolemAPI golem() {
        if (golem == null || !(level instanceof ServerLevel server)) return null;
        Entity e = server.getEntity(golem);
        return e instanceof IGolemAPI api && e.isAlive() && inRange(worldPosition, e) ? api : null;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        golem = input.read("golem", UUIDUtil.CODEC).orElse(null);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable("golem", UUIDUtil.CODEC, golem);
    }

    /** Saved golem, for the self-test. */
    public Optional<UUID> boundId() {
        return Optional.ofNullable(golem);
    }
}
