package com.gregtechceu.gtceu.core.mixins.client;

import com.gregtechceu.gtceu.integration.kjs.AvaritiaVisualEffects;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds the optional Avaritia-like pulse and star overlay to inventory item icons.
 * No Re:Avaritia classes are referenced, so the mixin is safe when that mod is absent.
 */
@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsAvaritiaEffectsMixin {

    @Unique
    private static final ThreadLocal<Boolean> GTCEU$PULSE_POSE = ThreadLocal.withInitial(() -> false);

    @Inject(method = "renderItem(Lnet/minecraft/world/item/ItemStack;II)V", at = @At("HEAD"))
    private void gtceu$beforeItemRender(ItemStack stack, int x, int y, CallbackInfo ci) {
        AvaritiaVisualEffects.Effect effect = AvaritiaVisualEffects.effectsFor(stack);
        GTCEU$PULSE_POSE.set(effect.pulse());
        if (!effect.pulse()) return;

        GuiGraphics graphics = (GuiGraphics) (Object) this;
        PoseStack pose = graphics.pose();
        float phase = (System.nanoTime() / 1_000_000L) / 95.0f;
        float scale = 1.0f + 0.045f * (float) Math.sin(phase);
        float offset = 0.45f * (float) Math.sin(phase * 1.9f);
        pose.pushPose();
        pose.translate(x + 8.0f + offset, y + 8.0f, 0.0f);
        pose.scale(scale, scale, 1.0f);
        pose.translate(-(x + 8.0f), -(y + 8.0f), 0.0f);
    }

    @Inject(method = "renderItem(Lnet/minecraft/world/item/ItemStack;II)V", at = @At("RETURN"))
    private void gtceu$afterItemRender(ItemStack stack, int x, int y, CallbackInfo ci) {
        AvaritiaVisualEffects.Effect effect = AvaritiaVisualEffects.effectsFor(stack);
        if (effect.stars()) gtceu$drawStars((GuiGraphics) (Object) this, x, y);
        if (Boolean.TRUE.equals(GTCEU$PULSE_POSE.get())) {
            ((GuiGraphics) (Object) this).pose().popPose();
        }
        GTCEU$PULSE_POSE.remove();
    }

    @Unique
    private static void gtceu$drawStars(GuiGraphics graphics, int x, int y) {
        float phase = (System.nanoTime() / 1_000_000L) / 180.0f;
        for (int i = 0; i < 4; i++) {
            double angle = phase + i * (Math.PI / 2.0);
            int radius = 7 + (int) (1.5 * Math.sin(phase * 1.7f + i));
            int cx = x + 8 + (int) Math.round(Math.cos(angle) * radius);
            int cy = y + 8 + (int) Math.round(Math.sin(angle) * radius);
            int alpha = 150 + (int) (90 * (0.5 + 0.5 * Math.sin(phase * 2.0f + i)));
            int color = (alpha << 24) | 0xD8F7FF;
            graphics.fill(cx, cy - 2, cx + 1, cy + 3, color);
            graphics.fill(cx - 2, cy, cx + 3, cy + 1, color);
            graphics.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFFF4FF);
        }
    }
}
