package com.gregtechceu.gtceu.common.machine.storage;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.item.datacomponents.CreativeMachineInfo;
import com.gregtechceu.gtceu.api.sync_system.annotations.SaveField;
import com.gregtechceu.gtceu.common.data.item.GTDataComponents;
import com.gregtechceu.gtceu.utils.ExtendedUseOnContext;

import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;

import lombok.Getter;

public class CreativeChestMachine extends QuantumChestMachine {

    @Getter
    @SaveField
    private int itemsPerCycle, ticksPerCycle = 1;

    public CreativeChestMachine(BlockEntityCreationInfo info) {
        super(info, GTValues.MAX, -1);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (!isRemote()) autoOutput.setTicksPerCycle(ticksPerCycle);
    }

    @Override
    protected ItemCache createCacheItemHandler() {
        return new InfiniteCache();
    }

    private void updateStored(ItemStack item) {
        stored = item.copyWithCount(1);
        onItemChanged();
    }

    private void setTicksPerCycle(int value) {
        ticksPerCycle = Math.clamp(value, 1, Integer.MAX_VALUE);
        autoOutput.setTicksPerCycle(ticksPerCycle);
        onItemChanged();
    }

    private void setItemsPerCycle(int value) {
        itemsPerCycle = Math.clamp(value, 1, Integer.MAX_VALUE);;
        onItemChanged();
    }

    @Override
    public InteractionResult onUseWithItem(ExtendedUseOnContext context) {
        var heldItem = context.getItemInHand();
        var player = context.getPlayer();

        if (context.getClickedFace() != getFrontFacing() || isRemote()) {
            return InteractionResult.PASS;
        }
        // Clear item if empty hand + shift-rclick
        if (player.getItemInHand(context.getHand()).isEmpty() && player.isShiftKeyDown() && !stored.isEmpty()) {
            updateStored(ItemStack.EMPTY);
            return InteractionResult.SUCCESS;
        }
        return super.onUseWithItem(context);
    }

    @Override
    public com.lowdragmc.lowdraglib.gui.widget.Widget createUIWidget() {
        var group = new com.lowdragmc.lowdraglib.gui.widget.WidgetGroup(0, 0, 176, 131);
        var phantomSlot = new com.lowdragmc.lowdraglib.gui.widget.PhantomSlotWidget(cache, 0, 36, 6);
        phantomSlot.setClearSlotOnRightClick(true);
        phantomSlot.setMaxStackSize(1);
        phantomSlot.setBackgroundTexture(com.gregtechceu.gtceu.api.gui.GuiTextures.SLOT);
        phantomSlot.setChangeListener(this::onItemChanged);
        group.addWidget(phantomSlot);
        group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.LabelWidget(7, 9, "gtceu.creative.chest.item"));
        group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.ImageWidget(
                7, 48, 154, 14, com.gregtechceu.gtceu.api.gui.GuiTextures.DISPLAY));
        group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.TextFieldWidget(
                9, 50, 152, 10, () -> String.valueOf(itemsPerCycle), text -> setItemsPerCycle(text.isEmpty() ? 1 : Integer.parseInt(text)))
                .setMaxStringLength(11).setNumbersOnly(1, Integer.MAX_VALUE));
        group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.LabelWidget(7, 28, "gtceu.creative.chest.ipc"));
        group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.ImageWidget(
                7, 85, 154, 14, com.gregtechceu.gtceu.api.gui.GuiTextures.DISPLAY));
        group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.TextFieldWidget(
                9, 87, 152, 10, () -> String.valueOf(ticksPerCycle), text -> setTicksPerCycle(text.isEmpty() ? 1 : Integer.parseInt(text)))
                .setMaxStringLength(11).setNumbersOnly(1, Integer.MAX_VALUE));
        group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.LabelWidget(7, 65, "gtceu.creative.chest.tpc"));
        group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.SwitchWidget(
                7, 101, 162, 20, (clickData, value) -> setWorkingEnabled(value))
                .setTexture(
                        new com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup(
                                com.lowdragmc.lowdraglib.gui.texture.ResourceBorderTexture.BUTTON_COMMON,
                                new com.lowdragmc.lowdraglib.gui.texture.TextTexture("gtceu.creative.activity.off")),
                        new com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup(
                                com.lowdragmc.lowdraglib.gui.texture.ResourceBorderTexture.BUTTON_COMMON,
                                new com.lowdragmc.lowdraglib.gui.texture.TextTexture("gtceu.creative.activity.on")))
                .setPressed(isWorkingEnabled()));
        return group;
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput componentInput) {
        super.applyImplicitComponents(componentInput);
        CreativeMachineInfo info = componentInput.get(GTDataComponents.CREATIVE_MACHINE_INFO);
        if (info != null) {
            itemsPerCycle = info.outputPerCycle();
            ticksPerCycle = info.ticksPerCycle();
        }
    }

    @Override
    public void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(GTDataComponents.CREATIVE_MACHINE_INFO, new CreativeMachineInfo(itemsPerCycle, ticksPerCycle));
    }

    private class InfiniteCache extends ItemCache {

        public InfiniteCache() {
            super();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return stored;
        }

        @Override
        public void setStackInSlot(int index, ItemStack stack) {
            updateStored(stack);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!stored.isEmpty() && ItemStack.isSameItemSameComponents(stored, stack)) return ItemStack.EMPTY;
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (!stored.isEmpty()) return stored.copyWithCount(itemsPerCycle);
            return ItemStack.EMPTY;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return true;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }
    }
}
