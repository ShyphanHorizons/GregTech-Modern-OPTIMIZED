package com.gregtechceu.gtceu.api.gui.widget;

import com.lowdragmc.lowdraglib.gui.widget.SlotWidget;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Stores all JEI alternatives for native LDLib item slots in recipe previews. */
public final class RecipeViewerSlotIngredients {

    private static final Map<SlotWidget, List<ItemStack>> INGREDIENTS = new WeakHashMap<>();

    private RecipeViewerSlotIngredients() {}

    public static synchronized void set(SlotWidget slot, List<ItemStack> ingredients) {
        List<ItemStack> copy = ingredients.stream()
                .filter(stack -> !stack.isEmpty())
                .map(ItemStack::copy)
                .toList();
        if (copy.isEmpty()) {
            INGREDIENTS.remove(slot);
        } else {
            INGREDIENTS.put(slot, copy);
        }
    }

    public static synchronized List<ItemStack> get(SlotWidget slot) {
        return INGREDIENTS.get(slot);
    }
}
