package com.thaumaturgictinkerer.transvector;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import javax.annotation.Nullable;

/** A block entity the Transvector Connector can bind to another block. Returns the message to show, or null on failure. */
public interface Linkable {
    @Nullable Component link(BlockPos target);
}
