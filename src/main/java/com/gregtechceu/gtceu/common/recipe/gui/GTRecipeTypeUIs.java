package com.gregtechceu.gtceu.common.recipe.gui;

/**
 * Identifiers for recipe types with specialized layouts. The LDLib recipe viewer can use
 * these identifiers to select a specialized layout without coupling recipe registration
 * to a concrete widget tree.
 */
public final class GTRecipeTypeUIs {

    private GTRecipeTypeUIs() {}

    public static final String DISTILLATION_TOWER = "distillation_tower";
    public static final String ASSLINE = "assembly_line";
}
