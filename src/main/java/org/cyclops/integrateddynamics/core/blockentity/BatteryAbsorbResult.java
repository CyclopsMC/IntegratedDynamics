package org.cyclops.integrateddynamics.core.blockentity;

import java.util.Locale;

/**
 * The result of a battery absorbing battery items, which adds their capacity and contents to it.
 * @author rubensworks
 */
public enum BatteryAbsorbResult {
    ABSORBED,
    MAX_CAPACITY,
    DOES_NOT_FIT,
    IN_USE,
    INVALID,
    DISABLED;

    public String getTranslationKey() {
        return "gui.integrateddynamics.battery.absorb." + name().toLowerCase(Locale.ROOT);
    }
}
