package com.gregtechceu.gtceu.api.gui.widget;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeCapabilityHolder;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeHandler;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;
import com.gregtechceu.gtceu.api.recipe.gui.GTRecipeTypeUILayout;
import com.gregtechceu.gtceu.common.machine.trait.BatterySlotTrait;
import com.gregtechceu.gtceu.common.machine.trait.ProgrammableCircuitSlotTrait;
import com.gregtechceu.gtceu.utils.GTUtil;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.ProgressWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.gui.widget.custom.PlayerInventoryWidget;
import com.lowdragmc.lowdraglib.utils.Position;

import java.util.List;

/**
 * Builds the 7.0.2-style machine recipe layout from the recipe type's shared slot map.
 *
 * <p>
 * Input and output positions are taken from {@link GTRecipeTypeUILayout}, the same
 * layout metadata used by recipe viewers. This prevents item and fluid widgets from
 * being independently placed on top of each other and keeps the machine UI aligned
 * with the recipe viewer when a recipe type has mixed capabilities.
 * </p>
 */
public final class RecipeMachineUIBuilder {

    private static final int MIN_WIDTH = 176;
    private static final int INVENTORY_TOP_GAP = 22;
    private static final int INFO_TOP_GAP = 7;
    private static final int INFO_LINE_HEIGHT = 10;
    private static final int CONTROL_ROW_GAP = 12;
    private static final int CONTROL_ROW_HEIGHT = 22;
    private static final int BOTTOM_PADDING = 8;

    private RecipeMachineUIBuilder() {}

    public static ModularUI create(IRecipeLogicMachine machine, Player player) {
        WidgetGroup root = createWidget(machine, player);
        return new ModularUI(root.getSize().width, root.getSize().height, machine, player).widget(root);
    }

    /**
     * Creates the recipe-machine page used by the 7.0.2 fancy machine UI.
     * Player inventory is supplied by FancyMachineUIWidget in that path.
     */
    public static WidgetGroup createWidget(IRecipeLogicMachine machine) {
        return createWidget(machine, null);
    }

    private static WidgetGroup createWidget(IRecipeLogicMachine machine, Player player) {
        GTRecipeType recipeType = machine.getRecipeType();
        GTRecipeTypeUILayout layout = recipeType.getUiLayout();

        GridSize inputSize = gridSize(layout, recipeType, IO.IN);
        GridSize outputSize = gridSize(layout, recipeType, IO.OUT);
        int sideWidth = Math.max(inputSize.width(), outputSize.width());
        int gridHeight = Math.max(inputSize.height(), outputSize.height());
        int contentWidth = sideWidth * 2 + 40;
        int width = Math.max(MIN_WIDTH, contentWidth + 16);

        int gridTop = 18;
        int gridLeft = (width - contentWidth) / 2;
        int inputX = gridLeft + (sideWidth - inputSize.width()) / 2;
        int outputX = gridLeft + sideWidth + 40 + (sideWidth - outputSize.width()) / 2;
        int gridY = gridTop + (gridHeight - inputSize.height()) / 2;

        int infoTop = gridTop + gridHeight + INFO_TOP_GAP;
        int controlsTop = infoTop + INFO_LINE_HEIGHT * 3 + CONTROL_ROW_GAP;
        int inventoryTop = controlsTop + CONTROL_ROW_HEIGHT + INVENTORY_TOP_GAP;
        int height = player == null ? Math.max(100, controlsTop + CONTROL_ROW_HEIGHT + BOTTOM_PADDING) :
                Math.max(166, inventoryTop + 72 + BOTTOM_PADDING);

        WidgetGroup root = new WidgetGroup(0, 0, width, height);
        root.setBackground(GuiTextures.BACKGROUND);
        root.addWidget(new LabelWidget(8, 5,
                () -> machine.self().getDefinition().asStack().getHoverName().getString()));

        addItemSlots(root, machine, recipeType, IO.IN, layout, inputX, gridY);
        addFluidSlots(root, machine, recipeType, IO.IN, layout, inputX, gridY);
        addItemSlots(root, machine, recipeType, IO.OUT, layout, outputX, gridTop + (gridHeight - outputSize.height()) / 2);
        addFluidSlots(root, machine, recipeType, IO.OUT, layout, outputX, gridTop + (gridHeight - outputSize.height()) / 2);

        int progressX = gridLeft + sideWidth + 10;
        int progressY = gridTop + gridHeight / 2 - 10;
        root.addWidget(new ProgressWidget(
                () -> machine.getMaxProgress() <= 0 ? 0.0 :
                        Math.min(1.0, (double) machine.getProgress() / machine.getMaxProgress()),
                progressX, progressY, 20, 20, layout.getProgressBar()));

        root.addWidget(new LabelWidget(8, infoTop,
                () -> Component.translatable("gui.gtceu.recipe.status",
                        Component.translatable("gui.gtceu.recipe.status." +
                                machine.getRecipeLogic().getStatus().getSerializedName()).getString())
                        .getString()));
        root.addWidget(new LabelWidget(8, infoTop + INFO_LINE_HEIGHT,
                () -> recipeInfo(machine)));
        root.addWidget(new LabelWidget(8, infoTop + INFO_LINE_HEIGHT * 2,
                () -> voltageInfo(machine)));

        addMachineControls(root, machine, width, controlsTop);

        if (player != null) {
            PlayerInventoryWidget inventory = new PlayerInventoryWidget();
            inventory.setPlayer(player);
            inventory.setSelfPosition(new Position(2, inventoryTop));
            root.addWidget(inventory);
        }
        return root;
    }

    /**
     * Adds the compact IO rows used by the electric multiblock overview page.
     * Item and fluid rows are deliberately separated vertically so they cannot
     * overlap even when both capability types are present.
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

    private static void addMachineControls(WidgetGroup root, IRecipeLogicMachine machine,
                                           int width, int y) {
        var traitHolder = machine.self().getTraitHolder();
        BatterySlotTrait battery = traitHolder.getTrait(BatterySlotTrait.class);
        ProgrammableCircuitSlotTrait circuit = traitHolder.getTrait(ProgrammableCircuitSlotTrait.class);
        int controlCount = (battery == null ? 0 : 1) +
                (circuit == null || !circuit.isEnabled() ? 0 : 1);
        if (controlCount == 0) return;

        int startX = (width - controlCount * 22 + 4) / 2;
        if (battery != null) {
            root.addWidget(new SlotWidget(battery.getStorage(), 0, startX, y, true, true)
                    .setBackgroundTexture(new com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup(
                            GuiTextures.SLOT, GuiTextures.CHARGER_OVERLAY)));
            startX += 22;
        }
        if (circuit != null && circuit.isEnabled()) {
            GhostCircuitSlotWidget circuitWidget = new GhostCircuitSlotWidget();
            circuitWidget.setCircuitInventory(circuit.storage);
            circuitWidget.setSelfPosition(startX, y);
            circuitWidget.setBackgroundTexture(new com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup(
                    GuiTextures.SLOT, GuiTextures.INT_CIRCUIT_OVERLAY));
            root.addWidget(circuitWidget);
        }
    }

    private static String recipeInfo(IRecipeLogicMachine machine) {
        GTRecipe recipe = machine.getRecipeLogic().getLastRecipe();
        if (recipe == null) return Component.translatable("gui.gtceu.recipe.no_recipe").getString();
        int maximum = Math.max(0, machine.getMaxProgress());
        int progress = Math.max(0, Math.min(machine.getProgress(), maximum));
        return Component.translatable("gui.gtceu.recipe.processing_time",
                String.format(java.util.Locale.ROOT, "%.2f", progress / 20.0),
                String.format(java.util.Locale.ROOT, "%.2f", maximum / 20.0),
                String.format(java.util.Locale.ROOT, "%.2f", recipe.duration / 20.0)).getString();
    }

    private static String voltageInfo(IRecipeLogicMachine machine) {
        GTRecipe recipe = machine.getRecipeLogic().getLastRecipe();
        long machineVoltage = machine.getDisplayRecipeVoltage();
        if (recipe == null) {
            if (machineVoltage <= 0) return "";
            int machineTier = GTUtil.getTierByVoltage(machineVoltage);
            return Component.translatable("gui.gtceu.recipe.machine_tier", GTValues.VNF[machineTier],
                    machineVoltage).getString();
        }
        var eut = RecipeHelper.getRealEUtWithIO(recipe);
        if (eut == null) {
            if (machineVoltage <= 0) return "";
            int machineTier = GTUtil.getTierByVoltage(machineVoltage);
            return Component.translatable("gui.gtceu.recipe.machine_tier", GTValues.VNF[machineTier],
                    machineVoltage).getString();
        }
        int requiredTier = GTUtil.getTierByVoltage(eut.voltage());
        String energy = Component.translatable(eut.isInput() ? "gui.gtceu.recipe.eu" :
                "gui.gtceu.recipe.eu_inverted", eut.amperage(), GTValues.VNF[requiredTier]).getString();
        String required = Component.translatable("gui.gtceu.recipe.required_tier",
                GTValues.VNF[requiredTier]).getString();
        String machineLimit = machineVoltage > 0 ? Component.translatable("gui.gtceu.recipe.machine_limit",
                machineVoltage).getString() : "";
        return energy + " | " + required + (machineLimit.isEmpty() ? "" : " | " + machineLimit);
    }

    private static GridSize gridSize(GTRecipeTypeUILayout layout, GTRecipeType recipeType, IO io) {
        int maxX = 0;
        int maxY = 0;
        for (int i = 0; i < recipeType.getMaxSlots(ItemRecipeCapability.CAP, io); i++) {
            Position position = layout.getSlotPosition(io, ItemRecipeCapability.CAP, i);
            maxX = Math.max(maxX, position.x + 18);
            maxY = Math.max(maxY, position.y + 18);
        }
        for (int i = 0; i < recipeType.getMaxSlots(FluidRecipeCapability.CAP, io); i++) {
            Position position = layout.getSlotPosition(io, FluidRecipeCapability.CAP, i);
            maxX = Math.max(maxX, position.x + 18);
            maxY = Math.max(maxY, position.y + 18);
        }
        return new GridSize(Math.max(0, maxX), Math.max(0, maxY));
    }

    private static void addItemSlots(WidgetGroup root, IRecipeCapabilityHolder holder, GTRecipeType recipeType,
                                     IO io, GTRecipeTypeUILayout layout, int offsetX, int offsetY) {
        List<IRecipeHandler<?>> handlers = holder.getCapabilitiesFlat(io, ItemRecipeCapability.CAP);
        int index = 0;
        int maximum = recipeType.getMaxSlots(ItemRecipeCapability.CAP, io);
        for (IRecipeHandler<?> recipeHandler : handlers) {
            if (!(recipeHandler instanceof IItemHandlerModifiable itemHandler)) continue;
            for (int slot = 0; slot < itemHandler.getSlots() && index < maximum; slot++) {
                Position position = layout.getSlotPosition(io, ItemRecipeCapability.CAP, index++);
                root.addWidget(new SlotWidget(itemHandler, slot,
                        offsetX + position.x, offsetY + position.y, true, io == IO.IN));
            }
            if (index >= maximum) break;
        }
    }

    private static void addFluidSlots(WidgetGroup root, IRecipeCapabilityHolder holder, GTRecipeType recipeType,
                                      IO io, GTRecipeTypeUILayout layout, int offsetX, int offsetY) {
        List<IRecipeHandler<?>> handlers = holder.getCapabilitiesFlat(io, FluidRecipeCapability.CAP);
        int index = 0;
        int maximum = recipeType.getMaxSlots(FluidRecipeCapability.CAP, io);
        for (IRecipeHandler<?> recipeHandler : handlers) {
            if (!(recipeHandler instanceof IFluidHandler fluidHandler)) continue;
            for (int tank = 0; tank < fluidHandler.getTanks() && index < maximum; tank++) {
                Position position = layout.getSlotPosition(io, FluidRecipeCapability.CAP, index++);
                root.addWidget(new TankWidget(fluidHandler, tank,
                        offsetX + position.x, offsetY + position.y, io == IO.IN, io == IO.OUT));
            }
            if (index >= maximum) break;
        }
    }

    private record GridSize(int width, int height) {}
}
