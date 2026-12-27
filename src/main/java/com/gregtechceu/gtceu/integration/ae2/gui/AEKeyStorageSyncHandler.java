package com.gregtechceu.gtceu.integration.ae2.gui;

import com.gregtechceu.gtceu.integration.ae2.utils.KeyStorage;

import appeng.api.stacks.GenericStack;

import java.util.ArrayList;
import java.util.List;

/** Lightweight snapshot helper for the LDLib 1.x ME output display. */
public class AEKeyStorageSyncHandler {

    private final KeyStorage storage;

    public AEKeyStorageSyncHandler(KeyStorage storage) {
        this.storage = storage;
    }

    public List<GenericStack> getValue() {
        List<GenericStack> result = new ArrayList<>();
        for (var entry : storage) result.add(new GenericStack(entry.getKey(), entry.getLongValue()));
        return result;
    }
}
