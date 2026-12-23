package com.gregtechceu.gtceu.common.machine.misc;

import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.capability.GTCapabilityHelper;
import com.gregtechceu.gtceu.api.item.module.IModularItem;
import com.gregtechceu.gtceu.api.item.module.ModuleContext;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.feature.IFancyUIMachine;
import com.gregtechceu.gtceu.api.sync_system.annotations.SaveField;
import com.gregtechceu.gtceu.api.transfer.item.CustomItemStackHandler;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class EquipmentFoundryMachine extends MetaMachine implements IFancyUIMachine {

    @SaveField
    private final CustomItemStackHandler equipmentSlot;
    @SaveField
    private final CustomItemStackHandler moduleSlots;

    public EquipmentFoundryMachine(BlockEntityCreationInfo info) {
        super(info);
        this.equipmentSlot = new CustomItemStackHandler(1) {

            @Override
            public int getSlotLimit(int slot) {
                return 1;
            }

            @Override
            public void onContentsChanged(int slot) {
                super.onContentsChanged(slot);
                onEquipmentSlotChanged();
            }
        };

        this.equipmentSlot.setFilter(
                stack -> GTCapabilityHelper.getModularItem(stack) != null);

        this.moduleSlots = new CustomItemStackHandler(IModularItem.MAX_MODULE_SLOTS) {

            @Override
            public int getSlotLimit(int slot) {
                return 1;
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return super.isItemValid(slot, stack) && (!isModifierSlotBlocked(slot) || stack.isEmpty()) &&
                        isModuleValid(slot, stack);
            }

            @Override
            public void onContentsChanged(int slot) {
                super.onContentsChanged(slot);
                onModifierSlotChanged(slot);
            }
        };
    }

    public boolean isModuleValid(int slot, ItemStack stack) {
        if (this.getLevel() == null) {
            return false;
        }

        return getLevel().getRecipeManager()
                .getAllRecipesFor(GTRecipeTypes.EQUIPMENT_FOUNDRY_RECIPES.get())
                .stream().anyMatch(recipe -> recipe.value().matches(equipmentSlot.getStackInSlot(0), stack, slot));
    }



    @Override
    public com.lowdragmc.lowdraglib.gui.widget.Widget createUIWidget() {
        var group = new com.lowdragmc.lowdraglib.gui.widget.WidgetGroup(0, 0, 176, 92);
        group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.LabelWidget(4, 4, "Equipment foundry"));
        group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.SlotWidget(equipmentSlot, 0, 4, 38)
                .setBackground(com.gregtechceu.gtceu.api.gui.GuiTextures.SLOT));
        for (int i = 0; i < moduleSlots.getSlots(); i++) {
            group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.SlotWidget(moduleSlots, i,
                    36 + (i % 5) * 26, 18 + (i / 5) * 26)
                    .setBackground(com.gregtechceu.gtceu.api.gui.GuiTextures.SLOT));
        }
        return group;
    }

    public boolean isModifierSlotBlocked(int slot) {
        ItemStack equipment = equipmentSlot.getStackInSlot(0);
        IModularItem modularItem = GTCapabilityHelper.getModularItem(equipment);
        if (modularItem == null) return true;
        ModuleContext module = modularItem.getModuleContextForSlot(slot);
        if (module != null) return !module.getModule().canRemove(module);
        return modularItem.getSlots().size() <= slot;
    }

    public void onEquipmentSlotChanged() {
        ItemStack stack = equipmentSlot.getStackInSlot(0);
        if (stack.isEmpty()) {
            moduleSlots.clear();
        } else {
            IModularItem modularItem = GTCapabilityHelper.getModularItem(stack);
            if (modularItem == null) return;
            for (int i = 0; i < IModularItem.MAX_MODULE_SLOTS; i++) {
                var data = modularItem.getModuleContextForSlot(i);
                if (data != null) data.getModule().updateModuleItem(data);
                moduleSlots.setStackInSlotNoCallback(i,
                        data == null ? ItemStack.EMPTY : data.getData().getModuleItem());
            }
        }
    }

    public void onModifierSlotChanged(int slot) {
        if (getLevel() == null || getLevel().isClientSide) {
            return;
        }

        ItemStack stack = equipmentSlot.getStackInSlot(0);
        if (stack.isEmpty()) {
            return;
        }
        IModularItem modularItem = GTCapabilityHelper.getModularItem(stack);
        ModuleContext prevModule = modularItem == null ? null : modularItem.getModuleContextForSlot(slot);
        if (prevModule != null) modularItem.detach(slot);

        ItemStack newModule = moduleSlots.getStackInSlot(slot);
        if (newModule.isEmpty()) return;

        var equipmentItem = equipmentSlot.getStackInSlot(0);
        for (var recipe : getLevel().getRecipeManager()
                .getAllRecipesFor(GTRecipeTypes.EQUIPMENT_FOUNDRY_RECIPES.get())) {
            if (recipe.value().matches(equipmentItem, newModule, slot)) {
                recipe.value().applyToItem(equipmentItem, newModule, slot);
                break;
            }
        }
    }

    @Override
    public void onMachineDestroyed() {
        equipmentSlot.dropInventoryInWorld(getLevel(), getBlockPos());
    }

    @Override
    public @Nullable IItemHandlerModifiable getItemHandlerCap(@Nullable Direction side, boolean useCoverCapability) {
        if (side == null) return super.getItemHandlerCap(null, useCoverCapability);
        if (side.getAxis().isVertical()) return equipmentSlot;
        if (side.getAxis().isHorizontal()) return moduleSlots;
        return null;
    }

}
