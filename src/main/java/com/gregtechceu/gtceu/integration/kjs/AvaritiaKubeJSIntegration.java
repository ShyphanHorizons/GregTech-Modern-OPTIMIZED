package com.gregtechceu.gtceu.integration.kjs;

import com.gregtechceu.gtceu.GTCEu;

import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** Installs the optional KubeJS helper only when both integrations are present. */
public final class AvaritiaKubeJSIntegration {
    private static final String RESOURCE = "/config/gtceu/kubejs/avaritia_visual_effects.js";
    private static final Path SCRIPT = FMLPaths.GAMEDIR.get()
            .resolve("kubejs/startup_scripts/gtceu_avaritia_visual_effects.js");

    private AvaritiaKubeJSIntegration() {}

    public static void installIfAvailable() {
        if (!ModList.get().isLoaded("avaritia") || !ModList.get().isLoaded("kubejs")) return;
        try {
            Files.createDirectories(SCRIPT.getParent());
            if (Files.exists(SCRIPT)) return; // Never overwrite user edits.
            try (InputStream input = AvaritiaKubeJSIntegration.class.getResourceAsStream(RESOURCE)) {
                if (input == null) {
                    GTCEu.LOGGER.warn("Missing bundled Re:Avaritia KubeJS helper resource: {}", RESOURCE);
                    return;
                }
                Files.copy(input, SCRIPT);
            }
            GTAugmentation.LOGGER.info("Installed optional Re:Avaritia KubeJS helper at {}", SCRIPT);
        } catch (IOException exception) {
            GTAugmentation.LOGGER.error("Could not install optional Re:Avaritia KubeJS helper", exception);
        }
    }
}
