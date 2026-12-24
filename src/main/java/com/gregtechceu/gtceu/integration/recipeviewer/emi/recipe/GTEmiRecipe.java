package com.gregtechceu.gtceu.integration.recipeviewer.emi.recipe;

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;
import com.gregtechceu.gtceu.utils.GTUtil;
import com.gregtechceu.gtceu.utils.lang.FormattingUtil;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.Content;

import com.lowdragmc.lowdraglib.emi.ModularEmiRecipe;
import com.lowdragmc.lowdraglib.emi.ModularForegroundRenderWidget;
import com.lowdragmc.lowdraglib.emi.ModularWrapperWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.utils.Size;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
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
        var layout = recipe.recipeType.getUiLayout();
        WidgetGroup root = layout.createEditableUITemplate(false, false).createDefault();
        for (var modifier : layout.getRecipeUIModifiers()) {
            modifier.buildRecipeUI(recipe, root);
        }
        addRecipeInformation(recipe, root);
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

        // Render the editable LDLib .rtui tree. EMI overlays its live ingredient slots
        // at the actual serialized widget positions, preserving recipe transfer/search.
        widgets.add(new ModularWrapperWidget(modular, Collections.emptyList()));
        widgets.add(new ModularForegroundRenderWidget(modular));

        var layout = recipe.recipeType.getUiLayout();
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
            Position fallback = layout.getSlotPosition(IO.IN, ItemRecipeCapability.CAP, i);
            Position pos = slotPosition(recipeWidget, "item_in_" + i, fallback);
            widgets.addSlot(EmiIngredient.of(alternatives), pos.x, pos.y).drawBack(false);
        }
        for (int i = 0; i < fluidInputs.size(); i++) {
            Content content = fluidInputs.get(i);
            var alternatives = java.util.Arrays.stream(FluidRecipeCapability.CAP.of(content.content()).getFluids())
                    .map(stack -> NeoForgeEmiStack.of(stack).setChance(chance(content))).toList();
            Position fallback = layout.getSlotPosition(IO.IN, FluidRecipeCapability.CAP, i);
            Position pos = slotPosition(recipeWidget, "fluid_in_" + i, fallback);
            widgets.addSlot(EmiIngredient.of(alternatives), pos.x, pos.y).drawBack(false);
        }
        for (int i = 0; i < itemOutputs.size(); i++) {
            Content content = itemOutputs.get(i);
            var alternatives = java.util.Arrays.stream(ItemRecipeCapability.CAP.of(content.content()).getItems())
                    .map(stack -> EmiStack.of(stack).setChance(chance(content))).toList();
            Position fallback = layout.getSlotPosition(IO.OUT, ItemRecipeCapability.CAP, i);
            fallback = new Position(layout.getOutputStartX() + fallback.x, fallback.y);
            Position pos = slotPosition(recipeWidget, "item_out_" + i, fallback);
            widgets.addSlot(EmiIngredient.of(alternatives), pos.x, pos.y).drawBack(false);
        }
        for (int i = 0; i < all(recipe.getOutputContents(FluidRecipeCapability.CAP),
                recipe.getTickOutputContents(FluidRecipeCapability.CAP)).size(); i++) {
            Content content = all(recipe.getOutputContents(FluidRecipeCapability.CAP),
                    recipe.getTickOutputContents(FluidRecipeCapability.CAP)).get(i);
            var alternatives = java.util.Arrays.stream(FluidRecipeCapability.CAP.of(content.content()).getFluids())
                    .map(stack -> NeoForgeEmiStack.of(stack).setChance(chance(content))).toList();
            Position fallback = layout.getSlotPosition(IO.OUT, FluidRecipeCapability.CAP, i);
            fallback = new Position(layout.getOutputStartX() + fallback.x, fallback.y);
            Position pos = slotPosition(recipeWidget, "fluid_out_" + i, fallback);
            widgets.addSlot(EmiIngredient.of(alternatives), pos.x, pos.y).drawBack(false);
        }

        Widget progress = findWidget(recipeWidget, "progress");
        Position progressPosition = progress == null ? null : absolutePosition(recipeWidget, progress);
        int progressX = progressPosition == null ? layout.getOutputStartX() - 30 : progressPosition.x;
        int progressY = progressPosition == null ? layout.getRecipeViewerProgressY() : progressPosition.y;
        widgets.addFillingArrow(progressX, progressY, recipe.duration);
    }

    /**
     * EMI positions ingredient overlays in recipe-root coordinates. LDLib stores each
     * widget's position relative to its immediate parent, so nested recipe slots must
     * accumulate every ancestor offset before being passed to EMI.
     */

    /**
     * Keep EMI's recipe information panel in parity with the 7.0.2 recipe viewer:
     * duration, total energy, EU/t and voltage tier, recipe conditions, data-driven
     * requirements, and recipe-type-specific UI modifiers.
     */
    private static void addRecipeInformation(GTRecipe recipe, WidgetGroup root) {
        int infoY = root.getSize().height + 5;
        if (!recipe.data.getBoolean("hide_duration")) {
            root.addWidget(new LabelWidget(4, infoY, Component.translatable(
                    "gtceu.recipe.duration", FormattingUtil.formatNumbers(recipe.duration / 20.0f)).getString()));
            infoY += 10;
        }

        var realEUt = RecipeHelper.getRealEUtWithIO(recipe);
        if (!realEUt.isEmpty()) {
            var displayEUt = realEUt.isInput() ? recipe.getInputEUt() : realEUt.stack();
            if (!displayEUt.isEmpty()) {
                root.addWidget(new LabelWidget(4, infoY, Component.translatable(
                        "gtceu.recipe.total",
                        FormattingUtil.formatNumbers(displayEUt.getTotalEU() * recipe.duration)).getString()));
                infoY += 10;

                int voltageTier = GTUtil.getTierByVoltage(displayEUt.voltage());
                float amperage = (float) displayEUt.getTotalEU() / GTValues.V[voltageTier];
                root.addWidget(new LabelWidget(4, infoY, Component.translatable(
                        realEUt.isInput() ? "gtceu.recipe.eu" : "gtceu.recipe.eu_inverted",
                        FormattingUtil.formatNumber2Places(amperage), GTValues.VN[voltageTier])
                        .withStyle(ChatFormatting.UNDERLINE).getString()));
                infoY += 10;
            }
        }

        if (realEUt.isInput()) {
            int requiredTier = RecipeHelper.getRecipeEUtTier(recipe);
            root.addWidget(new LabelWidget(4, infoY, Component.translatable(
                    "gtceu.recipe.required_tier", GTValues.VNF[requiredTier]).getString()));
            infoY += 10;
        }

        for (var condition : recipe.conditions) {
            Component tooltip = condition.getTooltips();
            if (tooltip != null) {
                root.addWidget(new LabelWidget(4, infoY, tooltip.getString()));
                infoY += 10;
            }
        }
        for (var dataInfo : recipe.recipeType.getDataInfos()) {
            Component info = dataInfo.apply(recipe.data);
            if (info != null) {
                root.addWidget(new LabelWidget(4, infoY, info.getString()));
                infoY += 10;
            }
        }
        root.setSize(new Size(root.getSize().width, infoY + 4));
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
