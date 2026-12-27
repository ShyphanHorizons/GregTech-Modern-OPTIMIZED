package com.gregtechceu.gtceu.api.machine.multiblock;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.capability.IEnergyContainer;
import com.gregtechceu.gtceu.api.capability.recipe.EURecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeHandler;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.fancy.ConfiguratorPanel;
import com.gregtechceu.gtceu.api.gui.fancy.FancyMachineUIWidget;
import com.gregtechceu.gtceu.api.gui.fancy.IFancyConfiguratorButton;
import com.gregtechceu.gtceu.api.gui.fancy.IFancyUIProvider;
import com.gregtechceu.gtceu.api.gui.fancy.IFancyTooltip;
import com.gregtechceu.gtceu.api.gui.fancy.TooltipsPanel;
import com.gregtechceu.gtceu.api.machine.feature.IOverclockMachine;
import com.gregtechceu.gtceu.api.machine.feature.ITieredMachine;
import com.gregtechceu.gtceu.api.machine.feature.IVoidable;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IDisplayUIMachine;
import com.gregtechceu.gtceu.api.machine.trait.recipe.RecipeLogic;
import com.gregtechceu.gtceu.api.misc.EnergyContainerList;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;
import com.gregtechceu.gtceu.api.recipe.modifier.RecipeModifierList;
import com.gregtechceu.gtceu.api.sync_system.annotations.SaveField;
import com.gregtechceu.gtceu.common.data.GTRecipeModifiers;
import com.gregtechceu.gtceu.utils.GTUtil;
import com.gregtechceu.gtceu.utils.lang.FormattingUtil;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.widget.ComponentPanelWidget;
import com.lowdragmc.lowdraglib.gui.widget.DraggableScrollableWidgetGroup;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class WorkableElectricMultiblockMachine extends WorkableMultiblockMachine
                                               implements IDisplayUIMachine, ITieredMachine, IOverclockMachine, IVoidable {

    // runtime
    protected @Nullable EnergyContainerList energyContainer;
    @Getter
    protected int tier;
    @SaveField
    @Getter
    protected boolean batchEnabled;

    public WorkableElectricMultiblockMachine(BlockEntityCreationInfo info, RecipeLogic recipeLogic) {
        super(info, recipeLogic);
    }

    public WorkableElectricMultiblockMachine(BlockEntityCreationInfo info) {
        super(info);
    }

    //////////////////////////////////////
    // *** Multiblock Lifecycle ***//
    //////////////////////////////////////
    @Override
    public void invalidateStructure(String name) {
        super.invalidateStructure(name);
        this.energyContainer = null;
        this.tier = 0;
    }

    @Override
    public void formStructure(@NotNull String substructureName) {
        super.formStructure(substructureName);
        this.energyContainer = getEnergyContainer();
        this.tier = GTUtil.getFloorTierByVoltage(getMaxVoltage());
    }

    @Override
    public void onPartUnload() {
        super.onPartUnload();
        this.energyContainer = null;
        this.tier = 0;
    }

    @Override
    public void setBatchEnabled(boolean batch) {
        this.batchEnabled = batch;
    }

    //////////////////////////////////////
    // ********** GUI ***********//
    //////////////////////////////////////

    @Override
    public void addDisplayText(List<Component> textList) {
        if (!isFormed()) {
            Component tooltip = Component.translatable("gtceu.multiblock.invalid_structure.tooltip")
                    .withStyle(ChatFormatting.GRAY);
            textList.add(Component.translatable("gtceu.multiblock.invalid_structure")
                    .withStyle(style -> style.withColor(ChatFormatting.RED)
                            .withHoverEvent(new net.minecraft.network.chat.HoverEvent(
                                    net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, tooltip))));
        } else {
            textList.add(Component.translatable("gui.gtceu.recipe.status",
                    Component.translatable("gui.gtceu.recipe.status." +
                            getRecipeLogic().getStatus().getSerializedName())));
            textList.add(Component.translatable("gtceu.multiblock.max_recipe_tier",
                    Component.literal(GTValues.VNF[Math.max(GTValues.ULV, Math.min(GTValues.MAX, getTier()))])));
            long maximumVoltage = getMaxVoltage();
            if (maximumVoltage > 0) {
                int voltageTier = GTUtil.getFloorTierByVoltage(maximumVoltage);
                textList.add(Component.translatable("gtceu.multiblock.max_energy_per_tick",
                        FormattingUtil.formatNumbers(maximumVoltage),
                        Component.literal(GTValues.VNF[voltageTier])).withStyle(ChatFormatting.GRAY));
            }

            GTRecipe recipe = getRecipeLogic().getLastRecipe();
            if (recipe != null) {
                int maximum = Math.max(0, getMaxProgress());
                int progress = Math.max(0, Math.min(getProgress(), maximum));
                textList.add(Component.translatable("gui.gtceu.recipe.processing_time",
                        String.format(java.util.Locale.ROOT, "%.2f", progress / 20.0),
                        String.format(java.util.Locale.ROOT, "%.2f", maximum / 20.0),
                        String.format(java.util.Locale.ROOT, "%.2f", recipe.duration / 20.0)));

                var eut = RecipeHelper.getRealEUtWithIO(recipe);
                if (eut != null && !eut.isEmpty()) {
                    int requiredTier = GTUtil.getTierByVoltage(eut.voltage());
                    textList.add(Component.translatable(eut.isInput() ? "gui.gtceu.recipe.eu" :
                            "gui.gtceu.recipe.eu_inverted", eut.amperage(), GTValues.VN[requiredTier]));
                    textList.add(Component.translatable("gui.gtceu.recipe.required_tier",
                            GTValues.VNF[requiredTier]));
                }
            }
        }
        IDisplayUIMachine.super.addDisplayText(textList);
    }

    @Override
    public Widget createUIWidget() {
        WidgetGroup group = new WidgetGroup(0, 0, 190, 129);
        DraggableScrollableWidgetGroup screen = new DraggableScrollableWidgetGroup(4, 4, 182, 121)
                .setBackground(getScreenTexture());
        screen.addWidget(new com.lowdragmc.lowdraglib.gui.widget.LabelWidget(4, 5,
                self().getBlockState().getBlock().getDescriptionId()));
        screen.addWidget(new ComponentPanelWidget(4, 17, this::addDisplayText)
                .textSupplier(getLevel() != null && getLevel().isClientSide ? null : this::addDisplayText)
                .setMaxWidthLimit(200)
                .clickHandler(this::handleDisplayClick));
        for (Widget additionalWidget : getDefinition().getAdditionalDisplay().getAdditionalWidgets(this)) {
            if (additionalWidget != null) screen.addWidget(additionalWidget);
        }
        group.addWidget(screen);
        group.setBackground(GuiTextures.BACKGROUND_INVERSE);
        return group;
    }

    @Override
    public ModularUI createUI(Player player) {
        return new ModularUI(198, 208, this, player).widget(new FancyMachineUIWidget(this, 198, 208));
    }

    @Override
    public List<IFancyUIProvider> getSubTabs() {
        return getParts().stream().filter(Objects::nonNull).filter(IFancyUIProvider.class::isInstance)
                .map(IFancyUIProvider.class::cast).toList();
    }

    @Override
    public void attachConfigurators(ConfiguratorPanel panel) {
        if (getDefinition().getRecipeModifier() instanceof RecipeModifierList list &&
                Arrays.stream(list.getModifiers()).anyMatch(modifier -> modifier == GTRecipeModifiers.BATCH_MODE)) {
            panel.attachConfigurators(new IFancyConfiguratorButton.Toggle(
                    GuiTextures.BUTTON_BATCH.getSubTexture(0, 0, 1, 0.5),
                    GuiTextures.BUTTON_BATCH.getSubTexture(0, 0.5, 1, 0.5),
                    this::isBatchEnabled,
                    (clickData, pressed) -> setBatchEnabled(pressed))
                    .setTooltipsSupplier(pressed -> List.of(
                            Component.translatable("gtceu.machine.batch_" + (pressed ? "enabled" : "disabled")))));
        }
        super.attachConfigurators(panel);
    }

    @Override
    public void attachTooltips(TooltipsPanel panel) {
        for (var part : getParts()) {
            part.getTraitHolder().getAllTraits().stream().filter(IFancyTooltip.class::isInstance)
                    .map(IFancyTooltip.class::cast).forEach(panel::attachTooltips);
        }
    }

    //////////////////////////////////////
    // ******** OVERCLOCK *********//
    //////////////////////////////////////
    @Override
    public int getOverclockTier() {
        return getTier();
    }

    @Override
    public int getMaxOverclockTier() {
        return getTier();
    }

    @Override
    public int getMinOverclockTier() {
        return getTier();
    }

    @Override
    public void setOverclockTier(int tier) {}

    @Override
    public long getOverclockVoltage() {
        if (this.energyContainer == null) {
            this.energyContainer = getEnergyContainer();
        }
        long voltage;
        long amperage;
        if (energyContainer.getInputVoltage() > energyContainer.getOutputVoltage()) {
            voltage = energyContainer.getInputVoltage();
            amperage = energyContainer.getInputAmperage();
        } else {
            voltage = energyContainer.getOutputVoltage();
            amperage = energyContainer.getOutputAmperage();
        }

        if (amperage == 1) {
            // amperage is 1 when the energy is not exactly on a tier
            // the voltage for recipe search is always on tier, so take the closest lower tier
            return GTValues.VEX[GTUtil.getFloorTierByVoltage(voltage)];
        } else {
            // amperage != 1 means the voltage is exactly on a tier
            // ignore amperage, since only the voltage is relevant for recipe search
            // amps are never > 3 in an EnergyContainerList
            return voltage;
        }
    }

    //////////////////////////////////////
    // ****** RECIPE LOGIC *******//
    //////////////////////////////////////

    public EnergyContainerList getEnergyContainer() {
        List<IEnergyContainer> containers = new ArrayList<>();
        var handlers = getCapabilitiesFlat(IO.IN, EURecipeCapability.CAP);
        if (handlers.isEmpty()) handlers = getCapabilitiesFlat(IO.OUT, EURecipeCapability.CAP);
        for (IRecipeHandler<?> handler : handlers) {
            if (handler instanceof IEnergyContainer container) {
                containers.add(container);
            }
        }
        return new EnergyContainerList(containers);
    }

    @Override
    public long getMaxVoltage() {
        if (this.energyContainer == null) {
            this.energyContainer = getEnergyContainer();
        }
        if (this.isGenerator()) {
            // Generators
            long voltage = energyContainer.getOutputVoltage();
            long amperage = energyContainer.getOutputAmperage();
            if (amperage == 1) {
                // Amperage is 1 when the energy is not exactly on a tier.
                // The voltage for recipe search is always on tier, so take the closest lower tier.
                // List check is done because single hatches will always be a "clean voltage," no need
                // for any additional checks.
                return GTValues.VEX[GTUtil.getFloorTierByVoltage(voltage)];
            } else {
                return voltage;
            }
        } else {
            // Machines
            long highestVoltage = energyContainer.getHighestInputVoltage();
            if (energyContainer.getNumHighestInputContainers() > 1) {
                // allow tier + 1 if there are multiple hatches present at the highest tier
                int tier = GTUtil.getTierByVoltage(highestVoltage);
                return GTValues.V[Math.min(tier + 1, GTValues.MAX)];
            } else {
                return highestVoltage;
            }
        }
    }

    @Override
    public long getDisplayRecipeVoltage() {
        long voltage = -1;
        var handlers = getCapabilitiesFlat(IO.IN, EURecipeCapability.CAP);
        if (handlers.isEmpty()) handlers = getCapabilitiesFlat(IO.OUT, EURecipeCapability.CAP);
        for (IRecipeHandler<?> handler : handlers) {
            if (handler instanceof IEnergyContainer container) {
                voltage = Math.max(voltage, Math.max(container.getInputVoltage(), container.getOutputVoltage()));
            }
        }
        return voltage;
    }

    @Override
    public long getDisplayGeneratorPower() {
        if (this.isGenerator()) {
            long power = 0;
            var handlers = getCapabilitiesFlat(IO.OUT, EURecipeCapability.CAP);
            for (IRecipeHandler<?> handler : handlers) {
                if (handler instanceof IEnergyContainer container) {
                    power += container.getOutputVoltage() * container.getOutputAmperage();
                }
            }
            return power;
        }
        return -1;
    }

    public long getDisplayWorkingVoltage() {
        return this.isGenerator() ? getDisplayGeneratorPower() : getDisplayRecipeVoltage();
    }

    public long getRecipeEUt() {
        if (!isActive()) return 0L;
        GTRecipe lastRecipe = recipeLogic.getLastUnrolledRecipe();
        if (lastRecipe == null) return 0L;
        return this.isGenerator() ? lastRecipe.getOutputEUt().getTotalEU() : lastRecipe.getInputEUt().getTotalEU();
    }

    /**
     * Is this multiblock a generator?
     * Used for max voltage calculations.
     */
    public boolean isGenerator() {
        return getDefinition().isGenerator();
    }
}
