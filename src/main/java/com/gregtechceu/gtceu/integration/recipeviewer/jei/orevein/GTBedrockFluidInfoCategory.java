package com.gregtechceu.gtceu.integration.recipeviewer.jei.orevein;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.data.worldgen.bedrockfluid.BedrockFluidDefinition;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.common.data.GTItems;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.integration.recipeviewer.widgets.OreVeinRecipeWidget;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.fluids.FluidStack;

import com.lowdragmc.lowdraglib.jei.ModularUIRecipeCategory;
import com.lowdragmc.lowdraglib.jei.ModularWrapper;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;

import java.util.Arrays;

public class GTBedrockFluidInfoCategory extends ModularUIRecipeCategory<BedrockFluidDefinition> {

    private static final int WIDTH = OreVeinRecipeWidget.WIDTH;
    private static final int HEIGHT = 180;

    public static final RecipeType<BedrockFluidDefinition> RECIPE_TYPE = new RecipeType<>(
            GTCEu.id("bedrock_fluid_diagram"), BedrockFluidDefinition.class);

    private final IDrawable icon;
    private final IDrawable background;

    public GTBedrockFluidInfoCategory(IJeiHelpers helpers) {
        super(fluid -> new ModularWrapper<>(new OreVeinRecipeWidget(fluid)));
        this.icon = helpers.getGuiHelper().createDrawableItemStack(
                GTMaterials.Oil.value().getBucket().getDefaultInstance());
        this.background = helpers.getGuiHelper().createBlankDrawable(WIDTH, getMaxHeight());
    }

    public static void registerRecipes(IRecipeRegistration registry) {
        registry.addRecipes(RECIPE_TYPE, Minecraft.getInstance().level.registryAccess()
                .registryOrThrow(GTRegistries.Keys.BEDROCK_FLUID).stream().toList());
    }

    public static void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(GTItems.PROSPECTOR_HV.asStack(), RECIPE_TYPE);
        registration.addRecipeCatalyst(GTItems.PROSPECTOR_LuV.asStack(), RECIPE_TYPE);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, BedrockFluidDefinition fluid, IFocusGroup focuses) {
        super.setRecipe(builder, fluid, focuses);
        Arrays.stream(OreVeinRecipeWidget.getDimensionMarkers(fluid.getDimensionFilter()))
                .forEach(marker -> builder.addInvisibleIngredients(RecipeIngredientRole.INPUT)
                        .addIngredient(VanillaTypes.ITEM_STACK, marker.getIcon()));
        builder.addInvisibleIngredients(RecipeIngredientRole.OUTPUT)
                .addIngredient(NeoForgeTypes.FLUID_STACK, new FluidStack(fluid.getStoredFluid(), 1000));
    }

    @Override
    public RecipeType<BedrockFluidDefinition> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("recipeviewer.gtceu.category.bedrock_fluids");
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return getMaxHeight();
    }

    private static int getMaxHeight() {
        var level = Minecraft.getInstance().level;
        if (level == null) return HEIGHT;
        return Math.max(HEIGHT, level.registryAccess().registryOrThrow(GTRegistries.Keys.BEDROCK_FLUID)
                .stream()
                .mapToInt(OreVeinRecipeWidget::getBedrockFluidHeight)
                .max()
                .orElse(HEIGHT));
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
