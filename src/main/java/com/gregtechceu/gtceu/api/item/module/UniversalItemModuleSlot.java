package com.gregtechceu.gtceu.api.item.module;

import com.lowdragmc.lowdraglib.gui.texture.ColorBorderTexture;

import net.minecraft.network.chat.Component;

import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;

public class UniversalItemModuleSlot extends ItemModuleSlot {

    @Override
    public boolean acceptsModule(ItemModule module) {
        return true;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("gui.gtceu.module_slot.universal");
    }

    @Override
    public IGuiTexture getSlotTexture() {
        return new ColorBorderTexture(1, 0xFFFFFFFF);
    }
}
