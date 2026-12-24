package com.gregtechceu.gtceu.integration.recipeviewer.jei.orevein;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.api.data.worldgen.GTOreDefinition;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.common.data.GTItems;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.integration.recipeviewer.jei.GTJeiSimpleCategory;
import com.gregtechceu.gtceu.integration.recipeviewer.widgets.OreVeinRecipeWidget;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;

import java.util.List;

public class GTOreVeinInfoCategory extends GTJeiSimpleCategory<GTOreDefinition> {

    private static final int COLUMNS = 8;
    private static final int SLOT_SIZE = 18;
    private static final int TOP = 4;

    public static final RecipeType<GTOreDefinition> RECIPE_TYPE = new RecipeType<>(
            GTCEu.id("ore_vein_diagram"), GTOreDefinition.class);

    public GTOreVeinInfoCategory(IJeiHelpers helpers) {
        super(helpers, RECIPE_TYPE, Component.translatable("recipeviewer.gtceu.category.ore_veins"),
                ChemicalHelper.get(TagPrefix.rawOre, GTMaterials.Iron), 180, 420);
    }

    public static void registerRecipes(IRecipeRegistration registry) {
        registry.addRecipes(RECIPE_TYPE, Minecraft.getInstance().level.registryAccess()
                .registryOrThrow(GTRegistries.Keys.ORE_VEIN).stream()
                .filter(GTOreDefinition::canGenerate).toList());
    }

    public static void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(GTItems.PROSPECTOR_LV.asStack(), RECIPE_TYPE);
        registration.addRecipeCatalyst(GTItems.PROSPECTOR_HV.asStack(), RECIPE_TYPE);
        registration.addRecipeCatalyst(GTItems.PROSPECTOR_LuV.asStack(), RECIPE_TYPE);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, GTOreDefinition ore, IFocusGroup focuses) {
        var markers = OreVeinRecipeWidget.getDimensionMarkers(ore.dimensionFilter());
        for (int index = 0; index < markers.length; index++) {
            int x = TOP + (index % COLUMNS) * SLOT_SIZE;
            int y = TOP + (index / COLUMNS) * SLOT_SIZE;
            builder.addSlot(RecipeIngredientRole.INPUT, x, y)
                    .addIngredient(VanillaTypes.ITEM_STACK, markers[index].getIcon());
        }

        int markerRows = Math.max(1, (markers.length + COLUMNS - 1) / COLUMNS);
        int outputTop = TOP + markerRows * SLOT_SIZE + 4;
        List<ItemStack> outputs = OreVeinRecipeWidget.getContainedOresAndBlocks(ore).stream()
                .filter(stack -> !stack.isEmpty())
                .toList();

        for (int index = 0; index < outputs.size(); index++) {
            int x = TOP + (index % COLUMNS) * SLOT_SIZE;
            int y = outputTop + (index / COLUMNS) * SLOT_SIZE;
            builder.addSlot(RecipeIngredientRole.OUTPUT, x, y)
                    .addIngredient(VanillaTypes.ITEM_STACK, outputs.get(index));
        }
    }
}
