package com.gregtechceu.gtceu.core.mixins.mui;

import brachy.modularui.drawable.text.ModularComponent;
import brachy.modularui.drawable.text.ToModularComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Keeps the ModularUI Component extension available when ModularUI's own
 * mixin plugin skips its ComponentMixin because another mod reported a load
 * error. The implementation intentionally matches ModularUI's own mixin.
 */
@Mixin(value = Component.class, priority = 1100)
public interface ComponentMixinFallback extends ToModularComponent {

    @Override
    default ModularComponent asModular() {
        return ModularComponent.of((Component) this);
    }
}
