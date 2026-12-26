package com.gregtechceu.gtceu.integration.kjs;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.multiblock.Predicates;
import com.gregtechceu.gtceu.api.multiblock.pattern.MultiblockPatternBuilder;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.api.registry.registrate.GTRegistrate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.minecraft.world.item.crafting.RecipeType;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Registers real GTCEu multiblocks from startup JSON definitions.
 *
 * Definitions are read before Registrate's deferred registration event. Each
 * pattern is still built with GTCEu's typed predicates; JSON never attempts to
 * fabricate machine definitions or runtime recipe abilities.
 */
public final class GTKubeJSLiveMultiblocks {
    private static final Path DIRECTORY = FMLPaths.CONFIGDIR.get().resolve("gtceu/live_multiblocks");
    private static final String DEFAULT_FILE = "augmentation_controller.json";

    private GTKubeJSLiveMultiblocks() {}

    public static void register(GTRegistrate registrate) {
        try {
            Files.createDirectories(DIRECTORY);
            copyDefaultDefinition();
            try (Stream<Path> paths = Files.list(DIRECTORY)) {
                for (Path path : paths.filter(p -> p.getFileName().toString().endsWith(".json"))
                        .sorted().toList()) {
                    try {
                        registerDefinition(registrate, path, readObject(path));
                    } catch (IOException | RuntimeException exception) {
                        // A user-authored blueprint is optional content. One stale or
                        // unavailable GTCEu registry entry must never prevent the whole
                        // addon (materials, recipes, editor, and compatibility hooks)
                        // from loading.
                        GTCEu.LOGGER.error(
                                "Skipping invalid GTCEu multiblock definition '{}': {}",
                                path.getFileName(), exception.getMessage(), exception);
                    }
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to load GTCEu multiblocks from " + DIRECTORY, exception);
        }
    }

    private static void copyDefaultDefinition() throws IOException {
        Path target = DIRECTORY.resolve(DEFAULT_FILE);
        if (Files.exists(target)) return;
        try (InputStream input = GTKubeJSLiveMultiblocks.class.getResourceAsStream(
                "/config/gtceu/live_multiblocks/" + DEFAULT_FILE)) {
            if (input != null) Files.copy(input, target);
        }
    }

    private static JsonObject readObject(Path path) throws IOException {
        try {
            JsonElement parsed = JsonParser.parseString(Files.readString(path));
            if (!parsed.isJsonObject()) throw new IOException(path.getFileName() + ": root must be an object");
            return parsed.getAsJsonObject();
        } catch (RuntimeException exception) {
            throw new IOException(path.getFileName() + ": invalid JSON", exception);
        }
    }

    private static void registerDefinition(GTRegistrate registrate, Path path, JsonObject json) throws IOException {
        String id = string(json, "id", path);
        if (!id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))
            throw new IOException(path.getFileName() + ": id must be a namespaced resource location");
        String pathId = id.substring(id.indexOf(':') + 1);
        if (!pathId.matches("[a-z0-9_./-]+"))
            throw new IOException(path.getFileName() + ": invalid machine path");

        ResourceLocation machineId = ResourceLocation.tryParse(id);
        if (machineId == null || !machineId.getNamespace().equals(GTCEu.MOD_ID))
            throw new IOException(path.getFileName() + ": machine id namespace must be " + GTCEu.MOD_ID);
        DeferredHolder<RecipeType<?>, GTRecipeType> recipeType = resolveRecipeType(string(json, "recipe_type", path), path);

        Block appearance = resolveBlock(string(json, "appearance_block", path), path);
        ResourceLocation casingModel = resource(json, "casing_model",
                "gtceu:block/casings/solid/machine_casing_solid_steel", path);
        ResourceLocation overlayModel = resource(json, "overlay_model",
                "gtceu:block/multiblock/primitive_blast_furnace", path);

        char controller = symbol(json, "controller_symbol", 'S', path);
        char air = symbol(json, "air_symbol", '#', path);
        if (controller == air) throw new IOException(path.getFileName() + ": controller_symbol and air_symbol must differ");
        JsonArray slices = array(json, "slices", path);
        if (slices.isEmpty()) throw new IOException(path.getFileName() + ": slices cannot be empty");

        Map<Character, BlockRule> rules = readBlockRules(json, path, controller, air);
        Set<Character> used = new HashSet<>();
        int expectedHeight = -1;
        int expectedWidth = -1;
        int controllerCount = 0;
        for (JsonElement sliceElement : slices) {
            if (!sliceElement.isJsonArray()) throw new IOException(path.getFileName() + ": each slice must be an array of rows");
            JsonArray rows = sliceElement.getAsJsonArray();
            if (rows.isEmpty()) throw new IOException(path.getFileName() + ": slices cannot be empty");
            if (expectedHeight < 0) expectedHeight = rows.size();
            if (rows.size() != expectedHeight) throw new IOException(path.getFileName() + ": every slice must have the same height");
            for (JsonElement rowElement : rows) {
                if (!rowElement.isJsonPrimitive() || !rowElement.getAsJsonPrimitive().isString())
                    throw new IOException(path.getFileName() + ": every pattern row must be a string");
                String row = rowElement.getAsString();
                if (row.isBlank()) throw new IOException(path.getFileName() + ": pattern rows cannot be blank");
                if (expectedWidth < 0) expectedWidth = row.length();
                if (row.length() != expectedWidth) throw new IOException(path.getFileName() + ": every pattern row must have the same width");
                for (int i = 0; i < row.length(); i++) {
                    char symbol = row.charAt(i);
                    if (symbol == controller) {
                        controllerCount++;
                        continue;
                    }
                    if (symbol == air) continue;
                    if (!rules.containsKey(symbol))
                        throw new IOException(path.getFileName() + ": no block rule defined for symbol '" + symbol + "'");
                    used.add(symbol);
                }
            }
        }
        if (controllerCount != 1) {
            throw new IOException(path.getFileName() + ": pattern must contain exactly one controller symbol, found " + controllerCount);
        }
        if (!used.containsAll(rules.keySet())) {
            Set<Character> unused = new HashSet<>(rules.keySet());
            unused.removeAll(used);
            throw new IOException(path.getFileName() + ": block rules are unused: " + unused);
        }

        registrate.multiblock(pathId, WorkableElectricMultiblockMachine::new)
                .rotationState(RotationState.ALL)
                .recipeType(recipeType)
                .appearanceBlock(() -> appearance)
                .pattern(definition -> {
                    MultiblockPatternBuilder builder = MultiblockPatternBuilder.start();
                    for (JsonElement sliceElement : slices) {
                        JsonArray rows = sliceElement.getAsJsonArray();
                        String[] lines = new String[rows.size()];
                        for (int i = 0; i < rows.size(); i++) lines[i] = rows.get(i).getAsString();
                        builder.slice(lines);
                    }
                    builder.where(controller, Predicates.controller(definition));
                    builder.where(air, Predicates.air());
                    for (Map.Entry<Character, BlockRule> entry : rules.entrySet()) {
                        BlockRule rule = entry.getValue();
                        var predicate = Predicates.blocks(rule.block());
                        if (rule.minimumCount() > 0) predicate = predicate.setMinGlobalLimited(rule.minimumCount());
                        if (rule.autoAbilities()) {
                            predicate = predicate.and(Predicates.autoAbilities(definition.getRecipeTypes()));
                        }
                        builder.where(entry.getKey(), predicate);
                    }
                    return builder.build();
                })
                .workableCasingModel(casingModel, overlayModel)
                .register();
    }

    private static Map<Character, BlockRule> readBlockRules(JsonObject json, Path path,
                                                             char controller, char air) throws IOException {
        JsonObject blocks = object(json, "blocks", path);
        Map<Character, BlockRule> rules = new HashMap<>();
        for (Map.Entry<String, JsonElement> entry : blocks.entrySet()) {
            if (entry.getKey().length() != 1) throw new IOException(path.getFileName() + ": block symbols must be one character");
            char symbol = entry.getKey().charAt(0);
            if (symbol == controller || symbol == air) throw new IOException(path.getFileName() + ": reserved symbol '" + symbol + "' cannot be a block rule");
            if (!entry.getValue().isJsonObject()) throw new IOException(path.getFileName() + ": block rule '" + symbol + "' must be an object");
            JsonObject rule = entry.getValue().getAsJsonObject();
            Block block = resolveBlock(string(rule, "block", path), path);
            int minimum = rule.has("minimum_count") ? rule.get("minimum_count").getAsInt() : 0;
            if (minimum < 0) throw new IOException(path.getFileName() + ": minimum_count cannot be negative");
            boolean autoAbilities = !rule.has("auto_abilities") || rule.get("auto_abilities").getAsBoolean();
            rules.put(symbol, new BlockRule(block, minimum, autoAbilities));
        }
        if (rules.isEmpty()) throw new IOException(path.getFileName() + ": blocks cannot be empty");
        return rules;
    }

    /**
     * GTCEu 8.x recipe types are exposed as static Registrate entries rather
     * than a GTRegistries.RECIPE_TYPES registry. Resolve the public
     * <PATH>_RECIPES entry after forcing GTRecipeTypes initialization.
     */
    private static DeferredHolder<RecipeType<?>, GTRecipeType> resolveRecipeType(String rawId, Path path) throws IOException {
        ResourceLocation id = ResourceLocation.tryParse(rawId);
        if (id == null || !id.getNamespace().equals(GTCEu.MOD_ID)) {
            throw new IOException(path.getFileName() + ": recipe_type must be a GTCEu id such as gtceu:assembler");
        }
        try {
            Class<?> types = Class.forName("com.gregtechceu.gtceu.common.data.GTRecipeTypes", true,
                    GTKubeJSLiveMultiblocks.class.getClassLoader());
            for (var field : types.getFields()) {
                Object entry = field.get(null);
                if (entry instanceof DeferredHolder<?, ?> holder && holder.getKey().location().equals(id)) {
                    @SuppressWarnings("unchecked")
                    DeferredHolder<RecipeType<?>, GTRecipeType> recipeType =
                            (DeferredHolder<RecipeType<?>, GTRecipeType>) holder;
                    return recipeType;
                }
            }
        } catch (ClassNotFoundException | IllegalAccessException exception) {
            throw new IOException(path.getFileName() + ": unable to inspect GTCEu recipe types", exception);
        }
        throw new IOException(path.getFileName() + ": unknown GTCEu recipe type " + id);
    }

    private static Block resolveBlock(String id, Path path) throws IOException {
        ResourceLocation key = ResourceLocation.tryParse(id);
        if (key == null) throw new IOException(path.getFileName() + ": invalid block id " + id);
        return BuiltInRegistries.BLOCK.getOptional(key)
                .orElseThrow(() -> new IOException(path.getFileName() + ": unknown block " + key));
    }

    private static ResourceLocation resource(JsonObject json, String key, String fallback, Path path) throws IOException {
        ResourceLocation result = ResourceLocation.tryParse(json.has(key) ? string(json, key, path) : fallback);
        if (result == null) throw new IOException(path.getFileName() + ": invalid " + key);
        return result;
    }

    private static char symbol(JsonObject json, String key, char fallback, Path path) throws IOException {
        if (!json.has(key)) return fallback;
        String value = string(json, key, path);
        if (value.length() != 1) throw new IOException(path.getFileName() + ": " + key + " must be one character");
        return value.charAt(0);
    }

    private static String string(JsonObject json, String key, Path path) throws IOException {
        if (!json.has(key) || !json.get(key).isJsonPrimitive() || !json.getAsJsonPrimitive(key).isString())
            throw new IOException(path.getFileName() + ": " + key + " must be a string");
        return json.get(key).getAsString();
    }

    private static JsonObject object(JsonObject json, String key, Path path) throws IOException {
        if (!json.has(key) || !json.get(key).isJsonObject())
            throw new IOException(path.getFileName() + ": " + key + " must be an object");
        return json.getAsJsonObject(key);
    }

    private static JsonArray array(JsonObject json, String key, Path path) throws IOException {
        if (!json.has(key) || !json.get(key).isJsonArray())
            throw new IOException(path.getFileName() + ": " + key + " must be an array");
        return json.getAsJsonArray(key);
    }

    private record BlockRule(Block block, int minimumCount, boolean autoAbilities) {}
}
