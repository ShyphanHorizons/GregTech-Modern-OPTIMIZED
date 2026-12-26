package com.gregtechceu.gtceu.integration.kjs;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.data.chemical.material.MaterialBuilder;
import com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialFlag;
import com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialFlags;
import com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialIconSet;
import com.gregtechceu.gtceu.api.data.chemical.material.stack.DeferredMaterialStack;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.api.registry.registrate.GTRegistrate;
import com.gregtechceu.gtceu.api.registry.registrate.entry.MaterialRegistryEntry;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLPaths;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Loads user-authored material JSON and registers materials through GTCEu's
 * existing GTRegistrate instance.
 */
public final class GTKubeJSMaterialDefinitions {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Map<String, Holder<MaterialIconSet>> CUSTOM_ICON_SETS = new HashMap<>();
    private static final Set<String> BUILTIN_ICON_SET_NAMES = Set.of(
            "metallic", "magnetic", "shiny", "bright", "diamond", "emerald", "gem_horizontal", "gem_vertical",
            "ruby", "opal", "glass", "netherstar", "fine", "sand", "wood", "rough", "flint", "lignite",
            "quartz", "certus", "lapis", "fluid", "water", "lava", "radioactive", "dull");
    private static final Path DIRECTORY = FMLPaths.CONFIGDIR.get().resolve("gtceu/materials");
    private static final Path ICON_SET_DIRECTORY = FMLPaths.CONFIGDIR.get().resolve("gtceu/icon_sets");
    private static final Map<String, MaterialFlag> FORM_FLAGS = Map.ofEntries(
            Map.entry("plate", MaterialFlags.GENERATE_PLATE),
            Map.entry("dense_plate", MaterialFlags.GENERATE_DENSE),
            Map.entry("rod", MaterialFlags.GENERATE_ROD),
            Map.entry("bolt_screw", MaterialFlags.GENERATE_BOLT_SCREW),
            Map.entry("frame", MaterialFlags.GENERATE_FRAME),
            Map.entry("long_rod", MaterialFlags.GENERATE_LONG_ROD),
            Map.entry("gear", MaterialFlags.GENERATE_GEAR),
            Map.entry("small_gear", MaterialFlags.GENERATE_SMALL_GEAR),
            Map.entry("foil", MaterialFlags.GENERATE_FOIL),
            Map.entry("ring", MaterialFlags.GENERATE_RING),
            Map.entry("spring", MaterialFlags.GENERATE_SPRING),
            Map.entry("small_spring", MaterialFlags.GENERATE_SPRING_SMALL),
            Map.entry("fine_wire", MaterialFlags.GENERATE_FINE_WIRE),
            Map.entry("rotor", MaterialFlags.GENERATE_ROTOR),
            Map.entry("round", MaterialFlags.GENERATE_ROUND),
            Map.entry("lens", MaterialFlags.GENERATE_LENS));
    private static final Map<String, MaterialFlag> CUSTOM_FLAGS = Map.ofEntries(
            Map.entry("disable_material_recipes", MaterialFlags.DISABLE_MATERIAL_RECIPES),
            Map.entry("decomposition_by_electrolyzing", MaterialFlags.DECOMPOSITION_BY_ELECTROLYZING),
            Map.entry("decomposition_by_centrifuging", MaterialFlags.DECOMPOSITION_BY_CENTRIFUGING),
            Map.entry("disable_decomposition", MaterialFlags.DISABLE_DECOMPOSITION),
            Map.entry("explosive", MaterialFlags.EXPLOSIVE),
            Map.entry("flammable", MaterialFlags.FLAMMABLE),
            Map.entry("sticky", MaterialFlags.STICKY),
            Map.entry("phosphorescent", MaterialFlags.PHOSPHORESCENT),
            Map.entry("fire_resistant", MaterialFlags.FIRE_RESISTANT),
            Map.entry("generate_dense", MaterialFlags.GENERATE_DENSE),
            Map.entry("generate_bolt_screw", MaterialFlags.GENERATE_BOLT_SCREW),
            Map.entry("generate_frame", MaterialFlags.GENERATE_FRAME),
            Map.entry("generate_long_rod", MaterialFlags.GENERATE_LONG_ROD),
            Map.entry("force_generate_block", MaterialFlags.FORCE_GENERATE_BLOCK),
            Map.entry("exclude_block_crafting_recipes", MaterialFlags.EXCLUDE_BLOCK_CRAFTING_RECIPES),
            Map.entry("exclude_plate_compressor_recipe", MaterialFlags.EXCLUDE_PLATE_COMPRESSOR_RECIPE),
            Map.entry("exclude_block_crafting_by_hand_recipes", MaterialFlags.EXCLUDE_BLOCK_CRAFTING_BY_HAND_RECIPES),
            Map.entry("mortar_grindable", MaterialFlags.MORTAR_GRINDABLE),
            Map.entry("no_working", MaterialFlags.NO_WORKING),
            Map.entry("no_smashing", MaterialFlags.NO_SMASHING),
            Map.entry("no_smelting", MaterialFlags.NO_SMELTING),
            Map.entry("no_ore_smelting", MaterialFlags.NO_ORE_SMELTING),
            Map.entry("no_ore_processing_tab", MaterialFlags.NO_ORE_PROCESSING_TAB),
            Map.entry("blast_furnace_calcite_double", MaterialFlags.BLAST_FURNACE_CALCITE_DOUBLE),
            Map.entry("blast_furnace_calcite_triple", MaterialFlags.BLAST_FURNACE_CALCITE_TRIPLE),
            Map.entry("solder_material", MaterialFlags.SOLDER_MATERIAL),
            Map.entry("solder_material_bad", MaterialFlags.SOLDER_MATERIAL_BAD),
            Map.entry("solder_material_good", MaterialFlags.SOLDER_MATERIAL_GOOD),
            Map.entry("generate_foil", MaterialFlags.GENERATE_FOIL),
            Map.entry("generate_ring", MaterialFlags.GENERATE_RING),
            Map.entry("generate_spring", MaterialFlags.GENERATE_SPRING),
            Map.entry("generate_spring_small", MaterialFlags.GENERATE_SPRING_SMALL),
            Map.entry("generate_rotor", MaterialFlags.GENERATE_ROTOR),
            Map.entry("generate_round", MaterialFlags.GENERATE_ROUND),
            Map.entry("is_magnetic", MaterialFlags.IS_MAGNETIC),
            Map.entry("crystallizable", MaterialFlags.CRYSTALLIZABLE),
            Map.entry("generate_lens", MaterialFlags.GENERATE_LENS),
            Map.entry("high_sifter_output", MaterialFlags.HIGH_SIFTER_OUTPUT));

    private GTKubeJSMaterialDefinitions() {}

    public static void register(GTRegistrate registrate) {
        try {
            Files.createDirectories(DIRECTORY);
            registerCustomIconSets(registrate);
            Map<String, Definition> definitions = readDefinitions();
            validateCompositionGraph(definitions);
            Map<String, MaterialRegistryEntry> entries = new HashMap<>();
            // Registrate callbacks execute during the later RegisterEvent phase. Populate
            // the complete holder map now so forward component references are safe.
            for (Map.Entry<String, Definition> entry : definitions.entrySet()) {
                String id = entry.getKey();
                Definition definition = entry.getValue();
                entries.put(id, registrate.material(id,
                        builder -> configure(builder, id, definition, definitions, entries)));
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to load GTCEu materials from " + DIRECTORY, exception);
        }
    }

    private static Map<String, Definition> readDefinitions() throws IOException {
        Map<String, Definition> definitions = new HashMap<>();
        try (Stream<Path> paths = Files.list(DIRECTORY)) {
            for (Path path : paths.filter(p -> p.getFileName().toString().endsWith(".json"))
                    .sorted(Comparator.comparing(Path::toString)).toList()) {
                try (var reader = Files.newBufferedReader(path)) {
                    Definition definition = GSON.fromJson(reader, Definition.class);
                    validate(definition, path);
                    String id = normalizeId(definition.id);
                    if (definitions.putIfAbsent(id, definition) != null)
                        throw new JsonParseException("Duplicate material definition id: " + id);
                }
            }
        }
        return definitions;
    }

    /** Loads custom icon sets before material definitions are registered. */
    private static void registerCustomIconSets(GTRegistrate registrate) throws IOException {
        Files.createDirectories(ICON_SET_DIRECTORY);
        Path defaultSet = ICON_SET_DIRECTORY.resolve("animated.json");
        if (Files.notExists(defaultSet)) {
            try (InputStream input = GTKubeJSMaterialDefinitions.class.getResourceAsStream(
                    "/config/gtceu/icon_sets/animated.json")) {
                if (input != null) Files.copy(input, defaultSet);
            }
        }
        try (Stream<Path> paths = Files.list(ICON_SET_DIRECTORY)) {
            for (Path path : paths.filter(p -> p.getFileName().toString().endsWith(".json"))
                    .sorted(Comparator.comparing(Path::toString)).toList()) {
                IconSetDefinition definition;
                try (var reader = Files.newBufferedReader(path)) {
                    definition = GSON.fromJson(reader, IconSetDefinition.class);
                }
                if (definition == null || definition.id == null || !definition.id.matches("[a-z0-9_./-]+"))
                    throw new JsonParseException("Invalid icon set id in " + path.getFileName());
                String id = definition.id.toLowerCase(Locale.ROOT);
                if (BUILTIN_ICON_SET_NAMES.contains(id)) {
                    throw new JsonParseException("Custom icon set cannot replace built-in GTCEu icon set: " + id);
                }
                if (CUSTOM_ICON_SETS.containsKey(id)) throw new JsonParseException("Duplicate custom icon set: " + id);
                String parent = definition.parent == null || definition.parent.isBlank() ? "shiny" :
                        definition.parent.toLowerCase(Locale.ROOT);
                CUSTOM_ICON_SETS.put(id, registrate.materialIconSet(id, builtInIconSet(parent)));
            }
        }
    }

    private static Holder<MaterialIconSet> builtInIconSet(String name) {
        return switch (name) {
            case "metallic" -> MaterialIconSet.METALLIC;
            case "magnetic" -> MaterialIconSet.MAGNETIC;
            case "shiny" -> MaterialIconSet.SHINY;
            case "bright" -> MaterialIconSet.BRIGHT;
            case "diamond" -> MaterialIconSet.DIAMOND;
            case "emerald" -> MaterialIconSet.EMERALD;
            case "ruby" -> MaterialIconSet.RUBY;
            case "gem_horizontal" -> MaterialIconSet.GEM_HORIZONTAL;
            case "gem_vertical" -> MaterialIconSet.GEM_VERTICAL;
            case "sand" -> MaterialIconSet.SAND;
            case "wood" -> MaterialIconSet.WOOD;
            case "flint" -> MaterialIconSet.FLINT;
            case "lignite" -> MaterialIconSet.LIGNITE;
            case "certus" -> MaterialIconSet.CERTUS;
            case "lapis" -> MaterialIconSet.LAPIS;
            case "opal" -> MaterialIconSet.OPAL;
            case "glass" -> MaterialIconSet.GLASS;
            case "netherstar" -> MaterialIconSet.NETHERSTAR;
            case "fine" -> MaterialIconSet.FINE;
            case "rough" -> MaterialIconSet.ROUGH;
            case "quartz" -> MaterialIconSet.QUARTZ;
            case "fluid" -> MaterialIconSet.FLUID;
            // Legacy water/lava names alias GTCEu's built-in fluid icon set.
            case "water" -> MaterialIconSet.FLUID;
            case "lava" -> MaterialIconSet.FLUID;
            case "radioactive" -> MaterialIconSet.RADIOACTIVE;
            case "dull" -> MaterialIconSet.DULL;
            default -> throw new JsonParseException("Custom icon set parent must be a built-in GTCEu set: " + name);
        };
    }

    private static void validate(Definition definition, Path path) {
        if (definition == null || definition.id == null || definition.id.isBlank())
            throw new JsonParseException("Missing required material id in " + path.getFileName());
        String id = normalizeId(definition.id);
        if (!id.matches("[a-z0-9_./-]+"))
            throw new JsonParseException("Invalid material id: " + id);
        if (definition.forms != null) {
            Set<String> validForms = Set.of("dust", "ingot", "ore", "gem", "liquid", "gas", "plasma",
                    "plate", "dense_plate", "rod", "bolt_screw", "frame", "long_rod", "gear", "small_gear",
                    "foil", "ring", "spring", "small_spring", "fine_wire", "rotor", "round", "lens");
            for (String form : definition.forms) {
                if (form == null || !validForms.contains(form.toLowerCase(Locale.ROOT))) {
                    throw new JsonParseException("Unknown material form '" + form + "' in " + id + "; valid forms: " + validForms);
                }
            }
        }
        if (definition.flags != null) {
            for (String flag : definition.flags) {
                if (flag == null || !CUSTOM_FLAGS.containsKey(flag.toLowerCase(Locale.ROOT))) {
                    throw new JsonParseException(
                            "Unknown GTCEu material flag '" + flag + "' in " + id + "; use a supported GTCEu flag name.");
                }
            }
        }
        if (definition.components != null) {
            for (ComponentDefinition component : definition.components) {
                if (component == null || component.material == null || component.material.isBlank() || component.amount <= 0)
                    throw new JsonParseException("Invalid component in material " + id);
            }
        }
    }

    private static String normalizeId(String id) {
        return id.toLowerCase(Locale.ROOT);
    }

    private static void validateCompositionGraph(Map<String, Definition> definitions) {
        Set<String> complete = new HashSet<>();
        Set<String> visiting = new HashSet<>();
        for (String id : definitions.keySet()) visitComposition(id, definitions, complete, visiting);
    }

    private static void visitComposition(String id, Map<String, Definition> definitions,
                                         Set<String> complete, Set<String> visiting) {
        if (complete.contains(id)) return;
        if (!visiting.add(id)) throw new JsonParseException("Cyclic material composition detected at " + id);
        Definition definition = definitions.get(id);
        if (definition != null && definition.components != null) {
            for (ComponentDefinition component : definition.components) {
                ResourceLocation location = componentLocation(component.material, definitions);
                if (location.getNamespace().equals(GTCEu.MOD_ID) && definitions.containsKey(location.getPath())) {
                    visitComposition(location.getPath(), definitions, complete, visiting);
                }
            }
        }
        visiting.remove(id);
        complete.add(id);
    }

    private static MaterialBuilder configure(MaterialBuilder builder, String id, Definition d,
                                             Map<String, Definition> definitions,
                                             Map<String, MaterialRegistryEntry> entries) {
        int primary = parseColor(d.color, 0xFFFFFF);
        int secondary = parseColor(d.secondary_color, primary);
        String display = d.display_name == null || d.display_name.isBlank() ? toEnglishName(id) : d.display_name;

        builder.lang(display).color(primary).secondaryColor(secondary);
        if (has(d, "ingot")) builder.ingot();
        if (has(d, "ore")) builder.ore();
        if (has(d, "gem")) builder.gem();
        boolean generatedFormNeedsDust = d.forms != null && d.forms.stream()
                .anyMatch(form -> FORM_FLAGS.containsKey(form.toLowerCase(Locale.ROOT)));
        if ((has(d, "dust") || generatedFormNeedsDust) && !has(d, "ingot") && !has(d, "ore") && !has(d, "gem")) builder.dust();
        if (has(d, "liquid")) builder.liquid();
        if (has(d, "gas")) builder.gas();
        if (has(d, "plasma")) builder.plasma();

        Set<MaterialFlag> flags = new LinkedHashSet<>();
        if (d.forms != null) {
            for (String form : d.forms) {
                MaterialFlag flag = FORM_FLAGS.get(form.toLowerCase(Locale.ROOT));
                if (flag != null) addFlagWithDependencies(flags, flag);
            }
        }
        if (d.flags != null) {
            for (String flag : d.flags)
                addFlagWithDependencies(flags, CUSTOM_FLAGS.get(flag.toLowerCase(Locale.ROOT)));
        }
        if (!flags.isEmpty()) builder.flags(flags.toArray(MaterialFlag[]::new));

        if (d.cable != null) {
            if (d.cable.voltage <= 0 || d.cable.amperage <= 0 || d.cable.loss < 0 || d.cable.critical_temperature < 0)
                throw new JsonParseException("Cable voltage/amperage must be positive and loss cannot be negative: " + id);
            builder.cableProperties(d.cable.voltage, d.cable.amperage, d.cable.loss,
                    d.cable.superconducting, d.cable.critical_temperature);
        }
        if (d.fluid_pipe != null) {
            if (d.fluid_pipe.max_temperature <= 0 || d.fluid_pipe.throughput <= 0)
                throw new JsonParseException("Fluid pipe temperature and throughput must be positive: " + id);
            builder.fluidPipeProperties(d.fluid_pipe.max_temperature, d.fluid_pipe.throughput,
                    d.fluid_pipe.gas_proof, d.fluid_pipe.acid_proof,
                    d.fluid_pipe.cryo_proof, d.fluid_pipe.plasma_proof);
        }
        if (d.item_pipe != null) {
            if (d.item_pipe.priority < 0 || !Float.isFinite(d.item_pipe.stacks_per_second) || d.item_pipe.stacks_per_second <= 0)
                throw new JsonParseException("Item pipe priority must be non-negative and throughput positive: " + id);
            builder.itemPipeProperties(d.item_pipe.priority, d.item_pipe.stacks_per_second);
        }

        if (d.icon_set != null && !d.icon_set.isBlank()) builder.iconSet(iconSet(d.icon_set));

        if (d.components != null && !d.components.isEmpty()) {
            List<DeferredMaterialStack> componentStacks = new ArrayList<>();
            for (ComponentDefinition component : d.components) {
                ResourceLocation location = componentLocation(component.material, definitions);
                ResourceKey<com.gregtechceu.gtceu.api.data.chemical.material.Material> key = ResourceKey.create(GTRegistries.Keys.MATERIAL,
                        location);
                java.util.function.Supplier<com.gregtechceu.gtceu.api.data.chemical.material.Material> supplier;
                if (location.getNamespace().equals(GTCEu.MOD_ID)) {
                    MaterialRegistryEntry entry = entries.get(location.getPath());
                    if (entry == null) throw new JsonParseException("Unknown addon material component: " + location);
                    supplier = entry;
                } else {
                    supplier = () -> GTRegistries.MATERIALS.getOrThrow(key);
                }
                componentStacks.add(new DeferredMaterialStack(supplier, component.amount));
            }
            builder.componentStacks(componentStacks.toArray(DeferredMaterialStack[]::new));
        }
        return builder;
    }

    private static void addFlagWithDependencies(Set<MaterialFlag> flags, MaterialFlag flag) {
        if (flag == MaterialFlags.GENERATE_GEAR || flag == MaterialFlags.GENERATE_SMALL_GEAR) {
            addFlagWithDependencies(flags, MaterialFlags.GENERATE_PLATE);
            addFlagWithDependencies(flags, MaterialFlags.GENERATE_ROD);
        } else if (flag == MaterialFlags.GENERATE_FINE_WIRE) {
            addFlagWithDependencies(flags, MaterialFlags.GENERATE_FOIL);
        } else if (flag == MaterialFlags.GENERATE_FOIL || flag == MaterialFlags.GENERATE_DENSE || flag == MaterialFlags.GENERATE_LENS) {
            addFlagWithDependencies(flags, MaterialFlags.GENERATE_PLATE);
        } else if (flag == MaterialFlags.GENERATE_BOLT_SCREW || flag == MaterialFlags.GENERATE_FRAME ||
                flag == MaterialFlags.GENERATE_LONG_ROD || flag == MaterialFlags.GENERATE_RING ||
                flag == MaterialFlags.GENERATE_SPRING_SMALL) {
                    addFlagWithDependencies(flags, MaterialFlags.GENERATE_ROD);
                } else
            if (flag == MaterialFlags.GENERATE_SPRING) {
                addFlagWithDependencies(flags, MaterialFlags.GENERATE_LONG_ROD);
            } else if (flag == MaterialFlags.GENERATE_ROTOR) {
                addFlagWithDependencies(flags, MaterialFlags.GENERATE_BOLT_SCREW);
                addFlagWithDependencies(flags, MaterialFlags.GENERATE_RING);
                addFlagWithDependencies(flags, MaterialFlags.GENERATE_PLATE);
            }
        flags.add(flag);
    }

    private static ResourceLocation componentLocation(String rawId, Map<String, Definition> definitions) {
        String id = normalizeId(rawId);
        if (id.contains(":")) {
            ResourceLocation location = ResourceLocation.tryParse(id);
            if (location == null) throw new JsonParseException("Invalid component material id: " + rawId);
            return location;
        }
        if (definitions.containsKey(id)) return ResourceLocation.fromNamespaceAndPath(GTCEu.MOD_ID, id);
        return ResourceLocation.fromNamespaceAndPath("gtceu", id);
    }

    private static boolean has(Definition d, String form) {
        return d.forms != null && d.forms.stream().anyMatch(form::equalsIgnoreCase);
    }

    private static Holder<MaterialIconSet> iconSet(String name) {
        String normalized = name.toLowerCase(Locale.ROOT);
        try {
            return builtInIconSet(normalized);
        } catch (JsonParseException ignored) {
            Holder<MaterialIconSet> custom = CUSTOM_ICON_SETS.get(normalized);
            if (custom == null) throw new JsonParseException("Unknown GTCEu material icon set: " + name);
            return custom;
        }
    }

    private static int parseColor(String value, int fallback) {
        if (value == null || value.isBlank()) return fallback;
        String hex = value.startsWith("#") ? value.substring(1) : value;
        if (hex.startsWith("0x") || hex.startsWith("0X")) hex = hex.substring(2);
        if (hex.length() != 6) throw new JsonParseException("Colors must be six-digit RGB values");
        return Integer.parseInt(hex, 16);
    }

    private static String toEnglishName(String id) {
        String[] parts = id.replace('-', '_').replace('/', '_').split("_");
        StringBuilder result = new StringBuilder();
        for (String part : parts) {
            if (part.isBlank()) continue;
            if (!result.isEmpty()) result.append(' ');
            result.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return result.toString();
    }

    private static final class IconSetDefinition {

        String id;
        String parent;
    }

    private static final class Definition {

        String id;
        String display_name;
        List<String> forms;
        List<String> flags;
        String color;
        String secondary_color;
        String icon_set;
        List<ComponentDefinition> components;
        CableDefinition cable;
        FluidPipeDefinition fluid_pipe;
        ItemPipeDefinition item_pipe;
    }

    private static final class CableDefinition {

        long voltage;
        int amperage;
        int loss;
        boolean superconducting;
        int critical_temperature;
    }

    private static final class FluidPipeDefinition {

        int max_temperature;
        int throughput;
        boolean gas_proof;
        boolean acid_proof;
        boolean cryo_proof;
        boolean plasma_proof;
    }

    private static final class ItemPipeDefinition {

        int priority;
        float stacks_per_second;
    }

    private static final class ComponentDefinition {

        String material;
        int amount = 1;
    }
}
