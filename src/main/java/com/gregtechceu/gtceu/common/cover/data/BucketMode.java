package com.gregtechceu.gtceu.common.cover.data;

import com.gregtechceu.gtceu.GTCEu;

import net.minecraft.resources.ResourceLocation;
import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib.gui.texture.ResourceTexture;

import lombok.Getter;

public enum BucketMode {

    BUCKET("common.gtceu.bucket", ResourceLocation.withDefaultNamespace("textures/item/water_bucket"), 1000),
    MILLI_BUCKET("common.gtceu.millibucket", GTCEu.id("textures/gui/icon/bucket_mode/water_drop"), 1);

    @Getter
    public final String tooltip;
    @Getter
    public final IGuiTexture icon;

    public final int multiplier;

    BucketMode(String tooltip, ResourceLocation texture, int multiplier) {
        this.tooltip = tooltip;
        this.icon = new ResourceTexture(texture);
        this.multiplier = multiplier;
    }
}
