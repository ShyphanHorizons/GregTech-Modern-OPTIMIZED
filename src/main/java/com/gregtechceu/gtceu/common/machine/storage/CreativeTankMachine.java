package com.gregtechceu.gtceu.common.machine.storage;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.sync_system.annotations.SaveField;
import com.gregtechceu.gtceu.api.transfer.fluid.CustomFluidTank;
import com.gregtechceu.gtceu.utils.ExtendedUseOnContext;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import lombok.Getter;

public class CreativeTankMachine extends QuantumTankMachine {

    @Getter
    @SaveField
    private int mBPerCycle = 1000;
    @Getter
    @SaveField
    private int ticksPerCycle = 1;

    public CreativeTankMachine(BlockEntityCreationInfo info) {
        super(info, GTValues.MAX, 1);
    }

    protected FluidCache createCacheFluidHandler() {
        return new InfiniteCache();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (!isRemote()) autoOutput.setTicksPerCycle(ticksPerCycle);
    }

    @Override
    public long getStoredAmount() {
        return (long) Math.ceil(1d * mBPerCycle / ticksPerCycle);
    }

    private InteractionResult updateStored(FluidStack fluid) {
        stored = fluid.copyWithAmount(FluidType.BUCKET_VOLUME);
        onFluidChanged();
        return InteractionResult.SUCCESS;
    }

    private void setTicksPerCycle(int value) {
        ticksPerCycle = Math.clamp(value, 1, Integer.MAX_VALUE);
        autoOutput.setTicksPerCycle(ticksPerCycle);
        onFluidChanged();
    }

    private void setmBPerCycle(int value) {
        mBPerCycle = Math.clamp(value, 1, Integer.MAX_VALUE);
        onFluidChanged();
    }

    @Override
    public InteractionResult onUseWithItem(ExtendedUseOnContext context) {
        var heldItem = context.getItemInHand();
        var player = context.getPlayer();
        if (context.getClickedFace() == getFrontFacing() && FluidUtil.getFluidHandler(heldItem).isPresent()) {
            if (isRemote()) {
                return InteractionResult.SUCCESS;
            }
            // If no fluid set and held-item has fluid, set fluid
            if (stored.isEmpty()) {
                return FluidUtil.getFluidContained(heldItem)
                        .map(this::updateStored)
                        .orElse(InteractionResult.PASS);
            }

            // Need to make a fake source to fully fill held-item since our cache only allows mbPerTick extraction
            CustomFluidTank source = new CustomFluidTank(stored.copyWithAmount(Integer.MAX_VALUE));
            ItemStack result = FluidUtil.tryFillContainer(heldItem, source, Integer.MAX_VALUE, player, true)
                    .getResult();
            if (!result.isEmpty() && heldItem.getCount() > 1) {
                ItemHandlerHelper.giveItemToPlayer(player, result);
                result = heldItem.copy();
                result.shrink(1);
            }

            if (!result.isEmpty()) {
                player.setItemInHand(context.getHand(), result);
                return InteractionResult.SUCCESS;
            } else {
                return FluidUtil.getFluidContained(heldItem)
                        .map(this::updateStored)
                        .orElse(InteractionResult.PASS);
            }
        }
        return super.onUseWithItem(context);
    }

    @Override
    public InteractionResult onUse(ExtendedUseOnContext context) {
        if (context.getClickedFace() == getFrontFacing() && !isRemote()) {
            // Clear fluid if empty + shift-rclick
            if (context.getPlayer().isCrouching() && !stored.isEmpty()) {
                return updateStored(FluidStack.EMPTY);
            }
            return InteractionResult.PASS;
        }
        return super.onUse(context);
    }

    // TODO

    @Override
    public com.lowdragmc.lowdraglib.gui.widget.Widget createUIWidget() {
        var group = new com.lowdragmc.lowdraglib.gui.widget.WidgetGroup(0, 0, 176, 131);
        group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.PhantomFluidWidget(
                cache, 0, 36, 6, 18, 18, this::getStored, this::updateStored)
                .setShowAmount(false)
                .setBackground(com.gregtechceu.gtceu.api.gui.GuiTextures.FLUID_SLOT));
        group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.LabelWidget(7, 9, "gtceu.creative.tank.fluid"));
        group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.ImageWidget(
                7, 45, 154, 14, com.gregtechceu.gtceu.api.gui.GuiTextures.DISPLAY));
        group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.TextFieldWidget(
                9, 47, 152, 10, () -> String.valueOf(mBPerCycle), text -> setmBPerCycle(text.isEmpty() ? 1 : Integer.parseInt(text)))
                .setMaxStringLength(11).setNumbersOnly(1, Integer.MAX_VALUE));
        group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.LabelWidget(7, 28, "gtceu.creative.tank.mbpc"));
        group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.ImageWidget(
                7, 82, 154, 14, com.gregtechceu.gtceu.api.gui.GuiTextures.DISPLAY));
        group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.TextFieldWidget(
                9, 84, 152, 10, () -> String.valueOf(ticksPerCycle), text -> setTicksPerCycle(text.isEmpty() ? 1 : Integer.parseInt(text)))
                .setMaxStringLength(11).setNumbersOnly(1, Integer.MAX_VALUE));
        group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.LabelWidget(7, 65, "gtceu.creative.tank.tpc"));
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

    private class InfiniteCache extends FluidCache {

        @Getter
        private final FluidCache internal = new FluidCache();

        public InfiniteCache() {
            super();
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return stored;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (!stored.isEmpty() && FluidStack.isSameFluidSameComponents(stored, resource))
                return resource.getAmount();
            return 0;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (!stored.isEmpty()) return stored.copyWithAmount(mBPerCycle);
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (!stored.isEmpty() && FluidStack.isSameFluidSameComponents(stored, resource))
                return resource.copyWithAmount(mBPerCycle);
            return FluidStack.EMPTY;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return true;
        }

        @Override
        public int getTankCapacity(int tank) {
            return 1000;
        }
    }
}
