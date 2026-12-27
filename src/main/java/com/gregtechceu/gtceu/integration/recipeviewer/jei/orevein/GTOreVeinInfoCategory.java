package com.gregtechceu.gtceu.integration.recipeviewer.jei.orevein;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.api.data.worldgen.GTOreDefinition;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.common.data.GTItems;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.integration.recipeviewer.widgets.OreVeinRecipeWidget;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import com.lowdragmc.lowdraglib.jei.ModularUIRecipeCategory;
import com.lowdragmc.lowdraglib.jei.ModularWrapper;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;

import java.util.Arrays;

public class GTOreVeinInfoCategory extends ModularUIRecipeCategory<GTOreDefinition> {

    private static final int WIDTH = OreVeinRecipeWidget.WIDTH;
    private static final int HEIGHT = 180;

    public static final RecipeType<GTOreDefinition> RECIPE_TYPE = new RecipeType<>(
            GTCEu.id("ore_vein_diagram"), GTOreDefinition.class);

    private final IDrawable icon;
    private final IDrawable background;

    public GTOreVeinInfoCategory(IJeiHelpers helpers) {
        super(ore -> new ModularWrapper<>(new OreVeinRecipeWidget(ore)));
        this.icon = helpers.getGuiHelper().createDrawableItemStack(
                ChemicalHelper.get(TagPrefix.rawOre, GTMaterials.Iron));
        this.background = helpers.getGuiHelper().createBlankDrawable(WIDTH, getMaxHeight());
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
        super.setRecipe(builder, ore, focuses);
        Arrays.stream(OreVeinRecipeWidget.getDimensionMarkers(ore.dimensionFilter()))
                .forEach(marker -> builder.addInvisibleIngredients(RecipeIngredientRole.INPUT)
                        .addIngredient(VanillaTypes.ITEM_STACK, marker.getIcon()));
        OreVeinRecipeWidget.getContainedOresAndBlocks(ore).stream()
                .filter(stack -> !stack.isEmpty())
                .forEach(stack -> builder.addInvisibleIngredients(RecipeIngredientRole.OUTPUT)
                        .addIngredient(VanillaTypes.ITEM_STACK, stack));
    }

    @Override
    public RecipeType<GTOreDefinition> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("recipeviewer.gtceu.category.ore_veins");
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
        return Math.max(HEIGHT, level.registryAccess().registryOrThrow(GTRegistries.Keys.ORE_VEIN)
                .stream()
                .filter(GTOreDefinition::canGenerate)
                .mapToInt(OreVeinRecipeWidget::getOreHeight)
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
