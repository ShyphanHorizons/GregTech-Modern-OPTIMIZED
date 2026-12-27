package com.gregtechceu.gtceu.integration.recipeviewer.emi.recipe;

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.integration.recipeviewer.widgets.GTRecipePreviewWidget;

import com.lowdragmc.lowdraglib.emi.ModularEmiRecipe;
import com.lowdragmc.lowdraglib.emi.ModularForegroundRenderWidget;
import com.lowdragmc.lowdraglib.emi.ModularWrapperWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.jei.ModularWrapper;
import com.lowdragmc.lowdraglib.utils.Position;
import dev.emi.emi.api.neoforge.NeoForgeEmiStack;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

import java.util.Collections;
import java.util.List;

public class GTEmiRecipe extends ModularEmiRecipe<WidgetGroup> {

    final EmiRecipeCategory category;
    final GTRecipe recipe;

    public GTEmiRecipe(GTRecipe recipe, EmiRecipeCategory category) {
        super(() -> createRecipeWidget(recipe));
        this.category = category;
        this.recipe = recipe;
    }

    private static WidgetGroup createRecipeWidget(GTRecipe recipe) {
        // Match the complete 7.0.2 XEI recipe widget: duration, total EU, EU/t,
        // required voltage tier, overclock controls, conditions and recipe data info.
        // EMI owns the ingredient overlays, so suppress the preview's local slot contents.
        return new GTRecipePreviewWidget(recipe, false);
    }

    @Override
    public net.minecraft.resources.ResourceLocation getId() {
        return recipe.getId();
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        WidgetGroup recipeWidget = this.widget.get();
        ModularWrapper<WidgetGroup> modular = new ModularWrapper<>(recipeWidget);
        modular.setRecipeWidget(0, 0);
        synchronized (CACHE_OPENED) {
            CACHE_OPENED.add(modular);
        }

        // Render the editable LDLib .rtui tree. EMI overlays its live ingredient slots
        // at the actual serialized widget positions, preserving recipe transfer/search.
        widgets.add(new ModularWrapperWidget(modular, Collections.emptyList()));
        widgets.add(new ModularForegroundRenderWidget(modular));

        var layout = recipe.recipeType.getUiLayout();
        Widget recipeGroupWidget = findWidget(recipeWidget, "recipe_group");
        Position recipeOffset = recipeGroupWidget == null ? new Position(0, 0) :
                absolutePosition(recipeWidget, recipeGroupWidget);
        var itemInputs = all(recipe.getInputContents(ItemRecipeCapability.CAP),
                recipe.getTickInputContents(ItemRecipeCapability.CAP));
        var fluidInputs = all(recipe.getInputContents(FluidRecipeCapability.CAP),
                recipe.getTickInputContents(FluidRecipeCapability.CAP));
        var itemOutputs = all(recipe.getOutputContents(ItemRecipeCapability.CAP),
                recipe.getTickOutputContents(ItemRecipeCapability.CAP));

        for (int i = 0; i < itemInputs.size(); i++) {
            Content content = itemInputs.get(i);
            var alternatives = java.util.Arrays.stream(ItemRecipeCapability.CAP.of(content.content()).getItems())
                    .map(stack -> EmiStack.of(stack).setChance(chance(content))).toList();
            Position fallback = offset(layout.getSlotPosition(IO.IN, ItemRecipeCapability.CAP, i), recipeOffset);
            Position pos = slotPosition(recipeWidget, "item_in_" + i, fallback);
            widgets.addSlot(EmiIngredient.of(alternatives), pos.x - 2, pos.y + 2).drawBack(false);
        }
        for (int i = 0; i < fluidInputs.size(); i++) {
            Content content = fluidInputs.get(i);
            var alternatives = java.util.Arrays.stream(FluidRecipeCapability.CAP.of(content.content()).getFluids())
                    .map(stack -> NeoForgeEmiStack.of(stack).setChance(chance(content))).toList();
            Position fallback = offset(layout.getSlotPosition(IO.IN, FluidRecipeCapability.CAP, i), recipeOffset);
            Position pos = slotPosition(recipeWidget, "fluid_in_" + i, fallback);
            widgets.addSlot(EmiIngredient.of(alternatives), pos.x, pos.y).drawBack(false);
        }
        for (int i = 0; i < itemOutputs.size(); i++) {
            Content content = itemOutputs.get(i);
            var alternatives = java.util.Arrays.stream(ItemRecipeCapability.CAP.of(content.content()).getItems())
                    .map(stack -> EmiStack.of(stack).setChance(chance(content))).toList();
            Position fallback = layout.getSlotPosition(IO.OUT, ItemRecipeCapability.CAP, i);
            fallback = offset(new Position(layout.getOutputStartX() + fallback.x, fallback.y), recipeOffset);
            Position pos = slotPosition(recipeWidget, "item_out_" + i, fallback);
            widgets.addSlot(EmiIngredient.of(alternatives), pos.x - 2, pos.y + 2).drawBack(false);
        }
        for (int i = 0; i < all(recipe.getOutputContents(FluidRecipeCapability.CAP),
                recipe.getTickOutputContents(FluidRecipeCapability.CAP)).size(); i++) {
            Content content = all(recipe.getOutputContents(FluidRecipeCapability.CAP),
                    recipe.getTickOutputContents(FluidRecipeCapability.CAP)).get(i);
            var alternatives = java.util.Arrays.stream(FluidRecipeCapability.CAP.of(content.content()).getFluids())
                    .map(stack -> NeoForgeEmiStack.of(stack).setChance(chance(content))).toList();
            Position fallback = layout.getSlotPosition(IO.OUT, FluidRecipeCapability.CAP, i);
            fallback = offset(new Position(layout.getOutputStartX() + fallback.x, fallback.y), recipeOffset);
            Position pos = slotPosition(recipeWidget, "fluid_out_" + i, fallback);
            widgets.addSlot(EmiIngredient.of(alternatives), pos.x, pos.y).drawBack(false);
        }

        Widget progress = findWidget(recipeWidget, "progress");
        Position progressPosition = progress == null ? null : absolutePosition(recipeWidget, progress);
        int progressX = progressPosition == null ? layout.getOutputStartX() - 30 + recipeOffset.x : progressPosition.x;
        int progressY = progressPosition == null ? layout.getRecipeViewerProgressY() + recipeOffset.y : progressPosition.y;
        widgets.addFillingArrow(progressX, progressY, recipe.duration);
    }

    /**
     * EMI positions ingredient overlays in recipe-root coordinates. LDLib stores each
     * widget's position relative to its immediate parent, so nested recipe slots must
     * accumulate every ancestor offset before being passed to EMI.
     */

    private static Position offset(Position position, Position offset) {
        return new Position(position.x + offset.x, position.y + offset.y);
    }

    private static Position slotPosition(WidgetGroup root, String id, Position fallback) {
        Widget widget = findWidget(root, id);
        return widget == null ? fallback : absolutePosition(root, widget);
    }

    private static Position absolutePosition(WidgetGroup root, Widget widget) {
        int x = 0;
        int y = 0;
        Widget current = widget;
        while (current != null && current != root) {
            Position position = current.getPosition();
            x += position.x;
            y += position.y;
            current = current.getParent();
        }
        // A widget not attached to this recipe tree should never happen; preserve its
        // own position rather than silently placing it at (0, 0).
        return current == root ? new Position(x, y) : widget.getPosition();
    }

    private static Widget findWidget(WidgetGroup root, String id) {
        for (Widget widget : root.getContainedWidgets(true)) {
            if (id.equals(widget.getId())) return widget;
        }
        return null;
    }

    @Override
    public List<Widget> getFlatWidgetCollection(WidgetGroup widgetIn) {
        return widgetIn.getContainedWidgets(true);
    }

    private static float chance(Content content) {
        return content.maxChance() <= 0 ? 1.0f : (float) content.chance() / content.maxChance();
    }

    private static List<Content> all(List<Content> normal, List<Content> tick) {
        List<Content> result = new ObjectArrayList<>(normal.size() + tick.size());
        result.addAll(normal);
        result.addAll(tick);
        return result;
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return category;
    }

    @Override
    public List<EmiIngredient> getInputs() {
        List<EmiIngredient> ingredients = new ObjectArrayList<>();
        var items = all(recipe.getInputContents(ItemRecipeCapability.CAP),
                recipe.getTickInputContents(ItemRecipeCapability.CAP));
        var fluids = all(recipe.getInputContents(FluidRecipeCapability.CAP),
                recipe.getTickInputContents(FluidRecipeCapability.CAP));

        for (Content content : items) {
            var alternatives = java.util.Arrays.stream(ItemRecipeCapability.CAP.of(content.content()).getItems())
                    .map(stack -> EmiStack.of(stack).setChance(chance(content))).toList();
            ingredients.add(EmiIngredient.of(alternatives));
        }
        for (Content content : fluids) {
            var alternatives = java.util.Arrays.stream(FluidRecipeCapability.CAP.of(content.content()).getFluids())
                    .map(stack -> NeoForgeEmiStack.of(stack).setChance(chance(content))).toList();
            ingredients.add(EmiIngredient.of(alternatives));
        }
        return ingredients;
    }

    @Override
    public List<EmiStack> getOutputs() {
        List<EmiStack> outputs = new ObjectArrayList<>();
        var items = all(recipe.getOutputContents(ItemRecipeCapability.CAP),
                recipe.getTickOutputContents(ItemRecipeCapability.CAP));
        var fluids = all(recipe.getOutputContents(FluidRecipeCapability.CAP),
                recipe.getTickOutputContents(FluidRecipeCapability.CAP));

        for (Content content : items) {
            var stacks = ItemRecipeCapability.CAP.of(content.content()).getItems();
            if (stacks.length > 0) outputs.add(EmiStack.of(stacks[0]).setChance(chance(content)));
        }
        for (Content content : fluids) {
            var stacks = FluidRecipeCapability.CAP.of(content.content()).getFluids();
            if (stacks.length > 0) outputs.add(NeoForgeEmiStack.of(stacks[0]).setChance(chance(content)));
        }
        return outputs;
    }
}
