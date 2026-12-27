package com.gregtechceu.gtceu.common.machine.storage;

import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.feature.*;
import com.gregtechceu.gtceu.api.machine.property.GTMachineModelProperties;
import com.gregtechceu.gtceu.api.machine.trait.notifiable.NotifiableItemStackHandler;
import com.gregtechceu.gtceu.api.sync_system.annotations.RerenderOnChanged;
import com.gregtechceu.gtceu.api.sync_system.annotations.SaveField;
import com.gregtechceu.gtceu.api.sync_system.annotations.SyncToClient;
import com.gregtechceu.gtceu.common.data.GTItems;
import com.gregtechceu.gtceu.common.data.item.GTDataComponents;
import com.gregtechceu.gtceu.utils.ExtendedUseOnContext;

import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.component.ItemContainerContents;

import lombok.Getter;

public class CrateMachine extends MetaMachine implements com.gregtechceu.gtceu.api.machine.feature.IFancyUIMachine {

    @Getter
    private final Material material;
    @Getter
    private final int inventorySize;
    @Getter
    private final int rowLength;
    @Getter
    @RerenderOnChanged
    @SaveField
    @SyncToClient
    private boolean isTaped;

    @SaveField
    public final NotifiableItemStackHandler inventory;

    public CrateMachine(BlockEntityCreationInfo info, Material material, int inventorySize, int rowLength) {
        super(info);
        this.material = material;
        this.inventorySize = inventorySize;
        this.rowLength = rowLength;
        this.inventory = attachTrait(new NotifiableItemStackHandler(inventorySize, IO.BOTH));
    }

    @Override
    public void onLoad() {
        super.onLoad();
        inventory.shouldDropInventoryInWorld(!isTaped);
    }

    @Override
    public com.lowdragmc.lowdraglib.gui.widget.Widget createUIWidget() {
        int rows = (inventorySize + rowLength - 1) / rowLength;
        int width = Math.max(176, 8 + rowLength * 18);
        var group = new com.lowdragmc.lowdraglib.gui.widget.WidgetGroup(0, 0, width, 30 + rows * 18);
        group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.LabelWidget(4, 4,
                () -> isTaped ? "Sealed crate" : "Crate inventory"));
        for (int i = 0; i < inventorySize; i++) {
            group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.SlotWidget(inventory, i,
                    4 + (i % rowLength) * 18, 24 + (i / rowLength) * 18)
                    .setBackground(com.gregtechceu.gtceu.api.gui.GuiTextures.SLOT));
        }
        return group;
    }

    @Override
    public InteractionResult onUseWithItem(ExtendedUseOnContext context) {
        var stack = context.getItemInHand();
        var player = context.getPlayer();
        if (stack.is(GTItems.DUCT_TAPE.asItem()) || stack.is(GTItems.BASIC_TAPE.asItem())) {
            if (player != null && player.isCrouching() && !isTaped) {
                if (!player.isCreative()) {
                    stack.shrink(1);
                }
                isTaped = true;
                inventory.shouldDropInventoryInWorld(false);
                setRenderState(getRenderState().setValue(GTMachineModelProperties.IS_TAPED, isTaped));
                syncDataHolder.markClientSyncFieldDirty("isTaped");
                return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
            }
        }
        return super.onUseWithItem(context);
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput componentInput) {
        super.applyImplicitComponents(componentInput);
        if (componentInput.get(GTDataComponents.TAPED) != null &&
                componentInput.get(DataComponents.CONTAINER) != null) {
            var contents = componentInput.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
            contents.copyInto(inventory.storage.getStacks());
            setRenderState(getRenderState().setValue(GTMachineModelProperties.IS_TAPED, false));
        }
    }

    @Override
    public void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (isTaped) {
            components.set(GTDataComponents.TAPED, Unit.INSTANCE);
            components.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(inventory.storage.getStacks()));
        }
    }

    @Override
    public com.lowdragmc.lowdraglib.gui.modular.ModularUI createUI(
                                                                   net.minecraft.world.entity.player.Player player) {
        int xOffset = rowLength >= 18 ? 162 : 0;
        int yOverflow = rowLength;
        int yOffset = inventorySize > 3 * yOverflow ?
                (inventorySize - 3 * yOverflow - (inventorySize - 3 * yOverflow) % yOverflow) /
                        yOverflow * 18 :
                0;
        var modular = new com.lowdragmc.lowdraglib.gui.modular.ModularUI(
                176 + xOffset, 166 + yOffset, this, player)
                .background(com.gregtechceu.gtceu.api.gui.GuiTextures.BACKGROUND)
                .widget(new com.lowdragmc.lowdraglib.gui.widget.LabelWidget(
                        5, 5, getBlockState().getBlock().getDescriptionId()))
                .widget(com.gregtechceu.gtceu.api.gui.UITemplate.bindPlayerInventory(
                        player.getInventory(), com.gregtechceu.gtceu.api.gui.GuiTextures.SLOT,
                        7 + xOffset / 2, 82 + yOffset, true));
        int x = 0;
        int y = 0;
        for (int slot = 0; slot < inventorySize; slot++) {
            modular.widget(new com.gregtechceu.gtceu.api.gui.widget.SlotWidget(
                    inventory, slot, x * 18 + 7, y * 18 + 17)
                    .setBackgroundTexture(com.gregtechceu.gtceu.api.gui.GuiTextures.SLOT));
            x++;
            if (x == yOverflow) {
                x = 0;
                y++;
            }
        }
        return modular;
    }
}
