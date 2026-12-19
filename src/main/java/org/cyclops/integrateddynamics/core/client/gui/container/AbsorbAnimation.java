package org.cyclops.integrateddynamics.core.client.gui.container;

/**
 * Follows the synced capacity of a battery, to animate batteries that are absorbed while its gui is open.
 * @author rubensworks
 */
public class AbsorbAnimation {

    public static final long DURATION_MILLIS = 2600;
    // The bar is animated once the first dust arrives
    public static final float BAR_START = 0.2F;

    private long lastCapacity = -1;
    private long lastUsed;
    private long start = -1;
    private long gainedCapacity;
    private long gainedUsed;
    private double oldFill;

    /**
     * Start the animation if the capacity grew since the previous update.
     * @param capacity The current capacity.
     * @param used The current used capacity.
     * @param millis The current time in milliseconds.
     */
    public void update(long capacity, long used, long millis) {
        // The first synced values are not a change
        if (lastCapacity > 0 && capacity > lastCapacity && capacity != Long.MAX_VALUE) {
            start = millis;
            gainedCapacity = capacity - lastCapacity;
            gainedUsed = Math.max(0, used - lastUsed);
            oldFill = getFill(lastUsed, lastCapacity);
        }
        lastCapacity = capacity;
        lastUsed = used;
    }

    /**
     * @param millis The current time in milliseconds.
     * @return The progress of the animation from 0 to 1, or -1 if it is not running.
     */
    public float getProgress(long millis) {
        if (start < 0) {
            return -1;
        }
        float progress = (millis - start) / (float) DURATION_MILLIS;
        if (progress >= 1 || progress < 0) {
            start = -1;
            return -1;
        }
        return progress;
    }

    public long getGainedCapacity() {
        return gainedCapacity;
    }

    public long getGainedUsed() {
        return gainedUsed;
    }

    /**
     * @param fill The current fill of the bar.
     * @param progress The progress of the animation, or -1.
     * @return The fill to show, which moves from the fill before absorbing while the bar is animated.
     */
    public double getShownFill(double fill, float progress) {
        if (progress < 0) {
            return fill;
        }
        return oldFill + (fill - oldFill) * easeOut(Math.max(0, getBarProgress(progress)));
    }

    /**
     * @return The progress of the bar, which is animated in the first half after {@link #BAR_START}, or -1 before that.
     */
    public static float getBarProgress(float progress) {
        float bar = getBarTimeline(progress);
        return progress < 0 || bar < 0 ? -1 : Math.min(1, bar * 2);
    }

    /**
     * @return The opacity of the gained text, which fades out after 60% of the time after {@link #BAR_START}.
     */
    public static float getGainAlpha(float progress) {
        return progress < 0 ? 0 : clamp(1 - (getBarTimeline(progress) - 0.6F) / 0.2F);
    }

    /**
     * @return The opacity of the label that the gained text replaces, which fades in after the gained text is gone.
     */
    public static float getLabelAlpha(float progress) {
        return progress < 0 ? 1 : clamp((getBarTimeline(progress) - 0.8F) / 0.2F);
    }

    private static float getBarTimeline(float progress) {
        return (progress - BAR_START) / (1 - BAR_START);
    }

    public static float easeOut(float progress) {
        return 1 - (1 - progress) * (1 - progress) * (1 - progress);
    }

    public static double getFill(long used, long capacity) {
        return capacity <= 0 ? 0 : Math.min(1D, (double) used / capacity);
    }

    static float clamp(float value) {
        return Math.max(0, Math.min(1, value));
    }

}
