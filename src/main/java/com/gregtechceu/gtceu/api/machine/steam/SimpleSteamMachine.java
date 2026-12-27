package com.gregtechceu.gtceu.api.machine.steam;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.property.GTMachineModelProperties;
import com.gregtechceu.gtceu.api.machine.trait.notifiable.NotifiableItemStackHandler;
import com.gregtechceu.gtceu.api.machine.trait.recipe.RecipeHandlerList;
import com.gregtechceu.gtceu.api.machine.trait.recipe.RecipeLogic;
import com.gregtechceu.gtceu.api.multiblock.util.RelativeDirection;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.api.recipe.modifier.RecipeModifier;
import com.gregtechceu.gtceu.api.sync_system.annotations.SaveField;
import com.gregtechceu.gtceu.client.model.machine.MachineRenderState;
import com.gregtechceu.gtceu.common.machine.trait.ExhaustVentMachineTrait;
import com.gregtechceu.gtceu.common.recipe.condition.VentCondition;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;

import lombok.Getter;

import java.util.*;

/**
 * A singleblock steam machine with recipe logic and item IO.
 */
public class SimpleSteamMachine extends SteamWorkableMachine {

    @SaveField
    public final NotifiableItemStackHandler importItems;
    @SaveField
    public final NotifiableItemStackHandler exportItems;

    @Getter
    private final ExhaustVentMachineTrait exhaustVentTrait;

    /**
     * Creates a {@link SimpleSteamMachine}.
     *
     * @param info        {@link BlockEntityCreationInfo}
     * @param recipeLogic The recipe logic to use.
     * @param importSlots The amount of item input slots this machine should have (can be 0).
     * @param exportSlots The amount of item output slots this machine should have (can be 0).
     */
    public SimpleSteamMachine(BlockEntityCreationInfo info, RecipeLogic recipeLogic, boolean isHighPressure,
                              int importSlots, int exportSlots) {
        super(info, isHighPressure, recipeLogic);
        this.importItems = attachTrait(new NotifiableItemStackHandler(importSlots, IO.IN));
        this.exportItems = attachTrait(new NotifiableItemStackHandler(exportSlots, IO.OUT));

        this.exhaustVentTrait = new ExhaustVentMachineTrait();
        attachPersistentTrait("exhaustVent", this.exhaustVentTrait);
        exhaustVentTrait.setVentingDamageAmount(isHighPressure() ? 12F : 6F);
        MachineRenderState renderState = getRenderState();
        if (renderState.hasProperty(GTMachineModelProperties.VENT_DIRECTION)) {
            // outputFacing will always be opposite the front facing on init
            setRenderState(renderState.setValue(GTMachineModelProperties.VENT_DIRECTION, RelativeDirection.BACK));
        }
    }

    /**
     * Creates a {@link SimpleSteamMachine} with item slot counts derived from the machine definition's recipe types.
     *
     * @param info {@link BlockEntityCreationInfo}
     */
    public SimpleSteamMachine(BlockEntityCreationInfo info, boolean isHighPressure) {
        this(info, new RecipeLogic(), isHighPressure,
                definitionOf(info).getInputSize(ItemRecipeCapability.CAP, definitionOf(info).getRecipeTypes()),
                definitionOf(info).getOutputSize(ItemRecipeCapability.CAP, definitionOf(info).getRecipeTypes()));
    }

    @Override
    public void onLoad() {
        super.onLoad();
        exhaustVentTrait.setVentingDirection(Objects.requireNonNull(getOutputFacing()));
        // Simulate an EU machine via a SteamEnergyHandler
        this.addHandlerList(RecipeHandlerList.of(IO.IN, new SteamEnergyRecipeHandler(steamTank, getConversionRate())));
    }

    //////////////////////////////////////
    // ****** Venting Logic ******//
    //////////////////////////////////////

    public void updateModelVentDirection() {
        MachineRenderState renderState = getRenderState();
        if (renderState.hasProperty(GTMachineModelProperties.VENT_DIRECTION)) {
            Direction upwardsDir = getUpwardsFacing();
            // the up facing is already rotated if extended facing is enabled for the machine
            if (getFrontFacing() == Direction.UP && !allowExtendedFacing()) {
                upwardsDir = upwardsDir.getOpposite();
            }
            var relative = RelativeDirection.findRelativeOf(getFrontFacing(), exhaustVentTrait.getVentingDirection(),
                    upwardsDir);
            setRenderState(renderState.setValue(GTMachineModelProperties.VENT_DIRECTION, relative));
        }
    }

    @Override
    public void setOutputFacing(Direction outputFacing) {
        var oldFacing = getOutputFacing();
        super.setOutputFacing(outputFacing);
        if (getOutputFacing() != oldFacing) {
            exhaustVentTrait.setVentingDirection(outputFacing);
            updateModelVentDirection();
        }
    }

    @Override
    public void setFrontFacing(Direction facing) {
        var oldFacing = getFrontFacing();
        super.setFrontFacing(facing);
        if (getFrontFacing() != oldFacing) {
            updateModelVentDirection();
        }
    }

    @Override
    public void setUpwardsFacing(Direction upwardsFacing) {
        var oldFacing = getUpwardsFacing();
        super.setUpwardsFacing(upwardsFacing);
        if (getUpwardsFacing() != oldFacing) {
            updateModelVentDirection();
        }
    }

    public double getConversionRate() {
        return isHighPressure() ? 2.0 : 1.0;
    }

    //////////////////////////////////////
    // ****** Recipe Logic ******//
    //////////////////////////////////////

    /**
     * Recipe Modifier for <b>Simple Steam Machines</b> - can be used as a valid {@link RecipeModifier}
     * <p>
     * Recipe is rejected if tier is greater than LV or if machine cannot vent.<br>
     * Duration is multiplied by {@code 2} if the machine is low pressure
     * </p>
     *
     * @param machine a {@link SimpleSteamMachine}
     * @param recipe  recipe
     * @return A {@link ModifierFunction} for the given Steam Machine
     */
    public static ModifierFunction recipeModifier(MetaMachine machine, GTRecipe recipe) {
        if (!(machine instanceof SimpleSteamMachine steamMachine)) {
            return RecipeModifier.nullWrongType(SimpleSteamMachine.class, machine);
        }
        if (RecipeHelper.getRecipeEUtTier(recipe) > GTValues.LV) {
            return ModifierFunction.cancel(Component.translatable("gui.gtceu.recipe_modifier.insufficient_voltage"));
        }
        if (!steamMachine.exhaustVentTrait.checkVenting()) {
            return ModifierFunction.cancel(Component.translatable("gui.gtceu.machine.steam.venting_blocked"));
        }

        var builder = ModifierFunction.builder().conditions(VentCondition.INSTANCE);
        if (!steamMachine.isHighPressure) builder.durationMultiplier(2);
        return builder.build();
    }

    @Override
    public com.lowdragmc.lowdraglib.gui.modular.ModularUI createUI(
                                                                   net.minecraft.world.entity.player.Player player) {
        var recipeType = getRecipeType();
        var layout = recipeType.getUiLayout();
        int inputWidth = 0;
        int inputHeight = 0;
        int outputWidth = 0;
        int outputHeight = 0;
        int inputSlots = recipeType.getMaxSlots(ItemRecipeCapability.CAP, IO.IN);
        int outputSlots = recipeType.getMaxSlots(ItemRecipeCapability.CAP, IO.OUT);

        for (int i = 0; i < inputSlots; i++) {
            var position = layout.getSlotPosition(IO.IN, ItemRecipeCapability.CAP, i);
            inputWidth = Math.max(inputWidth, position.x + 18);
            inputHeight = Math.max(inputHeight, position.y + 18);
        }
        for (int i = 0; i < outputSlots; i++) {
            var position = layout.getSlotPosition(IO.OUT, ItemRecipeCapability.CAP, i);
            outputWidth = Math.max(outputWidth, position.x + 18);
            outputHeight = Math.max(outputHeight, position.y + 18);
        }

        int sideWidth = Math.max(inputWidth, outputWidth);
        int gridHeight = Math.max(18, Math.max(inputHeight, outputHeight));
        int contentWidth = sideWidth * 2 + 40;
        int width = Math.max(176, contentWidth + 16);
        int gridTop = 18;
        int gridLeft = (width - contentWidth) / 2;
        int inputX = gridLeft + (sideWidth - inputWidth) / 2;
        int outputX = gridLeft + sideWidth + 40 + (sideWidth - outputWidth) / 2;
        int inputY = gridTop + (gridHeight - inputHeight) / 2;
        int outputY = gridTop + (gridHeight - outputHeight) / 2;

        var recipeGroup = new com.lowdragmc.lowdraglib.gui.widget.WidgetGroup(0, 0, width, gridTop + gridHeight + 4);
        for (int i = 0; i < inputSlots && i < importItems.getSlots(); i++) {
            var position = layout.getSlotPosition(IO.IN, ItemRecipeCapability.CAP, i);
            recipeGroup.addWidget(new com.gregtechceu.gtceu.api.gui.widget.SlotWidget(
                    importItems.storage, i, inputX + position.x, inputY + position.y, true, true)
                    .setBackgroundTexture(com.gregtechceu.gtceu.api.gui.GuiTextures.SLOT_STEAM.get(isHighPressure)));
        }
        for (int i = 0; i < outputSlots && i < exportItems.getSlots(); i++) {
            var position = layout.getSlotPosition(IO.OUT, ItemRecipeCapability.CAP, i);
            recipeGroup.addWidget(new com.gregtechceu.gtceu.api.gui.widget.SlotWidget(
                    exportItems.storage, i, outputX + position.x, outputY + position.y, true, false)
                    .setBackgroundTexture(com.gregtechceu.gtceu.api.gui.GuiTextures.SLOT_STEAM.get(isHighPressure)));
        }

        int progressX = gridLeft + sideWidth + 10;
        int progressY = gridTop + gridHeight / 2 - 10;
        recipeGroup.addWidget(new com.lowdragmc.lowdraglib.gui.widget.ProgressWidget(
                recipeLogic::getProgressPercent, progressX, progressY, 20, 20, layout.getProgressBar()));
        recipeGroup.addWidget(new com.gregtechceu.gtceu.api.gui.widget.PredicatedImageWidget(
                progressX + 1, progressY + 1, 18, 18,
                com.gregtechceu.gtceu.api.gui.GuiTextures.INDICATOR_NO_STEAM.get(isHighPressure))
                .setPredicate(recipeLogic::isWaiting));

        int inventoryY = Math.max(84, recipeGroup.getSize().height + 8);
        int uiHeight = Math.max(166, inventoryY + 82);
        return new com.lowdragmc.lowdraglib.gui.modular.ModularUI(width, uiHeight, this, player)
                .background(com.gregtechceu.gtceu.api.gui.GuiTextures.BACKGROUND_STEAM.get(isHighPressure))
                .widget(new com.lowdragmc.lowdraglib.gui.widget.LabelWidget(
                        5, 5, getBlockState().getBlock().getDescriptionId()))
                .widget(recipeGroup)
                .widget(com.gregtechceu.gtceu.api.gui.UITemplate.bindPlayerInventory(
                        player.getInventory(), com.gregtechceu.gtceu.api.gui.GuiTextures.SLOT_STEAM.get(isHighPressure),
                        (width - 162) / 2, inventoryY, true));
    }
}
