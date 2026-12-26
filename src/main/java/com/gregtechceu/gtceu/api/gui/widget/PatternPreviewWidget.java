package com.gregtechceu.gtceu.api.gui.widget;

import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.mui.MultiblockSchemaInfo;
import com.gregtechceu.gtceu.api.multiblock.MultiPredicate;
import com.gregtechceu.gtceu.api.multiblock.pattern.BlockPattern;
import com.gregtechceu.gtceu.api.multiblock.pattern.ExpandablePattern;
import com.gregtechceu.gtceu.api.multiblock.pattern.IBlockPattern;
import com.gregtechceu.gtceu.api.multiblock.pattern.PatternSlice;
import com.gregtechceu.gtceu.api.multiblock.predicates.BasePredicate;
import com.gregtechceu.gtceu.api.multiblock.util.AbstractStructureHelper;
import com.gregtechceu.gtceu.api.multiblock.util.BlockInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.items.ItemStackHandler;

import com.lowdragmc.lowdraglib.gui.texture.ColorRectTexture;
import com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup;
import com.lowdragmc.lowdraglib.gui.texture.TextTexture;
import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.DraggableScrollableWidgetGroup;
import com.lowdragmc.lowdraglib.gui.widget.ImageWidget;
import com.lowdragmc.lowdraglib.gui.widget.SceneWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.jei.IngredientIO;
import com.lowdragmc.lowdraglib.utils.ItemStackKey;
import com.lowdragmc.lowdraglib.utils.TrackedDummyWorld;
import it.unimi.dsi.fastutil.ints.IntIntPair;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine.DEFAULT_STRUCTURE;

/**
 * LDLib 1.x implementation of the GTCEu 7.5.3 multiblock pattern preview,
 * adapted to the 1.21.1 multiblock pattern and schema APIs.
 */
public class PatternPreviewWidget extends WidgetGroup {

    private static final int WIDTH = 160;
    private static final int HEIGHT = 160;
    private static final int MAX_VARIANTS_PER_PATTERN = 64;
    private static final int MAX_TOTAL_VARIANTS = 512;

    private final MultiblockMachineDefinition definition;
    private final List<PreviewVariant> variants;
    private int selectedVariantIndex;
    private final Direction frontFacing;
    private final Direction upFacing = Direction.UP;
    private final DraggableScrollableWidgetGroup requiredBlocks;
    private final DraggableScrollableWidgetGroup candidates;
    private MultiblockSchemaInfo schema;
    private SceneWidget scene;
    private TrackedDummyWorld previewWorld;
    private Map<BlockPos, BlockInfo> structure = Map.of();
    private List<Integer> layers = List.of();
    private int selectedLayer = -1;

    public static PatternPreviewWidget getPatternWidget(MultiblockMachineDefinition definition) {
        return new PatternPreviewWidget(definition);
    }

    protected PatternPreviewWidget(MultiblockMachineDefinition definition) {
        super(0, 0, WIDTH, HEIGHT);
        setClientSideWidget();
        this.definition = Objects.requireNonNull(definition);
        this.frontFacing = definition.getRotationState().defaultDirection;
        this.variants = createVariants(definition);
        this.selectedVariantIndex = findDefaultVariant(variants);

        this.requiredBlocks = new DraggableScrollableWidgetGroup(3, 132, 154, 22)
                .setXScrollBarHeight(4)
                .setXBarStyle(GuiTextures.SLIDER_BACKGROUND, GuiTextures.BUTTON)
                .setScrollable(true)
                .setDraggable(true)
                .setScrollWheelDirection(DraggableScrollableWidgetGroup.ScrollWheelDirection.HORIZONTAL);
        this.candidates = new DraggableScrollableWidgetGroup(3, 108, 154, 22)
                .setXScrollBarHeight(4)
                .setXBarStyle(GuiTextures.SLIDER_BACKGROUND, GuiTextures.BUTTON)
                .setScrollable(true)
                .setDraggable(true)
                .setScrollWheelDirection(DraggableScrollableWidgetGroup.ScrollWheelDirection.HORIZONTAL);

        rebuildPreview();

        addWidget(requiredBlocks);
        addWidget(candidates);
        addWidget(new ImageWidget(3, 3, 154, 10,
                new TextTexture(definition.getDescriptionId(), -1)
                        .setType(TextTexture.TextType.ROLL)
                        .setWidth(154)
                        .setDropShadow(true)));
        addWidget(new ButtonWidget(138, 30, 18, 18,
                new GuiTextureGroup(new ColorRectTexture(0xFF555555),
                        new TextTexture("P").setSupplier(this::getPatternLabel)),
                click -> cyclePattern()).setHoverBorderTexture(1, -1));
        addWidget(new ButtonWidget(138, 52, 18, 18,
                new GuiTextureGroup(new ColorRectTexture(0xFF555555),
                        new TextTexture("L").setSupplier(this::getLayerLabel)),
                click -> cycleLayer()).setHoverBorderTexture(1, -1));
    }

    private static List<PreviewVariant> createVariants(MultiblockMachineDefinition definition) {
        List<List<PreviewVariant>> variantsByPattern = new ArrayList<>();
        definition.getStructurePatterns().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> {
                    if (variantsByPattern.size() >= MAX_TOTAL_VARIANTS) return;
                    IBlockPattern pattern = entry.getValue().get();
                    if (pattern == null) return;

                    List<PreviewVariant> patternVariants = new ArrayList<>();
                    if (pattern instanceof BlockPattern blockPattern) {
                        addBlockPatternVariants(patternVariants, entry.getKey(), blockPattern.getSlices(), 0,
                                new LinkedHashMap<>());
                    } else if (pattern instanceof ExpandablePattern expandablePattern) {
                        if (expandablePattern.getBoundsConstraints() == null) return;
                        List<IntIntPair> constraints = expandablePattern.getBoundsConstraints().apply();
                        if (constraints == null) return;
                        addExpandableVariants(patternVariants, entry.getKey(), constraints, 0, new ArrayList<>());
                    } else {
                        patternVariants.add(new PreviewVariant(entry.getKey(), Map.of(), List.of()));
                    }
                    if (!patternVariants.isEmpty()) variantsByPattern.add(patternVariants);
                });

        List<PreviewVariant> result = new ArrayList<>();
        for (List<PreviewVariant> patternVariants : variantsByPattern) {
            if (result.size() >= MAX_TOTAL_VARIANTS) break;
            result.add(patternVariants.getFirst());
        }

        for (int variantIndex = 1; result.size() < MAX_TOTAL_VARIANTS; variantIndex++) {
            boolean addedVariant = false;
            for (List<PreviewVariant> patternVariants : variantsByPattern) {
                if (variantIndex >= patternVariants.size()) continue;
                result.add(patternVariants.get(variantIndex));
                addedVariant = true;
                if (result.size() >= MAX_TOTAL_VARIANTS) break;
            }
            if (!addedVariant) break;
        }

        if (result.isEmpty()) {
            result.add(new PreviewVariant(DEFAULT_STRUCTURE, Map.of(), List.of()));
        }
        return List.copyOf(result);
    }

    private static void addBlockPatternVariants(List<PreviewVariant> variants, String structureName,
                                                PatternSlice[] slices, int sliceIndex,
                                                Map<Integer, Integer> repeats) {
        if (variants.size() >= MAX_VARIANTS_PER_PATTERN) return;
        if (sliceIndex == slices.length) {
            variants.add(new PreviewVariant(structureName, Map.copyOf(repeats), List.of()));
            return;
        }

        PatternSlice slice = slices[sliceIndex];
        for (int repeat = slice.getMinRepeats(); repeat <= slice.getMaxRepeats(); repeat++) {
            repeats.put(sliceIndex, repeat);
            addBlockPatternVariants(variants, structureName, slices, sliceIndex + 1, repeats);
            if (variants.size() >= MAX_VARIANTS_PER_PATTERN || repeat == Integer.MAX_VALUE) break;
        }
        repeats.remove(sliceIndex);
    }

    private static void addExpandableVariants(List<PreviewVariant> variants, String structureName,
                                              List<IntIntPair> constraints, int dimensionIndex,
                                              List<Integer> dimensions) {
        if (variants.size() >= MAX_VARIANTS_PER_PATTERN) return;
        if (dimensionIndex == constraints.size()) {
            variants.add(new PreviewVariant(structureName, Map.of(), List.copyOf(dimensions)));
            return;
        }

        IntIntPair constraint = constraints.get(dimensionIndex);
        int minimum = constraint.left();
        int maximum = constraint.right();
        for (int dimension = minimum; dimension <= maximum; dimension++) {
            dimensions.add(dimension);
            addExpandableVariants(variants, structureName, constraints, dimensionIndex + 1, dimensions);
            dimensions.remove(dimensions.size() - 1);
            if (variants.size() >= MAX_VARIANTS_PER_PATTERN || dimension == Integer.MAX_VALUE) break;
        }
    }

    private static int findDefaultVariant(List<PreviewVariant> variants) {
        for (int i = 0; i < variants.size(); i++) {
            PreviewVariant variant = variants.get(i);
            if (DEFAULT_STRUCTURE.equals(variant.structureName())) return i;
        }
        return 0;
    }

    private PreviewVariant selectedVariant() {
        return variants.get(selectedVariantIndex);
    }

    private String getPatternLabel() {
        return "P:" + (selectedVariantIndex + 1);
    }

    private void cyclePattern() {
        if (variants.size() < 2) return;
        selectedVariantIndex = (selectedVariantIndex + 1) % variants.size();
        selectedLayer = -1;
        clearCandidates();
        rebuildPreview();
    }

    private String getLayerLabel() {
        return selectedLayer < 0 || layers.isEmpty() ? "ALL" : "L:" + selectedLayer;
    }

    private void cycleLayer() {
        if (layers.isEmpty()) return;
        selectedLayer++;
        if (selectedLayer >= layers.size()) selectedLayer = -1;
        renderLayer();
    }

    private void rebuildPreview() {
        PreviewVariant variant = selectedVariant();
        schema = new MultiblockSchemaInfo(definition);
        var patternSupplier = definition.getStructurePatterns().get(variant.structureName());
        IBlockPattern pattern = patternSupplier == null ? null : patternSupplier.get();
        boolean canBuildSchema = pattern != null &&
                (!(pattern instanceof ExpandablePattern expandablePattern) ||
                        expandablePattern.getBoundsConstraints() != null);
        if (canBuildSchema) {
            variant.sliceRepeats().forEach((slice, repeats) -> schema.getUserSliceRepeats().put(slice, repeats));
            schema.getUserDimensions().addAll(variant.dimensions());
            schema.refreshSchema(definition, variant.structureName(), frontFacing, upFacing, false, null);
        }
        structure = new LinkedHashMap<>(schema.getStructureBlocks());
        layers = structure.keySet().stream().map(BlockPos::getY).distinct()
                .sorted(Comparator.naturalOrder()).toList();
        if (selectedLayer >= layers.size()) selectedLayer = -1;

        previewWorld = new TrackedDummyWorld();
        structure.forEach((pos, info) -> previewWorld.addBlock(pos,
                com.lowdragmc.lowdraglib.utils.BlockInfo.fromBlockState(info.getBlockState())));
        if (structure.isEmpty()) {
            previewWorld.addBlock(BlockPos.ZERO,
                    com.lowdragmc.lowdraglib.utils.BlockInfo.fromBlockState(definition.defaultBlockState()));
        }

        if (scene != null) removeWidget(scene);
        scene = new SceneWidget(3, 3, 150, 125, previewWorld);
        scene.useOrtho(true)
                .setOrthoRange(getPreviewRange())
                .setScalable(true)
                .setDraggable(true)
                .setRenderFacing(false)
                .setRenderSelect(true)
                .setOnSelected(this::onPositionSelected);
        addWidget(scene);
        renderLayer();
        rebuildRequiredBlocks();
    }

    private float getPreviewRange() {
        if (structure.isEmpty()) return 1.0f;
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (BlockPos pos : structure.keySet()) {
            minX = Math.min(minX, pos.getX());
            minY = Math.min(minY, pos.getY());
            minZ = Math.min(minZ, pos.getZ());
            maxX = Math.max(maxX, pos.getX());
            maxY = Math.max(maxY, pos.getY());
            maxZ = Math.max(maxZ, pos.getZ());
        }
        int extent = Math.max(maxX - minX + 1, Math.max(maxY - minY + 1, maxZ - minZ + 1));
        return Math.max(1.0f, extent * 0.6f);
    }

    private void renderLayer() {
        if (scene == null) return;
        if (structure.isEmpty()) {
            scene.setRenderedCore(List.of(BlockPos.ZERO), null);
        } else if (selectedLayer < 0) {
            scene.setRenderedCore(List.copyOf(structure.keySet()), null);
        } else {
            int y = layers.get(selectedLayer);
            scene.setRenderedCore(structure.keySet().stream()
                    .filter(pos -> pos.getY() == y).toList(), null);
        }
    }

    private void rebuildRequiredBlocks() {
        requiredBlocks.clearAllWidgets();
        Map<ItemStackKey, Integer> counts = new LinkedHashMap<>();
        for (var entry : structure.entrySet()) {
            BlockPos pos = entry.getKey();
            BlockState state = previewWorld.getBlockState(pos);
            if (state.isAir()) continue;

            ItemStack stack = state.getBlock().getCloneItemStack(previewWorld, pos, state);
            if (stack.isEmpty() && !state.getFluidState().isEmpty()) {
                Fluid fluid = state.getFluidState().getType();
                stack = fluid.getBucket().getDefaultInstance();
            }
            if (!stack.isEmpty()) counts.merge(new ItemStackKey(stack), 1, Integer::sum);
        }

        ItemStackHandler handler = new ItemStackHandler(counts.size());
        int index = 0;
        for (var entry : counts.entrySet()) {
            ItemStack[] alternatives = entry.getKey().getItemStack();
            if (alternatives.length == 0 || alternatives[0].isEmpty()) continue;
            ItemStack display = alternatives[0].copy();
            display.setCount(entry.getValue());
            handler.setStackInSlot(index, display);
            requiredBlocks.addWidget(new SlotWidget(handler, index, 4 + index * 18, 0, false, false)
                    .setIngredientIO(IngredientIO.INPUT)
                    .setOnAddedTooltips((slot, tooltips) -> tooltips.add(
                            Component.literal(display.getHoverName().getString() + " x" + entry.getValue()))));
            index++;
        }
    }

    private void onPositionSelected(BlockPos pos, Direction facing) {
        PreviewVariant variant = selectedVariant();
        var patternSupplier = definition.getStructurePatterns().get(variant.structureName());
        IBlockPattern pattern = patternSupplier == null ? null : patternSupplier.get();
        AbstractStructureHelper helper = schema.getStructureHelper();
        if (helper == null || pattern == null) {
            clearCandidates();
            return;
        }

        MultiPredicate predicate = helper.getPredicateFromPos(pattern, pos, frontFacing, upFacing, false);
        if (predicate == null) {
            clearCandidates();
            return;
        }

        candidates.clearAllWidgets();
        List<List<ItemStack>> candidateGroups = new ArrayList<>();
        List<List<Component>> candidateTooltips = new ArrayList<>();
        for (BasePredicate basePredicate : predicate.expand()) {
            List<ItemStack> alternatives = basePredicate.getCandidates().stream()
                    .filter(Objects::nonNull)
                    .map(info -> {
                        ItemStack stack = info.getItemStackForm();
                        if (stack.isEmpty() && !info.getBlockState().getFluidState().isEmpty()) {
                            stack = info.getBlockState().getFluidState().getType().getBucket().getDefaultInstance();
                        }
                        return stack;
                    })
                    .filter(stack -> !stack.isEmpty() && stack.getItem() != Blocks.AIR.asItem())
                    .map(ItemStack::copy)
                    .distinct()
                    .toList();
            if (!alternatives.isEmpty()) {
                candidateGroups.add(alternatives);
                List<Component> tooltips = basePredicate.getRecipeViewerTooltips(predicate);
                candidateTooltips.add(tooltips == null ? List.of()
                        : tooltips.stream().filter(Objects::nonNull).toList());
            }
        }
        if (candidateGroups.isEmpty()) return;

        ItemStackHandler handler = new ItemStackHandler(candidateGroups.size());
        for (int index = 0; index < candidateGroups.size(); index++) {
            List<ItemStack> alternatives = candidateGroups.get(index);
            List<Component> tooltips = candidateTooltips.get(index);
            handler.setStackInSlot(index, alternatives.getFirst());
            candidates.addWidget(new SlotWidget(handler, index, 4 + index * 18, 0, false, false)
                    .setIngredientIO(IngredientIO.INPUT)
                    .setRecipeViewerIngredients(alternatives)
                    .setOnAddedTooltips((slot, addedTooltips) -> addedTooltips.addAll(tooltips)));
        }
    }

    private void clearCandidates() {
        candidates.clearAllWidgets();
    }

    private record PreviewVariant(String structureName, Map<Integer, Integer> sliceRepeats,
                                  List<Integer> dimensions) {}
}
