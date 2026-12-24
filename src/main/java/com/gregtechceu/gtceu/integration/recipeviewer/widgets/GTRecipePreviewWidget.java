package com.gregtechceu.gtceu.integration.recipeviewer.widgets;

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.WidgetUtils;
import com.gregtechceu.gtceu.api.gui.widget.SlotWidget;
import com.gregtechceu.gtceu.api.gui.widget.TankWidget;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.recipe.gui.GTRecipeTypeUILayout;

import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.items.ItemStackHandler;

import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.utils.Position;
import com.lowdragmc.lowdraglib.utils.Size;

import java.util.ArrayList;
import java.util.List;

/**
 * LDLib recipe preview widget using the same editable .rtui layout resources as
 * GregTech CEu 7.0.2. Item/fluid slots are populated from the 8.x recipe contents.
 */
public class GTRecipePreviewWidget extends WidgetGroup {

    private final GTRecipe recipe;

    public GTRecipePreviewWidget(GTRecipe recipe) {
        this(recipe, recipe.recipeType.getUiLayout());
    }

    private GTRecipePreviewWidget(GTRecipe recipe, GTRecipeTypeUILayout layout) {
        super(0, 0, layout.getRecipeViewerSize().width, layout.getRecipeViewerSize().height);
        this.recipe = recipe;
        setBackground(GuiTextures.BACKGROUND);

        WidgetGroup recipeGroup = layout.createEditableUITemplate(false, false).createDefault();
        recipeGroup.setSelfPosition(new Position(0, 0));
        addWidget(recipeGroup);

        bindItemSlots(recipeGroup, "item_in_", all(recipe.getInputContents(ItemRecipeCapability.CAP),
                recipe.getTickInputContents(ItemRecipeCapability.CAP)));
        bindItemSlots(recipeGroup, "item_out_", all(recipe.getOutputContents(ItemRecipeCapability.CAP),
                recipe.getTickOutputContents(ItemRecipeCapability.CAP)));
        bindFluidSlots(recipeGroup, "fluid_in_", all(recipe.getInputContents(FluidRecipeCapability.CAP),
                recipe.getTickInputContents(FluidRecipeCapability.CAP)));
        bindFluidSlots(recipeGroup, "fluid_out_", all(recipe.getOutputContents(FluidRecipeCapability.CAP),
                recipe.getTickOutputContents(FluidRecipeCapability.CAP)));

        int infoY = recipeGroup.getSize().height + 5;
        addWidget(new LabelWidget(4, infoY,
                Component.translatable("gtceu.recipe.duration", recipe.duration).getString()));
        infoY += 10;
        if (!recipe.getInputEUt().isEmpty()) {
            addWidget(new LabelWidget(4, infoY,
                    Component.translatable("gtceu.recipe.eu", recipe.getInputEUt().voltage()).getString()));
            infoY += 10;
        }
        for (var condition : recipe.conditions) {
            Component tooltip = condition.getTooltips();
            if (tooltip != null) {
                addWidget(new LabelWidget(4, infoY, tooltip.getString()));
                infoY += 10;
            }
        }
        for (var dataInfo : recipe.recipeType.getDataInfos()) {
            Component text = dataInfo.apply(recipe.data);
            if (text != null) {
                addWidget(new LabelWidget(4, infoY, text.getString()));
                infoY += 10;
            }
        }
        setSize(new Size(Math.max(150, recipeGroup.getSize().width), infoY + 4));
        for (var modifier : layout.getRecipeUIModifiers()) {
            modifier.buildRecipeUI(recipe, this);
        }
    }

    private static List<Content> all(List<Content> normal, List<Content> tick) {
        List<Content> result = new ArrayList<>(normal.size() + tick.size());
        result.addAll(normal);
        result.addAll(tick);
        return result;
    }

    private static void bindItemSlots(WidgetGroup group, String idPrefix, List<Content> contents) {
        for (Widget widget : WidgetUtils.getWidgetsById(group, "^" + idPrefix + "[0-9]+$")) {
            if (!(widget instanceof SlotWidget slot)) continue;
            int index = WidgetUtils.widgetIdIndex(widget);
            if (index < 0 || index >= contents.size()) continue;
            var stacks = ItemRecipeCapability.CAP.of(contents.get(index).content()).getItems();
            ItemStackHandler handler = new ItemStackHandler(1);
            if (stacks.length > 0 && !stacks[0].isEmpty()) {
                handler.setStackInSlot(0, stacks[0].copy());
            }
            slot.setHandlerSlot(handler, 0)
                    .setCanTakeItems(false)
                    .setCanPutItems(false)
                    .setXEIChance((float) contents.get(index).chance() / contents.get(index).maxChance());
        }
    }

    private static void bindFluidSlots(WidgetGroup group, String idPrefix, List<Content> contents) {
        for (Widget widget : WidgetUtils.getWidgetsById(group, "^" + idPrefix + "[0-9]+$")) {
            if (!(widget instanceof TankWidget tank)) continue;
            int index = WidgetUtils.widgetIdIndex(widget);
            if (index < 0 || index >= contents.size()) continue;
            var fluids = FluidRecipeCapability.CAP.of(contents.get(index).content()).getFluids();
            if (fluids.length > 0 && !fluids[0].isEmpty()) {
                tank.setFluid(fluids[0].copy());
            }
        }
    }
}
