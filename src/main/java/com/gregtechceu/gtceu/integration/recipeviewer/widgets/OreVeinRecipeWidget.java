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
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.heightproviders.UniformHeight;

import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.stream.Stream;

public class OreVeinRecipeWidget extends WidgetGroup {

    public static final int WIDTH = 120;

    public OreVeinRecipeWidget(BedrockFluidDefinition fluid) {
        super(0, 0, WIDTH, 140);
        int y = addLine(4, "Bedrock fluid: " + getFluidName(fluid));
        y = addLine(y, "Weight: " + fluid.getWeight());
        y = addLine(y, "Yield: " + veinYield(fluid));
        y = addLine(y, "Depleted: " + depletion(fluid));
        addDimensions(y, fluid.dimensionFilter);
    }

    public OreVeinRecipeWidget(GTOreDefinition oreDefinition) {
        super(0, 0, WIDTH, 160);
        int y = addLine(4, "Ore vein: " + getOreName(oreDefinition));
        y = addLine(y, "Weight: " + oreDefinition.weight());
        y = addLine(y, "Height: " + range(oreDefinition));
        for (ItemStack stack : getRawMaterialList(oreDefinition)) {
            y = addLine(y, stack.getHoverName().getString());
            if (y > 130) break;
        }
        addDimensions(y, oreDefinition.dimensionFilter());
    }

    public OreVeinRecipeWidget(BedrockOreDefinition bedrockOre) {
        super(0, 0, WIDTH, 140);
        int y = addLine(4, "Bedrock ore: " + getBedrockOreName(bedrockOre));
        y = addLine(y, "Weight: " + bedrockOre.weight());
        y = addLine(y, "Yield: " + veinYield(bedrockOre));
        y = addLine(y, "Depleted: " + depletion(bedrockOre));
        for (ItemStack stack : getRawMaterialList(bedrockOre)) {
            y = addLine(y, stack.getHoverName().getString());
            if (y > 112) break;
        }
        addDimensions(y, bedrockOre.dimensionFilter());
    }

    private int addLine(int y, String text) {
        addWidget(new LabelWidget(4, y, text));
        return y + 12;
    }

    private void addDimensions(int y, @Nullable Set<ResourceKey<Level>> dimensions) {
        addLine(y, "Dimensions:");
        if (dimensions == null || dimensions.isEmpty()) {
            addLine(y + 12, "Any");
            return;
        }
        int currentY = y + 12;
        for (DimensionMarker marker : getDimensionMarkers(dimensions)) {
            Component markerName = marker.getOverrideName();
            currentY = addLine(currentY, markerName == null
                    ? "Tier " + (marker.tier >= DimensionMarker.MAX_TIER ? "?" : marker.tier)
                    : markerName.getString());
            if (currentY > 155) break;
        }
    }

    private static String range(GTOreDefinition oreDefinition) {
        HeightProvider height = oreDefinition.heightRange().height;
        var level = Minecraft.getInstance().level;
        if (level == null) return "Unavailable";

        WorldGenerationContext context = new WorldGenerationContext(
                level.getChunkSource().getGenerator(), level);
        if (height instanceof UniformHeight uniform) {
            int minHeight = uniform.minInclusive.resolveY(context);
            int maxHeight = uniform.maxInclusive.resolveY(context);
            return String.format("%d - %d", minHeight, maxHeight);
        }

        RandomSource random = RandomSource.create(0x47544345554cL);
        int minHeight = Integer.MAX_VALUE;
        int maxHeight = Integer.MIN_VALUE;
        for (int sample = 0; sample < 1024; sample++) {
            int value = height.sample(random, context);
            minHeight = Math.min(minHeight, value);
            maxHeight = Math.max(maxHeight, value);
        }
        return String.format("~%d - %d", minHeight, maxHeight);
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
        int minYield = fluidDefinition.getMinimumYield();
        int maxYield = fluidDefinition.getMaximumYield();
        return String.format("%d - %dmB/s", minYield, maxYield);
    }

    private static String depletion(BedrockFluidDefinition fluidDefinition) {
        int depletion = fluidDefinition.getDepletedYield();
        return String.format("%dmB/s", depletion);
    }

    private static String veinYield(BedrockOreDefinition oreDefinition) {
        IntProvider yieldProvider = oreDefinition.yield();
        int minYield = yieldProvider.getMinValue();
        int maxYield = yieldProvider.getMaxValue();
        return String.format("%d - %d", minYield, maxYield);
    }

    private static String depletion(BedrockOreDefinition oreDefinition) {
        int depletion = oreDefinition.depletedYield();
        return String.format("%d", depletion);
    }
}
