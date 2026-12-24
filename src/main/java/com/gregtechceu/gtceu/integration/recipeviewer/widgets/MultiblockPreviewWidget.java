package com.gregtechceu.gtceu.integration.recipeviewer.widgets;

import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.multiblock.util.BlockInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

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
 * The layer control filters the rendered core without rebuilding the dummy world,
 * so switching slices is cheap and does not leak block entities or world instances.
 * </p>
 */
public class MultiblockPreviewWidget extends WidgetGroup {

    private final MultiblockMachineDefinition definition;
    private final SceneWidget scene;
    private final Map<BlockPos, BlockInfo> structure;
    private final List<Integer> layers;
    private MultiblockSchemaInfo multiblockSchemaInfo;
    private boolean flipped;
    private Direction frontFacing;
    private Direction upFacing;
    private int selectedLayer = -1;

    public MultiblockPreviewWidget(MultiblockMachineDefinition definition, MultiblockSchemaInfo schemaInfo,
                                   int width, int height, boolean terminal) {
        super(0, 0, width, height);
        this.definition = definition;
        this.multiblockSchemaInfo = schemaInfo == null ? MultiblockSchemaInfo.getOrCreate(definition) : schemaInfo;
        this.frontFacing = definition.getRotationState().defaultDirection;
        this.upFacing = Direction.UP;

        this.structure = this.multiblockSchemaInfo.getStructureBlocks();
        this.layers = new ArrayList<>(structure.keySet().stream().map(BlockPos::getY).distinct().toList());
        this.layers.sort(Comparator.naturalOrder());

        addWidget(new LabelWidget(4, 4, definition.asStack().getHoverName().getString()));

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

        int sceneHeight = Math.max(32, height - 42);
        scene = new SceneWidget(0, 20, width, sceneHeight, world);
        scene.useOrtho(true).setOrthoRange(previewRange).setScalable(true).setDraggable(true)
                .setRenderFacing(true).setRenderSelect(true);
        addWidget(scene);

        addWidget(new ButtonWidget(4, height - 18, width - 8, 14,
                new TextTexture("Layer: All").setSupplier(this::getLayerLabel).setWidth(width - 8),
                clickData -> cycleLayer()));

        renderSelectedLayer();
    }

    private String getLayerLabel() {
        return selectedLayer < 0 ? "Layer: All" : "Layer: " + layers.get(selectedLayer);
    }

    private void cycleLayer() {
        if (layers.isEmpty()) return;
        selectedLayer++;
        if (selectedLayer >= layers.size()) selectedLayer = -1;
        renderSelectedLayer();
    }

    private void renderSelectedLayer() {
        if (structure.isEmpty()) {
            scene.setRenderedCore(List.of(BlockPos.ZERO), null);
            return;
        }
        if (selectedLayer < 0) {
            scene.setRenderedCore(List.copyOf(structure.keySet()), null);
            return;
        }
        int y = layers.get(selectedLayer);
        scene.setRenderedCore(structure.keySet().stream().filter(pos -> pos.getY() == y).toList(), null);
    }

    public MultiblockSchemaInfo getMultiblockSchemaInfo() {
        return multiblockSchemaInfo;
    }

    public void refreshSchema() {
        multiblockSchemaInfo = new MultiblockSchemaInfo(definition);
    }

    public void setFlipped(boolean flipped) {
        this.flipped = flipped;
    }

    public boolean isFlipped() {
        return flipped;
    }

    public void setFrontFacing(Direction facing) {
        this.frontFacing = facing;
    }

    public Direction getFrontFacing() {
        return frontFacing;
    }

    public void setUpFacing(Direction facing) {
        this.upFacing = facing;
    }

    public Direction getUpFacing() {
        return upFacing;
    }
}
