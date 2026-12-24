package com.gregtechceu.gtceu.integration.recipeviewer.widgets;

import com.gregtechceu.gtceu.api.data.DimensionMarker;
import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.api.data.worldgen.GTOreDefinition;
import com.gregtechceu.gtceu.api.data.worldgen.bedrockfluid.BedrockFluidDefinition;
import com.gregtechceu.gtceu.api.data.worldgen.bedrockore.BedrockOreDefinition;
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

import com.lowdragmc.lowdraglib.gui.texture.ItemStackTexture;
import com.lowdragmc.lowdraglib.gui.widget.ImageWidget;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.stream.Stream;

public class OreVeinRecipeWidget extends WidgetGroup {

    public static final int WIDTH = 176;
    private static final int ICON_COLUMNS = 7;
    private static final int ICON_STEP = 24;
    private static final int ICON_SIZE = 16;

    public OreVeinRecipeWidget(BedrockFluidDefinition fluid) {
        super(0, 0, WIDTH, 104 + iconRows(getDimensionMarkers(fluid.getDimensionFilter()).length) * ICON_STEP);
        int y = addLine(4, "Bedrock fluid: " + getFluidName(fluid));
        y = addLine(y, "Weight: " + fluid.getWeight());
        y = addLine(y, "Yield: " + veinYield(fluid));
        y = addLine(y, "Depleted: " + depletion(fluid));
        addDimensionIcons(y, fluid.getDimensionFilter());
    }

    public OreVeinRecipeWidget(GTOreDefinition oreDefinition) {
        super(0, 0, WIDTH, getOreHeight(oreDefinition));
        int y = addLine(4, "Ore vein: " + getOreName(oreDefinition));
        y = addLine(y, "Weight: " + oreDefinition.weight());
        y = addLine(y, "Height: " + range(oreDefinition));
        y = addLine(y, "Ore blocks and materials:");
        List<Integer> chances = oreDefinition.veinGenerator().getAllChances();
        y = addItemIcons(y, getRawMaterialList(oreDefinition), chances);
        addDimensionIcons(y + 2, oreDefinition.dimensionFilter());
    }

    public OreVeinRecipeWidget(BedrockOreDefinition bedrockOre) {
        super(0, 0, WIDTH, getBedrockOreHeight(bedrockOre));
        int y = addLine(4, "Bedrock ore: " + getBedrockOreName(bedrockOre));
        y = addLine(y, "Weight: " + bedrockOre.weight());
        y = addLine(y, "Yield: " + veinYield(bedrockOre));
        y = addLine(y, "Depleted: " + depletion(bedrockOre));
        y = addLine(y, "Ore materials:");
        List<Integer> chances = new ArrayList<>();
        for (int chance : bedrockOre.getAllChances()) chances.add(chance);
        y = addItemIcons(y, getRawMaterialList(bedrockOre), chances);
        addDimensionIcons(y + 2, bedrockOre.dimensionFilter());
    }

    public static int getOreHeight(GTOreDefinition definition) {
        return 68 + iconRows(getRawMaterialList(definition).size()) * ICON_STEP +
                iconRows(getDimensionMarkers(definition.dimensionFilter()).length) * ICON_STEP;
    }

    public static int getBedrockOreHeight(BedrockOreDefinition definition) {
        return 80 + iconRows(getRawMaterialList(definition).size()) * ICON_STEP +
                iconRows(getDimensionMarkers(definition.dimensionFilter()).length) * ICON_STEP;
    }

    private static int iconRows(int count) {
        return Math.max(1, (count + ICON_COLUMNS - 1) / ICON_COLUMNS);
    }

    private int addLine(int y, String text) {
        addWidget(new LabelWidget(4, y, text));
        return y + 12;
    }

    private int addItemIcons(int y, List<ItemStack> stacks) {
        return addItemIcons(y, stacks, List.of());
    }

    private int addItemIcons(int y, List<ItemStack> stacks, List<Integer> chances) {
        int visibleIndex = 0;
        for (int sourceIndex = 0; sourceIndex < stacks.size(); sourceIndex++) {
            ItemStack stack = stacks.get(sourceIndex);
            if (stack == null || stack.isEmpty()) continue;
            int x = 4 + (visibleIndex % ICON_COLUMNS) * ICON_STEP;
            int rowY = y + (visibleIndex / ICON_COLUMNS) * ICON_STEP;
            ImageWidget icon = new ImageWidget(x, rowY, ICON_SIZE, ICON_SIZE, new ItemStackTexture(stack));
            if (sourceIndex < chances.size()) {
                icon.setHoverTooltips(Component.translatable(
                        "recipeviewer.gtceu.ore_vein_diagram.chance", chances.get(sourceIndex)));
            } else {
                icon.setHoverTooltips(stack.getHoverName());
            }
            addWidget(icon);
            visibleIndex++;
        }
        return y + iconRows(visibleIndex) * ICON_STEP;
    }

    private void addDimensionIcons(int y, @Nullable Set<ResourceKey<Level>> dimensions) {
        addLine(y, "Dimensions:");
        if (dimensions == null || dimensions.isEmpty()) {
            addLine(y + 12, "Any dimension");
            return;
        }
        DimensionMarker[] markers = getDimensionMarkers(dimensions);
        for (int index = 0; index < markers.length; index++) {
            int x = 4 + (index % ICON_COLUMNS) * ICON_STEP;
            int rowY = y + 12 + (index / ICON_COLUMNS) * ICON_STEP;
            ImageWidget icon = new ImageWidget(x, rowY, ICON_SIZE, ICON_SIZE,
                    new ItemStackTexture(markers[index].getIcon()));
            Component markerName = markers[index].getOverrideName();
            icon.setHoverTooltips(markerName == null ?
                    Component.literal("Tier " + (markers[index].tier >= DimensionMarker.MAX_TIER ? "?" : markers[index].tier)) :
                    markerName);
            addWidget(icon);
        }
    }

    private static String range(GTOreDefinition oreDefinition) {
        HeightProvider height = oreDefinition.heightRange().height;
        if (height instanceof UniformHeight uniform) {
            // Preserve anchor expressions: relative anchors cannot be resolved without a ChunkGenerator.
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
