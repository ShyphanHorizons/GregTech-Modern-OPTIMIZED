package com.gregtechceu.gtceu.integration.kjs;

import com.gregtechceu.gtceu.GTCEu;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;

import java.io.IOException;

/** Operator command for validating and exporting GTCEu JSON-authored recipes to KubeJS. */
public final class GTRecipeJsonExportCommand {
    private GTRecipeJsonExportCommand() {}

    public static int export(CommandSourceStack source) {
        try {
            GTRecipeJsonExportService.ExportResult result = GTRecipeJsonExportService.export();
            source.sendSuccess(() -> Component.literal(
                    "GTCEu exported " + result.recipes() + " KubeJS recipes and "
                            + result.multiblocks() + " multiblock blueprints."), true);
            return 1;
        } catch (IOException | RuntimeException exception) {
            GTCEu.LOGGER.error("GTCEu JSON recipe export failed", exception);
            source.sendFailure(Component.literal("GTCEu export failed: " + exception.getMessage()));
            return 0;
        }
    }
}
