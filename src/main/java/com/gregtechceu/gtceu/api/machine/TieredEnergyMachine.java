package com.gregtechceu.gtceu.api.machine;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.machine.trait.notifiable.NotifiableEnergyContainer;
import com.gregtechceu.gtceu.api.sync_system.annotations.SaveField;
import com.gregtechceu.gtceu.api.sync_system.annotations.SyncToClient;
import com.gregtechceu.gtceu.common.machine.trait.EnvironmentalExplosionTrait;

import net.minecraft.util.Mth;

import lombok.Getter;

/**
 * A singleblock tiered machine with an energy container.
 */
public class TieredEnergyMachine extends TieredMachine {

    @SaveField
    @SyncToClient
    public final NotifiableEnergyContainer energyContainer;

    @Getter
    protected final EnvironmentalExplosionTrait environmentalExplosionTrait;

    /**
     * Creates a {@link TieredEnergyMachine} using the given energy container.<br>
     *
     *
     * @param info            {@link BlockEntityCreationInfo}
     * @param tier            Machine/voltage tier
     * @param energyContainer The enegery container to attach
     * @see NotifiableEnergyContainer
     */
    public TieredEnergyMachine(BlockEntityCreationInfo info, int tier,
                               NotifiableEnergyContainer energyContainer) {
        super(info, tier);
        this.energyContainer = attachTrait(energyContainer);
        environmentalExplosionTrait = attachTrait(new EnvironmentalExplosionTrait(tier, tier * 10,
                () -> energyContainer.getEnergyStored() > 0));
    }

    /**
     * Creates a {@link TieredEnergyMachine} with a default energy container.<br>
     * Defaults to a container with a capacity of 64A @ the given voltage tier, and a max input/output amperage of 1A @
     * the given voltage tier.
     *
     * @param info        {@link BlockEntityCreationInfo}
     * @param tier        Machine/voltage tier
     * @param emitsEnergy If the energy container should receive or emit energy.
     * @see NotifiableEnergyContainer
     */
    public TieredEnergyMachine(BlockEntityCreationInfo info, int tier, boolean emitsEnergy) {
        this(info, tier,
                emitsEnergy ? NotifiableEnergyContainer.emitterContainer(GTValues.V[tier] * 64L, GTValues.V[tier],
                        1) :
                        NotifiableEnergyContainer.receiverContainer(GTValues.V[tier] * 64L, GTValues.V[tier],
                                1));
    }

    @Override
    public int getAnalogOutputSignal() {
        long energyStored = energyContainer.getEnergyStored();
        long energyCapacity = energyContainer.getEnergyCapacity();
        float f = energyCapacity == 0L ? 0.0f : energyStored / (energyCapacity * 1.0f);
        return Mth.floor(f * 14.0f) + (energyStored > 0 ? 1 : 0);
    }
    /**
     * Creates the 7.5.3 vertical energy bar used by battery-buffer screens.
     */
    protected static com.gregtechceu.gtceu.api.gui.editor.EditableUI<
            com.lowdragmc.lowdraglib.gui.widget.ProgressWidget, TieredEnergyMachine> createEnergyBar() {
        return new com.gregtechceu.gtceu.api.gui.editor.EditableUI<>("energy_container",
                com.lowdragmc.lowdraglib.gui.widget.ProgressWidget.class, () -> {
                    var progressBar = new com.lowdragmc.lowdraglib.gui.widget.ProgressWidget(
                            com.lowdragmc.lowdraglib.gui.widget.ProgressWidget.JEIProgress, 0, 0, 18, 60,
                            new com.lowdragmc.lowdraglib.gui.texture.ProgressTexture(
                                    com.lowdragmc.lowdraglib.gui.texture.IGuiTexture.EMPTY,
                                    com.gregtechceu.gtceu.api.gui.GuiTextures.ENERGY_BAR_BASE));
                    progressBar.setFillDirection(
                            com.lowdragmc.lowdraglib.gui.texture.ProgressTexture.FillDirection.DOWN_TO_UP);
                    progressBar.setBackground(com.gregtechceu.gtceu.api.gui.GuiTextures.ENERGY_BAR_BACKGROUND);
                    return progressBar;
                }, (progressBar, machine) -> progressBar.setProgressSupplier(() ->
                        machine.energyContainer.getEnergyCapacity() <= 0 ? 0 :
                                machine.energyContainer.getEnergyStored() * 1d /
                                        machine.energyContainer.getEnergyCapacity()));
    }

}
