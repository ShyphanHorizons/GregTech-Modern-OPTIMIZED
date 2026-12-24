package com.gregtechceu.gtceu.integration.recipeviewer.jei.orevein;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.data.worldgen.bedrockore.BedrockOreDefinition;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.common.data.GTItems;
import com.gregtechceu.gtceu.integration.recipeviewer.jei.GTJeiSimpleCategory;
import com.gregtechceu.gtceu.integration.recipeviewer.widgets.OreVeinRecipeWidget;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;

import java.util.Arrays;
import java.util.Objects;

public class GTBedrockOreInfoCategory extends GTJeiSimpleCategory<BedrockOreDefinition> {

    private static final int COLUMNS = 8;
    private static final int SLOT_SIZE = 18;

    public static final RecipeType<BedrockOreDefinition> RECIPE_TYPE = new RecipeType<>(
            GTCEu.id("bedrock_ore_diagram"), BedrockOreDefinition.class);

    public GTBedrockOreInfoCategory(IJeiHelpers helpers) {
        super(helpers, RECIPE_TYPE, Component.translatable("recipeviewer.gtceu.category.bedrock_ores"),
                Items.RAW_IRON.getDefaultInstance(), 180, 300);
    }

    public static void registerRecipes(IRecipeRegistration registry) {
        registry.addRecipes(RECIPE_TYPE, Objects.requireNonNull(Minecraft.getInstance().level).registryAccess()
                .registryOrThrow(GTRegistries.Keys.BEDROCK_ORE).stream()
                .filter(BedrockOreDefinition::canGenerate).toList());
    }

    public static void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(GTItems.PROSPECTOR_HV.asStack(), RECIPE_TYPE);
        registration.addRecipeCatalyst(GTItems.PROSPECTOR_LuV.asStack(), RECIPE_TYPE);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, BedrockOreDefinition ore, IFocusGroup focuses) {
        Arrays.stream(OreVeinRecipeWidget.getDimensionMarkers(ore.dimensionFilter))
                .forEach(marker -> builder.addInvisibleIngredients(RecipeIngredientRole.INPUT)
                        .addIngredient(VanillaTypes.ITEM_STACK, marker.getIcon()));
        var outputs = OreVeinRecipeWidget.getRawMaterialList(ore).stream()
                .filter(stack -> !stack.isEmpty()).toList();
        for (int index = 0; index < outputs.size(); index++) {
            int x = 4 + (index % COLUMNS) * SLOT_SIZE;
            int y = 4 + (index / COLUMNS) * SLOT_SIZE;
            builder.addSlot(RecipeIngredientRole.OUTPUT, x, y)
                    .addIngredient(VanillaTypes.ITEM_STACK, outputs.get(index));
        }
    }
}
