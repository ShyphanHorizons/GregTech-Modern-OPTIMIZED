package com.gregtechceu.gtceu.integration.recipeviewer.widgets;

import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.gui.widget.SlotWidget;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;

import com.lowdragmc.lowdraglib.gui.texture.ResourceTexture;
import com.lowdragmc.lowdraglib.gui.widget.ImageWidget;
import com.lowdragmc.lowdraglib.jei.IngredientIO;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

import java.util.List;

public class OreProcessingRecipeWidget extends WidgetGroup {

    private static final int WIDTH = 176;
    private static final int HEIGHT = 166;

    // These coordinates are the original GTCEu ore-processing flowchart positions.
    private static final int[][] ITEM_INPUTS = {
            { 3, 3 }, { 23, 3 }, { 3, 24 }, { 23, 71 }, { 50, 80 }, { 24, 25 }, { 97, 71 }, { 70, 80 },
            { 114, 48 }, { 133, 71 }, { 3, 123 }, { 41, 145 }, { 102, 145 }, { 24, 48 }, { 155, 71 }, { 101, 25 }
    };
    private static final int[][] ITEM_OUTPUTS = {
            { 46, 3 }, { 3, 47 }, { 3, 65 }, { 23, 92 }, { 23, 110 }, { 50, 101 }, { 50, 119 }, { 64, 25 },
            { 82, 25 }, { 97, 92 }, { 97, 110 }, { 70, 101 }, { 70, 119 }, { 137, 47 }, { 155, 47 }, { 133, 92 },
            { 133, 110 }, { 3, 105 }, { 3, 145 }, { 23, 145 }, { 63, 145 }, { 84, 145 }, { 124, 145 }, { 64, 48 },
            { 82, 48 }, { 155, 92 }, { 155, 110 }, { 155, 128 }, { 119, 3 }, { 137, 3 }, { 155, 3 }, { 119, 21 },
            { 137, 21 }, { 155, 21 }
    };
    private static final int[][] FLUID_INPUTS = { { 42, 25 }, { 42, 48 } };

    private static final ResourceTexture BASE = new ResourceTexture("gtceu:textures/gui/arrows/oreby-base.png");
    private static final ResourceTexture SMELT = new ResourceTexture("gtceu:textures/gui/arrows/oreby-smelt.png");
    private static final ResourceTexture CHEM = new ResourceTexture("gtceu:textures/gui/arrows/oreby-chem.png");
    private static final ResourceTexture SEPARATOR = new ResourceTexture("gtceu:textures/gui/arrows/oreby-sep.png");
    private static final ResourceTexture SIFTER = new ResourceTexture("gtceu:textures/gui/arrows/oreby-sift.png");

    public OreProcessingRecipeWidget(Material material) {
        this(new GTOreByProduct(material));
    }

    private OreProcessingRecipeWidget(GTOreByProduct recipe) {
        super(0, 0, WIDTH, HEIGHT);
        addWidget(new ImageWidget(0, 0, WIDTH, HEIGHT, BASE));
        if (recipe.hasDirectSmelt()) addWidget(new ImageWidget(0, 0, WIDTH, HEIGHT, SMELT));
        if (recipe.hasChemBath()) addWidget(new ImageWidget(0, 0, WIDTH, HEIGHT, CHEM));
        if (recipe.hasSeparator()) addWidget(new ImageWidget(0, 0, WIDTH, HEIGHT, SEPARATOR));
        if (recipe.hasSifter()) addWidget(new ImageWidget(0, 0, WIDTH, HEIGHT, SIFTER));

        List<com.gregtechceu.gtceu.integration.recipeviewer.entry.item.ItemEntryList> inputs = recipe.getItemInputs();
        for (int i = 0; i < ITEM_INPUTS.length && i < inputs.size(); i++) {
            var entry = inputs.get(i);
            if (entry == null || entry.isEmpty() || entry.getStacks().isEmpty()) continue;
            ItemStack stack = entry.getStacks().getFirst();
            if (!stack.isEmpty()) addItem(ITEM_INPUTS[i], entry.getStacks(), stack.getHoverName(), IngredientIO.INPUT);
        }

        List<ItemStack> outputs = recipe.getItemOutputs();
        for (int i = 0; i < ITEM_OUTPUTS.length && i < outputs.size(); i++) {
            ItemStack stack = outputs.get(i);
            if (stack == null || stack.isEmpty()) continue;
            Content chance = recipe.getChance(i + inputs.size());
            Component tooltip = stack.getHoverName();
            if (chance != null && chance.maxChance() > 0) {
                float percent = 100.0f * chance.chance() / chance.maxChance();
                tooltip = Component
                        .literal(stack.getHoverName().getString() + " (" + String.format(java.util.Locale.ROOT, "%.2f%%", percent) + ")");
            }
            addItem(ITEM_OUTPUTS[i], List.of(stack), tooltip, IngredientIO.OUTPUT);
        }

        List<com.gregtechceu.gtceu.integration.recipeviewer.entry.fluid.FluidEntryList> fluids = recipe.getFluidInputs();
        for (int i = 0; i < FLUID_INPUTS.length && i < fluids.size(); i++) {
            var entry = fluids.get(i);
            if (entry == null || entry.isEmpty() || entry.getStacks().isEmpty()) continue;
            var stack = entry.getStacks().getFirst();
            if (!stack.isEmpty()) {
                addWidget(new com.gregtechceu.gtceu.api.gui.widget.TankWidget(null, 0,
                        FLUID_INPUTS[i][0], FLUID_INPUTS[i][1], false, false)
                        .setRecipeViewerFluids(entry.getStacks().toArray(
                                net.neoforged.neoforge.fluids.FluidStack[]::new))
                        .setIngredientIO(com.lowdragmc.lowdraglib.jei.IngredientIO.INPUT));
            }
        }
    }

    private void addItem(int[] position, List<ItemStack> alternatives, Component tooltip, IngredientIO role) {
        List<ItemStack> visible = alternatives.stream()
                .filter(stack -> stack != null && !stack.isEmpty())
                .map(ItemStack::copy)
                .toList();
        if (visible.isEmpty()) return;

        ItemStackHandler handler = new ItemStackHandler(1);
        handler.setStackInSlot(0, visible.getFirst());
        SlotWidget slot = new SlotWidget(handler, 0, position[0], position[1], false, false)
                .setIngredientIO(role)
                .setRecipeViewerIngredients(visible)
                .setHoverTooltips(tooltip);
        addWidget(slot);
    }
}
