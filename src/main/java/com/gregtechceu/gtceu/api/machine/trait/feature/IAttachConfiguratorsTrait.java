package com.gregtechceu.gtceu.api.machine.trait.feature;

import com.gregtechceu.gtceu.api.gui.fancy.IFancyConfigurator;

/** A machine trait that contributes an LDLib fancy configurator to its machine UI. */
public interface IAttachConfiguratorsTrait {

    IFancyConfigurator getConfigurator();
}
