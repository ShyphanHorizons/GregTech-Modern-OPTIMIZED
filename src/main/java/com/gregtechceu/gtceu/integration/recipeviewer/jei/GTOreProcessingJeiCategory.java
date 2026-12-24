package com.gregtechceu.gtceu.integration.recipeviewer.jei;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialFlags;
import com.gregtechceu.gtceu.api.data.chemical.material.properties.PropertyKey;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.integration.recipeviewer.widgets.GTOreByProduct;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;

import java.util.ArrayList;
import java.util.List;

import static com.gregtechceu.gtceu.api.data.tag.TagPrefix.rawOre;
import static com.gregtechceu.gtceu.common.data.GTMachines.*;
import static com.gregtechceu.gtceu.common.data.GTMaterials.Iron;

public class GTOreProcessingJeiCategory extends GTJeiSimpleCategory<Material> {

    private static final int SLOT = 18;
    private static final int COLUMNS = 3;

    public static final RecipeType<Material> RECIPE_TYPE = new RecipeType<>(
            GTCEu.id("ore_processing_diagram"), Material.class);

    public GTOreProcessingJeiCategory(IJeiHelpers helpers) {
        super(helpers, RECIPE_TYPE, Component.translatable("recipeviewer.gtceu.category.ore_processing"),
                ChemicalHelper.get(rawOre, Iron), 180, 360);
    }

    public static void registerRecipes(IRecipeRegistration registry) {
        registry.addRecipes(RECIPE_TYPE, GTRegistries.MATERIALS.stream()
                .filter(material -> material.hasProperty(PropertyKey.ORE)
                        && !material.hasFlag(MaterialFlags.NO_ORE_PROCESSING_TAB))
                .toList());
    }

    public static void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(MACERATOR[GTValues.LV].asStack(), RECIPE_TYPE);
        registration.addRecipeCatalyst(ORE_WASHER[GTValues.LV].asStack(), RECIPE_TYPE);
        registration.addRecipeCatalyst(THERMAL_CENTRIFUGE[GTValues.LV].asStack(), RECIPE_TYPE);
        registration.addRecipeCatalyst(CENTRIFUGE[GTValues.LV].asStack(), RECIPE_TYPE);
        registration.addRecipeCatalyst(CHEMICAL_BATH[GTValues.LV].asStack(), RECIPE_TYPE);
        registration.addRecipeCatalyst(ELECTROMAGNETIC_SEPARATOR[GTValues.LV].asStack(), RECIPE_TYPE);
        registration.addRecipeCatalyst(SIFTER[GTValues.LV].asStack(), RECIPE_TYPE);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Material material, IFocusGroup focuses) {
        GTOreByProduct byproducts = new GTOreByProduct(material);

        List<ItemStack> itemInputs = new ArrayList<>();
        byproducts.getItemInputs().forEach(list -> itemInputs.addAll(list.getStacks()));
        for (int index = 0; index < itemInputs.size(); index++) {
            int x = 4 + (index % COLUMNS) * SLOT;
            int y = 4 + (index / COLUMNS) * SLOT;
            builder.addSlot(RecipeIngredientRole.INPUT, x, y)
                    .addIngredient(VanillaTypes.ITEM_STACK, itemInputs.get(index));
        }

        int fluidIndex = 0;
        for (var fluidInput : byproducts.getFluidInputs()) {
            for (var stack : fluidInput.getStacks()) {
                int x = 58 + (fluidIndex % 3) * SLOT;
                int y = 4 + (fluidIndex / 3) * SLOT;
                builder.addSlot(RecipeIngredientRole.INPUT, x, y)
                        .addIngredient(NeoForgeTypes.FLUID_STACK, stack);
                fluidIndex++;
            }
        }

        List<ItemStack> outputs = byproducts.getItemOutputs();
        for (int index = 0; index < outputs.size(); index++) {
            int x = 112 + (index % COLUMNS) * SLOT;
            int y = 4 + (index / COLUMNS) * SLOT;
            builder.addSlot(RecipeIngredientRole.OUTPUT, x, y)
                    .addIngredient(VanillaTypes.ITEM_STACK, outputs.get(index));
        }
    }
}
