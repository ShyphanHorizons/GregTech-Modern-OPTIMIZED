package com.gregtechceu.gtceu.core.mixins.mui;

import net.minecraft.network.chat.Component;

import brachy.modularui.drawable.text.ModularComponent;
import brachy.modularui.drawable.text.ToModularComponent;

import org.spongepowered.asm.mixin.Mixin;

/**
 * Recovery implementation for ModularUI's Component interface injection.
 *
 * ModularUI deliberately skips its mixins when NeoForge has mod-loading errors.
 * Its API can nevertheless be reached later, producing NoSuchMethodError for
 * Component.asModular(). GTCEu applies this mixin only in that failure mode.
 */
@Mixin(Component.class)
public interface ComponentMixinFallback extends ToModularComponent {

    @Override
    default ModularComponent asModular() {
        return ModularComponent.of((Component) (Object) this);
    }
}
