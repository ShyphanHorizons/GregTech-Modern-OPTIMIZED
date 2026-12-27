package com.gregtechceu.gtceu.integration.recipeviewer.jei.recipe;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.category.GTRecipeCategory;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.integration.recipeviewer.widgets.GTRecipePreviewWidget;
import com.gregtechceu.gtceu.api.gui.widget.SlotWidget;

import net.minecraft.Util;
import net.minecraft.network.chat.Component;

import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.jei.ModularUIRecipeCategory;
import com.lowdragmc.lowdraglib.jei.ModularWrapper;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class GTRecipeJEICategory extends ModularUIRecipeCategory<GTRecipe> {

    public static final Function<GTRecipeCategory, RecipeType<GTRecipe>> TYPES = Util
            .memoize(category -> new RecipeType<>(category.id, GTRecipe.class));

    private final GTRecipeCategory category;
    private final IDrawable background;
    private final IDrawable icon;

    public GTRecipeJEICategory(IJeiHelpers helpers, GTRecipeCategory category) {
        super(recipe -> new ModularWrapper<>(new GTRecipePreviewWidget(recipe)));
        this.category = category;
        var size = category.getRecipeType().getUiLayout().getRecipeViewerSize();
        this.background = helpers.getGuiHelper().createBlankDrawable(size.width, size.height);
        this.icon = category.getIcon().getTexture().map(
                location -> helpers.getGuiHelper().drawableBuilder(location, 0, 0, 16, 16)
                        .setTextureSize(16, 16).build(),
                helpers.getGuiHelper()::createDrawableItemStack);
    }

    @Override
    public @NotNull RecipeType<GTRecipe> getRecipeType() {
        return TYPES.apply(category);
    }

    @Override
    public @NotNull Component getTitle() {
        return Component.translatable(category.getLanguageKey());
    }

    @Override
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, GTRecipe recipe, IFocusGroup focuses) {
        // Use JEI's native item slots, like the vanilla crafting category. The
        // preview widget still owns the .rtui background and all non-item rendering;
        // JEI draws these ingredient icons after the category background, above any
        // image/overlay widgets in the LDLib tree.
        GTRecipePreviewWidget preview = new GTRecipePreviewWidget(recipe);
        for (Widget widget : preview.getContainedWidgets(false)) {
            if (!(widget instanceof SlotWidget slot)) continue;

            String id = slot.getId();
            if (id == null) continue;
            RecipeIngredientRole role;
            if (id.startsWith("gtce_visible_item_item_in_")) {
                role = RecipeIngredientRole.INPUT;
            } else if (id.startsWith("gtce_visible_item_item_out_")) {
                role = RecipeIngredientRole.OUTPUT;
            } else {
                continue;
            }

            var ingredients = slot.getRecipeViewerIngredients();
            if (ingredients == null || ingredients.isEmpty()) continue;
            var position = slot.getPosition();
            var jeiSlot = builder.addSlot(role, position.x, position.y);
            for (var ingredient : ingredients) {
                jeiSlot.addItemStack(ingredient);
            }
        }
    }

    public static void registerRecipes(IRecipeRegistration registration) {
        List<GTRecipeCategory> subCategories = new ArrayList<>();
        for (GTRecipeCategory category : GTRegistries.RECIPE_CATEGORIES) {
            if (!category.shouldRegisterDisplays()) continue;
            var type = category.getRecipeType();
            if (category == type.getCategory()) {
                type.buildRepresentativeRecipes();
            } else {
                subCategories.add(category);
                continue;
            }
            registration.addRecipes(TYPES.apply(category), List.copyOf(type.getRecipesInCategory(category)));
        }
        for (GTRecipeCategory category : subCategories) {
            if (category.shouldRegisterDisplays()) {
                registration.addRecipes(TYPES.apply(category),
                        List.copyOf(category.getRecipeType().getRecipesInCategory(category)));
            }
        }
    }

    public static void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (MachineDefinition machine : GTRegistries.MACHINES) {
            for (var type : machine.getRecipeTypes()) {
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
