package com.gregtechceu.gtceu.api.item.module;

import net.minecraft.network.chat.Component;

import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import org.jetbrains.annotations.Nullable;

public abstract class ItemModuleSlot {

    public abstract boolean acceptsModule(ItemModule module);

    public abstract Component getDisplayName();

    public @Nullable IGuiTexture getSlotTexture() {
        return null;
    }
}
