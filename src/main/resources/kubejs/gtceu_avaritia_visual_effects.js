// Optional Re:Avaritia-style inventory effects for GTCEu items.
// This helper is installed only when both KubeJS and Re:Avaritia are loaded.
// Add registrations below and restart the game after editing.

const GTCEuAvaritiaEffects = Java.loadClass(
    'com.gregtechceu.gtceu.integration.kjs.AvaritiaVisualEffects'
)

global.GTCEuAvaritia = {
    item: (id, options) => {
        const settings = options || {}
        GTCEuAvaritiaEffects.item(id, settings.pulse === true, settings.stars === true)
    },
    material: (id, options) => {
        const settings = options || {}
        GTCEuAvaritiaEffects.material(id, settings.pulse === true, settings.stars === true)
    }
}

// Examples:
// GTCEuAvaritia.item('gtceu:spacium_plate', { pulse: true, stars: false })
// GTCEuAvaritia.material('gtceu:universium', { pulse: true, stars: true })
// GTCEuAvaritia.material('gtceu:infinity', { pulse: true, stars: true })
