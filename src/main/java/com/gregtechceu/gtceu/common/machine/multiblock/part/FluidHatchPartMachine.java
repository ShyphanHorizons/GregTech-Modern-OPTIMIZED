package com.gregtechceu.gtceu.common.machine.multiblock.part;

import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.blockentity.IPaintable;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.widget.TankWidget;
import com.gregtechceu.gtceu.api.gui.widget.PhantomFluidWidget;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.TickableSubscription;
import com.gregtechceu.gtceu.api.machine.feature.IFancyUIMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.part.TieredIOPartMachine;
import com.gregtechceu.gtceu.api.machine.trait.notifiable.NotifiableFluidTank;
import com.gregtechceu.gtceu.api.misc.FilteredFluidTank;
import com.gregtechceu.gtceu.api.misc.LockableFluidTank;
import com.gregtechceu.gtceu.api.sync_system.annotations.SaveField;
import com.gregtechceu.gtceu.api.sync_system.annotations.SyncToClient;
import com.gregtechceu.gtceu.common.data.GTMachines;
import com.gregtechceu.gtceu.common.machine.trait.ProgrammableCircuitSlotTrait;
import com.gregtechceu.gtceu.utils.ExtendedUseOnContext;
import com.gregtechceu.gtceu.utils.GTTransferUtils;
import com.gregtechceu.gtceu.utils.ISubscription;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;

import com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup;
import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.SlotWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class FluidHatchPartMachine extends TieredIOPartMachine implements IFancyUIMachine, IPaintable {

    public static final int INITIAL_TANK_CAPACITY_1X = 8 * FluidType.BUCKET_VOLUME;
    public static final int INITIAL_TANK_CAPACITY_4X = 2 * FluidType.BUCKET_VOLUME;
    public static final int INITIAL_TANK_CAPACITY_9X = FluidType.BUCKET_VOLUME;

    @SaveField
    public final NotifiableFluidTank tank;
    private final int slots;
    @Nullable
    protected TickableSubscription autoIOSubs;
    @Nullable
    protected ISubscription tankSubs;
    @Getter
    @SaveField
    @SyncToClient
    protected boolean circuitSlotEnabled;

    @SaveField
    protected final ProgrammableCircuitSlotTrait circuitSlot;

    public FluidHatchPartMachine(BlockEntityCreationInfo info, int tier, IO io, int initialCapacity, int slots) {
        super(info, tier, io);
        this.slots = slots;
        this.tank = attachTrait(createTank(initialCapacity, slots));

        this.circuitSlot = attachTrait(new ProgrammableCircuitSlotTrait());
        circuitSlot.setEnabled(io == IO.IN);
    }

    public FluidHatchPartMachine(BlockEntityCreationInfo info, int tier, IO io, NotifiableFluidTank fluidTank) {
        super(info, tier, io);
        this.slots = fluidTank.getTanks();
        this.tank = attachTrait(fluidTank);

        this.circuitSlot = attachTrait(new ProgrammableCircuitSlotTrait());
        circuitSlot.setEnabled(io == IO.IN);
    }

    //////////////////////////////////////
    // ***** Initialization ******//
    //////////////////////////////////////

    protected NotifiableFluidTank createTank(int initialCapacity, int slots) {
        int tankCapacity = getTankCapacity(initialCapacity, getTier());
        if (io.support(IO.OUT)) {
            return hasMultipleTanks() ? new FilteredFluidTank(slots, tankCapacity, io) :
                    new LockableFluidTank(slots, tankCapacity, io);
        }
        return new NotifiableFluidTank(slots, tankCapacity, io);
    }

    public boolean hasMultipleTanks() {
        return slots > 1;
    }

    public static int getTankCapacity(int initialCapacity, int tier) {
        return initialCapacity * (1 << Math.min(9, tier));
    }

    @Override
    public void onLoad() {
        super.onLoad();
        scheduleForNextServerTick(this::updateTankSubscription);
        getHandlerList().setColor(getPaintingColor());
        tankSubs = tank.addChangedListener(this::updateTankSubscription);
    }

    @Override
    public void onUnload() {
        super.onUnload();
        if (tankSubs != null) {
            tankSubs.unsubscribe();
            tankSubs = null;
        }
    }

    @Override
    public void onPaintingColorChanged(int color) {
        getHandlerList().setColor(color, true);
    }

    @Override
    public int tintColor(int index) {
        if (index == 9) return getRealColor();
        return -1;
    }

    public void setCircuitSlotEnabled(boolean enabled) {
        circuitSlotEnabled = enabled;
        syncDataHolder.markClientSyncFieldDirty("circuitSlotEnabled");
    }

    //////////////////////////////////////
    // ******** Auto IO *********//
    //////////////////////////////////////

    @Override
    public void onNeighborChanged(net.minecraft.world.level.block.Block block, BlockPos fromPos, boolean isMoving) {
        super.onNeighborChanged(block, fromPos, isMoving);
        updateTankSubscription();
    }

    @Override
    public void onRotated(Direction oldFacing, Direction newFacing) {
        super.onRotated(oldFacing, newFacing);
        updateTankSubscription(newFacing);
    }

    protected void updateTankSubscription() {
        updateTankSubscription(getFrontFacing());
    }

    protected void updateTankSubscription(Direction newFacing) {
        if (isWorkingEnabled() && ((io.support(IO.OUT) && !tank.isEmpty()) || io.support(IO.IN)) &&
                GTTransferUtils.hasAdjacentFluidHandler(getLevel(), getBlockPos(), newFacing)) {
            autoIOSubs = subscribeServerTick(autoIOSubs, this::autoIO);
        } else if (autoIOSubs != null) {
            autoIOSubs.unsubscribe();
            autoIOSubs = null;
        }
    }

    protected void autoIO() {
        if (getOffsetTimer() % 5 == 0) {
            if (isWorkingEnabled()) {
                if (io == IO.OUT) {
                    tank.exportToNearby(getFrontFacing());
                } else if (io == IO.IN) {
                    tank.importFromNearby(getFrontFacing());
                } else if (io == IO.BOTH) {
                    tank.importFromNearby(getFrontFacing());
                    tank.exportToNearby(getFrontFacing().getOpposite());
                }
            }
            updateTankSubscription();
        }
    }

    @Override
    public void setWorkingEnabled(boolean workingEnabled) {
        super.setWorkingEnabled(workingEnabled);
        updateTankSubscription();
    }

    @Override
    protected InteractionResult onScrewdriverClick(ExtendedUseOnContext context) {
        InteractionResult superResult = super.onScrewdriverClick(context);
        if (superResult != InteractionResult.PASS) return superResult;
        if (io == IO.BOTH) return InteractionResult.PASS;
        if (context.getPlayer().isShiftKeyDown()) {
            if (swapIO()) {
                return InteractionResult.sidedSuccess(getLevel().isClientSide);
            }
        }
        return InteractionResult.PASS;
    }

    public boolean swapIO() {
        BlockPos blockPos = getBlockPos();
        MachineDefinition newDefinition = null;

        if (io == IO.IN) {
            if (this.slots == 1) newDefinition = GTMachines.FLUID_EXPORT_HATCH[this.getTier()].value();
            else if (this.slots == 4) newDefinition = GTMachines.FLUID_EXPORT_HATCH_4X[this.getTier()].value();
            else if (this.slots == 9) newDefinition = GTMachines.FLUID_EXPORT_HATCH_9X[this.getTier()].value();
        } else if (io == IO.OUT) {
            if (this.slots == 1) newDefinition = GTMachines.FLUID_IMPORT_HATCH[this.getTier()].value();
            else if (this.slots == 4) newDefinition = GTMachines.FLUID_IMPORT_HATCH_4X[this.getTier()].value();
            else if (this.slots == 9) newDefinition = GTMachines.FLUID_IMPORT_HATCH_9X[this.getTier()].value();
        }
        if (newDefinition == null) return false;

        BlockState newBlockState = newDefinition.getBlock().defaultBlockState();

        getLevel().setBlockAndUpdate(blockPos, newBlockState);

        if (getLevel().getBlockEntity(blockPos) instanceof FluidHatchPartMachine newMachine) {
            newMachine.setFrontFacing(this.getFrontFacing());
            newMachine.setUpwardsFacing(this.getUpwardsFacing());
            newMachine.setPaintingColor(this.getPaintingColor());
            for (int i = 0; i < this.tank.getTanks(); i++) {
                newMachine.tank.setFluidInTank(i, this.tank.getFluidInTank(i));
            }
        }
        return true;
    }

    public String getFormattedFluidAmount(FluidStack fluidStack) {
        return String.format("%,d", fluidStack.isEmpty() ? 0 : fluidStack.getAmount());
    }

    @Override
    public Widget createUIWidget() {
        if (!hasMultipleTanks()) {
            WidgetGroup group = new WidgetGroup(0, 0, 176, 92);
            group.addWidget(new LabelWidget(4, 4, () -> {
                FluidStack fluid = tank.getFluidInTank(0);
                return fluid.isEmpty() ? "Empty" : fluid.getHoverName().getString();
            }));
            group.addWidget(new LabelWidget(4, 20,
                    () -> getFormattedFluidAmount(tank.getFluidInTank(0)) + " mB"));

            int slotY = 44;
            if (tank instanceof LockableFluidTank lockableTank) {
                PhantomFluidWidget lockedFluid = new PhantomFluidWidget(
                        null, 0, 4, slotY, 18, 18,
                        () -> lockableTank.getLockedFluid().getFluid(),
                        fluid -> lockableTank.getLockedFluid().setFluid(fluid));
                lockedFluid.setBackground(GuiTextures.FLUID_SLOT);
                group.addWidget(lockedFluid);
                group.addWidget(new ButtonWidget(26, slotY, 18, 18, GuiTextures.BUTTON_LOCK,
                        clickData -> lockableTank.setLocked(!lockableTank.isLocked())));
                group.addWidget(new TankWidget(tank, 0, 50, slotY,
                        io.support(IO.IN), io.support(IO.OUT)));
            } else {
                group.addWidget(new TankWidget(tank, 0, 4, slotY,
                        io.support(IO.IN), io.support(IO.OUT)));
            }
            return group;
        }

        // Match the square multi-tank matrix used by the 7.5.3 fluid hatch UI.
        int columns = Math.max(1, (int) Math.sqrt(slots));
        int rows = (slots + columns - 1) / columns;
        int gridBottom = 4 + rows * 18;
        FilteredFluidTank filteredTank = tank instanceof FilteredFluidTank filtered ? filtered : null;
        Widget filterUI = filteredTank != null && filteredTank.getFilterHandler().isFilterPresent()
                ? filteredTank.getFilterHandler().getFilter().createUIWidget()
                : null;
        int filterHeight = filteredUIHeight(filterUI);
        int contentWidth = Math.max(176, columns * 18 + 14);
        WidgetGroup group = new WidgetGroup(0, 0, contentWidth,
                gridBottom + (filteredTank == null ? 8 : 28 + filterHeight));

        for (int i = 0; i < slots; i++) {
            group.addWidget(new TankWidget(tank, i, 7 + (i % columns) * 18, 4 + (i / columns) * 18,
                    io.support(IO.IN), io.support(IO.OUT)));
        }

        if (filteredTank != null) {
            int controlsY = gridBottom + 4;
            group.addWidget(new LabelWidget(4, controlsY + 4, "Fluid filter"));
            group.addWidget(new SlotWidget(filteredTank.getFilterHandler().getFilterSlot(), 0,
                    76, controlsY, true, true).setBackgroundTexture(new GuiTextureGroup(GuiTextures.SLOT)));
            if (filterUI != null) {
                filterUI.setSelfPosition(new com.lowdragmc.lowdraglib.utils.Position(4, controlsY + 22));
                group.addWidget(filterUI);
            }
        }
        return group;
    }

    private static int filteredUIHeight(@Nullable Widget filterUI) {
        return filterUI == null ? 0 : filterUI.getSize().height + 4;
    }
}
