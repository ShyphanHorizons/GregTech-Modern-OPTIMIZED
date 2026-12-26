# JSON-authored GTCEu content and KubeJS export

GTCEu's existing KubeJS plugin remains the primary scripting API. It continues to expose material, machine, recipe, world-generation, crafting-component, and startup-event builders. The JSON authoring layer adds a file-based workflow for definitions that can be validated before KubeJS loads them.

All paths below are relative to the Minecraft instance directory. Registry entries created by these files use the `gtceu` namespace.

## Materials

Create one file per material in `config/gtceu/materials/`.

```json
{
  "id": "superium",
  "display_name": "Superium",
  "forms": ["ingot", "dust", "plate", "rod", "gear", "fine_wire"],
  "flags": ["flammable"],
  "color": "#D9B6FF",
  "secondary_color": "#8D52C9",
  "icon_set": "metallic",
  "cable": {
    "voltage": 8192,
    "amperage": 4,
    "loss": 1,
    "superconducting": false,
    "critical_temperature": 0
  },
  "fluid_pipe": {
    "max_temperature": 1800,
    "throughput": 16000,
    "gas_proof": true,
    "acid_proof": true,
    "cryo_proof": true,
    "plasma_proof": false
  },
  "item_pipe": {
    "priority": 2,
    "stacks_per_second": 8.0
  }
}
```

Supported material forms include dust, ingot, ore, gem, liquid, gas, plasma, plate, dense plate, rod, bolt/screw, frame, long rod, gear, small gear, foil, ring, spring, small spring, fine wire, rotor, round, and lens. Generated forms add their prerequisite GTCEu generation flags. Optional `components` entries accept a material ID and positive amount. A bare component ID resolves first against another JSON-defined material, then against GTCEu.

Cable, fluid-pipe, and item-pipe properties are independently optional. Values are validated before registration. Do not reuse a material ID already registered by GTCEu or another startup script.

Custom icon-set definitions belong in `config/gtceu/icon_sets/`:

```json
{ "id": "animated", "parent": "shiny" }
```

The parent must be a built-in GTCEu icon set. Put texture overrides in `assets/gtceu/textures/item/material_sets/<icon_set>/<form>.png`; vanilla animation metadata can be supplied as an adjacent `.png.mcmeta`.

## Recipe JSON and KubeJS export

Create recipe files in `config/gtceu/recipes/`. The exporter validates each file and generates `kubejs/server_scripts/gtceu_generated_recipes.js`.

```json
{
  "id": "examplepack:ore_wash",
  "recipe_type": "chemical_bath",
  "item_inputs": [{ "item": "minecraft:gravel", "count": 1 }],
  "fluid_inputs": [{ "fluid": "minecraft:water", "amount": 1000 }],
  "item_outputs": [{ "item": "minecraft:flint", "count": 1 }],
  "ranged_item_outputs": [{ "item": "minecraft:iron_nugget", "min": 1, "max": 4 }],
  "chanced_item_outputs": [
    { "item": "minecraft:iron_nugget", "count": 1, "chance": 1250, "tier_chance_boost": 100 }
  ],
  "duration": 200,
  "eut": 16,
  "eut_amperage": 1
}
```

The schema supports item/fluid inputs and outputs, tags, non-consumable ingredients, chanced ingredients and outputs with chance logic, per-tick ingredients, ranged item/fluid ingredients, recipe conditions, scanner and research-station requirements, cleanroom, EU/CWU, scalar recipe data, SNBT data, and additional typed GTCEu recipe-builder properties. FTB Quests and Heracles conditions require their respective mods.

Run `/gtceu export` as an operator after editing the files. It writes the generated KubeJS server script and validates/copies portable multiblock blueprints from `config/gtceu/multiblocks/` to `config/gtceu/exports/multiblocks/`. The same exporter is exposed to KubeJS as `GTRecipeJsonExportService.export()`. The exporter replaces its generated script atomically. Edit the JSON source files, not the generated script. KubeJS must be installed for the generated script to execute.

GTCEu 8.x does not expose every recipe field through its KubeJS builder. The exporter rejects unsupported `hidden` and `keep_spoiling_progress` fields instead of silently discarding them.

## Live multiblock definitions

Definitions in `config/gtceu/live_multiblocks/` are read during startup and registered as GTCEu electric multiblock controllers using GTCEu's typed pattern predicates. Each file supplies:

- A `gtceu:` machine ID and a `gtceu:` recipe type such as `gtceu:assembler`.
- An appearance block and optional casing/overlay model resource locations.
- `slices`, a rectangular 3D pattern; all slices must have equal row counts and all rows equal widths.
- A controller symbol, an air symbol, and a `blocks` map defining a real block for every other symbol.
- Optional `minimum_count` and `auto_abilities` settings per block rule.

Example shape:

```json
{
  "id": "gtceu:example_chemical_plant",
  "recipe_type": "gtceu:chemical_reactor",
  "appearance_block": "minecraft:iron_block",
  "controller_symbol": "S",
  "air_symbol": "#",
  "slices": [
    ["AAA", "ASA", "AAA"],
    ["A#A", "A#A", "AAA"]
  ],
  "blocks": {
    "A": {
      "block": "minecraft:iron_block",
      "minimum_count": 8,
      "auto_abilities": true
    }
  }
}
```

Every non-controller/non-air symbol must have a block rule, and every rule must be used. Invalid definitions are logged and skipped individually so one bad JSON file does not prevent GTCEu from starting. These definitions are startup registrations; restart after changing them. They create the generic workable electric multiblock controller and do not synthesize arbitrary Java machine logic from JSON.

Portable blueprint JSON in `config/gtceu/multiblocks/` is a separate export format; exporting a blueprint does not automatically register it as a live machine.

## Optional Re:Avaritia KubeJS API

When both KubeJS and Re:Avaritia are installed, GTCEu installs a startup helper at `kubejs/startup_scripts/gtceu_avaritia_visual_effects.js` if that file does not already exist. User edits are never overwritten.

```js
GTCEuAvaritia.item('gtceu:spacium_plate', { pulse: true, stars: false })
GTCEuAvaritia.material('gtceu:universium', { pulse: true, stars: true })
```

`item(id, options)` targets one item. `material(id, options)` targets conventional GTCEu material forms in the same namespace. `pulse` adds the animated inventory pulse; `stars` adds orbiting sparkle overlays. These effects only affect inventory rendering and do not change recipes, item behavior, or dropped-item physics.
