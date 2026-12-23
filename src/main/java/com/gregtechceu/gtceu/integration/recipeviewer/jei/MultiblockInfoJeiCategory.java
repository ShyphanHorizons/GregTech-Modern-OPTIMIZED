package com.gregtechceu.gtceu.integration.recipeviewer.jei;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.common.data.machines.GTMultiMachines;
import com.gregtechceu.gtceu.integration.recipeviewer.widgets.MultiblockPreviewWidget;
import com.gregtechceu.gtceu.integration.recipeviewer.widgets.MultiblockSchemaInfo;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import com.lowdragmc.lowdraglib.jei.ModularUIRecipeCategory;
import com.lowdragmc.lowdraglib.jei.ModularWrapper;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeRegistration;

import java.util.ArrayList;
import java.util.List;

public class MultiblockInfoJeiCategory extends ModularUIRecipeCategory<MultiblockMachineDefinition> {

    public static final RecipeType<MultiblockMachineDefinition> RECIPE_TYPE = new RecipeType<>(
            GTCEu.id("multiblock_info"), MultiblockMachineDefinition.class);

    private static final int WIDTH = 200;
    private static final int HEIGHT = 180;

    private final IDrawable icon;
    private final IDrawable background;

    public MultiblockInfoJeiCategory(IJeiHelpers helpers) {
        super(definition -> new ModularWrapper<>(
                new MultiblockPreviewWidget(definition, MultiblockSchemaInfo.getOrCreate(definition), WIDTH, HEIGHT, false)));
        this.icon = helpers.getGuiHelper().createDrawableItemStack(GTMultiMachines.ELECTRIC_BLAST_FURNACE.asStack());
        this.background = helpers.getGuiHelper().createBlankDrawable(WIDTH, HEIGHT);
    }

    public static void registerRecipes(IRecipeRegistration registry) {
        registry.addRecipes(RECIPE_TYPE, GTRegistries.MACHINES.stream()
                .filter(MultiblockMachineDefinition.class::isInstance)
                .map(MultiblockMachineDefinition.class::cast)
                .filter(MultiblockMachineDefinition::isRenderXEIPreview)
                .toList());
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, MultiblockMachineDefinition definition, IFocusGroup focuses) {
        super.setRecipe(builder, definition, focuses);

        builder.addInvisibleIngredients(RecipeIngredientRole.OUTPUT)
                .addIngredient(VanillaTypes.ITEM_STACK, new ItemStack(definition.getBlock()));

        List<ItemStack> requiredBlocks = new ArrayList<>();
        MultiblockSchemaInfo.getOrCreate(definition).getBlockCounts()
                .forEach((block, count) -> requiredBlocks.add(new ItemStack(block, count)));
        requiredBlocks.forEach(stack -> builder.addInvisibleIngredients(RecipeIngredientRole.INPUT)
                .addIngredient(VanillaTypes.ITEM_STACK, stack));
    }

    @Override
    public RecipeType<MultiblockMachineDefinition> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("recipeviewer.gtceu.category.multiblock_info");
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }
}
