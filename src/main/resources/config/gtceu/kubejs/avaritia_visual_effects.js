// Optional GTAugmentation + Re:Avaritia KubeJS integration.
 // Copy this file to kubejs/startup_scripts/gtceu_avaritia_visual_effects.js.
 // The GTAugmentation mod only installs the helper when both KubeJS and Re:Avaritia are loaded.
 // API:
 //   GTCEuAvaritia.item('gtceu:spacium_plate', { pulse: true, stars: true })
 //   GTCEuAvaritia.material('gtceu:universium', { pulse: true, stars: true })
 // 'pulse' reproduces the Infinity Catalyst-style inventory wobble/pulse.
 // 'stars' draws the Eternal Singularity-style orbiting sparkle overlay.
 // Material mode targets conventional GTCEu material item forms that exist in the registry.

const AvaritiaVisualEffects = Java.loadClass(
    'com.gregtechceu.gtceu.integration.kjs.AvaritiaVisualEffects'
)

global.GTCEuAvaritia = {
    item: (id, options) => {
        const settings = options || {}
        AvaritiaVisualEffects.item(id, settings.pulse === true, settings.stars === true)
    },
    material: (id, options) => {
        const settings = options || {}
        AvaritiaVisualEffects.material(id, settings.pulse === true, settings.stars === true)
    }
}

// Examples (uncomment and adjust to your material IDs):
// GTCEuAvaritia.material('gtceu:universium', { pulse: true, stars: true })
// GTCEuAvaritia.material('gtceu:infinity', { pulse: true, stars: true })
// GTCEuAvaritia.item('gtceu:spacium_plate', { pulse: true, stars: false })
