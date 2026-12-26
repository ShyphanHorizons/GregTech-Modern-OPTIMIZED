package com.gregtechceu.gtceu.common.machine.electric;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.capability.IControllable;
import com.gregtechceu.gtceu.api.capability.IMiner;
import com.gregtechceu.gtceu.api.machine.WorkableTieredMachine;
import com.gregtechceu.gtceu.api.machine.feature.IDataInfoProvider;
import com.gregtechceu.gtceu.api.machine.feature.IFancyUIMachine;
import com.gregtechceu.gtceu.api.sync_system.annotations.SaveField;
import com.gregtechceu.gtceu.api.sync_system.annotations.SyncToClient;
import com.gregtechceu.gtceu.common.item.behavior.PortableScannerBehavior;
import com.gregtechceu.gtceu.common.machine.trait.AutoOutputTrait;
import com.gregtechceu.gtceu.common.machine.trait.BatterySlotTrait;
import com.gregtechceu.gtceu.common.machine.trait.miner.MinerLogic;
import com.gregtechceu.gtceu.utils.ExtendedUseOnContext;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;

import com.mojang.blaze3d.MethodsReturnNonnullByDefault;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class MinerMachine extends WorkableTieredMachine
                          implements IControllable, IFancyUIMachine, IDataInfoProvider, IMiner {

    private final long energyPerTick;

    @SaveField
    @SyncToClient
    public final AutoOutputTrait autoOutput;

    public MinerMachine(BlockEntityCreationInfo info, int tier, int speed, int maximumRadius, int fortune) {
        super(info, tier, new MinerLogic(fortune, speed, maximumRadius),
                0, (tier + 1) * (tier + 1), 0,
                0, false, ($) -> 0);

        this.energyPerTick = GTValues.V[tier - 1];

        attachPersistentTrait("batterySlot", new BatterySlotTrait(energyContainer));

        this.autoOutput = attachTrait(AutoOutputTrait.ofItems(exportItems));
        autoOutput.setItemOutputDirectionValidator(d -> d != Direction.DOWN);
        getRecipeLogic().resetRecipeLogic();
    }

    @Override
    public MinerLogic getRecipeLogic() {
        return (MinerLogic) super.getRecipeLogic();
    }

    @Override
    public boolean drainInput(boolean simulate) {
        long resultEnergy = energyContainer.getEnergyStored() - energyPerTick;
        if (resultEnergy >= 0L && resultEnergy <= energyContainer.getEnergyCapacity()) {
            if (!simulate)
                energyContainer.removeEnergy(energyPerTick);
            return true;
        }
        return false;
    }

    //////////////////////////////////////
    // ******* Interaction *******//
    //////////////////////////////////////
    @Override
    protected InteractionResult onScrewdriverClick(ExtendedUseOnContext context) {
        if (isRemote()) return InteractionResult.SUCCESS;

        if (!this.isActive()) {
            int currentRadius = getRecipeLogic().getCurrentRadius();
            if (currentRadius == 1)
                getRecipeLogic().setCurrentRadius(getRecipeLogic().getMaximumRadius());
            else if (context.getPlayer().isShiftKeyDown())
                getRecipeLogic().setCurrentRadius(Math.max(1, Math.round(currentRadius / 2.0f)));
            else
                getRecipeLogic().setCurrentRadius(Math.max(1, currentRadius - 1));

            getRecipeLogic().resetArea(true);

            int workingArea = IMiner.getWorkingArea(getRecipeLogic().getCurrentRadius());
            context.getPlayer().sendSystemMessage(
                    Component.translatable("machine.gtceu.miner.working_area", workingArea, workingArea));
        } else {
            context.getPlayer().sendSystemMessage(Component.translatable("gui.gtceu.machine.large_miner.error_radius")
                    .withStyle(ChatFormatting.RED));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public com.lowdragmc.lowdraglib.gui.widget.Widget createUIWidget() {
        int columns = Math.max(1, Math.min(9, (int) Math.ceil(Math.sqrt(exportItems.getSlots()))));
        int rows = (exportItems.getSlots() + columns - 1) / columns;
        int height = Math.max(88, 16 + rows * 18);
        var group = new com.lowdragmc.lowdraglib.gui.widget.WidgetGroup(0, 0, 128 + columns * 18, height);
        group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.LabelWidget(4, 4,
                () -> "Mining radius: " + getRecipeLogic().getCurrentRadius()));
        group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.LabelWidget(4, 24,
                () -> Component.translatable("machine.gtceu.miner.working_area",
                        IMiner.getWorkingArea(getRecipeLogic().getCurrentRadius()),
                        IMiner.getWorkingArea(getRecipeLogic().getCurrentRadius())).getString()));
        group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.LabelWidget(4, 44,
                () -> Objects.requireNonNull(getRecipeLogic().getCustomProgressLine()).getString()));
        group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.LabelWidget(4, 64,
                () -> isWorkingEnabled() ? "Enabled" : "Paused"));
        group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.LabelWidget(4, 78,
                () -> energyContainer.getEnergyStored() + " / " + energyContainer.getEnergyCapacity() + " EU"));
        var battery = getTraitHolder().getTrait(BatterySlotTrait.class);
        if (battery != null) {
            group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.SlotWidget(battery.getStorage(), 0, 100, 4)
                    .setBackground(com.gregtechceu.gtceu.api.gui.GuiTextures.SLOT,
                            com.gregtechceu.gtceu.api.gui.GuiTextures.CHARGER_OVERLAY));
        }
        for (int i = 0; i < exportItems.getSlots(); i++) {
            group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.SlotWidget(exportItems.storage, i,
                    120 + (i % columns) * 18, 8 + (i / columns) * 18)
                    .setBackground(com.gregtechceu.gtceu.api.gui.GuiTextures.SLOT));
        }
        return group;
    }

    @NotNull
    @Override
    public List<Component> getDataInfo(PortableScannerBehavior.DisplayMode mode) {
        if (mode == PortableScannerBehavior.DisplayMode.SHOW_ALL ||
                mode == PortableScannerBehavior.DisplayMode.SHOW_MACHINE_INFO) {
            int workingArea = IMiner.getWorkingArea(getRecipeLogic().getCurrentRadius());
            return Collections.singletonList(
                    Component.translatable("machine.gtceu.miner.working_area", workingArea, workingArea));
        }
        return new ArrayList<>();
    }
}
