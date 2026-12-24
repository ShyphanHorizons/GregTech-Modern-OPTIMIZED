package com.gregtechceu.gtceu.api.recipe.gui;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;

import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib.gui.widget.Widget;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.io.DataInputStream;
import java.io.InputStream;
import java.util.function.DoubleSupplier;

/**
 * LDLib-backed recipe layout configuration. It deliberately stores layout data separately
 * from recipe logic so the viewer and machine UI can render the same recipe definition.
 */
public final class GTRecipeTypeUILayout {

    private final GTRecipeType recipeType;
    private final IGuiTexture progressBar;
    private final Map<RecipeCapability<?>, CapabilityUIInfo> capabilities;
    private final List<RecipeUIModifier> modifiers;
    private final ProgressWidgetSupplier progressWidgetSupplier;
    private final Object customRecipeTypeUI;
    private CompoundTag customUICache;

    private GTRecipeTypeUILayout(Builder builder) {
        this.recipeType = builder.recipeType;
        this.progressBar = builder.progressBar == null ? GuiTextures.PROGRESS_BAR_ARROW : builder.progressBar;
        this.capabilities = builder.capabilities;
        this.modifiers = List.copyOf(builder.modifiers);
        this.progressWidgetSupplier = builder.progressWidgetSupplier;
        this.customRecipeTypeUI = builder.customRecipeTypeUI;
    }

    public GTRecipeType getRecipeType() {
        return recipeType;
    }

    public IGuiTexture getProgressBar() {
        return progressBar;
    }

    public List<RecipeUIModifier> getRecipeUIModifiers() {
        return modifiers;
    }

    public ProgressWidgetSupplier getProgressWidgetSupplier() {
        return progressWidgetSupplier;
    }

    public Object getCustomRecipeTypeUI() {
        return customRecipeTypeUI;
    }

    /**
     * Loads the editable 7.0.2 recipe layout resource lazily. Recipe types are registered
     * before client resources are available, so the resource lookup must not happen in
     * the constructor.
     */
    public CompoundTag getCustomUI() {
        if (customUICache != null) return customUICache;

        ResourceManager resourceManager = null;
        if (GTCEu.isClientSide()) {
            resourceManager = Minecraft.getInstance().getResourceManager();
        } else if (GTCEu.getMinecraftServer() != null) {
            resourceManager = GTCEu.getMinecraftServer().getResourceManager();
        }

        if (resourceManager == null) {
            customUICache = new CompoundTag();
            return customUICache;
        }

        try {
            ResourceLocation resourceId = ResourceLocation.fromNamespaceAndPath(
                    recipeType.id.getNamespace(),
                    "ui/recipe_type/%s.rtui".formatted(recipeType.id.getPath()));
            try (var resource = resourceManager.getResource(resourceId).orElse(null)) {
                if (resource == null) {
                    customUICache = new CompoundTag();
                } else {
                    try (InputStream input = resource.open();
                         DataInputStream data = new DataInputStream(input)) {
                        customUICache = NbtIo.read(data, NbtAccounter.unlimitedHeap());
                    }
                }
            }
        } catch (Exception ignored) {
            customUICache = new CompoundTag();
        }
        if (customUICache == null) customUICache = new CompoundTag();
        return customUICache;
    }

    public boolean hasCustomUI() {
        return !getCustomUI().isEmpty();
    }

    public void reloadCustomUI() {
        customUICache = null;
    }

    public CapabilityUIInfo capabilityInfo(RecipeCapability<?> capability) {
        return capabilities.computeIfAbsent(capability, ignored -> new CapabilityUIInfo());
    }

    public static final class CapabilityUIInfo {

        private final Map<IO, Map<Integer, IGuiTexture>> overlays = new EnumMap<>(IO.class);
        private final Map<IO, MachineCapabilityGridBuilder> machineGridBuilders = new EnumMap<>(IO.class);

        public IGuiTexture getOverlay(IO io, int index) {
            return overlays.getOrDefault(io, Map.of()).get(index);
        }

        public MachineCapabilityGridBuilder getMachineGridBuilder(IO io) {
            return machineGridBuilders.get(io);
        }
    }

    @FunctionalInterface
    public interface MachineCapabilityGridBuilder {

        String[] buildGrid(MetaMachine machine, GTRecipeTypeUILayout layout);
    }

    @FunctionalInterface
    public interface ProgressWidgetSupplier {

        Widget get(GTRecipeTypeUILayout layout, DoubleSupplier progress, MetaMachine machine);
    }

    public static final class Builder {

        private final GTRecipeType recipeType;
        private IGuiTexture progressBar;
        private final Map<RecipeCapability<?>, CapabilityUIInfo> capabilities = new java.util.HashMap<>();
        private final List<RecipeUIModifier> modifiers = new ArrayList<>();
        private ProgressWidgetSupplier progressWidgetSupplier;
        private Object customRecipeTypeUI;

        public Builder(GTRecipeType recipeType) {
            this.recipeType = recipeType;
        }

        private CapabilityUIInfo info(RecipeCapability<?> capability) {
            return capabilities.computeIfAbsent(capability, ignored -> new CapabilityUIInfo());
        }

        public Builder setProgressBar(IGuiTexture texture) {
            this.progressBar = texture;
            return this;
        }

        public Builder setProgressBarSupplier(ProgressWidgetSupplier supplier) {
            this.progressWidgetSupplier = supplier;
            return this;
        }

        public Builder setSlotOverlay(IO io, int slot, RecipeCapability<?> capability, IGuiTexture texture) {
            info(capability).overlays.computeIfAbsent(io, ignored -> new java.util.HashMap<>()).put(slot, texture);
            return this;
        }

        public Builder setItemSlotOverlay(IO io, int slot, IGuiTexture texture) {
            return setSlotOverlay(io, slot, com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability.CAP,
                    texture);
        }

        public Builder setFluidSlotOverlay(IO io, int slot, IGuiTexture texture) {
            return setSlotOverlay(io, slot, com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability.CAP,
                    texture);
        }

        public Builder setSlotsOverlay(IO io, int first, int last, RecipeCapability<?> capability, IGuiTexture texture) {
            for (int i = first; i <= last; i++) setSlotOverlay(io, i, capability, texture);
            return this;
        }

        public Builder setItemSlotsOverlay(IO io, int first, int last, IGuiTexture texture) {
            return setSlotsOverlay(io, first, last,
                    com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability.CAP, texture);
        }

        public Builder setFluidSlotsOverlay(IO io, int first, int last, IGuiTexture texture) {
            return setSlotsOverlay(io, first, last,
                    com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability.CAP, texture);
        }

        public Builder setMachineLayoutGridBuilder(RecipeCapability<?> capability, IO io,
                                                   MachineCapabilityGridBuilder builder) {
            info(capability).machineGridBuilders.put(io, builder);
            return this;
        }

        public Builder setMachineCapabilityLayoutBuilder(RecipeCapability<?> capability, IO io,
                                                         MachineCapabilityGridBuilder builder) {
            return setMachineLayoutGridBuilder(capability, io, builder);
        }

        public Builder addRecipeUIModifier(RecipeUIModifier modifier) {
            modifiers.add(modifier);
            return this;
        }

        public Builder customRecipeTypeUI(Object ui) {
            customRecipeTypeUI = ui;
            return this;
        }

        public GTRecipeTypeUILayout build() {
            return new GTRecipeTypeUILayout(this);
        }
    }
}
