package com.gregtechceu.gtceu.integration.ae2.gui;

import com.gregtechceu.gtceu.integration.ae2.slot.IConfigurableSlotList;

/** Configuration data is persisted by the AE slot list and copied with data sticks. */
public class AEConfigSyncHandler {

    private final IConfigurableSlotList slotList;
    private final int slotCount;

    public AEConfigSyncHandler(IConfigurableSlotList slotList, int slotCount) {
        this.slotList = slotList;
        this.slotCount = slotCount;
    }

    public IConfigurableSlotList getSlotList() {
        return slotList;
    }

    public int getSlotCount() {
        return slotCount;
    }
}
