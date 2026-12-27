package com.gregtechceu.gtceu.api.machine.feature;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.capability.IControllable;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.fancy.*;
import com.gregtechceu.gtceu.api.gui.widget.RecipeMachineUIBuilder;
import com.gregtechceu.gtceu.api.gui.widget.CoverConfigurator;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IDistinctPart;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiPart;
import com.gregtechceu.gtceu.api.machine.fancyconfigurator.FancySelectorConfigurator;
import com.gregtechceu.gtceu.api.recipe.modifier.RecipeModifierList;
import com.gregtechceu.gtceu.common.data.GTRecipeModifiers;
import com.gregtechceu.gtceu.api.machine.fancyconfigurator.CombinedDirectionalFancyConfigurator;
import com.gregtechceu.gtceu.api.machine.fancyconfigurator.MachineModeFancyConfigurator;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib.gui.texture.ItemStackTexture;
import com.lowdragmc.lowdraglib.gui.widget.ImageWidget;
import com.lowdragmc.lowdraglib.gui.widget.SceneWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.utils.BlockInfo;
import com.lowdragmc.lowdraglib.utils.TrackedDummyWorld;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public interface IFancyUIMachine extends IUIMachine, IFancyUIProvider {

    @Override
    default ModularUI createUI(Player entityPlayer) {
        return new ModularUI(176, 166, this, entityPlayer).widget(new FancyMachineUIWidget(this, 176, 166));
    }

    /**
     * We should not override this method in general, and use {@link IFancyUIMachine#createUIWidget()} instead,
     */
    @Override
    default Widget createMainPage(FancyMachineUIWidget widget) {
        var editableUI = self().getDefinition().getEditableUI();
        if (editableUI != null && !editableUI.getUiPath().equals(GTCEu.id("general_machine"))) {
            var template = editableUI.createCustomUI();
            if (template == null) {
                template = editableUI.createDefault();
            }
            editableUI.setupUI(template, self());
            return template;
        }
        return createUIWidget();
    }

    /**
     * Create the core widget of this machine.
     */
    default Widget createUIWidget() {
        // Recipe-capable machines without a custom editable UI use the shared
        // recipe layout. Machine classes with a specialized createUIWidget()
        // (for example multiblock controllers) retain their own implementation.
        if (this instanceof IRecipeLogicMachine recipeMachine) {
            return RecipeMachineUIBuilder.createWidget(recipeMachine);
        }
        var group = new WidgetGroup(0, 0, 100, 100);
        if (isRemote()) {
            group.addWidget(new ImageWidget((100 - 48) / 2, 60, 48, 16, GuiTextures.SCENE));
            TrackedDummyWorld world = new TrackedDummyWorld();
            world.addBlock(BlockPos.ZERO, BlockInfo.fromBlockState(self().getBlockState()));
            SceneWidget sceneWidget = new SceneWidget(0, 0, 100, 100, world) {

                @Override
                @OnlyIn(Dist.CLIENT)
                public void drawInBackground(@NotNull GuiGraphics graphics, int mouseX, int mouseY,
                                             float partialTicks) {
                    // AUTO ROTATION
                    if (renderer != null) {
                        this.rotationPitch = (partialTicks + getGui().getTickCount()) * 2;
                        renderer.setCameraLookAt(this.center, 0.1f, Math.toRadians(this.rotationPitch),
                                Math.toRadians(this.rotationYaw));
                    }
                    super.drawInBackground(graphics, mouseX, mouseY, partialTicks);
                }
            };
            sceneWidget.useOrtho(true)
                    .setOrthoRange(0.5f)
                    .setScalable(false)
                    .setDraggable(false)
                    .setRenderFacing(false)
                    .setRenderSelect(false);
            sceneWidget.getRenderer().setFov(30);
            group.addWidget(sceneWidget);
            sceneWidget.setRenderedCore(List.of(BlockPos.ZERO), null);
        }
        return group;
    }

    @Override
    default IGuiTexture getTabIcon() {
        return new ItemStackTexture(self().getDefinition().getBlock().asItem());
    }

    @Override
    default void attachSideTabs(TabsWidget sideTabs) {
        sideTabs.setMainTab(this);

        if (this instanceof IRecipeLogicMachine rLMachine && rLMachine.getRecipeTypes().length > 1) {
            sideTabs.attachSubTab(new MachineModeFancyConfigurator(rLMachine));
        }
        var directionalConfigurator = CombinedDirectionalFancyConfigurator.of(self(), self());
        if (directionalConfigurator != null)
            sideTabs.attachSubTab(directionalConfigurator);
    }

    @Override
    default void attachConfigurators(ConfiguratorPanel configuratorPanel) {
        if (this instanceof IControllable controllable) {
            configuratorPanel.attachConfigurators(new IFancyConfiguratorButton.Toggle(
                    GuiTextures.BUTTON_POWER.getSubTexture(0, 0, 1, 0.5),
                    GuiTextures.BUTTON_POWER.getSubTexture(0, 0.5, 1, 0.5),
                    controllable::isWorkingEnabled, (clickData, pressed) -> controllable.setWorkingEnabled(pressed))
                    .setTooltipsSupplier(pressed -> List.of(
                            Component.translatable(
                                    pressed ? "behaviour.soft_hammer.enabled" : "behaviour.soft_hammer.disabled"))));
        }
        if (this instanceof MetaMachine machine) {
            for (var trait : machine.getTraitHolder().getAllTraits()) {
                if (trait instanceof com.gregtechceu.gtceu.api.machine.trait.feature.IAttachConfiguratorsTrait provider) {
                    configuratorPanel.attachConfigurators(provider.getConfigurator());
                }
            }
        }

        if (self() instanceof IDistinctPart distinct && distinct.supportsDistinct()) {
            configuratorPanel.attachConfigurators(new IFancyConfiguratorButton.Toggle(
                    GuiTextures.BUTTON_DISTINCT_BUSES, GuiTextures.BUTTON_DISTINCT_BUSES,
                    distinct::isDistinct,
                    (clickData, enabled) -> distinct.setDistinct(enabled))
                    .setTooltipsSupplier(enabled -> List.of(Component.translatable("gui.gtceu.machine.distinct"))));
        }

        for (var cover : self().getCoverContainer().getCovers()) {
            configuratorPanel.attachConfigurators(
                    new CoverConfigurator(self().getCoverContainer(), cover.attachedSide, cover));
        }

        if (self() instanceof WorkableMultiblockMachine workable) {
            configuratorPanel.attachConfigurators(new FancySelectorConfigurator<>(
                    IVoidable.VoidingMode.VALUES, workable.getVoidingMode(), workable::setVoidingMode)
                    .setTooltip(mode -> List.of(
                            Component.translatable(mode.getTooltip()),
                            Component.translatable("common.gtceu.voiding_mode.info"))));

            if (workable instanceof WorkableElectricMultiblockMachine electric &&
                    electric.getDefinition().getRecipeModifier() instanceof RecipeModifierList modifiers &&
                    Arrays.stream(modifiers.getModifiers()).anyMatch(modifier -> modifier == GTRecipeModifiers.BATCH_MODE)) {
                configuratorPanel.attachConfigurators(new IFancyConfiguratorButton.Toggle(
                        GuiTextures.BUTTON_BATCH, GuiTextures.BUTTON_BATCH,
                        electric::isBatchEnabled,
                        (clickData, enabled) -> electric.setBatchEnabled(enabled))
                        .setTooltipsSupplier(enabled -> List.of(Component.translatable("machine.gtceu.batching"))));
            }
        }
    }

    @Override
    default void attachTooltips(TooltipsPanel tooltipsPanel) {
        tooltipsPanel.attachTooltips(new IFancyTooltip.Basic(
                this::getTabIcon, this::getTabTooltips, () -> true, this::getTabTooltipComponent));
        self().getTraitHolder().getAllTraits().stream().filter(IFancyTooltip.class::isInstance)
                .map(IFancyTooltip.class::cast)
                .forEach(tooltipsPanel::attachTooltips);

        if (self() instanceof com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine controller) {
            for (var part : controller.getParts()) {
                if (part instanceof IMultiPart multiPart) {
                    multiPart.attachFancyTooltipsToController(controller, tooltipsPanel);
                }
            }
        }
    }

    @Override
    default List<Component> getTabTooltips() {
        var list = new ArrayList<Component>();
        list.add(Component.translatable(self().getDefinition().getDescriptionId()));
        return list;
    }

    @Override
    default Component getTitle() {
        return Component.translatable(self().getDefinition().getDescriptionId());
    }
}
