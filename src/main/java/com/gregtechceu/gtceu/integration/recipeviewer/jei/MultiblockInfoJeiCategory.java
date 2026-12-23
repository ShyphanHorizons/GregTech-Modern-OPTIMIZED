package com.gregtechceu.gtceu.integration.recipeviewer.jei;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.common.data.machines.GTMultiMachines;
import com.gregtechceu.gtceu.integration.recipeviewer.widgets.MultiblockSchemaInfo;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeRegistration;

import java.util.ArrayList;
import java.util.List;

public class MultiblockInfoJeiCategory extends GTJeiSimpleCategory<MultiblockMachineDefinition> {

    public static final RecipeType<MultiblockMachineDefinition> RECIPE_TYPE = new RecipeType<>(
            GTCEu.id("multiblock_info"), MultiblockMachineDefinition.class);

    public MultiblockInfoJeiCategory(IJeiHelpers helpers) {
        super(helpers, RECIPE_TYPE, Component.translatable("recipeviewer.gtceu.category.multiblock_info"),
                GTMultiMachines.ELECTRIC_BLAST_FURNACE.asStack(), 200, 180);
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
        builder.addInvisibleIngredients(RecipeIngredientRole.OUTPUT)
                .addIngredient(VanillaTypes.ITEM_STACK, new ItemStack(definition.getBlock()));
        List<ItemStack> blocks = new ArrayList<>();
        new MultiblockSchemaInfo(definition).getBlockCounts()
                .forEach((block, count) -> blocks.add(new ItemStack(block.asItem(), count)));
        blocks.forEach(stack -> builder.addInvisibleIngredients(RecipeIngredientRole.INPUT)
                .addIngredient(VanillaTypes.ITEM_STACK, stack));
    }
}
