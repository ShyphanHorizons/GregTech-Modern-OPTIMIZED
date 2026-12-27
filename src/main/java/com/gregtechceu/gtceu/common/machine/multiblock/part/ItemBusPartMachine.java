package com.gregtechceu.gtceu.common.machine.multiblock.part;

import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.blockentity.IPaintable;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.cover.filter.FilterHandler;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.widget.SlotWidget;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.TickableSubscription;
import com.gregtechceu.gtceu.api.machine.feature.IFancyUIMachine;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IDistinctPart;
import com.gregtechceu.gtceu.api.machine.multiblock.part.TieredIOPartMachine;
import com.gregtechceu.gtceu.api.machine.trait.notifiable.NotifiableItemStackHandler;
import com.gregtechceu.gtceu.api.sync_system.annotations.SaveField;
import com.gregtechceu.gtceu.api.sync_system.annotations.SyncToClient;
import com.gregtechceu.gtceu.common.data.GTMachines;
import com.gregtechceu.gtceu.common.machine.trait.ProgrammableCircuitSlotTrait;
import com.gregtechceu.gtceu.utils.ExtendedUseOnContext;
import com.gregtechceu.gtceu.utils.GTTransferUtils;
import com.gregtechceu.gtceu.utils.ISubscription;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import lombok.Getter;
import org.jetbrains.annotations.Nullable;

public class ItemBusPartMachine extends TieredIOPartMachine
                                implements IDistinctPart, IFancyUIMachine, IPaintable {

    @Getter
    @SaveField
    private final NotifiableItemStackHandler inventory;
    @Nullable
    protected TickableSubscription autoIOSubs;
    @Nullable
    protected ISubscription inventorySubs;
    @Getter
    @SaveField
    @SyncToClient
    private boolean isDistinct = false;
    @SaveField
    @SyncToClient
    @Getter
    protected final FilterHandler<ItemStack> filterHandler;

    @Getter
    @SaveField
    protected final ProgrammableCircuitSlotTrait circuitSlot;

    /**
     * Creates an item bus with the default number of slots
     *
     * @param info {@link BlockEntityCreationInfo}
     * @param tier Machine tier.
     * @param io   IO mode of this item bus.
     */
    public ItemBusPartMachine(BlockEntityCreationInfo info, int tier, IO io) {
        this(info, tier, io,
                new NotifiableItemStackHandler(getInventorySize(tier), io));
    }

    /**
     * Creates an item bus with a custom {@link NotifiableItemStackHandler}.
     *
     * @param info      {@link BlockEntityCreationInfo}
     * @param tier      Machine tier.
     * @param io        IO mode of this item bus.
     * @param inventory The {@link NotifiableItemStackHandler} to attach
     */
    public ItemBusPartMachine(BlockEntityCreationInfo info, int tier, IO io, NotifiableItemStackHandler inventory) {
        super(info, tier, io);
        this.inventory = attachTrait(inventory);
        this.circuitSlot = attachTrait(new ProgrammableCircuitSlotTrait());
        circuitSlot.setEnabled(io == IO.IN);
        filterHandler = new FilterHandler<>(this, ItemStack.class);

        inventory.setFilter(this::matchesFilter);
    }

    //////////////////////////////////////
    // ***** Initialization ******//
    //////////////////////////////////////

    protected static int getInventorySize(int tier) {
        int sizeRoot = 1 + Math.min(9, tier);
        return sizeRoot * sizeRoot;
    }

    protected boolean matchesFilter(ItemStack stack) {
        if (filterHandler.isFilterPresent())
            return filterHandler.getFilter().test(stack);
        return true;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        scheduleForNextServerTick(this::updateInventorySubscription);
        getHandlerList().setDistinct(isDistinct);
        getHandlerList().setColor(getPaintingColor());
        inventorySubs = getInventory().addChangedListener(this::updateInventorySubscription);
    }

    @Override
    public void onUnload() {
        super.onUnload();
        if (inventorySubs != null) {
            inventorySubs.unsubscribe();
            inventorySubs = null;
        }
    }

    @Override
    public void onMachineDestroyed() {
        if (filterHandler.isFilterPresent())
            net.minecraft.world.level.block.Block.popResource(getLevel(), getBlockPos(), filterHandler.getFilterItem());
        super.onMachineDestroyed();
    }

    @Override
    public void onPaintingColorChanged(int color) {
        getHandlerList().setColor(color, true);
    }

    @Override
    public void setDistinct(boolean distinct) {
        isDistinct = (io != IO.OUT && distinct);
        syncDataHolder.markClientSyncFieldDirty("isDistinct");
        getHandlerList().setDistinctAndNotify(isDistinct);
    }

    @Override
    public boolean supportsDistinct() {
        return !io.support(IO.OUT);
    }

    @Override
    public int tintColor(int index) {
        if (index == 9) return getRealColor();
        return -1;
    }

    //////////////////////////////////////
    // ******** Auto IO *********//
    //////////////////////////////////////

    @Override
    public void onNeighborChanged(net.minecraft.world.level.block.Block block, BlockPos fromPos, boolean isMoving) {
        super.onNeighborChanged(block, fromPos, isMoving);
        updateInventorySubscription();
    }

    @Override
    public void onRotated(Direction oldFacing, Direction newFacing) {
        super.onRotated(oldFacing, newFacing);
        updateInventorySubscription(newFacing);
    }

    protected void updateInventorySubscription() {
        updateInventorySubscription(getFrontFacing());
    }

    protected void updateInventorySubscription(Direction newFacing) {
        if (isWorkingEnabled() && ((io.support(IO.OUT) && !getInventory().isEmpty()) || io.support(IO.IN)) &&
                GTTransferUtils.hasAdjacentItemHandler(getLevel(), getBlockPos(), newFacing)) {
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
                    getInventory().exportToNearby(getFrontFacing());
                } else if (io == IO.IN) {
                    getInventory().importFromNearby(getFrontFacing());
                } else if (io == IO.BOTH) {
                    getInventory().importFromNearby(getFrontFacing());
                    getInventory().exportToNearby(getFrontFacing().getOpposite());
                }
            }
            updateInventorySubscription();
        }
    }

    @Override
    public void setWorkingEnabled(boolean workingEnabled) {
        super.setWorkingEnabled(workingEnabled);
        updateInventorySubscription();
    }

    @Override
    protected InteractionResult onScrewdriverClick(ExtendedUseOnContext context) {
        InteractionResult superResult = super.onScrewdriverClick(context);
        if (superResult != InteractionResult.PASS) return superResult;
        if (io == IO.BOTH) return InteractionResult.PASS;
        if (context.getPlayer().isShiftKeyDown()) {
            if (swapIO()) {
                return InteractionResult.sidedSuccess(isRemote());
            }
        }
        return InteractionResult.PASS;
    }

    public boolean swapIO() {
        BlockPos blockPos = getBlockPos();
        MachineDefinition newDefinition = null;
        if (io == IO.IN) {
            newDefinition = GTMachines.ITEM_EXPORT_BUS[this.getTier()].value();
        } else if (io == IO.OUT) {
            newDefinition = GTMachines.ITEM_IMPORT_BUS[this.getTier()].value();
        }

        if (newDefinition == null) return false;
        BlockState newBlockState = newDefinition.getBlock().defaultBlockState();

        getLevel().setBlockAndUpdate(blockPos, newBlockState);

        if (getLevel().getBlockEntity(blockPos) instanceof ItemBusPartMachine newMachine) {
            // We don't set the circuit or distinct busses, since
            // that doesn't make sense on an output bus.
            // Furthermore, existing inventory items
            // and conveyors will drop to the floor on block override.
            newMachine.setFrontFacing(this.getFrontFacing());
            newMachine.setUpwardsFacing(this.getUpwardsFacing());
            newMachine.setPaintingColor(this.getPaintingColor());
        }
        return true;
    }

    //////////////////////////////////////
    // ********** GUI ***********//
    //////////////////////////////////////

    @Override
    public Widget createUIWidget() {
        int slots = inventory.getSlots();
        // GTCEu 7.5.3 used a square inventory matrix for buses, not a 9-column
        // strip. The bus sizes are square numbers, so this preserves the exact
        // tier-dependent grid shape.
        int columns = Math.max(1, (int) Math.sqrt(slots));
        int rows = (slots + columns - 1) / columns;
        int contentWidth = Math.max(176, columns * 18 + 14);
        int inventoryBottom = 22 + rows * 18;
        int controlsY = inventoryBottom + 4;
        int filterHeight = io == IO.OUT && filterHandler.isFilterPresent()
                ? filterHandler.getFilter().createUIWidget().getSize().height + 4
                : 0;
        WidgetGroup group = new WidgetGroup(0, 0, contentWidth, controlsY + 28 + filterHeight);
        group.addWidget(new LabelWidget(4, 4,
                () -> isDistinct ? "Distinct item bus" : (io == IO.IN ? "Item input bus" : "Item output bus")));
        for (int i = 0; i < slots; i++) {
            int x = 7 + (i % columns) * 18;
            int y = 22 + (i / columns) * 18;
            group.addWidget(new SlotWidget(inventory, i, x, y, true, true)
                    .setBackgroundTexture(new GuiTextureGroup(GuiTextures.SLOT)));
        }

        if (io == IO.OUT) {
            group.addWidget(new LabelWidget(4, controlsY + 4, "Filter"));
            group.addWidget(new SlotWidget(filterHandler.getFilterSlot(), 0, 44, controlsY, true, true)
                    .setBackgroundTexture(new GuiTextureGroup(GuiTextures.SLOT)));
            if (filterHandler.isFilterPresent()) {
                Widget filterUI = filterHandler.getFilter().createUIWidget();
                filterUI.setSelfPosition(new com.lowdragmc.lowdraglib.utils.Position(4, controlsY + 22));
                group.addWidget(filterUI);
            }
        }

        if (circuitSlot.isEnabled()) {
            group.addWidget(new LabelWidget(4, controlsY + 4, "Circuit"));
            group.addWidget(new SlotWidget(circuitSlot.storage, 0, 76, controlsY, true, true)
                    .setBackgroundTexture(new GuiTextureGroup(GuiTextures.SLOT)));
        }
        return group;
    }
}
