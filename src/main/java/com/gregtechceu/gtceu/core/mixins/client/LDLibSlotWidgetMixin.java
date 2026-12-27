package com.gregtechceu.gtceu.core.mixins.client;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.gui.widget.RecipeViewerSlotIngredients;

import net.minecraft.world.item.ItemStack;
import net.minecraft.client.gui.GuiGraphics;

import com.lowdragmc.lowdraglib.gui.widget.SlotWidget;
import com.lowdragmc.lowdraglib.gui.util.DrawerHelper;
import com.lowdragmc.lowdraglib.jei.JEIPlugin;
import com.lowdragmc.lowdraglib.utils.Position;
import com.lowdragmc.lowdraglib.utils.Size;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(SlotWidget.class)
public abstract class LDLibSlotWidgetMixin {

    @Inject(method = "getXEIIngredients", at = @At("HEAD"), cancellable = true)
    private void gtceu$useRecipeViewerAlternatives(CallbackInfoReturnable<List<Object>> cir) {
        SlotWidget slot = (SlotWidget) (Object) this;
        List<ItemStack> alternatives = RecipeViewerSlotIngredients.get(slot);
        if (alternatives == null || !GTCEu.Mods.isJEILoaded()) return;

        Position position = slot.getPosition();
        Size size = slot.getSize();
        List<Object> ingredients = new ArrayList<>(alternatives.size());
        for (ItemStack stack : alternatives) {
            Object ingredient = JEIPlugin.getItemIngredient(
                    stack, position.x, position.y, size.width, size.height);
            if (ingredient != null) ingredients.add(ingredient);
        }
        cir.setReturnValue(ingredients);
    }

    /** Paints the item icon after the slot background, leaving LDLib foreground tooltips unobstructed. */
    @Inject(method = "drawInBackground", at = @At("TAIL"))
    private void gtceu$drawRecipeItemOverlay(GuiGraphics graphics, int mouseX, int mouseY,
                                             float partialTicks,
                                             org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        SlotWidget slot = (SlotWidget) (Object) this;
        List<ItemStack> alternatives = RecipeViewerSlotIngredients.get(slot);
        if (alternatives == null || alternatives.isEmpty()) return;
        int index = (int) ((System.currentTimeMillis() / 1200L) % alternatives.size());
        ItemStack display = alternatives.get(index);
        if (display.isEmpty()) return;
        Position position = slot.getPosition();
        DrawerHelper.drawItemStack(graphics, display, position.x + 1, position.y + 1, -1, null);
    }
}
