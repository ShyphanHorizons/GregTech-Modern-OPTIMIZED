package com.gregtechceu.gtceu.integration.recipeviewer.jei;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;

public abstract class GTJeiSimpleCategory<T> implements IRecipeCategory<T> {

    private final IJeiHelpers helpers;
    private final RecipeType<T> recipeType;
    private final Component title;
    private final IDrawable icon;
    private final int width;
    private final int height;

    protected GTJeiSimpleCategory(IJeiHelpers helpers, RecipeType<T> recipeType, Component title,
                                  ItemStack icon, int width, int height) {
        this.helpers = helpers;
        this.recipeType = recipeType;
        this.title = title;
        this.icon = helpers.getGuiHelper().createDrawableItemStack(icon);
        this.width = width;
        this.height = height;
    }

    @Override
    public RecipeType<T> getRecipeType() {
        return recipeType;
    }

    @Override
    public Component getTitle() {
        return title;
    }

    @Override
    public int getWidth() {
        return width;
    }

    @Override
    public int getHeight() {
        return height;
    }

    @Override
    public IDrawable getBackground() {
        return helpers.getGuiHelper().createBlankDrawable(width, height);
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public abstract void setRecipe(IRecipeLayoutBuilder builder, T recipe, IFocusGroup focuses);
}
