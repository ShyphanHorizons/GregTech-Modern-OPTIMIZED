package com.gregtechceu.gtceu.common.item.behavior;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.item.component.IAddInformation;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.trait.notifiable.NotifiableItemStackHandler;
import com.gregtechceu.gtceu.api.item.component.IItemUIFactory;
import com.gregtechceu.gtceu.common.data.GTItems;
import com.gregtechceu.gtceu.common.data.item.GTDataComponents;
import com.gregtechceu.gtceu.common.machine.trait.ProgrammableCircuitSlotTrait;
import com.gregtechceu.gtceu.config.ConfigHolder;

import net.minecraft.network.chat.Component;
import com.lowdragmc.lowdraglib.gui.factory.HeldItemUIFactory;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.gregtechceu.gtceu.api.gui.widget.IntInputWidget;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.entity.BlockEntity;


import java.util.List;

public class IntCircuitBehaviour implements IAddInformation, IItemUIFactory {

    public static final int CIRCUIT_MAX = 32;

    public static ItemStack stack(int configuration) {
        return stack(configuration, 1);
    }

    public static ItemStack stack(int configuration, int count) {
        var stack = GTItems.PROGRAMMED_CIRCUIT.asStack(count);
        setCircuitConfiguration(stack, configuration);
        return stack;
    }

    public static void setCircuitConfiguration(ItemStack itemStack, int configuration) {
        if (configuration < 0 || configuration > CIRCUIT_MAX) {
            GTCEu.LOGGER.error("Given circuit configuration %d is out of range!".formatted(configuration));
            configuration = 0;
        }
        itemStack.set(GTDataComponents.CIRCUIT_CONFIG, configuration);
    }

    public static int getCircuitConfiguration(ItemStack itemStack) {
        return itemStack.getOrDefault(GTDataComponents.CIRCUIT_CONFIG, 0);
    }

    public static boolean isIntegratedCircuit(ItemStack itemStack) {
        return GTItems.PROGRAMMED_CIRCUIT.isIn(itemStack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltipComponents,
                                TooltipFlag isAdvanced) {
        int configuration = getCircuitConfiguration(stack);
        tooltipComponents.add(Component.translatable("item.gtceu.int_circuit.configuration", configuration));
    }

    @Override
    public ModularUI createUI(Player player, HeldItemUIFactory.HeldItemHolder holder) {
        ItemStack held = holder.getHeld();
        WidgetGroup group = new WidgetGroup(0, 0, 176, 54);
        group.addWidget(new LabelWidget(4, 4, "Programmed circuit"));
        group.addWidget(new IntInputWidget(4, 24, 168, 20,
                () -> getCircuitConfiguration(held),
                value -> setCircuitConfiguration(held, value)));
        ModularUI ui = new ModularUI(holder, player);
        ui.mainGroup.addWidget(group);
        return ui;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var stack = context.getItemInHand();
        int circuitSetting = getCircuitConfiguration(stack);
        BlockEntity entity = context.getLevel().getBlockEntity(context.getClickedPos());
        if (entity instanceof MetaMachine machine && context.isSecondaryUseActive()) {

            if (!ConfigHolder.INSTANCE.machines.ghostCircuit) {
                boolean inserted = false;
                for (var handler : machine.getTraits(NotifiableItemStackHandler.class)) {
                    for (int i = 0; i < handler.getSlots(); i++) {
                        if (handler.insertItem(i, stack.copyWithCount(1), false).isEmpty()) {
                            inserted = true;
                            break;
                        }
                    }
                    if (inserted) break;
                }
                if (inserted) stack.shrink(1);
            }

            machine.getTraitOptional(ProgrammableCircuitSlotTrait.class)
                    .ifPresent(t -> t.setCurrentCircuit(circuitSetting));
            return InteractionResult.SUCCESS;
        }
        return IItemUIFactory.super.useOn(context);
    }
}
