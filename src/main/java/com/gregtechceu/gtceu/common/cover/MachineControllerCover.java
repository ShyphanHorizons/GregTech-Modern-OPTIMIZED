package com.gregtechceu.gtceu.common.cover;

import com.gregtechceu.gtceu.api.capability.GTCapabilityHelper;
import com.gregtechceu.gtceu.api.capability.IControllable;
import com.gregtechceu.gtceu.api.capability.ICoverable;
import com.gregtechceu.gtceu.api.cover.CoverBehavior;
import com.gregtechceu.gtceu.api.cover.CoverDefinition;
import com.gregtechceu.gtceu.api.cover.IUICover;
import com.gregtechceu.gtceu.api.machine.MachineCoverContainer;
import com.gregtechceu.gtceu.api.sync_system.annotations.SaveField;
import com.gregtechceu.gtceu.common.cover.data.ControllerMode;
import com.gregtechceu.gtceu.utils.lang.LangUtil;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import lombok.Getter;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class MachineControllerCover extends CoverBehavior implements IUICover {

    @SaveField
    @Getter
    private boolean isInverted = false;

    @SaveField
    @Getter
    private int minRedstoneStrength = 1;

    @SaveField
    @Getter
    @Nullable
    private ControllerMode controllerMode = ControllerMode.MACHINE;

    @Getter
    @Accessors(fluent = true)
    @SaveField
    private boolean preventPowerFail = false;

    public MachineControllerCover(CoverDefinition definition, ICoverable coverHolder, Direction attachedSide) {
        super(definition, coverHolder, attachedSide);
    }

    @Override
    public boolean canAttach() {
        return super.canAttach() && !getAllowedModes().isEmpty();
    }

    @Override
    public void onAttached(ItemStack itemStack, @Nullable ServerPlayer player) {
        super.onAttached(itemStack, player);

        var allowedModes = getAllowedModes();
        setControllerMode(allowedModes.isEmpty() ? null : allowedModes.getFirst());
    }

    @Override
    public void onRemoved() {
        super.onRemoved();

        resetCurrentControllable();
    }

    @Override
    public boolean canConnectRedstone() {
        return true;
    }

    @Override
    public void onNeighborChanged(Block block, BlockPos fromPos, boolean isMoving) {
        super.onNeighborChanged(block, fromPos, isMoving);

        updateInput();
    }

    public void setControllerMode(@Nullable ControllerMode controllerMode) {
        resetCurrentControllable();

        this.controllerMode = controllerMode;

        updateInput();
    }

    public void setMinRedstoneStrength(int minRedstoneStrength) {
        this.minRedstoneStrength = minRedstoneStrength;
        updateInput();
    }

    public void setInverted(boolean inverted) {
        isInverted = inverted;
        updateInput();
    }

    ///////////////////////////////////////////////////
    // *********** CONTROLLER LOGIC ***********//
    ///////////////////////////////////////////////////

    @Nullable
    private IControllable getControllable(@Nullable Direction side) {
        if (side == null) {
            return GTCapabilityHelper.getControllable(coverHolder.getLevel(), coverHolder.getBlockPos(), null);
        }

        if (coverHolder.getCoverAtSide(side) instanceof IControllable cover) {
            return cover;
        } else {
            return null;
        }
    }

    private void updateInput() {
        if (controllerMode == null)
            return;

        IControllable controllable = getControllable(controllerMode.side);
        if (controllable != null) {
            controllable.setWorkingEnabled(shouldAllowWorking() && doOthersAllowWorking());
        }
    }

    private void resetCurrentControllable() {
        if (controllerMode == null)
            return;

        IControllable controllable = getControllable(controllerMode.side);
        if (controllable != null) {
            controllable.setWorkingEnabled(doOthersAllowWorking());
        }
    }

    private boolean shouldAllowWorking() {
        boolean shouldAllowWorking = getInputSignal() < minRedstoneStrength;

        return isInverted != shouldAllowWorking;
    }

    private boolean doOthersAllowWorking() {
        return coverHolder.getCovers().stream()
                .filter(cover -> this.attachedSide != cover.attachedSide)
                .filter(cover -> cover instanceof MachineControllerCover)
                .filter(cover -> ((MachineControllerCover) cover).controllerMode == this.controllerMode)
                .allMatch(cover -> ((MachineControllerCover) cover).shouldAllowWorking());
    }

    public List<ControllerMode> getAllowedModes() {
        return Arrays.stream(ControllerMode.values())
                .filter(mode -> mode.side != this.attachedSide)
                .filter(mode -> getControllable(mode.side) != null)
                .collect(Collectors.toList());
    }

    private int getInputSignal() {
        Level level = coverHolder.getLevel();
        BlockPos sourcePos = coverHolder.getBlockPos().relative(attachedSide);

        return level.getSignal(sourcePos, attachedSide);
    }

    //////////////////////////////////////
    // *********** GUI ***********//
    //////////////////////////////////////

        private Flow modeColumn(EnumSyncValue<ControllerMode> syncValue, ControllerMode mode, Text title) {
        return Flow.column().width(18).height(28)
                .child(title.asWidget().height(10).leftRel(0.5f))
                .child(modeButton(syncValue, mode).bottom(0));
    }

    private Widget<?> modeButton(EnumSyncValue<ControllerMode> syncValue, ControllerMode mode) {
        IControllable controllable = getControllable(mode.side);
        if (controllable == null) {
            // Nothing to control, put a placeholder widget
            // 3 states possible here:
            Text detail;
            if (mode.side == attachedSide) {
                // our own side, we can't control ourselves
                detail = Text.lang("gui.gtceu.cover.machine_controller.cannot_control_cover").withStyle(ChatFormatting.GRAY);
            } else if (mode.side != null) {
                // some potential cover that either doesn't exist or isn't controllable
                detail = Text.lang("gui.gtceu.cover.machine_controller.cannot_control_cover").withStyle(ChatFormatting.GRAY);
            } else {
                // cover holder is not controllable
                detail = Text.lang("gui.gtceu.cover.machine_controller.cannot_control_machine").withStyle(ChatFormatting.GRAY);
            }

            return GuiTextures.MC_BUTTON.asWidget().size(18)
                    .overlay(GTGuiTextures.BUTTON_CROSS)
                    .tooltip(t -> t.addLine(Text.lang(mode.getTooltip())).addLine(detail.getFormatted()));
        }

        ItemStack stack;
        if (controllerMode == null) {
            stack = ItemStack.EMPTY;
        } else {
            if (mode == ControllerMode.MACHINE && coverHolder instanceof MachineCoverContainer coverContainer) {
                stack = coverContainer.getMachine().getDefinition().asStack();
            } else {
                // this can't be null because we already checked IControllable, and it was not null
                stack = Objects.requireNonNull(coverHolder.getCoverAtSide(mode.side)).getAttachItem().copy();
            }
        }

        return new ToggleButton().size(18)
                .value(boolValueOf(syncValue, mode))
                .overlay(new ItemDrawable(stack).asIcon().size(16).center())
                .tooltip(t -> t.addLine(Text.lang(mode.getTooltip()))
                        .addLine(stack.getHoverName()));
    }

    @Override
    public void copyConfig(CompoundTag tag) {
        super.copyConfig(tag);
        tag.putBoolean("inverted", isInverted);
        tag.putInt("redstoneLvl", minRedstoneStrength);
        tag.putBoolean("preventPowerfail", preventPowerFail);
    }

    @Override
    public void pasteConfig(ServerPlayer player, CompoundTag tag) {
        setInverted(tag.getBoolean("inverted"));
        setMinRedstoneStrength(tag.getInt("redstoneLvl"));
        preventPowerFail = tag.getBoolean("preventPowerfail");
        super.pasteConfig(player, tag);
    }
}
