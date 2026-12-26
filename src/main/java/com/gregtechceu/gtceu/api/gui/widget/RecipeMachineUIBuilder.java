package com.gregtechceu.gtceu.api.gui.widget;

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeCapabilityHolder;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeHandler;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.gui.widget.custom.PlayerInventoryWidget;
import com.lowdragmc.lowdraglib.utils.Position;

import java.util.List;

/**
 * Builds the standard interactive recipe-machine UI from the machine's live capability handlers.
 * The widgets operate on the actual machine traits; they do not create client-side shadow inventories.
 */
public final class RecipeMachineUIBuilder {

    private static final int WIDTH = 176;
    private static final int HEIGHT = 166;
    private static final int MAX_VISIBLE_SLOTS_PER_IO = 6;

    private RecipeMachineUIBuilder() {}

    public static ModularUI create(IRecipeLogicMachine machine, Player player) {
        WidgetGroup root = new WidgetGroup(0, 0, WIDTH, HEIGHT);
        root.setBackground(GuiTextures.BACKGROUND);
        root.addWidget(new LabelWidget(8, 5,
                () -> machine.self().getDefinition().asStack().getHoverName().getString()));

        addItemSlots(root, machine, IO.IN, 8, true, true);
        addFluidSlots(root, machine, IO.IN, 66, true);
        addItemSlots(root, machine, IO.OUT, 122, true, false);
        addFluidSlots(root, machine, IO.OUT, 66, false);

        root.addWidget(new LabelWidget(8, 66, () -> "Recipe: " +
                machine.getRecipeLogic().getStatus().name()));
        root.addWidget(new LabelWidget(8, 76, () -> "Progress: " +
                machine.getProgress() + "/" + machine.getMaxProgress()));

        PlayerInventoryWidget inventory = new PlayerInventoryWidget();
        inventory.setPlayer(player);
        inventory.setSelfPosition(new Position(2, 84));
        root.addWidget(inventory);
        return new ModularUI(WIDTH, HEIGHT, machine, player).widget(root);
    }

    /**
     * Adds compact, interactive IO controls to the electric multiblock's main page.
     * The controller exposes the aggregated handlers of its formed parts.
     */
    public static void addMultiblockIO(WidgetGroup root, IRecipeLogicMachine machine) {
        addCompactItemSlots(root, machine, IO.IN, 4, 76);
        addCompactItemSlots(root, machine, IO.OUT, 58, 76);
        addCompactFluidSlots(root, machine, IO.IN, 4, 50);
        addCompactFluidSlots(root, machine, IO.OUT, 58, 50);
    }

    private static void addCompactItemSlots(WidgetGroup root, IRecipeCapabilityHolder holder,
                                            IO io, int startX, int y) {
        List<IRecipeHandler<?>> handlers = holder.getCapabilitiesFlat(io, ItemRecipeCapability.CAP);
        int visible = 0;
        for (IRecipeHandler<?> recipeHandler : handlers) {
            if (!(recipeHandler instanceof IItemHandlerModifiable itemHandler)) continue;
            for (int slot = 0; slot < itemHandler.getSlots() && visible < 3; slot++) {
                root.addWidget(new SlotWidget(itemHandler, slot, startX + visible * 18, y,
                        true, io == IO.IN));
                visible++;
            }
            if (visible >= 3) break;
        }
    }

    private static void addCompactFluidSlots(WidgetGroup root, IRecipeCapabilityHolder holder,
                                             IO io, int startX, int y) {
        List<IRecipeHandler<?>> handlers = holder.getCapabilitiesFlat(io, FluidRecipeCapability.CAP);
        int visible = 0;
        for (IRecipeHandler<?> recipeHandler : handlers) {
            if (!(recipeHandler instanceof IFluidHandler fluidHandler)) continue;
            for (int tank = 0; tank < fluidHandler.getTanks() && visible < 3; tank++) {
                root.addWidget(new TankWidget(fluidHandler, tank, startX + visible * 18, y,
                        io == IO.IN, io == IO.OUT));
                visible++;
            }
            if (visible >= 3) break;
        }
    }

    private static void addItemSlots(WidgetGroup root, IRecipeCapabilityHolder holder, IO io,
                                     int startX, boolean canTake, boolean canPut) {
        List<IRecipeHandler<?>> handlers = holder.getCapabilitiesFlat(io, ItemRecipeCapability.CAP);
        int visible = 0;
        for (IRecipeHandler<?> recipeHandler : handlers) {
            if (!(recipeHandler instanceof IItemHandlerModifiable itemHandler)) continue;
            for (int slot = 0; slot < itemHandler.getSlots() && visible < MAX_VISIBLE_SLOTS_PER_IO; slot++) {
                int x = startX + (visible % 3) * 18;
                int y = 25 + (visible / 3) * 20;
                root.addWidget(new SlotWidget(itemHandler, slot, x, y, canTake, canPut));
                visible++;
            }
            if (visible >= MAX_VISIBLE_SLOTS_PER_IO) break;
        }
    }

    private static void addFluidSlots(WidgetGroup root, IRecipeCapabilityHolder holder, IO io,
                                      int startX, boolean canFill) {
        List<IRecipeHandler<?>> handlers = holder.getCapabilitiesFlat(io, FluidRecipeCapability.CAP);
        int visible = 0;
        for (IRecipeHandler<?> recipeHandler : handlers) {
            if (!(recipeHandler instanceof IFluidHandler fluidHandler)) continue;
            for (int tank = 0; tank < fluidHandler.getTanks() && visible < 3; tank++) {
                int x = startX + visible * 18;
                int y = io == IO.IN ? 25 : 45;
                root.addWidget(new TankWidget(fluidHandler, tank, x, y, canFill, !canFill));
                visible++;
            }
            if (visible >= 3) break;
        }
    }
}
