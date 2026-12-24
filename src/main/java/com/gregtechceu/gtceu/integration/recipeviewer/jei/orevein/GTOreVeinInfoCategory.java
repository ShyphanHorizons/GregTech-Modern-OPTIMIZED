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

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;

import java.util.Arrays;
import java.util.List;

public class GTOreVeinInfoCategory extends GTJeiSimpleCategory<GTOreDefinition> {

    private static final int COLUMNS = 8;
    private static final int SLOT_SIZE = 18;
    private static final int OUTPUT_TOP = 28;

    public static final RecipeType<GTOreDefinition> RECIPE_TYPE = new RecipeType<>(
            GTCEu.id("ore_vein_diagram"), GTOreDefinition.class);

    public GTOreVeinInfoCategory(IJeiHelpers helpers) {
        super(helpers, RECIPE_TYPE, Component.translatable("recipeviewer.gtceu.category.ore_veins"),
                ChemicalHelper.get(TagPrefix.rawOre, GTMaterials.Iron), 180, 360);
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
        // Dimension markers are real visible icon slots, not hidden focus-only
        // ingredients. This restores the dimension pictures in both the
        // recipe display and JEI's ingredient focus/navigation.
        DimensionMarkerLayout.addVisibleMarkers(builder, ore.dimensionFilter(), 4, 4);

        List<net.minecraft.world.item.ItemStack> outputs = OreVeinRecipeWidget
                .getContainedOresAndBlocks(ore).stream()
                .filter(stack -> !stack.isEmpty())
                .toList();

        for (int index = 0; index < outputs.size(); index++) {
            int x = 4 + (index % COLUMNS) * SLOT_SIZE;
            int y = OUTPUT_TOP + (index / COLUMNS) * SLOT_SIZE;
            builder.addSlot(RecipeIngredientRole.OUTPUT, x, y)
                    .addIngredient(VanillaTypes.ITEM_STACK, outputs.get(index));
        }
    }

    private static final class DimensionMarkerLayout {
        private static void addVisibleMarkers(IRecipeLayoutBuilder builder,
                                              java.util.Set<net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level>> dimensions,
                                              int startX, int startY) {
            Arrays.stream(OreVeinRecipeWidget.getDimensionMarkers(dimensions))
                    .forEachOrdered(marker -> {
                        int index = Arrays.asList(OreVeinRecipeWidget.getDimensionMarkers(dimensions))
                                .indexOf(marker);
                        builder.addSlot(RecipeIngredientRole.INPUT,
                                        startX + (index % COLUMNS) * SLOT_SIZE,
                                        startY + (index / COLUMNS) * SLOT_SIZE)
                                .addIngredient(VanillaTypes.ITEM_STACK, marker.getIcon());
                    });
        }
    }
}
