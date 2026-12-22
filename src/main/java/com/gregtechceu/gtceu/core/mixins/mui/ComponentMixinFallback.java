package com.gregtechceu.gtceu.core.mixins.mui;

import brachy.modularui.drawable.text.ModularComponent;
import brachy.modularui.drawable.text.ToModularComponent;

import net.minecraft.network.chat.Component;

import org.spongepowered.asm.mixin.Mixin;

/**
 * ModularUI disables all of its own mixins when NeoForge reports any mod-loading
 * error. Its public API nevertheless calls Component.asModular(), which normally
 * comes from ModularUI's ComponentMixin. Keep that API available in this fallback
 * case so tooltip rendering does not fail with NoSuchMethodError.
 *
 * GTMixinPlugin only enables this mixin when ModularUI is present and the loading
 * list has errors, so this does not duplicate ModularUI's normal mixin.
 */
@Mixin(Component.class)
public interface ComponentMixinFallback extends ToModularComponent {

    @Override
    default ModularComponent asModular() {
        return ModularComponent.of((Component) (Object) this);
    }
}
