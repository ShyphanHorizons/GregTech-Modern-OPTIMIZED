package com.gregtechceu.gtceu.api.gui.widget;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.utils.Position;
import com.lowdragmc.lowdraglib.utils.Size;
import com.mojang.math.Axis;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.NotNull;

import java.util.function.DoubleSupplier;

/**
 * The needle overlay used by the 7.5.3 steam-machine GUI.
 */
public class SteamDialWidget extends Widget {

    private final DoubleSupplier progress;
    private float lastAngle = Float.NaN;

    public SteamDialWidget(int x, int y, DoubleSupplier progress) {
        super(new Position(x, y), new Size(32, 32));
        this.progress = progress;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void drawInBackground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.drawInBackground(graphics, mouseX, mouseY, partialTicks);

        float progressPercent = Mth.clamp((float) progress.getAsDouble(), 0.0f, 1.0f);
        float angle = Mth.lerp(progressPercent, (float) Math.PI, 0.0f);
        lastAngle = Float.isNaN(lastAngle) ? angle : (lastAngle + angle) / 2.0f;

        graphics.pose().pushPose();
        graphics.pose().translate(getPosition().x + 16, getPosition().y + 16, 0);
        graphics.pose().mulPose(Axis.ZP.rotation(-lastAngle + (float) Math.PI / 2.0f));
        graphics.fill(-1, -14, 1, 0, 0xFF444444);
        graphics.pose().popPose();
    }
}
