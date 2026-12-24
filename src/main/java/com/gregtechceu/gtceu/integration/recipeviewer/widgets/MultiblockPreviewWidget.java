package com.gregtechceu.gtceu.integration.recipeviewer.widgets;

import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.multiblock.util.BlockInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.SceneWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.utils.TrackedDummyWorld;

import java.util.List;

/**
 * LDLib multiblock information preview. The controller block is rendered in a scene;
 * the schema summary is also exposed to JEI/EMI for ingredient filtering.
 */
public class MultiblockPreviewWidget extends WidgetGroup {

    private final MultiblockMachineDefinition definition;
    private MultiblockSchemaInfo multiblockSchemaInfo;
    private boolean flipped;
    private Direction frontFacing;
    private Direction upFacing;

    public MultiblockPreviewWidget(MultiblockMachineDefinition definition, MultiblockSchemaInfo schemaInfo,
                                   int width, int height, boolean terminal) {
        super(0, 0, width, height);
        this.definition = definition;
        this.multiblockSchemaInfo = schemaInfo == null ? MultiblockSchemaInfo.getOrCreate(definition) : schemaInfo;
        this.frontFacing = definition.getRotationState().defaultDirection;
        this.upFacing = Direction.UP;

        addWidget(new LabelWidget(4, 4, definition.asStack().getHoverName().getString()));
        TrackedDummyWorld world = new TrackedDummyWorld();
        var structure = this.multiblockSchemaInfo.getStructureBlocks();
        structure.forEach((pos, info) -> world.addBlock(pos,
                com.lowdragmc.lowdraglib.utils.BlockInfo.fromBlockState(info.getBlockState())));
        if (structure.isEmpty()) {
            world.addBlock(BlockPos.ZERO, com.lowdragmc.lowdraglib.utils.BlockInfo.fromBlockState(definition.getBlock().defaultBlockState()));
        }
        var worldSize = world.getSize();
        float structureExtent = Math.max(1.0f,
                Math.max(worldSize.x, Math.max(worldSize.y, worldSize.z)));
        float previewRange = structureExtent * 0.6f;

        SceneWidget scene = new SceneWidget(0, 20, width, Math.max(40, height - 20), world);
        scene.useOrtho(true).setOrthoRange(previewRange).setScalable(true).setDraggable(true)
                .setRenderFacing(false).setRenderSelect(true);
        addWidget(scene);
        scene.setRenderedCore(structure.isEmpty() ? List.of(BlockPos.ZERO) : List.copyOf(structure.keySet()), null);
    }

    public MultiblockSchemaInfo getMultiblockSchemaInfo() {
        return multiblockSchemaInfo;
    }

    public void refreshSchema() {
        if (multiblockSchemaInfo == null) multiblockSchemaInfo = new MultiblockSchemaInfo(definition);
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
