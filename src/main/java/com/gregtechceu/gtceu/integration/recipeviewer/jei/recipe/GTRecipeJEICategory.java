package com.gregtechceu.gtceu.integration.recipeviewer.jei.recipe;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.api.recipe.category.GTRecipeCategory;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;

import net.minecraft.Util;
import net.minecraft.network.chat.Component;

import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class GTRecipeJEICategory implements mezz.jei.api.recipe.category.IRecipeCategory<GTRecipe> {

    public static final Function<GTRecipeCategory, RecipeType<GTRecipe>> TYPES = Util
            .memoize(c -> new RecipeType<>(c.id, GTRecipe.class));

    private final GTRecipeCategory category;
    private final IJeiHelpers helpers;

    public GTRecipeJEICategory(IJeiHelpers helpers, GTRecipeCategory category) {
        this.category = category;
        this.helpers = helpers;
    }

    @Override
    public RecipeType<GTRecipe> getRecipeType() {
        return TYPES.apply(category);
    }

    @Override
    public Component getTitle() {
        return Component.translatable(category.getLanguageKey());
    }

    @Override
    public @Nullable IDrawable getIcon() {
        return helpers.getGuiHelper().createBlankDrawable(16, 16);
    }

    // Match the 7.0.2 recipe presentation: input and output grids flank a
    // central progress area, with three slots per row.
    private static final int SLOT_SIZE = 18;
    private static final int SLOT_PADDING = 4;
    private static final int GRID_COLUMNS = 3;
    private static final int GRID_WIDTH = GRID_COLUMNS * SLOT_SIZE + SLOT_PADDING * 2;
    private static final int CENTER_GAP = 40;

    @Override
    public int getWidth() {
        return GRID_WIDTH * 2 + CENTER_GAP;
    }

    @Override
    public int getHeight() {
        int inputs = category.getRecipeType().getMaxInputs(ItemRecipeCapability.CAP) +
                category.getRecipeType().getMaxInputs(FluidRecipeCapability.CAP);
        int outputs = category.getRecipeType().getMaxOutputs(ItemRecipeCapability.CAP) +
                category.getRecipeType().getMaxOutputs(FluidRecipeCapability.CAP);
        int rows = Math.max(1, (Math.max(inputs, outputs) + GRID_COLUMNS - 1) / GRID_COLUMNS);
        return rows * SLOT_SIZE + SLOT_PADDING * 2;
    }

    @Override
    public IDrawable getBackground() {
        return helpers.getGuiHelper().createBlankDrawable(getWidth(), getHeight());
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, GTRecipe recipe, IFocusGroup focuses) {
        var itemIn = recipe.getInputContents(ItemRecipeCapability.CAP);
        var fluidIn = recipe.getInputContents(FluidRecipeCapability.CAP);
        var itemOut = recipe.getOutputContents(ItemRecipeCapability.CAP);
        var fluidOut = recipe.getOutputContents(FluidRecipeCapability.CAP);

        int inputIndex = 0;
        for (var itemContent : itemIn) {
            var mapped = ItemRecipeCapability.CAP.of(itemContent.content()).getItems();
            int x = SLOT_PADDING + (inputIndex % GRID_COLUMNS) * SLOT_SIZE;
            int y = SLOT_PADDING + (inputIndex / GRID_COLUMNS) * SLOT_SIZE;
            builder.addSlot(RecipeIngredientRole.INPUT, x, y).addItemStacks(List.of(mapped));
            inputIndex++;
        }

        for (var fluidContent : fluidIn) {
            var mapped = FluidRecipeCapability.CAP.of(fluidContent.content()).getFluids();
            int x = SLOT_PADDING + (inputIndex % GRID_COLUMNS) * SLOT_SIZE;
            int y = SLOT_PADDING + (inputIndex / GRID_COLUMNS) * SLOT_SIZE;
            builder.addSlot(RecipeIngredientRole.INPUT, x, y)
                    .addIngredients(NeoForgeTypes.FLUID_STACK, List.of(mapped));
            inputIndex++;
        }

        int outputIndex = 0;
        int outputStartX = GRID_WIDTH + CENTER_GAP + SLOT_PADDING;
        for (var itemContent : itemOut) {
            var mapped = ItemRecipeCapability.CAP.of(itemContent.content()).getItems();
            int x = outputStartX + (outputIndex % GRID_COLUMNS) * SLOT_SIZE;
            int y = SLOT_PADDING + (outputIndex / GRID_COLUMNS) * SLOT_SIZE;
            builder.addSlot(RecipeIngredientRole.OUTPUT, x, y).addItemStacks(List.of(mapped));
            outputIndex++;
        }

        for (var fluidContent : fluidOut) {
            var mapped = FluidRecipeCapability.CAP.of(fluidContent.content()).getFluids();
            int x = outputStartX + (outputIndex % GRID_COLUMNS) * SLOT_SIZE;
            int y = SLOT_PADDING + (outputIndex / GRID_COLUMNS) * SLOT_SIZE;
            builder.addSlot(RecipeIngredientRole.OUTPUT, x, y)
                    .addIngredients(NeoForgeTypes.FLUID_STACK, List.of(mapped));
            outputIndex++;
        }
    }

    public static void registerRecipes(IRecipeRegistration registration) {
        List<GTRecipeCategory> subCategories = new ArrayList<>();
        // run main categories first
        for (GTRecipeCategory category : GTRegistries.RECIPE_CATEGORIES) {
            if (!category.shouldRegisterDisplays()) continue;
            var type = category.getRecipeType();
            if (category == type.getCategory()) {
                type.buildRepresentativeRecipes();
            } else {
                subCategories.add(category);
                continue;
            }
            var wrapped = List.copyOf(type.getRecipesInCategory(category));
            registration.addRecipes(TYPES.apply(category), wrapped);
        }
        // run subcategories
        for (GTRecipeCategory subCategory : subCategories) {
            if (!subCategory.shouldRegisterDisplays()) continue;
            var type = subCategory.getRecipeType();
            var wrapped = List.copyOf(type.getRecipesInCategory(subCategory));
            registration.addRecipes(TYPES.apply(subCategory), wrapped);
        }
    }

    public static void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (MachineDefinition machine : GTRegistries.MACHINES) {
            for (GTRecipeType type : machine.getRecipeTypes()) {
                for (GTRecipeCategory category : type.getCategories()) {
                    if (!category.isXEIVisible() && !GTCEu.isDev()) continue;
                    registration.addRecipeCatalyst(machine.asStack(), machineType(category));
                }
            }
        }
    }

    public static RecipeType<?> machineType(GTRecipeCategory category) {
        if (category == GTRecipeTypes.FURNACE_RECIPES.getCategory()) return RecipeTypes.SMELTING;
        return TYPES.apply(category);
    }
}
