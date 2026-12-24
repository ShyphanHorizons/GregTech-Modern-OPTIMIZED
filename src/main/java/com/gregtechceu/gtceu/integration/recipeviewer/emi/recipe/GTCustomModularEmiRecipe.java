package com.gregtechceu.gtceu.integration.recipeviewer.emi.recipe;

import com.lowdragmc.lowdraglib.emi.ModularWrapperWidget;
import com.lowdragmc.lowdraglib.jei.ModularWrapper;

import dev.emi.emi.api.widget.Widget;

import java.util.List;

/**
 * LDLib's EMI wrapper with keyboard events forwarded to the underlying widget tree.
 */
public final class GTCustomModularEmiRecipe extends ModularWrapperWidget {

    public GTCustomModularEmiRecipe(ModularWrapper<?> modular, List<Widget> slots) {
        super(modular, slots);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return modular.getWidget().keyPressed(keyCode, scanCode, modifiers);
    }
}
