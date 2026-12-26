package com.gregtechceu.gtceu.api.gui.widget;

import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.mui.MultiblockSchemaInfo;
import com.gregtechceu.gtceu.api.multiblock.MultiPredicate;
import com.gregtechceu.gtceu.api.multiblock.pattern.IBlockPattern;
import com.gregtechceu.gtceu.api.multiblock.util.AbstractStructureHelper;
import com.gregtechceu.gtceu.api.multiblock.util.BlockInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
import com.lowdragmc.lowdraglib.utils.TrackedDummyWorld;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine.DEFAULT_STRUCTURE;

/**
 * LDLib 1.x port of the 7.0.2 multiblock pattern preview.
 *
 * <p>
 * The preview is generated from the active multiblock pattern and its
 * structure helper. It keeps the original scene, layer selector, horizontal
 * required-block list, and predicate candidate inspection workflow.
 * </p>
 */
public class PatternPreviewWidget extends WidgetGroup {

    private static final int WIDTH = 160;
    private static final int HEIGHT = 160;

    private final MultiblockMachineDefinition definition;
    private MultiblockSchemaInfo schema;
    private final List<String> structureNames;
    private int selectedStructureIndex;
    private final Direction frontFacing;
    private final Direction upFacing = Direction.UP;
    private final DraggableScrollableWidgetGroup requiredBlocks;
    private final DraggableScrollableWidgetGroup candidates;
    private SceneWidget scene;
    private Map<BlockPos, BlockInfo> structure = Map.of();
    private List<Integer> layers = List.of();
    private int selectedLayer = -1;
    private List<Component> selectedPredicateTooltips = List.of();

    public static PatternPreviewWidget getPatternWidget(MultiblockMachineDefinition definition) {
        return new PatternPreviewWidget(definition);
    }

    protected PatternPreviewWidget(MultiblockMachineDefinition definition) {
        super(0, 0, WIDTH, HEIGHT);
        setClientSideWidget();
        this.definition = Objects.requireNonNull(definition);
        this.frontFacing = definition.getRotationState().defaultDirection;
        this.structureNames = definition.getStructurePatterns().keySet().stream().sorted().toList();
        this.selectedStructureIndex = Math.max(0, structureNames.indexOf(DEFAULT_STRUCTURE));
        this.schema = new MultiblockSchemaInfo(definition);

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
                        new TextTexture("L").setSupplier(this::getLayerLabel)),
                click -> cycleLayer()).setHoverBorderTexture(1, -1));
        addWidget(new ButtonWidget(138, 52, 18, 18,
                new GuiTextureGroup(new ColorRectTexture(0xFF555555),
                        new TextTexture("S").setSupplier(this::getStructureLabel)),
                click -> cycleStructure()).setHoverBorderTexture(1, -1));
    }

    private String getStructureLabel() {
        if (structureNames.isEmpty()) return "-";
        String name = structureNames.get(selectedStructureIndex);
        return name.length() > 2 ? name.substring(0, 2).toUpperCase(java.util.Locale.ROOT) : name.toUpperCase(java.util.Locale.ROOT);
    }

    private void cycleStructure() {
        if (structureNames.size() < 2) return;
        selectedStructureIndex = (selectedStructureIndex + 1) % structureNames.size();
        schema = new MultiblockSchemaInfo(definition);
        selectedLayer = -1;
        clearCandidates();
        rebuildPreview();
    }

    private String getLayerLabel() {
        return selectedLayer < 0 || layers.isEmpty() ? "ALL" : Integer.toString(layers.get(selectedLayer));
    }

    private void cycleLayer() {
        if (layers.isEmpty()) return;
        selectedLayer++;
        if (selectedLayer >= layers.size()) selectedLayer = -1;
        renderLayer();
    }

    private void rebuildPreview() {
        String structureName = structureNames.isEmpty() ? DEFAULT_STRUCTURE : structureNames.get(selectedStructureIndex);
        schema.refreshSchema(definition, structureName, frontFacing, upFacing, false, null);
        structure = new LinkedHashMap<>(schema.getStructureBlocks());
        layers = structure.keySet().stream().map(BlockPos::getY).distinct()
                .sorted(Comparator.naturalOrder()).toList();
        if (selectedLayer >= layers.size()) selectedLayer = -1;

        TrackedDummyWorld world = new TrackedDummyWorld();
        structure.forEach((pos, info) -> world.addBlock(pos,
                com.lowdragmc.lowdraglib.utils.BlockInfo.fromBlockState(info.getBlockState())));
        if (structure.isEmpty()) {
            world.addBlock(BlockPos.ZERO,
                    com.lowdragmc.lowdraglib.utils.BlockInfo.fromBlockState(definition.defaultBlockState()));
        }

        if (scene != null) removeWidget(scene);
        scene = new SceneWidget(3, 3, 150, 125, world);
        scene.useOrtho(true)
                .setOrthoRange(getPreviewRange())
                .setScalable(false)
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
        Map<Block, Integer> counts = new LinkedHashMap<>();
        structure.values().forEach(info -> {
            if (info != null && !info.isAir()) {
                counts.merge(info.getBlockState().getBlock(), 1, Integer::sum);
            }
        });
        ItemStackHandler handler = new ItemStackHandler(counts.size());
        int index = 0;
        for (var entry : counts.entrySet()) {
            handler.setStackInSlot(index, new ItemStack(entry.getKey(), entry.getValue()));
            requiredBlocks.addWidget(new SlotWidget(handler, index, 4 + index * 18, 0, false, false)
                    .setIngredientIO(IngredientIO.INPUT));
            index++;
        }
    }

    private void onPositionSelected(BlockPos pos, Direction facing) {
        String structureName = structureNames.isEmpty() ? DEFAULT_STRUCTURE : structureNames.get(selectedStructureIndex);
        var patternSupplier = definition.getStructurePatterns().get(structureName);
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

        selectedPredicateTooltips = predicate.getDescriptiveContents();
        List<ItemStack> stacks = predicate.getCandidates().stream()
                .flatMap(List::stream)
                .filter(Objects::nonNull)
                .map(BlockInfo::getBlockState)
                .map(state -> state.getBlock().asItem().getDefaultInstance())
                .filter(stack -> !stack.isEmpty() && stack.getItem() != Blocks.AIR.asItem())
                .toList();
        candidates.clearAllWidgets();
        if (stacks.isEmpty()) return;

        ItemStackHandler handler = new ItemStackHandler(stacks.size());
        for (int index = 0; index < stacks.size(); index++) {
            handler.setStackInSlot(index, stacks.get(index));
            candidates.addWidget(new SlotWidget(handler, index, 4 + index * 18, 0, false, false)
                    .setIngredientIO(IngredientIO.INPUT)
                    .setOnAddedTooltips((slot, tooltips) -> tooltips.addAll(selectedPredicateTooltips)));
        }
    }

    private void clearCandidates() {
        selectedPredicateTooltips = List.of();
        candidates.clearAllWidgets();
    }
}
