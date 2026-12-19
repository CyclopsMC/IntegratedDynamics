package org.cyclops.integrateddynamics.core.client.gui.container;

/**
 * Paths of the bits that an absorbed battery dissolves into, which fly from the absorb slot into the bar.
 * Progress values are those of {@link AbsorbAnimation}.
 * @author rubensworks
 */
public class AbsorbDust {

    public static final int GRID = 8;
    public static final int BIT_SIZE = 16 / GRID;
    public static final int COUNT = GRID * GRID;
    public static final int TRAIL_LENGTH = 4;
    public static final float TRAIL_STEP = 0.07F;
    public static final float SHAKE_END = 0.05F;
    public static final float FLASH_DURATION = 0.08F;
    private static final float DEPARTURE_MIN = 0.05F;
    private static final float DEPARTURE_RANGE = 0.16F;
    private static final float FLIGHT_MIN = 0.12F;
    private static final float FLIGHT_RANGE = 0.04F;
    /**
     * All bits have arrived from this progress on.
     */
    public static final float END = DEPARTURE_MIN + DEPARTURE_RANGE + FLIGHT_MIN + FLIGHT_RANGE;

    private final int slotX;
    private final int slotY;
    private final int barX;
    private final int barY;
    private final int barWidth;
    private final int barHeight;

    public AbsorbDust(int slotX, int slotY, int barX, int barY, int barWidth, int barHeight) {
        this.slotX = slotX;
        this.slotY = slotY;
        this.barX = barX;
        this.barY = barY;
        this.barWidth = barWidth;
        this.barHeight = barHeight;
    }

    /**
     * @return The horizontal position of a bit within the item.
     */
    public static int getU(int bit) {
        return (bit % GRID) * BIT_SIZE;
    }

    /**
     * @return The vertical position of a bit within the item.
     */
    public static int getV(int bit) {
        return (bit / GRID) * BIT_SIZE;
    }

    /**
     * @param bit A bit.
     * @param progress The progress of the animation.
     * @return The progress of the flight of the bit: below 0 before it departs, and 1 or more once it arrived.
     */
    public static float getFlight(int bit, float progress) {
        return (progress - getDeparture(bit)) / getFlightDuration(bit);
    }

    /**
     * @return The progress at which a bit arrives in the bar.
     */
    public static float getArrival(int bit) {
        return getDeparture(bit) + getFlightDuration(bit);
    }

    private static float getDeparture(int bit) {
        return DEPARTURE_MIN + random(bit, 1) * DEPARTURE_RANGE;
    }

    private static float getFlightDuration(int bit) {
        return FLIGHT_MIN + random(bit, 2) * FLIGHT_RANGE;
    }

    /**
     * @return The horizontal offset of the item, which shakes before it dissolves.
     */
    public static int getShake(float progress) {
        return progress >= 0 && progress < SHAKE_END ? Math.round((float) Math.sin(progress * 400) * 1.2F) : 0;
    }

    /**
     * @param bit A bit.
     * @param flight The progress of its flight, from 0 to 1.
     * @return The horizontal position of the bit.
     */
    public float getX(int bit, float flight) {
        float start = slotX + getU(bit);
        float target = barX + random(bit, 3) * (barWidth - 1);
        float control = start - 5 - random(bit, 4) * 40;
        return bezier(start, control, target, flight * flight);
    }

    /**
     * @param bit A bit.
     * @param flight The progress of its flight, from 0 to 1.
     * @return The vertical position of the bit.
     */
    public float getY(int bit, float flight) {
        float start = slotY + getV(bit);
        float target = barY + barHeight / 2F - 0.5F;
        // Bits rise above the bar before they fall in
        float control = barY - 4 - random(bit, 5) * 20;
        return bezier(start, control, target, flight * flight);
    }

    /**
     * @return The scale of a flying bit, which shrinks to half its size.
     */
    public static float getScale(float flight) {
        return 1 - 0.5F * AbsorbAnimation.clamp(flight);
    }

    /**
     * @return How much a flying bit takes the color of the bar.
     */
    public static float getTint(float flight) {
        return AbsorbAnimation.clamp((flight - 0.15F) / 0.6F) * 0.9F;
    }

    /**
     * @return The opacity of the flash where a bit arrived in the bar.
     */
    public static float getFlash(int bit, float progress) {
        float arrival = getArrival(bit);
        return progress < arrival ? 0 : AbsorbAnimation.clamp(1 - (progress - arrival) / FLASH_DURATION);
    }

    private static float bezier(float start, float control, float end, float t) {
        return (1 - t) * (1 - t) * start + 2 * t * (1 - t) * control + t * t * end;
    }

    // The same pseudo random values in each frame keep the bits on their paths
    static float random(int bit, int salt) {
        int hash = bit * 0x9E3779B1 + salt * 0x85EBCA6B;
        hash ^= hash >>> 15;
        hash *= 0x2C1B3C6D;
        hash ^= hash >>> 12;
        return (hash & 0xFFFF) / 65536F;
    }

}
