package com.gregtechceu.gtceu.api.recipe.gui;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.SteamTexture;
import com.gregtechceu.gtceu.api.gui.editor.IEditableUI;
import com.gregtechceu.gtceu.api.gui.widget.SlotWidget;
import com.gregtechceu.gtceu.api.gui.widget.TankWidget;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;

import net.minecraft.client.Minecraft;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

import com.lowdragmc.lowdraglib.gui.editor.configurator.IConfigurableWidget;
import com.lowdragmc.lowdraglib.gui.editor.data.Resources;
import com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup;
import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib.gui.texture.ProgressTexture;
import com.lowdragmc.lowdraglib.gui.texture.ResourceTexture;
import com.lowdragmc.lowdraglib.gui.widget.ProgressWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.utils.Position;
import com.lowdragmc.lowdraglib.utils.Size;

import java.io.DataInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleSupplier;

/**
 * LDLib-backed recipe layout configuration. It deliberately stores layout data separately
 * from recipe logic so the viewer and machine UI can render the same recipe definition.
 */
public final class GTRecipeTypeUILayout {

    private final GTRecipeType recipeType;
    private final ProgressTexture progressBar;
    private final SteamTexture steamProgressBar;
    private final ProgressTexture.FillDirection steamMoveType;
    private final Map<RecipeCapability<?>, CapabilityUIInfo> capabilities;
    private final List<RecipeUIModifier> modifiers;
    private final ProgressWidgetSupplier progressWidgetSupplier;
    private final Object customRecipeTypeUI;
    private CompoundTag customUICache;

    private GTRecipeTypeUILayout(Builder builder) {
        this.recipeType = builder.recipeType;
        this.progressBar = builder.progressBar == null ? asProgressTexture(GuiTextures.PROGRESS_BAR_ARROW,
                ProgressTexture.FillDirection.LEFT_TO_RIGHT) : builder.progressBar;
        this.steamProgressBar = builder.steamProgressBar;
        this.steamMoveType = builder.steamMoveType;
        this.capabilities = builder.capabilities;
        this.modifiers = List.copyOf(builder.modifiers);
        this.progressWidgetSupplier = builder.progressWidgetSupplier;
        this.customRecipeTypeUI = builder.customRecipeTypeUI;
    }

    private static ProgressTexture asProgressTexture(IGuiTexture texture, ProgressTexture.FillDirection direction) {
        if (texture instanceof ProgressTexture progressTexture) {
            return progressTexture.setFillDirection(direction);
        }
        if (texture instanceof ResourceTexture resourceTexture) {
            return new ProgressTexture(resourceTexture.getSubTexture(0, 0, 1, 0.5),
                    resourceTexture.getSubTexture(0, 0.5, 1, 0.5)).setFillDirection(direction);
        }
        ResourceTexture fallback = GuiTextures.PROGRESS_BAR_ARROW;
        return new ProgressTexture(fallback.getSubTexture(0, 0, 1, 0.5),
                fallback.getSubTexture(0, 0.5, 1, 0.5)).setFillDirection(direction);
    }

    public GTRecipeType getRecipeType() {
        return recipeType;
    }

    public ProgressTexture getProgressBar() {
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
            String layoutName = customRecipeTypeUI instanceof String name ? name : recipeType.id.getPath();
            ResourceLocation resourceId = ResourceLocation.fromNamespaceAndPath(
                    recipeType.id.getNamespace(),
                    "ui/recipe_type/%s.rtui".formatted(layoutName));
            var resource = resourceManager.getResource(resourceId).orElse(null);
            if (resource == null) {
                customUICache = new CompoundTag();
            } else {
                try (InputStream input = resource.open();
                        DataInputStream data = new DataInputStream(input)) {
                    customUICache = NbtIo.read(data, NbtAccounter.unlimitedHeap());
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

    public IEditableUI<WidgetGroup, Void> createEditableUITemplate(boolean isSteam, boolean isHighPressure) {
        return new IEditableUI.Normal<>(() -> {
            if (!isSteam && hasCustomUI()) {
                CompoundTag tag = getCustomUI();
                try {
                    WidgetGroup group = new WidgetGroup();
                    IConfigurableWidget.deserializeNBT(group, tag.getCompound("root"),
                            Resources.fromNBT(tag.getCompound("resources")), false,
                            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
                    group.setSelfPosition(new Position(0, 0));
                    return group;
                } catch (RuntimeException exception) {
                    GTCEu.LOGGER.error("Failed to load legacy recipe UI for {}; using generated layout",
                            recipeType.id, exception);
                }
            }
            return createDefaultTemplate(isSteam, isHighPressure);
        }, (template, ignored) -> {});
    }

    private WidgetGroup createDefaultTemplate(boolean steam, boolean highPressure) {
        Size input = getInventoryGroupSize(IO.IN);
        Size output = getInventoryGroupSize(IO.OUT);
        int groupWidth = Math.max(input.width, output.width);
        int groupHeight = Math.max(input.height, output.height);
        WidgetGroup root = new WidgetGroup(0, 0, groupWidth * 2 + 40, groupHeight);
        addDefaultSlots(root, false, steam, highPressure, (groupWidth - input.width) / 2, (groupHeight - input.height) / 2);
        addDefaultSlots(root, true, steam, highPressure,
                groupWidth + 40 + (groupWidth - output.width) / 2, (groupHeight - output.height) / 2);
        ProgressTexture activeProgressBar = steam && steamProgressBar != null ?
                asProgressTexture(steamProgressBar.get(highPressure), steamMoveType) : progressBar;
        ProgressWidget progress = new ProgressWidget(ProgressWidget.JEIProgress,
                groupWidth + 10, groupHeight / 2 - 10, 20, 20, activeProgressBar);
        progress.setId("progress");
        root.addWidget(progress);
        return root;
    }

    private void addDefaultSlots(WidgetGroup root, boolean output, boolean steam, boolean highPressure, int offsetX,
                                 int offsetY) {
        IO io = output ? IO.OUT : IO.IN;
        var itemCap = ItemRecipeCapability.CAP;
        var fluidCap = FluidRecipeCapability.CAP;
        int itemCount = output ? recipeType.getMaxOutputs(itemCap) : recipeType.getMaxInputs(itemCap);
        int fluidCount = output ? recipeType.getMaxOutputs(fluidCap) : recipeType.getMaxInputs(fluidCap);
        for (int i = 0; i < itemCount; i++) {
            Position pos = getSlotPosition(io, itemCap, i);
            SlotWidget slot = new SlotWidget();
            slot.initTemplate();
            slot.setSelfPosition(new Position(offsetX + pos.x, offsetY + pos.y));
            IGuiTexture slotBackground = steam ? GuiTextures.SLOT_STEAM.get(highPressure) : GuiTextures.SLOT;
            IGuiTexture slotOverlay = capabilityInfo(itemCap).getOverlay(io, i);
            if (slotOverlay != null) slotBackground = new GuiTextureGroup(slotBackground, slotOverlay);
            slot.setBackgroundTexture(slotBackground);
            slot.setId(itemCap.getId().getPath() + (output ? "_out_" : "_in_") + i);
            root.addWidget(slot);
        }
        for (int i = 0; i < fluidCount; i++) {
            Position pos = getSlotPosition(io, fluidCap, i);
            TankWidget tank = new TankWidget();
            tank.initTemplate();
            tank.setFillDirection(ProgressTexture.FillDirection.ALWAYS_FULL);
            tank.setSelfPosition(new Position(offsetX + pos.x, offsetY + pos.y));
            IGuiTexture tankBackground = GuiTextures.FLUID_SLOT;
            IGuiTexture tankOverlay = capabilityInfo(fluidCap).getOverlay(io, i);
            if (tankOverlay != null) tankBackground = new GuiTextureGroup(tankBackground, tankOverlay);
            tank.setBackground(tankBackground);
            tank.setId(fluidCap.getId().getPath() + (output ? "_out_" : "_in_") + i);
            root.addWidget(tank);
        }
    }

    /**
     * Size of the legacy 7.0.2 recipe viewer layout. Each capability owns a
     * separate three-column block, matching the machine recipe UI slot ordering.
     */
    public Size getRecipeViewerSize() {
        WidgetGroup template = createEditableUITemplate(false, false).createDefault();
        Size original = template.getSize();
        int propertyHeight = (3 + recipeType.getDataInfos().size() + modifiers.size() * 4) * 10 + 5;
        if (recipeType.hasResearchSlot()) propertyHeight += 22;
        return new Size(Math.max(original.width, 150), original.height + propertyHeight);
    }

    public int getRecipeViewerProgressY() {
        return createEditableUITemplate(false, false).createDefault().getSize().height / 2 - 10;
    }

    public int getOutputStartX() {
        Size input = getInventoryGroupSize(IO.IN);
        Size output = getInventoryGroupSize(IO.OUT);
        return Math.max(input.width, output.width) + 40;
    }

    public int getPropertyHeightShift() {
        return (3 + recipeType.getDataInfos().size()) * 10 + (recipeType.hasResearchSlot() ? 22 : 0);
    }

    private Size getInventoryGroupSize(IO io) {
        var slots = io == IO.IN ? recipeType.maxInputs : recipeType.maxOutputs;
        int maxColumns = 0;
        int totalRows = 0;
        for (var entry : slots.object2IntEntrySet()) {
            if (!entry.getKey().doRenderSlot) continue;
            int count = entry.getIntValue();
            maxColumns = Math.max(maxColumns, Math.min(count, 3));
            totalRows += (count + 2) / 3;
        }
        return new Size(maxColumns * 18 + 8, totalRows * 18 + 8);
    }

    /** Position for a capability's indexed slot in the 7.0.2 three-column layout. */
    public Position getSlotPosition(IO io, RecipeCapability<?> capability, int slotIndex) {
        var slots = io == IO.IN ? recipeType.maxInputs : recipeType.maxOutputs;
        int index = 0;
        for (var entry : slots.object2IntEntrySet()) {
            RecipeCapability<?> current = entry.getKey();
            if (!current.doRenderSlot) continue;
            int count = entry.getIntValue();
            if (current == capability) {
                int absolute = index + slotIndex;
                return new Position((absolute % 3) * 18 + 4, (absolute / 3) * 18 + 4);
            }
            index += count;
            index += (3 - (index % 3)) % 3;
        }
        return new Position(4, 4);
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
        private ProgressTexture progressBar;
        private SteamTexture steamProgressBar;
        private ProgressTexture.FillDirection steamMoveType = ProgressTexture.FillDirection.LEFT_TO_RIGHT;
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
            return setProgressBar(texture, ProgressTexture.FillDirection.LEFT_TO_RIGHT);
        }

        public Builder setProgressBar(IGuiTexture texture, ProgressTexture.FillDirection direction) {
            this.progressBar = asProgressTexture(texture, direction);
            return this;
        }

        public Builder setSteamProgressBar(SteamTexture texture, ProgressTexture.FillDirection direction) {
            this.steamProgressBar = texture;
            this.steamMoveType = direction;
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
