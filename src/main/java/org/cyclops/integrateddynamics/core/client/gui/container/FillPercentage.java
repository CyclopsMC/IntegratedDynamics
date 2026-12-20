package org.cyclops.integrateddynamics.core.client.gui.container;

import java.util.Locale;

/**
 * Formats how full a battery is, for its gui.
 * @author rubensworks
 */
public class FillPercentage {

    /**
     * @param fill The filled fraction of a battery, from 0 to 1.
     * @return The fill as a percentage with one decimal, rounded down so that only a full battery shows 100%.
     *         A battery that is almost empty shows {@literal <}0.1% instead of 0%.
     */
    public static String format(double fill) {
        if (fill <= 0) {
            return "0%";
        }
        if (fill >= 1) {
            return "100%";
        }
        // The small epsilon prevents floating point errors from rounding exact values down
        double percent = Math.floor(fill * 1000 + 1e-9) / 10;
        if (percent < 0.1) {
            return "<0.1%";
        }
        return String.format(Locale.ROOT, "%.1f%%", percent);
    }

}
