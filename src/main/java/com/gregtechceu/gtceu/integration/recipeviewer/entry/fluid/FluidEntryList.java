package com.gregtechceu.gtceu.integration.recipeviewer.entry.fluid;

import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;

public sealed interface FluidEntryList permits FluidStackList, FluidTagList {

    List<FluidStack> getStacks();

    boolean isEmpty();
}
