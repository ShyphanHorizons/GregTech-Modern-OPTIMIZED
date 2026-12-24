package com.gregtechceu.gtceu.common.recipe.gui;

import com.gregtechceu.gtceu.api.GTCEuAPI;
import com.gregtechceu.gtceu.api.block.ICoilType;
import com.gregtechceu.gtceu.api.recipe.gui.RecipeUIModifier;
import com.gregtechceu.gtceu.common.recipe.condition.ResearchCondition;
import com.gregtechceu.gtceu.utils.lang.FormattingUtil;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

import java.util.ArrayList;
import java.util.List;

public class GTRecipeUIModifiers {

    private static void addLine(WidgetGroup widget, String text) {
        int y = widget.getSize().height;
        widget.addWidget(new LabelWidget(0, y, text));
        widget.setSize(new com.lowdragmc.lowdraglib.utils.Size(widget.getSize().width, y + 10));
    }

    public static final RecipeUIModifier TEMP_COIL_INFO = (recipe, widget) -> {
        if (!recipe.data.contains("ebf_temp")) return;
        int temp = recipe.data.getInt("ebf_temp");
        addLine(widget, Component.translatable("gui.gtceu.recipe.temperature",
                FormattingUtil.formatTemperature(temp)).getString());

        ICoilType requiredCoil = ICoilType.getMinRequiredType(temp);
        if (requiredCoil != null && requiredCoil.getMaterial() != null) {
            addLine(widget, Component.translatable("gui.gtceu.recipe.coil.tier",
                    Component.translatable(requiredCoil.getMaterial().value().getUnlocalizedName()).getString())
                    .getString());
        }

        List<ItemStack> items = GTCEuAPI.HEATING_COILS.entrySet().stream()
                .filter(coil -> coil.getKey().getCoilTemperature() >= temp)
                .map(coil -> new ItemStack(coil.getValue().get())).toList();
        if (!items.isEmpty()) {
            addLine(widget, Component.translatable("gui.gtceu.recipe.coils_available",
                    String.join(", ", items.stream().map(stack -> stack.getHoverName().getString()).toList()))
                    .getString());
        }
    };

    public static final RecipeUIModifier RESEARCH_INFO = (recipe, widget) -> {
        for (var condition : recipe.conditions) {
            if (condition instanceof ResearchCondition researchCondition) {
                List<String> names = new ArrayList<>();
                for (var researchItem : researchCondition.getData()) {
                    ItemStack stack = researchItem.dataItem();
                    if (!stack.isEmpty()) names.add(stack.getHoverName().getString());
                }
                if (!names.isEmpty()) addLine(widget, String.join(", ", names));
            }
        }
    };
}
