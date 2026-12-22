package com.gregtechceu.gtceu.core.mixins.mui;

import brachy.modularui.drawable.text.ModularComponent;
import brachy.modularui.drawable.text.ToModularComponent;

import net.minecraft.network.chat.Component;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(Component.class)
public interface ComponentMixinFallback extends ToModularComponent {

    @Override
    default ModularComponent asModular() {
        return ModularComponent.of((Component) (Object) this);
    }
}
