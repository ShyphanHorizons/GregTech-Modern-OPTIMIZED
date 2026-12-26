package com.gregtechceu.gtceu.api.machine.feature;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.factory.MachineUIFactory;
import com.gregtechceu.gtceu.api.gui.widget.RecipeMachineUIBuilder;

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
 * A machine that has a gui that can be opened via right click.
 */
public interface IUIMachine extends IUIHolder, IMachineFeature {

    /**
     * Default functional shell for machines which do not provide a specialized UI.
     * Recipe machines can override this to add their recipe slots and controls.
     */
    @Override
    default ModularUI createUI(Player player) {
        if (this instanceof IRecipeLogicMachine recipeMachine) {
            return RecipeMachineUIBuilder.create(recipeMachine, player);
        }
        WidgetGroup root = new WidgetGroup(0, 0, 176, 166);
        root.setBackground(GuiTextures.BACKGROUND);
        root.addWidget(new LabelWidget(8, 6,
                () -> self().getDefinition().asStack().getHoverName().getString()));
        PlayerInventoryWidget inventory = new PlayerInventoryWidget();
        inventory.setPlayer(player);
        inventory.setSelfPosition(new Position(2, 80));
        root.addWidget(inventory);
        return new ModularUI(176, 166, this, player).widget(root);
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
    default void markAsDirty() {};
}
