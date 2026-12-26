package com.gregtechceu.gtceu.integration.kjs;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Optional Re:Avaritia inventory visual effects.
 *
 * This class deliberately has no compile-time dependency on Re:Avaritia or KubeJS:
 * KubeJS startup scripts call the public static methods, and the renderer is inert
 * unless Re:Avaritia is present.
 */
public final class AvaritiaVisualEffects {

    private static final boolean AVARITIA_LOADED = ModList.get().isLoaded("avaritia");
    private static final Map<ResourceLocation, Effect> ITEM_EFFECTS = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, Effect> MATERIAL_EFFECTS = new ConcurrentHashMap<>();

    private static final Set<String> MATERIAL_FORMS = Set.of(
            "block", "ingot", "nugget", "plate", "dense_plate", "rod", "long_rod",
            "bolt", "screw", "ring", "gear", "small_gear", "foil", "wire", "fine_wire",
            "spring", "small_spring", "rotor", "round", "lens", "dust", "small_dust",
            "tiny_dust", "gem", "ore", "raw", "raw_block", "crushed", "crushed_purified",
            "crushed_centrifuged", "purified", "impure_dust", "refined", "plasma");

    private AvaritiaVisualEffects() {}

    /** Register effects for exactly one item registry ID. */
    public static void item(String itemId, boolean pulse, boolean stars) {
        ResourceLocation id = parseId(itemId);
        ITEM_EFFECTS.put(id, new Effect(pulse, stars));
    }

    /** Register effects for all conventional GTCEu forms of one material. */
    public static void material(String materialId, boolean pulse, boolean stars) {
        ResourceLocation id = parseId(materialId);
        MATERIAL_EFFECTS.put(id, new Effect(pulse, stars));
    }

    public static boolean isIntegrationActive() {
        return AVARITIA_LOADED;
    }

    public static Effect effectsFor(ItemStack stack) {
        if (stack.isEmpty() || !isIntegrationActive()) return Effect.NONE;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id == null) return Effect.NONE;

        Effect direct = ITEM_EFFECTS.get(id);
        if (direct != null) return direct;

        String path = id.getPath();
        for (Map.Entry<ResourceLocation, Effect> entry : MATERIAL_EFFECTS.entrySet()) {
            ResourceLocation material = entry.getKey();
            if (!material.getNamespace().equals(id.getNamespace())) continue;
            String prefix = material.getPath() + "_";
            if (!path.startsWith(prefix)) continue;
            String form = path.substring(prefix.length());
            if (MATERIAL_FORMS.contains(form)) return entry.getValue();
        }
        return Effect.NONE;
    }

    private static ResourceLocation parseId(String value) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Item/material ID cannot be blank");
        ResourceLocation id = ResourceLocation.tryParse(value.toLowerCase(Locale.ROOT));
        if (id == null) throw new IllegalArgumentException("Invalid item/material ID: " + value);
        return id;
    }

    public record Effect(boolean pulse, boolean stars) {

        public static final Effect NONE = new Effect(false, false);

        public boolean active() {
            return pulse || stars;
        }
    }
}
