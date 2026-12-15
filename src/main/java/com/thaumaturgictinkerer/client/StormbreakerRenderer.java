package com.thaumaturgictinkerer.client;

import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** Uses the thrown stack's item model, including custom model data and enchantment glint. */
public final class StormbreakerRenderer extends DisplayRenderer.ItemDisplayRenderer {
    public StormbreakerRenderer(EntityRendererProvider.Context context) {
        super(context);
    }
}
