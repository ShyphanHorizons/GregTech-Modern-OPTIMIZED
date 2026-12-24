package com.gregtechceu.gtceu.integration.recipeviewer.jei.recipe;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.api.recipe.category.GTRecipeCategory;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;

import net.minecraft.Util;
import net.minecraft.network.chat.Component;

import com.lowdragmc.lowdraglib.jei.IGui2IDrawable;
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
        return IGui2IDrawable.toDrawable(category.getIcon().get(), 16, 16);
    }

    @Override
    public int getWidth() {
        return category.getRecipeType().getUiLayout().getRecipeViewerSize().width;
    }

    @Override
    public int getHeight() {
        return category.getRecipeType().getUiLayout().getRecipeViewerSize().height;
    }

    @Override
    public IDrawable getBackground() {
        return IGui2IDrawable.toDrawable(GuiTextures.BACKGROUND, getWidth(), getHeight());
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, GTRecipe recipe, IFocusGroup focuses) {
        var itemIn = recipe.getInputContents(ItemRecipeCapability.CAP);
        var fluidIn = recipe.getInputContents(FluidRecipeCapability.CAP);
        var itemOut = recipe.getOutputContents(ItemRecipeCapability.CAP);
        var fluidOut = recipe.getOutputContents(FluidRecipeCapability.CAP);

        var layout = category.getRecipeType().getUiLayout();
        var size = layout.getRecipeViewerSize();
        for (int i = 0; i < itemIn.size(); i++) {
            var mapped = ItemRecipeCapability.CAP.of(itemIn.get(i).content()).getItems();
            var pos = layout.getSlotPosition(com.gregtechceu.gtceu.api.capability.recipe.IO.IN,
                    ItemRecipeCapability.CAP, i);
            builder.addSlot(RecipeIngredientRole.INPUT, pos.x, pos.y).addItemStacks(List.of(mapped));
        }
        for (int i = 0; i < fluidIn.size(); i++) {
            var mapped = FluidRecipeCapability.CAP.of(fluidIn.get(i).content()).getFluids();
            var pos = layout.getSlotPosition(com.gregtechceu.gtceu.api.capability.recipe.IO.IN,
                    FluidRecipeCapability.CAP, i);
            builder.addSlot(RecipeIngredientRole.INPUT, pos.x, pos.y)
                    .addIngredients(NeoForgeTypes.FLUID_STACK, List.of(mapped));
        }
        int outputStartX = size.width / 2 + 20;
        for (int i = 0; i < itemOut.size(); i++) {
            var mapped = ItemRecipeCapability.CAP.of(itemOut.get(i).content()).getItems();
            var pos = layout.getSlotPosition(com.gregtechceu.gtceu.api.capability.recipe.IO.OUT,
                    ItemRecipeCapability.CAP, i);
            builder.addSlot(RecipeIngredientRole.OUTPUT, outputStartX + pos.x, pos.y).addItemStacks(List.of(mapped));
        }
        for (int i = 0; i < fluidOut.size(); i++) {
            var mapped = FluidRecipeCapability.CAP.of(fluidOut.get(i).content()).getFluids();
            var pos = layout.getSlotPosition(com.gregtechceu.gtceu.api.capability.recipe.IO.OUT,
                    FluidRecipeCapability.CAP, i);
            builder.addSlot(RecipeIngredientRole.OUTPUT, outputStartX + pos.x, pos.y)
                    .addIngredients(NeoForgeTypes.FLUID_STACK, List.of(mapped));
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
