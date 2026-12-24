package com.gregtechceu.gtceu.integration.recipeviewer.widgets;

import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.multiblock.MultiPredicate;
import com.gregtechceu.gtceu.api.multiblock.util.BlockInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Items;

import com.lowdragmc.lowdraglib.gui.texture.ItemStackTexture;
import com.lowdragmc.lowdraglib.gui.texture.TextTexture;
import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.SceneWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.utils.TrackedDummyWorld;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Interactive multiblock structure preview shared by JEI and EMI.
 *
 * <p>
 * Layer filtering and alternative-block selection are backed by the same
 * structure helper used by the multiblock pattern, not a display-only mock.
 * </p>
 */
public class MultiblockPreviewWidget extends WidgetGroup {

    private final MultiblockMachineDefinition definition;
    private final int previewWidth;
    private final int previewHeight;
    private SceneWidget scene;
    private WidgetGroup controls;
    private Map<BlockPos, BlockInfo> structure;
    private List<Integer> layers;
    private List<BlockInfo> candidates = List.of();
    private MultiblockSchemaInfo multiblockSchemaInfo;
    private boolean flipped;
    private Direction frontFacing;
    private Direction upFacing;
    private int selectedLayer = -1;
    private int selectedCandidate;
    private BlockPos selectedPos;
    private String selectedBlockName = "Select a block to inspect";

    public MultiblockPreviewWidget(MultiblockMachineDefinition definition, MultiblockSchemaInfo schemaInfo,
                                   int width, int height, boolean terminal) {
        super(0, 0, width, height);
        this.definition = definition;
        this.previewWidth = width;
        this.previewHeight = height;
        this.multiblockSchemaInfo = schemaInfo == null ? MultiblockSchemaInfo.getOrCreate(definition) : schemaInfo;
        this.frontFacing = definition.getRotationState().defaultDirection;
        this.upFacing = Direction.UP;
        this.controls = new WidgetGroup(0, 0, width, height);

        controls.addWidget(new LabelWidget(4, 4, definition.asStack().getHoverName().getString()));
        controls.addWidget(new LabelWidget(4, 20, () -> selectedBlockName));

        // Item-backed icon buttons keep the preview controls recognizable at
        // every recipe-viewer scale while the adjacent labels expose current state.
        controls.addWidget(new ButtonWidget(4, height - 36, 16, 14,
                new ItemStackTexture(Items.COMPASS), clickData -> cycleFrontFacing()));
        controls.addWidget(new LabelWidget(22, height - 36, this::getFrontLabel));
        controls.addWidget(new ButtonWidget(66, height - 36, 16, 14,
                new ItemStackTexture(Items.ARROW), clickData -> cycleUpFacing()));
        controls.addWidget(new LabelWidget(84, height - 36, this::getUpLabel));
        controls.addWidget(new ButtonWidget(128, height - 36, 16, 14,
                new ItemStackTexture(Items.SHIELD), clickData -> setFlipped(!this.flipped)));
        controls.addWidget(new LabelWidget(146, height - 36, this::getFlipLabel));
        controls.addWidget(new ButtonWidget(4, height - 18, 16, 14,
                new ItemStackTexture(Items.PAPER), clickData -> cycleLayer()));
        controls.addWidget(new LabelWidget(22, height - 18, this::getLayerLabel));
        controls.addWidget(new ButtonWidget(width / 2 + 2, height - 18, 16, 14,
                new ItemStackTexture(Items.BRICKS), clickData -> cycleCandidate()));
        controls.addWidget(new LabelWidget(width / 2 + 20, height - 18, this::getCandidateLabel));

        rebuildScene();
    }

    private String getLayerLabel() {
        return selectedLayer < 0 || layers.isEmpty() ? "Layer: All" : "Layer: " + layers.get(selectedLayer);
    }

    private String getCandidateLabel() {
        return candidates.isEmpty() ? "Alt: -" : "Alt: " + (selectedCandidate + 1) + "/" + candidates.size();
    }

    private String getFrontLabel() {
        return "Front: " + frontFacing.getName().substring(0, 1).toUpperCase(java.util.Locale.ROOT);
    }

    private String getUpLabel() {
        return "Up: " + upFacing.getName().substring(0, 1).toUpperCase(java.util.Locale.ROOT);
    }

    private String getFlipLabel() {
        return flipped ? "Flip: On" : "Flip: Off";
    }

    private void cycleFrontFacing() {
        Direction[] horizontal = { Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST };
        int current = 0;
        for (int i = 0; i < horizontal.length; i++) {
            if (horizontal[i] == frontFacing) {
                current = i;
                break;
            }
        }
        setFrontFacing(horizontal[(current + 1) % horizontal.length]);
    }

    private void cycleUpFacing() {
        setUpFacing(upFacing == Direction.UP ? Direction.DOWN : Direction.UP);
    }

    private void cycleLayer() {
        if (layers.isEmpty()) return;
        selectedLayer++;
        if (selectedLayer >= layers.size()) selectedLayer = -1;
        renderSelectedLayer();
    }

    private void cycleCandidate() {
        if (selectedPos == null || candidates.isEmpty()) return;
        selectedCandidate = (selectedCandidate + 1) % candidates.size();
        multiblockSchemaInfo.setBlockPreference(selectedPos, candidates.get(selectedCandidate),
                frontFacing, upFacing, flipped);
        rebuildScene();
    }

    private void onBlockSelected(BlockPos pos, Direction facing) {
        selectedPos = pos.immutable();
        BlockInfo selectedInfo = structure.get(pos);
        selectedBlockName = selectedInfo == null ? "Selected: " + pos.toShortString() :
                selectedInfo.getBlockState().getBlock().getName().getString();
        MultiPredicate predicate = multiblockSchemaInfo.getPredicate(pos, frontFacing, upFacing, flipped);
        if (predicate == null) {
            candidates = List.of();
            selectedCandidate = 0;
            return;
        }
        candidates = predicate.getCandidates().stream()
                .flatMap(List::stream)
                .filter(candidate -> candidate != null && !candidate.isAir())
                .distinct()
                .toList();
        selectedCandidate = 0;
    }

    private void rebuildScene() {
        if (scene != null) removeWidget(scene);

        structure = multiblockSchemaInfo.getStructureBlocks();
        layers = new ArrayList<>(structure.keySet().stream().map(BlockPos::getY).distinct().toList());
        layers.sort(Comparator.naturalOrder());
        if (selectedLayer >= layers.size()) selectedLayer = -1;

        TrackedDummyWorld world = new TrackedDummyWorld();
        structure.forEach((pos, info) -> world.addBlock(pos,
                com.lowdragmc.lowdraglib.utils.BlockInfo.fromBlockState(info.getBlockState())));
        if (structure.isEmpty()) {
            world.addBlock(BlockPos.ZERO,
                    com.lowdragmc.lowdraglib.utils.BlockInfo.fromBlockState(definition.getBlock().defaultBlockState()));
        }

        var worldSize = world.getSize();
        float structureExtent = Math.max(1.0f,
                Math.max(worldSize.x, Math.max(worldSize.y, worldSize.z)));
        float previewRange = structureExtent * 0.6f;
        int sceneHeight = Math.max(32, previewHeight - 80);
        scene = new SceneWidget(0, 36, previewWidth, sceneHeight, world);
        scene.useOrtho(true).setOrthoRange(previewRange).setScalable(true).setDraggable(true)
                .setRenderFacing(true).setRenderSelect(true)
                .setOnSelected(this::onBlockSelected);
        removeWidget(controls);
        addWidget(scene);
        addWidget(controls);
        renderSelectedLayer();
    }

    private void renderSelectedLayer() {
        if (scene == null) return;
        if (structure.isEmpty()) {
            scene.setRenderedCore(List.of(BlockPos.ZERO), null);
        } else if (selectedLayer < 0) {
            scene.setRenderedCore(List.copyOf(structure.keySet()), null);
        } else {
            int y = layers.get(selectedLayer);
            scene.setRenderedCore(structure.keySet().stream().filter(pos -> pos.getY() == y).toList(), null);
        }
    }

    public MultiblockSchemaInfo getMultiblockSchemaInfo() {
        return multiblockSchemaInfo;
    }

    public void refreshSchema() {
        multiblockSchemaInfo.refreshSchema(frontFacing, upFacing, flipped);
        selectedLayer = -1;
        rebuildScene();
    }

    public void setFlipped(boolean flipped) {
        if (this.flipped == flipped) return;
        this.flipped = flipped;
        refreshSchema();
    }

    public boolean isFlipped() {
        return flipped;
    }

    public void setFrontFacing(Direction facing) {
        if (facing == null || facing == this.frontFacing) return;
        this.frontFacing = facing;
        refreshSchema();
    }

    public Direction getFrontFacing() {
        return frontFacing;
    }

    public void setUpFacing(Direction facing) {
        if (facing == null || facing == this.upFacing) return;
        this.upFacing = facing;
        refreshSchema();
    }

    public Direction getUpFacing() {
        return upFacing;
    }
}
