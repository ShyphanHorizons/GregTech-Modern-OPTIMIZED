package com.gregtechceu.gtceu.integration.recipeviewer.widgets;

import com.gregtechceu.gtceu.api.data.DimensionMarker;
import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.api.data.worldgen.GTOreDefinition;
import com.gregtechceu.gtceu.api.data.worldgen.bedrockfluid.BedrockFluidDefinition;
import com.gregtechceu.gtceu.api.data.worldgen.bedrockore.BedrockOreDefinition;
import com.gregtechceu.gtceu.api.gui.widget.SlotWidget;
import com.gregtechceu.gtceu.api.gui.widget.TankWidget;
import com.gregtechceu.gtceu.api.registry.GTRegistries;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.heightproviders.UniformHeight;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.ItemStackHandler;

import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib.gui.texture.TextTexture;
import com.lowdragmc.lowdraglib.gui.widget.ImageWidget;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.jei.IngredientIO;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

public class OreVeinRecipeWidget extends WidgetGroup {

    public static final int WIDTH = 120;
    private static final int ICON_COLUMNS = 6;
    private static final int ICON_STEP = 18;

    public OreVeinRecipeWidget(BedrockFluidDefinition fluid) {
        super(0, 0, WIDTH, getBedrockFluidHeight(fluid));
        addTitle(getFluidName(fluid));
        int y = 18;

        FluidStack fluidStack = new FluidStack(fluid.getStoredFluid(), 1000);
        FluidTank tank = new FluidTank(1000);
        tank.fill(fluidStack, FluidAction.EXECUTE);
        addWidget(new TankWidget(tank, (WIDTH - 18) / 2, y, false, false)
                .setIngredientIO(IngredientIO.OUTPUT)
                .setRecipeViewerFluids(new FluidStack[] { fluidStack }));
        y += 22;
        y = addLine(y, "Weight: " + fluid.getWeight());
        y = addLine(y, "Yield: " + veinYield(fluid));
        y = addLine(y, "Depleted: " + depletion(fluid));
        addLine(y, "Dimensions:");
        addDimensionIcons(y + 12, fluid.getDimensionFilter());
    }

    public OreVeinRecipeWidget(GTOreDefinition oreDefinition) {
        super(0, 0, WIDTH, getOreHeight(oreDefinition));
        addTitle(getOreName(oreDefinition));
        int y = 18;
        y = addItemIcons(y, getRawMaterialList(oreDefinition), oreDefinition.veinGenerator().getAllChances());
        y = addLine(y + 2, "Spawn range: " + range(oreDefinition));
        y = addLine(y, "Weight: " + oreDefinition.weight());
        addLine(y, "Dimensions:");
        addDimensionIcons(y + 12, oreDefinition.dimensionFilter());
    }

    public OreVeinRecipeWidget(BedrockOreDefinition bedrockOre) {
        super(0, 0, WIDTH, getBedrockOreHeight(bedrockOre));
        addTitle(getBedrockOreName(bedrockOre));
        int y = 18;
        List<Integer> chances = new ArrayList<>();
        for (int chance : bedrockOre.getAllChances()) chances.add(chance);
        y = addItemIcons(y, getRawMaterialList(bedrockOre), chances);
        y = addLine(y + 2, "Weight: " + bedrockOre.weight());
        y = addLine(y, "Yield: " + veinYield(bedrockOre));
        y = addLine(y, "Depleted: " + depletion(bedrockOre));
        addLine(y, "Dimensions:");
        addDimensionIcons(y + 12, bedrockOre.dimensionFilter());
    }

    public static int getOreHeight(GTOreDefinition definition) {
        return Math.max(160, 18 + iconRows(getRawMaterialList(definition).size()) * ICON_STEP +
                44 + iconRows(getDimensionMarkers(definition.dimensionFilter()).length) * ICON_STEP);
    }

    public static int getBedrockOreHeight(BedrockOreDefinition definition) {
        return Math.max(160, 18 + iconRows(getRawMaterialList(definition).size()) * ICON_STEP +
                56 + iconRows(getDimensionMarkers(definition.dimensionFilter()).length) * ICON_STEP);
    }

    public static int getBedrockFluidHeight(BedrockFluidDefinition definition) {
        return Math.max(140, 18 + 22 + 56 +
                iconRows(getDimensionMarkers(definition.getDimensionFilter()).length) * ICON_STEP);
    }

    private static int iconRows(int count) {
        return Math.max(1, (count + ICON_COLUMNS - 1) / ICON_COLUMNS);
    }

    private void addTitle(String title) {
        addWidget(new ImageWidget(5, 0, WIDTH - 10, 16,
                new TextTexture(title).setType(TextTexture.TextType.LEFT_ROLL)
                        .setWidth(WIDTH - 10)));
    }

    private int addLine(int y, String text) {
        addWidget(new LabelWidget(5, y, text));
        return y + 10;
    }

    private int addItemIcons(int y, List<ItemStack> stacks, List<Integer> chances) {
        List<ItemStack> visibleStacks = stacks.stream()
                .filter(stack -> stack != null && !stack.isEmpty())
                .map(ItemStack::copy)
                .toList();
        if (visibleStacks.isEmpty()) return y + ICON_STEP;

        ItemStackHandler handler = new ItemStackHandler(visibleStacks.size());
        for (int index = 0; index < visibleStacks.size(); index++) {
            handler.setStackInSlot(index, visibleStacks.get(index));
        }

        for (int index = 0; index < visibleStacks.size(); index++) {
            ItemStack stack = visibleStacks.get(index);
            int row = index / ICON_COLUMNS;
            int column = index % ICON_COLUMNS;
            int rowCount = Math.min(ICON_COLUMNS, visibleStacks.size() - row * ICON_COLUMNS);
            int x = (WIDTH - rowCount * ICON_STEP) / 2 + column * ICON_STEP;
            int rowY = y + row * ICON_STEP;
            SlotWidget slot = new SlotWidget(handler, index, x, rowY, false, false)
                    .setIngredientIO(IngredientIO.RENDER_ONLY)
                    .setRecipeViewerIngredients(List.of(stack));
            if (index < chances.size()) {
                int chance = chances.get(index);
                slot.setOnAddedTooltips((widget, tooltips) -> tooltips.add(
                        Component.translatable("recipeviewer.gtceu.ore_vein_diagram.chance", chance)));
            } else {
                slot.setHoverTooltips(stack.getHoverName());
            }
            addWidget(slot);
        }
        return y + iconRows(visibleStacks.size()) * ICON_STEP;
    }

    private void addDimensionIcons(int y, @Nullable Set<ResourceKey<Level>> dimensions) {
        if (dimensions == null || dimensions.isEmpty()) {
            addWidget(new LabelWidget(5, y, "Any dimension"));
            return;
        }

        DimensionMarker[] markers = getDimensionMarkers(dimensions);
        ItemStackHandler handler = new ItemStackHandler(markers.length);
        for (int index = 0; index < markers.length; index++) {
            handler.setStackInSlot(index, markers[index].getIcon());
        }

        for (int index = 0; index < markers.length; index++) {
            int row = index / ICON_COLUMNS;
            int column = index % ICON_COLUMNS;
            int rowCount = Math.min(ICON_COLUMNS, markers.length - row * ICON_COLUMNS);
            int x = (WIDTH - rowCount * ICON_STEP) / 2 + column * ICON_STEP;
            int rowY = y + row * ICON_STEP;
            DimensionMarker marker = markers[index];
            SlotWidget slot = new SlotWidget(handler, index, x, rowY, false, false)
                    .setIngredientIO(IngredientIO.RENDER_ONLY)
                    .setRecipeViewerIngredients(List.of(marker.getIcon()))
                    .setBackgroundTexture(IGuiTexture.EMPTY);
            Component markerName = marker.getOverrideName();
            slot.setHoverTooltips(markerName == null ?
                    Component.literal("Tier " + (marker.tier >= DimensionMarker.MAX_TIER ? "?" : marker.tier)) :
                    markerName);
            if (com.gregtechceu.gtceu.config.ConfigHolder.INSTANCE.compat.showDimensionTier) {
                slot.setOverlay(new TextTexture("T" +
                        (marker.tier >= DimensionMarker.MAX_TIER ? "?" : marker.tier))
                        .scale(0.75F).transform(-3F, 5F));
            }
            addWidget(slot);
        }
    }

    private static String range(GTOreDefinition oreDefinition) {
        HeightProvider height = oreDefinition.heightRange().height;
        if (height instanceof UniformHeight uniform) {
            return uniform.minInclusive + " - " + uniform.maxInclusive;
        }
        return height.toString();
    }

    public static List<ItemStack> getContainedOresAndBlocks(GTOreDefinition oreDefinition) {
        return oreDefinition.veinGenerator().getAllEntries().stream()
                .flatMap(entry -> entry.map(state -> Stream.of(state.getBlock().asItem().getDefaultInstance()),
                        material -> {
                            Set<ItemStack> ores = new LinkedHashSet<>();
                            ores.add(ChemicalHelper.get(TagPrefix.rawOre, material));
                            for (TagPrefix prefix : TagPrefix.ORES.keySet()) {
                                ores.add(ChemicalHelper.get(prefix, material));
                            }
                            return ores.stream();
                        }))
                .filter(stack -> !stack.isEmpty())
                .toList();
    }

    public static List<ItemStack> getRawMaterialList(GTOreDefinition oreDefinition) {
        return oreDefinition.veinGenerator().getAllEntries().stream()
                .map(entry -> entry.map(state -> state.getBlock().asItem().getDefaultInstance(),
                        material -> ChemicalHelper.get(TagPrefix.rawOre, material)))
                .filter(stack -> !stack.isEmpty())
                .toList();
    }

    public static List<ItemStack> getRawMaterialList(BedrockOreDefinition bedrockOreDefinition) {
        return bedrockOreDefinition.materials().stream()
                .map(entry -> ChemicalHelper.get(TagPrefix.rawOre, entry.material()))
                .filter(stack -> !stack.isEmpty())
                .toList();
    }

    public static DimensionMarker[] getDimensionMarkers(Set<ResourceKey<Level>> dimensionFilter) {
        if (dimensionFilter == null || dimensionFilter.isEmpty()) return new DimensionMarker[0];
        return dimensionFilter.stream()
                .map(ResourceKey::location)
                .map(loc -> GTRegistries.DIMENSION_MARKERS.getOptional(loc).orElse(
                        new DimensionMarker(DimensionMarker.MAX_TIER, () -> Blocks.BARRIER,
                                Component.literal(loc.toString()))))
                .sorted(Comparator.comparingInt(DimensionMarker::getTier))
                .toArray(DimensionMarker[]::new);
    }

    public static String getOreName(GTOreDefinition oreDefinition) {
        ResourceLocation id = Minecraft.getInstance().level.registryAccess()
                .registryOrThrow(GTRegistries.Keys.ORE_VEIN).getKey(oreDefinition);
        return Component.translatable(id.toLanguageKey("ore_vein")).getString();
    }

    public static String getFluidName(BedrockFluidDefinition fluid) {
        ResourceLocation id = Minecraft.getInstance().level.registryAccess()
                .registryOrThrow(GTRegistries.Keys.BEDROCK_FLUID).getKey(fluid);
        return Component.translatable(id.toLanguageKey("bedrock_fluid")).getString();
    }

    public static String getBedrockOreName(BedrockOreDefinition oreDefinition) {
        ResourceLocation id = Minecraft.getInstance().level.registryAccess()
                .registryOrThrow(GTRegistries.Keys.BEDROCK_ORE).getKey(oreDefinition);
        return Component.translatable(id.toLanguageKey("bedrock_ore")).getString();
    }

    private static String veinYield(BedrockFluidDefinition fluidDefinition) {
        return String.format("%d - %dmB/s", fluidDefinition.getMinimumYield(), fluidDefinition.getMaximumYield());
    }

    private static String depletion(BedrockFluidDefinition fluidDefinition) {
        return String.format("%dmB/s", fluidDefinition.getDepletedYield());
    }

    private static String veinYield(BedrockOreDefinition oreDefinition) {
        IntProvider yieldProvider = oreDefinition.yield();
        return String.format("%d - %d", yieldProvider.getMinValue(), yieldProvider.getMaxValue());
    }

    private static String depletion(BedrockOreDefinition oreDefinition) {
        return String.format("%d", oreDefinition.depletedYield());
    }
}
