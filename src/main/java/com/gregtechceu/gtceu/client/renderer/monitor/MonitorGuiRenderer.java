package com.gregtechceu.gtceu.client.renderer.monitor;

import com.gregtechceu.gtceu.common.machine.multiblock.electric.CentralMonitorMachine;
import com.gregtechceu.gtceu.common.machine.multiblock.electric.monitor.MonitorGroup;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.datafixers.util.Pair;

/**
 * LDLib 1.x fallback renderer for a remote GUI module.
 * It displays the target block identity without opening a second screen inside the monitor render pass.
 */
public class MonitorGuiRenderer implements IMonitorRenderer {

    private final Level targetLevel;
    private final BlockPos targetPos;

    public MonitorGuiRenderer(Pair<Level, BlockPos> target) {
        this.targetLevel = target.getFirst();
        this.targetPos = target.getSecond();
    }

    @Override
    public void render(CentralMonitorMachine machine, MonitorGroup group, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        if (targetPos == null || targetLevel == null || group.isEmpty()) return;
        Component title = targetLevel.getBlockState(targetPos).getBlock().getName();
        poseStack.pushPose();
        poseStack.scale(1.0f / 144.0f, 1.0f / 144.0f, 1.0f / 144.0f);
        Minecraft.getInstance().font.drawInBatch(title, 8, 8, 0xFFFFFF, false,
                poseStack.last().pose(), buffer, net.minecraft.client.gui.Font.DisplayMode.NORMAL,
                0, packedLight);
        Minecraft.getInstance().font.drawInBatch(Component.literal("Remote GUI preview unavailable"),
                8, 24, 0xAAAAAA, false, poseStack.last().pose(), buffer,
                net.minecraft.client.gui.Font.DisplayMode.NORMAL, 0, packedLight);
        poseStack.popPose();
    }
}
