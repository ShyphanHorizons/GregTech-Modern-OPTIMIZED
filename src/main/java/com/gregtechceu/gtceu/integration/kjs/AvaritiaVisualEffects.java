package com.gregtechceu.gtceu.integration.kjs;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Optional Re:Avaritia-style inventory effects configured from KubeJS startup scripts.
 * This class has no compile-time dependency on Re:Avaritia or KubeJS.
 */
public final class AvaritiaVisualEffects {
    private static final Map<ResourceLocation, Effect> ITEM_EFFECTS = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, Effect> MATERIAL_EFFECTS = new ConcurrentHashMap<>();

    private static final Set<String> MATERIAL_FORMS = Set.of(
            "block", "ingot", "nugget", "plate", "dense_plate", "rod", "long_rod",
            "bolt", "screw", "ring", "gear", "small_gear", "foil", "wire", "fine_wire",
            "spring", "small_spring", "rotor", "round", "lens", "dust", "small_dust",
            "tiny_dust", "gem", "ore", "raw", "raw_block", "crushed", "crushed_purified",
            "crushed_centrifuged", "purified", "impure_dust", "refined", "plasma"
    );

    private AvaritiaVisualEffects() {}

    public static void item(String itemId, boolean pulse, boolean stars) {
        ITEM_EFFECTS.put(parseId(itemId), new Effect(pulse, stars));
    }

    public static void material(String materialId, boolean pulse, boolean stars) {
        MATERIAL_EFFECTS.put(parseId(materialId), new Effect(pulse, stars));
    }

    public static Effect effectsFor(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return Effect.NONE;
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (itemId == null) return Effect.NONE;

        Effect direct = ITEM_EFFECTS.get(itemId);
        if (direct != null) return direct;

        String itemPath = itemId.getPath();
        for (Map.Entry<ResourceLocation, Effect> entry : MATERIAL_EFFECTS.entrySet()) {
            ResourceLocation materialId = entry.getKey();
            if (!materialId.getNamespace().equals(itemId.getNamespace())) continue;
            String prefix = materialId.getPath() + "_";
            if (itemPath.startsWith(prefix) && MATERIAL_FORMS.contains(itemPath.substring(prefix.length()))) {
                return entry.getValue();
            }
        }
        return Effect.NONE;
    }

    private static ResourceLocation parseId(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Item/material ID cannot be blank");
        }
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
