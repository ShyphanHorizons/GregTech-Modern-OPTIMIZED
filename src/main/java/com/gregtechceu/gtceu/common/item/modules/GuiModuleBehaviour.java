package com.gregtechceu.gtceu.common.item.modules;

import com.gregtechceu.gtceu.api.item.component.IMonitorModuleItem;
import com.gregtechceu.gtceu.client.renderer.monitor.IMonitorRenderer;
import com.gregtechceu.gtceu.client.renderer.monitor.MonitorGuiRenderer;
import com.gregtechceu.gtceu.common.machine.multiblock.electric.CentralMonitorMachine;
import com.gregtechceu.gtceu.common.machine.multiblock.electric.monitor.MonitorGroup;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import com.mojang.datafixers.util.Pair;

import java.util.HashMap;
import java.util.Map;

public class GuiModuleBehaviour implements IMonitorModuleItem {

    private final Map<Pair<Level, BlockPos>, MonitorGuiRenderer> renderers = new HashMap<>();

    @Override
    public IMonitorRenderer getRenderer(ItemStack stack, CentralMonitorMachine machine, MonitorGroup group) {
        return renderers.computeIfAbsent(
                Pair.of(group.getTargetLevel(machine.getLevel()), group.getTarget(machine.getLevel())),
                MonitorGuiRenderer::new);
    }

}
