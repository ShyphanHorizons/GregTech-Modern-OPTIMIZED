package com.gregtechceu.gtceu.common.data;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.registry.registrate.entry.GTRecipeTypeEntry;
import com.gregtechceu.gtceu.common.recipe.gui.GTRecipeUIModifiers;

import static com.gregtechceu.gtceu.common.data.GTRecipeTypes.MULTIBLOCK;
import static com.gregtechceu.gtceu.common.registry.GTRegistration.REGISTRATE;

public class GCYMRecipeTypes {

    //////////////////////////////////////
    // ******* Multiblock *******//
    //////////////////////////////////////
    public final static GTRecipeTypeEntry ALLOY_BLAST_RECIPES = REGISTRATE.recipeType("alloy_blast_smelter", MULTIBLOCK)
            .setMaxIOSize(9, 0, 3, 1)
            .setEUIO(IO.IN)
            .UI(builder -> builder
                    .setItemSlotsOverlay(IO.IN, 0, 8, GuiTextures.FURNACE_OVERLAY_1)
                    .setFluidSlotsOverlay(IO.IN, 0, 2, GuiTextures.FURNACE_OVERLAY_2)
                    .setFluidSlotOverlay(IO.OUT, 0, GuiTextures.FURNACE_OVERLAY_2)
                    .setProgressBar(GuiTextures.PROGRESS_BAR_ARROW)
                    .addRecipeUIModifier(GTRecipeUIModifiers.TEMP_COIL_INFO))
            .setSound(GTSoundEntries.ARC)
            .register();

    public static void init() {}
}
