package com.gregtechceu.gtceu.core.mixins.client;

import com.gregtechceu.gtceu.client.util.RenderUtil;
import com.gregtechceu.gtceu.integration.kjs.AvaritiaVisualEffects;

import net.minecraft.client.gui.GuiGraphics;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsMixin {

    @WrapMethod(method = "renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;IIII)V")
    private void gtceu$renderResearchItemContent(@Nullable LivingEntity entity, @Nullable Level level,
                                                 ItemStack stack, int x, int y, int seed, int z,
                                                 Operation<Void> original) {
        if (!RenderUtil.renderResearchItemContent((GuiGraphics) (Object) this, original,
                entity, level, stack, x, y, z, seed)) {
            original.call(entity, level, stack, x, y, seed, z);
        }
    }
    @WrapMethod(method = "renderItem(Lnet/minecraft/world/item/ItemStack;II)V")
    private void gtceu$renderAvaritiaEffects(ItemStack stack, int x, int y, Operation<Void> original) {
        AvaritiaVisualEffects.Effect effect = AvaritiaVisualEffects.effectsFor(stack);
        GuiGraphics graphics = (GuiGraphics) (Object) this;

        if (effect.pulse()) {
            PoseStack pose = graphics.pose();
            float phase = (System.nanoTime() / 1_000_000L) / 95.0f;
            float scale = 1.0f + 0.045f * (float) Math.sin(phase);
            float offset = 0.45f * (float) Math.sin(phase * 1.9f);
            pose.pushPose();
            pose.translate(x + 8.0f + offset, y + 8.0f, 0.0f);
            pose.scale(scale, scale, 1.0f);
            pose.translate(-(x + 8.0f), -(y + 8.0f), 0.0f);
            try {
                original.call(stack, x, y);
            } finally {
                pose.popPose();
            }
        } else {
            original.call(stack, x, y);
        }

        if (effect.stars()) gtceu$drawAvaritiaStars(graphics, x, y);
    }

    private static void gtceu$drawAvaritiaStars(GuiGraphics graphics, int x, int y) {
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
