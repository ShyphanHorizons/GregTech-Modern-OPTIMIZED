package com.gregtechceu.gtceu.integration.recipeviewer.widgets;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.GTCapability;
import com.gregtechceu.gtceu.api.capability.GTCapabilityHelper;
import com.gregtechceu.gtceu.api.item.module.*;
import com.gregtechceu.gtceu.common.recipe.type.EquipmentFoundryRecipe;

import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

import net.minecraft.world.item.ItemStack;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public class ModuleRecipeWidget extends WidgetGroup {

    public ModuleRecipeWidget(EquipmentFoundryRecipe recipe) {
        super(0, 0, 176, 180);
        addWidget(new LabelWidget(4, 4, "Equipment foundry modules"));

        List<EquipmentFoundryRecipe.TierEntry> orderedEntries = recipe.getEntries().stream()
                .sorted(Comparator.comparingInt(entry -> entry.moduleForTier() instanceof ITieredItemModule tiered
                        ? tiered.getTier() : -1))
                .toList();

        int y = 20;
        for (var entry : orderedEntries) {
            ItemModule module = entry.moduleForTier().value();
            ItemStack[] moduleItems = entry.ingredient().getItems();
            ItemStack[] equipment = getEquipment(recipe, module);
            ItemStack[] results = Arrays.stream(equipment)
                    .map(stack -> getResult(recipe, stack, moduleItems[0]))
                    .toArray(ItemStack[]::new);

            IModularItem modularItem = GTCapabilityHelper.getModularItem(results.length == 0
                    ? ItemStack.EMPTY : results[0]);
            ModuleContext context = modularItem == null ? null : modularItem.getModuleContext(module);
            String displayName = context == null ? module.getId().toString()
                    : module.getDisplayName(context).getString();
            addWidget(new LabelWidget(4, y, displayName + (getTier(module) < 0 ? ""
                    : " (" + GTValues.VNF[getTier(module)] + ")")));
            y += 14;
            addWidget(new LabelWidget(8, y, "Module item: " + nameOf(moduleItems)));
            y += 12;
            addWidget(new LabelWidget(8, y, "Equipment: " + nameOf(equipment)));
            y += 12;
            addWidget(new LabelWidget(8, y, "Result: " + nameOf(results)));
            y += 16;
            if (y > 160) break;
        }
    }

    private static String nameOf(ItemStack[] stacks) {
        return Arrays.stream(stacks).filter(stack -> !stack.isEmpty())
                .map(stack -> stack.getHoverName().getString()).distinct().limit(3)
                .reduce((a, b) -> a + ", " + b).orElse("None");
    }

    private static int getTier(ItemModule module) {
        return module instanceof ITieredItemModule tiered ? tiered.getTier() : -1;
    }

    private static ItemStack[] getEquipment(EquipmentFoundryRecipe recipe, ItemModule module) {
        return Arrays.stream(recipe.getEquipment().getItems())
                .filter(stack -> {
                    var capability = stack.getCapability(GTCapability.CAPABILITY_MODULAR_ITEM);
                    return capability != null && capability.attach(module, ItemStack.EMPTY, true) != null;
                })
                .toArray(ItemStack[]::new);
    }

    private static ItemStack getResult(EquipmentFoundryRecipe recipe, ItemStack equipment, ItemStack moduleItem) {
        ItemStack copy = equipment.copy();
        recipe.applyToItem(copy, moduleItem, 0);
        return copy;
    }
}
