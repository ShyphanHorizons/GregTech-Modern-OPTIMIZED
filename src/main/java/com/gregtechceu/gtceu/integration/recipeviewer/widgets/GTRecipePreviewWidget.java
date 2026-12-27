package com.gregtechceu.gtceu.integration.recipeviewer.widgets;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.WidgetUtils;
import com.gregtechceu.gtceu.api.gui.widget.DualProgressWidget;
import com.gregtechceu.gtceu.api.gui.widget.SlotWidget;
import com.gregtechceu.gtceu.api.gui.widget.TankWidget;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.OverclockingLogic;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;
import com.gregtechceu.gtceu.api.recipe.chance.logic.ChanceLogic;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.recipe.gui.GTRecipeTypeUILayout;
import com.gregtechceu.gtceu.common.machine.multiblock.electric.FusionReactorMachine;
import com.gregtechceu.gtceu.common.recipe.condition.ResearchCondition;
import com.gregtechceu.gtceu.utils.GTUtil;
import com.gregtechceu.gtceu.utils.lang.FormattingUtil;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;

import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.ProgressWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.jei.IngredientIO;
import com.lowdragmc.lowdraglib.utils.Position;
import com.lowdragmc.lowdraglib.utils.Size;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * LDLib recipe preview widget using the same editable .rtui layout resources as
 * GregTech CEu 7.0.2. Item/fluid slots are populated from the 8.x recipe contents.
 */
public class GTRecipePreviewWidget extends WidgetGroup {

    private final GTRecipe recipe;
    private final int minTier;
    private int tier;
    private boolean perfectOverclock;
    private LabelWidget durationLabel;
    private LabelWidget totalEnergyLabel;
    private LabelWidget voltageLabel;
    private LabelWidget tierLabel;

    public GTRecipePreviewWidget(GTRecipe recipe) {
        this(recipe, true);
    }

    /**
     * @param bindIngredients false when EMI supplies its own ingredient overlay widgets.
     */
    public GTRecipePreviewWidget(GTRecipe recipe, boolean bindIngredients) {
        this(recipe, recipe.recipeType.getUiLayout(), bindIngredients);
    }

    private GTRecipePreviewWidget(GTRecipe recipe, GTRecipeTypeUILayout layout, boolean bindIngredients) {
        super(0, 0, layout.getRecipeViewerSize().width, layout.getRecipeViewerSize().height);
        this.recipe = recipe;
        this.minTier = RecipeHelper.getRecipeEUtTier(recipe);
        this.tier = minTier;
        // Keep the recipe canvas texture in its own first child layer. Some LDLib
        // widget trees render a group's background after its children; using the
        // preview root's background can therefore paint the full GUI texture over
        // the item/fluid widgets and make otherwise-bound ingredients appear missing.
        WidgetGroup backgroundLayer = new WidgetGroup(0, 0,
                layout.getRecipeViewerSize().width, layout.getRecipeViewerSize().height);
        backgroundLayer.setBackground(GuiTextures.BACKGROUND);
        addWidget(backgroundLayer);

        WidgetGroup recipeGroup = layout.createEditableUITemplate(false, false).createDefault();
        recipeGroup.setId("recipe_group");
        // The 7.0.2 JEI layout reserves a minimum 150px recipe canvas and centers
        // narrower recipe templates inside it. Keep the widget group and its JEI
        // clickable-ingredient bounds in the same coordinate space; anchoring the
        // group at x=0 shifts every item/fluid overlay to the left for narrow types.
        int recipeCanvasWidth = Math.max(150, recipeGroup.getSize().width);
        int recipeGroupOffsetX = Math.max(0, (recipeCanvasWidth - recipeGroup.getSize().width) / 2);
        recipeGroup.setSelfPosition(new Position(recipeGroupOffsetX, 0));
        WidgetUtils.widgetByIdForEach(recipeGroup, "^progress$", ProgressWidget.class,
                progress -> progress.setProgressSupplier(ProgressWidget.JEIProgress));
        WidgetUtils.widgetByIdForEach(recipeGroup, "^progress$", DualProgressWidget.class,
                progress -> progress.setProgressSupplier(ProgressWidget.JEIProgress));
        addWidget(recipeGroup);

        // Render item slots in a dedicated root-level layer. A layout template may
        // contain image widgets whose draw order covers child slots; this layer is
        // appended after the complete recipe template so item icons are always on top.
        WidgetGroup itemOverlayLayer = new WidgetGroup(0, 0,
                Math.max(150, recipeGroup.getSize().width), layout.getRecipeViewerSize().height);
        if (bindIngredients) {
            bindItemSlots(recipeGroup, itemOverlayLayer, "item_in_",
                    all(recipe.getInputContents(ItemRecipeCapability.CAP),
                            recipe.getTickInputContents(ItemRecipeCapability.CAP)));
            bindItemSlots(recipeGroup, itemOverlayLayer, "item_out_",
                    all(recipe.getOutputContents(ItemRecipeCapability.CAP),
                            recipe.getTickOutputContents(ItemRecipeCapability.CAP)));
            bindFluidSlots(recipeGroup, "fluid_in_", all(recipe.getInputContents(FluidRecipeCapability.CAP),
                    recipe.getTickInputContents(FluidRecipeCapability.CAP)));
            bindFluidSlots(recipeGroup, "fluid_out_", all(recipe.getOutputContents(FluidRecipeCapability.CAP),
                    recipe.getTickOutputContents(FluidRecipeCapability.CAP)));
        }

        int infoY = recipeGroup.getSize().height + 5;
        if (recipe.recipeType.hasResearchSlot()) {
            List<ItemStack> researchItems = getResearchItems(recipe);
            SlotWidget researchSlot = new SlotWidget(new ItemStackHandler(1) {

                @Override
                public ItemStack getStackInSlot(int slotIndex) {
                    if (slotIndex != 0 || researchItems.isEmpty()) return ItemStack.EMPTY;
                    int cycleIndex = (int) ((System.currentTimeMillis() / 1200L) % researchItems.size());
                    return researchItems.get(cycleIndex).copy();
                }
            }, 0, 4, infoY, false, false)
                    .setBackgroundTexture(GuiTextures.SLOT)
                    .setIngredientIO(IngredientIO.RENDER_ONLY)
                    .setCanTakeItems(false)
                    .setCanPutItems(false)
                    .setDrawHoverTips(true)
                    .setRecipeViewerIngredients(researchItems);
            researchSlot.setId("gtce_visible_research");
            itemOverlayLayer.addWidget(new LabelWidget(26, infoY + 4,
                    Component.translatable("recipe_condition.gtceu.research")));
            itemOverlayLayer.addWidget(researchSlot);
            infoY += 22;
        }
        if (!recipe.data.getBoolean("hide_duration")) {
            durationLabel = new LabelWidget(4, infoY, Component.empty());
            addWidget(durationLabel);
            infoY += 10;
        }
        var recipeEUt = RecipeHelper.getRealEUtWithIO(recipe);
        if (!recipeEUt.isEmpty()) {
            totalEnergyLabel = new LabelWidget(4, infoY, Component.empty());
            addWidget(totalEnergyLabel);
            infoY += 10;
            voltageLabel = new LabelWidget(4, infoY, Component.empty()).setTextColor(-1);
            addWidget(voltageLabel);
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
        backgroundLayer.setSize(getSize());
        for (var modifier : layout.getRecipeUIModifiers()) {
            modifier.buildRecipeUI(recipe, this);
        }
        updateOverclockText();
        if (recipeEUt.isInput()) {
            int tierX = Math.max(4, getSize().width - 26);
            int tierY = Math.max(4, getSize().height - 10);
            tierLabel = new LabelWidget(tierX, tierY, GTValues.VNF[tier]).setTextColor(-1);
            tierLabel.setHoverTooltips(Component.translatable("gui.gtceu.recipe.required_tier", GTValues.VNF[minTier]));
            addWidget(new ButtonWidget(tierX, tierY, tierLabel.getSizeWidth(), tierLabel.getSizeHeight(),
                    click -> changeTier(click.button, click.isShiftClick))
                    .setHoverTooltips(Component.literal(
                            "Left click: higher tier; right click: lower tier; middle click: reset. Shift: perfect overclock.")));
            addWidget(tierLabel);
        }
        // Recipe modifiers may extend the information panel; keep both layers
        // sized to the final content while preserving the overlay as the last draw layer.
        backgroundLayer.setSize(getSize());
        itemOverlayLayer.setSize(getSize());
        // Must be the final child layer: recipe modifiers and layout image widgets
        // are allowed to draw over the template, never over ingredient icons.
        addWidget(itemOverlayLayer);
    }

    private void changeTier(int button, boolean shiftClick) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            tier = Math.min(GTValues.MAX, tier + 1);
        } else if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            tier = Math.max(minTier, tier - 1);
        } else if (button == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
            tier = minTier;
        } else {
            return;
        }
        perfectOverclock = shiftClick;
        updateOverclockText();
    }

    private void updateOverclockText() {
        var realEUt = RecipeHelper.getRealEUtWithIO(recipe);
        var inputEUt = recipe.getInputEUt();
        var displayEUt = realEUt.stack();
        int duration = recipe.duration;
        if (realEUt.isInput() && tier > minTier && !inputEUt.isEmpty()) {
            int overclocks = tier - minTier;
            if (minTier == GTValues.ULV) overclocks--;
            OverclockingLogic logic = perfectOverclock ? OverclockingLogic.PERFECT_OVERCLOCK :
                    OverclockingLogic.NON_PERFECT_OVERCLOCK;
            if (recipe.recipeType.id.getPath().equals("fusion_reactor")) {
                logic = FusionReactorMachine.FUSION_OC;
            }
            var params = new OverclockingLogic.OCParams(inputEUt.voltage(), duration, overclocks, 1);
            var result = logic.runOverclockingLogic(params, GTValues.V[tier]);
            duration = (int) (duration * result.durationMultiplier());
            inputEUt = inputEUt.multiplyVoltage(result.eutMultiplier());
            displayEUt = inputEUt;
        } else if (realEUt.isInput()) {
            displayEUt = inputEUt;
        }

        if (durationLabel != null) {
            durationLabel.setComponent(Component.translatable("gui.gtceu.recipe.duration",
                    FormattingUtil.formatNumbers(duration / 20.0f)));
        }
        if (totalEnergyLabel != null && !displayEUt.isEmpty()) {
            totalEnergyLabel.setComponent(Component.translatable("gui.gtceu.recipe.total",
                    FormattingUtil.formatNumbers(displayEUt.getTotalEU() * duration)));
        }
        if (voltageLabel != null && !displayEUt.isEmpty()) {
            int voltageTier = GTUtil.getTierByVoltage(displayEUt.voltage());
            float amperage = (float) displayEUt.getTotalEU() / GTValues.V[voltageTier];
            voltageLabel.setComponent(Component.translatable(
                    realEUt.isInput() ? "gui.gtceu.recipe.eu" : "gui.gtceu.recipe.eu_inverted",
                    FormattingUtil.formatNumber2Places(amperage), GTValues.VN[voltageTier])
                    .withStyle(ChatFormatting.UNDERLINE));
            voltageLabel.setHoverTooltips(Component.translatable("gui.gtceu.recipe.total_eu",
                    FormattingUtil.formatNumbers(displayEUt.getTotalEU())).withStyle(ChatFormatting.UNDERLINE));
        }
        if (tierLabel != null) {
            tierLabel.setComponent(Component.literal(GTValues.VNF[tier]));
        }
    }

    private static List<ItemStack> getResearchItems(GTRecipe recipe) {
        List<ItemStack> items = new ArrayList<>();
        for (var condition : recipe.conditions) {
            if (condition instanceof ResearchCondition researchCondition) {
                for (var entry : researchCondition.data) {
                    ItemStack dataItem = entry.dataItem();
                    if (!dataItem.isEmpty()) items.add(dataItem.copy());
                }
            }
        }
        return List.copyOf(items);
    }

    private static List<Content> all(List<Content> normal, List<Content> tick) {
        List<Content> result = new ArrayList<>(normal.size() + tick.size());
        result.addAll(normal);
        result.addAll(tick);
        return result;
    }

    private static void bindItemSlots(WidgetGroup group, WidgetGroup overlayLayer,
                                      String idPrefix, List<Content> contents) {
        for (Widget widget : WidgetUtils.getWidgetsById(group, "^" + idPrefix + "[0-9]+$")) {
            // Legacy .rtui files can deserialize a vanilla LDLib slot instead of the
            // registered GTCEu subclass. Bind both forms; otherwise the slot remains
            // visually empty even though the recipe contains an item ingredient.
            if (!(widget instanceof com.lowdragmc.lowdraglib.gui.widget.SlotWidget slot)) continue;
            int index = WidgetUtils.widgetIdIndex(widget);
            if (index < 0 || index >= contents.size()) continue;
            // Recipe capability alternatives are stored as a NonNullList.
            List<ItemStack> stacks = asItemStackList(
                    ItemRecipeCapability.CAP.of(contents.get(index).content()).getItems());
            var content = contents.get(index);
            float chance = content.maxChance() > 0 ? (float) content.chance() / content.maxChance() : 1.0f;
            // The template slot supplies the legacy .rtui slot background and position only.
            // Keep it empty and RENDER_ONLY: ModularUIRecipeCategory enumerates every
            // IRecipeIngredientSlot in the widget tree, so populating this slot as well
            // as the overlay creates two JEI ingredient slots for one recipe ingredient.
            slot.setHandlerSlot(new ItemStackHandler(1), 0)
                    .setCanTakeItems(false)
                    .setCanPutItems(false)
                    .setDrawHoverTips(false)
                    .setIngredientIO(IngredientIO.RENDER_ONLY);

            // Render and register the ingredient exactly once, in the final root-level
            // layer. Its coordinates are copied from the original slot after the
            // recipe group has been centered, so the 7.5.3 .rtui layout remains intact.
            ItemStackHandler visibleHandler = new ItemStackHandler(1) {

                @Override
                public net.minecraft.world.item.ItemStack getStackInSlot(int slotIndex) {
                    if (slotIndex != 0 || stacks.isEmpty()) return ItemStack.EMPTY;
                    int cycleIndex = (int) ((System.currentTimeMillis() / 1200L) % stacks.size());
                    return stacks.get(cycleIndex).copy();
                }
            };
            // getPosition() is already in window/root coordinates and includes
            // recipeGroupOffsetX. Adding that offset again shifts centered templates
            // twice, placing their visible item icons outside their actual slots.
            Position position = widget.getPosition();
            SlotWidget visibleSlot = new SlotWidget(visibleHandler, 0,
                    position.x, position.y, false, false)
                    .setIngredientIO(idPrefix.endsWith("_in_") ? IngredientIO.INPUT : IngredientIO.OUTPUT)
                    .setCanTakeItems(false)
                    .setCanPutItems(false)
                    .setDrawHoverTips(true)
                    .setXEIChance(chance)
                    .setRecipeViewerIngredients(stacks)
                    .setOnAddedTooltips((ignored, tooltip) -> tooltip.addAll(Content.chanceTooltips(content, ChanceLogic.OR.value())));
            visibleSlot.setId("gtce_visible_item_" + idPrefix + index);
            overlayLayer.addWidget(visibleSlot);
        }
    }

    /**
     * Normalize recipe capability output across GTCEu/NeoForge API variants.
     * Some versions expose ItemStack[], others expose a NonNullList<ItemStack>.
     */
    private static List<ItemStack> asItemStackList(Object rawStacks) {
        List<ItemStack> result = new ArrayList<>();
        if (rawStacks instanceof ItemStack[] array) {
            for (ItemStack stack : array) {
                if (stack != null && !stack.isEmpty()) result.add(stack);
            }
        } else if (rawStacks instanceof List<?> list) {
            for (Object value : list) {
                if (value instanceof ItemStack stack && !stack.isEmpty()) result.add(stack);
            }
        }
        return List.copyOf(result);
    }

    private static void bindFluidSlots(WidgetGroup group, String idPrefix, List<Content> contents) {
        for (Widget widget : WidgetUtils.getWidgetsById(group, "^" + idPrefix + "[0-9]+$")) {
            if (!(widget instanceof TankWidget tank)) continue;
            int index = WidgetUtils.widgetIdIndex(widget);
            if (index < 0 || index >= contents.size()) continue;
            var fluids = FluidRecipeCapability.CAP.of(contents.get(index).content()).getFluids();
            tank.setIngredientIO(idPrefix.endsWith("_in_") ? IngredientIO.INPUT : IngredientIO.OUTPUT)
                    .setDrawHoverTips(true)
                    .setRecipeViewerFluids(fluids);
        }
    }
}
