package com.gregtechceu.gtceu.integration.recipeviewer.emi.recipe;

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.Content;

import com.lowdragmc.lowdraglib.emi.ModularEmiRecipe;
import com.lowdragmc.lowdraglib.emi.ModularForegroundRenderWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.jei.ModularWrapper;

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
        var layout = recipe.recipeType.getUiLayout();
        WidgetGroup root = layout.createEditableUITemplate(false, false).createDefault();
        for (var modifier : layout.getRecipeUIModifiers()) {
            modifier.buildRecipeUI(recipe, root);
        }
        return root;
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

        // LDLib renders the editable .rtui tree; EMI keeps ownership of recipe slots,
        // ingredient alternatives, chance display, recipe transfer and search indexing.
        widgets.add(new GTCustomModularEmiRecipe(modular, Collections.emptyList()));
        widgets.add(new ModularForegroundRenderWidget(modular));

        var layout = recipe.recipeType.getUiLayout();
        var itemInputs = all(recipe.getInputContents(ItemRecipeCapability.CAP),
                recipe.getTickInputContents(ItemRecipeCapability.CAP));
        var fluidInputs = all(recipe.getInputContents(FluidRecipeCapability.CAP),
                recipe.getTickInputContents(FluidRecipeCapability.CAP));
        var itemOutputs = all(recipe.getOutputContents(ItemRecipeCapability.CAP),
                recipe.getTickOutputContents(ItemRecipeCapability.CAP));
        var fluidOutputs = all(recipe.getOutputContents(FluidRecipeCapability.CAP),
                recipe.getTickOutputContents(FluidRecipeCapability.CAP));

        for (int i = 0; i < itemInputs.size(); i++) {
            Content content = itemInputs.get(i);
            var alternatives = java.util.Arrays.stream(ItemRecipeCapability.CAP.of(content.content()).getItems())
                    .map(stack -> EmiStack.of(stack).setChance(chance(content))).toList();
            var pos = layout.getSlotPosition(IO.IN, ItemRecipeCapability.CAP, i);
            widgets.addSlot(EmiIngredient.of(alternatives), pos.x, pos.y).drawBack(false);
        }
        for (int i = 0; i < fluidInputs.size(); i++) {
            Content content = fluidInputs.get(i);
            var alternatives = java.util.Arrays.stream(FluidRecipeCapability.CAP.of(content.content()).getFluids())
                    .map(stack -> NeoForgeEmiStack.of(stack).setChance(chance(content))).toList();
            var pos = layout.getSlotPosition(IO.IN, FluidRecipeCapability.CAP, i);
            widgets.addSlot(EmiIngredient.of(alternatives), pos.x, pos.y).drawBack(false);
        }

        int outputStartX = layout.getOutputStartX();
        for (int i = 0; i < itemOutputs.size(); i++) {
            Content content = itemOutputs.get(i);
            var alternatives = java.util.Arrays.stream(ItemRecipeCapability.CAP.of(content.content()).getItems())
                    .map(stack -> EmiStack.of(stack).setChance(chance(content))).toList();
            var pos = layout.getSlotPosition(IO.OUT, ItemRecipeCapability.CAP, i);
            widgets.addSlot(EmiIngredient.of(alternatives), outputStartX + pos.x, pos.y).drawBack(false);
        }
        for (int i = 0; i < fluidOutputs.size(); i++) {
            Content content = fluidOutputs.get(i);
            var alternatives = java.util.Arrays.stream(FluidRecipeCapability.CAP.of(content.content()).getFluids())
                    .map(stack -> NeoForgeEmiStack.of(stack).setChance(chance(content))).toList();
            var pos = layout.getSlotPosition(IO.OUT, FluidRecipeCapability.CAP, i);
            widgets.addSlot(EmiIngredient.of(alternatives), outputStartX + pos.x, pos.y).drawBack(false);
        }
        widgets.addFillingArrow(layout.getOutputStartX() - 30, layout.getRecipeViewerProgressY(), recipe.duration);
    }

    @Override
    public List<Widget> getFlatWidgetCollection(Widget widgetIn) {
        return Collections.emptyList();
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
