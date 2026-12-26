package com.gregtechceu.gtceu.api.machine.feature;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.gui.editor.EditableMachineUI;
import com.gregtechceu.gtceu.api.gui.factory.MachineUIFactory;
import com.gregtechceu.gtceu.api.gui.widget.RecipeMachineUIBuilder;

import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;

import com.lowdragmc.lowdraglib.gui.modular.IUIHolder;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.gui.widget.custom.PlayerInventoryWidget;
import com.lowdragmc.lowdraglib.utils.Position;

/**
 * A machine that has a GUI which can be opened via right click.
 *
 * <p>
 * Machine definitions with an {@link EditableMachineUI} use that machine's
 * registered 7.x layout and binder. Recipe machines without a custom definition
 * retain the generated recipe-machine fallback.
 * </p>
 */
public interface IUIMachine extends IUIHolder, IMachineFeature {

    @Override
    default ModularUI createUI(Player player) {
        EditableMachineUI editableUI = self().getDefinition().getEditableUI();
        if (this instanceof IRecipeLogicMachine recipeMachine &&
                (editableUI == null || editableUI.getUiPath().equals(GTCEu.id("general_machine")))) {
            return RecipeMachineUIBuilder.create(recipeMachine, player);
        }
        if (editableUI != null) {
            WidgetGroup root = null;
            if (GTCEu.isClientSide() && Minecraft.getInstance().level != null) {
                root = editableUI.createCustomUI();
            }
            if (root == null) {
                root = editableUI.createDefault();
            }
            editableUI.setupUI(root, self());
            return new ModularUI(root.getSize().width, root.getSize().height, self(), player).widget(root);
        }

        if (this instanceof IRecipeLogicMachine recipeMachine) {
            return RecipeMachineUIBuilder.create(recipeMachine, player);
        }

        WidgetGroup root = new WidgetGroup(0, 0, 176, 166);
        root.setBackground(com.gregtechceu.gtceu.api.gui.GuiTextures.BACKGROUND);
        root.addWidget(new LabelWidget(8, 6,
                () -> self().getDefinition().asStack().getHoverName().getString()));
        PlayerInventoryWidget inventory = new PlayerInventoryWidget();
        inventory.setPlayer(player);
        inventory.setSelfPosition(new Position(2, 80));
        root.addWidget(inventory);
        return new ModularUI(176, 166, self(), player).widget(root);
    }

    default boolean shouldOpenUI(Player player, InteractionHand hand, BlockHitResult hit) {
        return true;
    }

    default ItemInteractionResult tryToOpenUI(Player player, InteractionHand hand, BlockHitResult hit) {
        if (this.shouldOpenUI(player, hand, hit)) {
            if (player instanceof ServerPlayer serverPlayer) {
                MachineUIFactory.INSTANCE.openUI(self(), serverPlayer);
            }
        } else {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return ItemInteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    default boolean isInvalid() {
        return self().isRemoved();
    }

    @Override
    default boolean isRemote() {
        var level = self().getLevel();
        return level == null ? GTCEu.isClientThread() : level.isClientSide;
    }

    @Override
    default void markAsDirty() {}
}
