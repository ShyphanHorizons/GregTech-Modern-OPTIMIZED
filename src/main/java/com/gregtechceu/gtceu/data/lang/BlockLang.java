package com.gregtechceu.gtceu.data.lang;

import com.gregtechceu.gtceu.api.registry.registrate.provider.GTLangProvider;

public class BlockLang {

    public static void init(GTLangProvider provider) {
        generateRealBlockNames(provider);
        generateBlockTooltips(provider);
        generatePipeKeys(provider);

        provider.add("block.gtceu.surface_rock", "%s Surface Rock");
    }

    private static void generateBlockTooltips(GTLangProvider provider) {
        provider.add("block.gtceu.explosive.breaking_tooltip",
                "Primes explosion when mined, sneak mine to pick back up");
        provider.add("block.gtceu.explosive.lighting_tooltip", "Cannot be lit with Redstone");

        // Coil Tooltip
        provider.add("block.gtceu.wire_coil.tooltip.extended_info", "Hold SHIFT to show Coil Bonus Info");
        provider.add("block.gtceu.wire_coil.tooltip.heat", "§cBase Heat Capacity: %s");
        provider.add("block.gtceu.wire_coil.tooltip.smelter", "Multi Smelter:");
        provider.add("block.gtceu.wire_coil.tooltip.parallel_smelter", "  §5Max Parallel: %s");
        provider.add("block.gtceu.wire_coil.tooltip.energy_smelter", "  §aEnergy Usage: %s §rper recipe");
        provider.add("block.gtceu.wire_coil.tooltip.pyro", "Pyrolyse Oven:");
        provider.add("block.gtceu.wire_coil.tooltip.speed_pyro", "  §bProcessing Speed: %s§f%%");
        provider.add("block.gtceu.wire_coil.tooltip.cracking", "Cracking Unit:");
        provider.add("block.gtceu.wire_coil.tooltip.energy_cracking", "  §aEnergy Usage: %s§f%%");

        // Substation Capacitors
        provider.add("block.gtceu.substation_capacitor.tooltip.empty", "For filling space in your Power Substation");
        provider.add("block.gtceu.substation_capacitor.tooltip.filled", "§cEnergy Capacity: %s");

        // Lamps
        provider.add("block.gtceu.lamp.tooltip.inverted", "Inverted");
        provider.add("block.gtceu.lamp.tooltip.no_bloom", "No Bloom");
        provider.add("block.gtceu.lamp.tooltip.no_light", "No Light");
    }

    private static void generatePipeKeys(GTLangProvider provider) {
        // Cables
        provider.add("tooltip.gtceu.cable.voltage", "§aMax Voltage:§r §a%s §a(%s§a)");
        provider.add("tooltip.gtceu.cable.amperage", "§eMax Amperage:§r §e%s");
        provider.add("tooltip.gtceu.cable.loss_per_block", "§cLoss/Meter/Ampere:§r §c%s§r EU-Volt");
        provider.add("tooltip.gtceu.cable.superconductor", "%s §dSuperconductor");

        // Fluid Pipes
        provider.add("tooltip.gtceu.fluid_pipe.throughput", "§bTransfer Rate: %s");
        provider.add("tooltip.gtceu.fluid_pipe.channels", "§eChannels: %s");
        provider.add("tooltip.gtceu.fluid_pipe.max_temperature", "§cTemperature Limit: %s");
        provider.add("tooltip.gtceu.fluid_pipe.gas_proof", "Can handle Gases");
        provider.add("tooltip.gtceu.fluid_pipe.not_gas_proof", "Gases may leak!");
        provider.add("tooltip.gtceu.fluid_pipe.acid_proof", "Can handle Acids");
        provider.add("tooltip.gtceu.fluid_pipe.cryo_proof", "Can handle Cryogenics");
        provider.add("tooltip.gtceu.fluid_pipe.plasma_proof", "Can handle all Plasmas");

        // Item Pipes
        provider.add("tooltip.gtceu.item_pipe.priority", "§9Priority: %s");

        // Duct Pipes
        provider.add("tooltip.gtceu.duct_pipe.transfer_rate", "§bAir transfer rate: %s");
    }
    private static void generateRealBlockNames(GTLangProvider provider) {
        provider.add("block.gtceu.bronze_gearbox", "Bronze Gearbox Casing");
        provider.add("block.gtceu.clean_machine_casing", "Clean Stainless Steel Casing");
        provider.add("block.gtceu.frostproof_machine_casing", "Frost Proof Aluminium Machine Casing");
        provider.add("block.gtceu.heatproof_machine_casing", "Heat Proof Invar Machine Casing");
        provider.add("block.gtceu.inert_machine_casing", "Chemically Inert PTFE Machine Casing");
        provider.add("block.gtceu.large_scale_assembler_casing", "Large-Scale Assembler Casing");
        provider.add("block.gtceu.laser_safe_engraving_casing", "Laser-Safe Engraving Casing");
        provider.add("block.gtceu.ptfe_pipe_casing", "PTFE Pipe Casing");
        provider.add("block.gtceu.reaction_safe_mixing_casing", "Reaction-Safe Mixing Casing");
        provider.add("block.gtceu.robust_machine_casing", "Robust Tungstensteel Machine Casing");
        provider.add("block.gtceu.stable_machine_casing", "Stable Titanium Machine Casing");
        provider.add("block.gtceu.stainless_steel_gearbox", "Stainless Steel Gearbox Casing");
        provider.add("block.gtceu.stainless_steel_turbine_casing", "Stainless Turbine Casing");
        provider.add("block.gtceu.steel_gearbox", "Steel Gearbox Casing");
        provider.add("block.gtceu.steel_turbine_casing", "Magnalium Turbine Casing");
        provider.add("block.gtceu.sturdy_machine_casing", "Sturdy HSS-E Machine Casing");
        provider.add("block.gtceu.titanium_gearbox", "Titanium Gearbox Casing");
        provider.add("block.gtceu.tungstensteel_gearbox", "Tungstensteel Gearbox Casing");
        provider.add("block.gtceu.vibration_safe_casing", "Vibration-Safe Casing");
    }

}
