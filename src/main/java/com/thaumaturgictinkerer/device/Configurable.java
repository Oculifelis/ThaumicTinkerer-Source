package com.thaumaturgictinkerer.device;

import net.minecraft.network.chat.Component;

/** A device with one setting, cycled by sneak-using it with an empty hand. Returns what the setting is now. */
public interface Configurable {
    Component cycle();
}
