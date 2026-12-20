package org.cyclops.integrateddynamics.core.client.gui.container;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * @author rubensworks
 */
public class TestAbsorbAnimation {

    private static final long DURATION = AbsorbAnimation.DURATION_MILLIS;

    private AbsorbAnimation animation;

    @BeforeEach
    public void beforeEach() {
        animation = new AbsorbAnimation();
    }

    @Test
    public void testNotRunningInitially() {
        assertThat(animation.getProgress(0), is(-1F));
        assertThat(animation.getShownFill(0.5, -1), is(0.5));
    }

    @Test
    public void testFirstValuesDoNotStart() {
        // Synced values arrive after the gui opens
        animation.update(0, 0, 0);
        animation.update(4096, 3000, 50);
        assertThat(animation.getProgress(100), is(-1F));
    }

    @Test
    public void testStartsWhenCapacityGrows() {
        animation.update(4096, 3000, 0);
        animation.update(8192, 3500, 1000);
        assertThat(animation.getProgress(1000), is(0F));
        assertThat(animation.getProgress(1000 + DURATION / 2), is(0.5F));
        assertThat(animation.getGainedCapacity(), is(4096L));
        assertThat(animation.getGainedUsed(), is(500L));
    }

    @Test
    public void testEndsAfterDuration() {
        animation.update(4096, 3000, 0);
        animation.update(8192, 3000, 1000);
        assertThat(animation.getProgress(1000 + DURATION), is(-1F));
        assertThat(animation.getProgress(1000), is(-1F));
    }

    @Test
    public void testOtherChangesDoNotStart() {
        animation.update(4096, 3000, 0);
        animation.update(4096, 4000, 50);
        animation.update(2048, 1000, 100);
        assertThat(animation.getProgress(100), is(-1F));
    }

    @Test
    public void testInfiniteCapacityDoesNotStart() {
        animation.update(4096, 0, 0);
        animation.update(Long.MAX_VALUE, 0, 50);
        assertThat(animation.getProgress(50), is(-1F));
    }

    @Test
    public void testGainedUsedIsNotNegative() {
        animation.update(4096, 3000, 0);
        animation.update(8192, 2000, 50);
        assertThat(animation.getGainedUsed(), is(0L));
    }

    @Test
    public void testBarStartsAfterDust() {
        assertThat(AbsorbAnimation.getBarProgress(-1), is(-1F));
        assertThat(AbsorbAnimation.getBarProgress(0.1F), is(-1F));
        assertEquals(0, AbsorbAnimation.getBarProgress(AbsorbAnimation.BAR_START), 1e-5);
        assertEquals(0.5, AbsorbAnimation.getBarProgress(0.4F), 1e-5);
        assertEquals(1, AbsorbAnimation.getBarProgress(0.6F), 1e-5);
        assertThat(AbsorbAnimation.getBarProgress(0.9F), is(1F));
    }

    @Test
    public void testShownFillFollowsBar() {
        animation.update(4096, 2048, 0);
        animation.update(8192, 2048, 0);
        assertThat(animation.getShownFill(0.25, 0), is(0.5));
        assertThat(animation.getShownFill(0.25, 0.1F), is(0.5));
        assertEquals(0.25 + 0.25 * 0.125, animation.getShownFill(0.25, 0.4F), 1e-5);
        assertEquals(0.25, animation.getShownFill(0.25, 0.6F), 1e-5);
        assertThat(animation.getShownFill(0.25, 0.9F), is(0.25));
    }

    @Test
    public void testTextAlphas() {
        assertThat(AbsorbAnimation.getGainAlpha(-1), is(0F));
        assertThat(AbsorbAnimation.getLabelAlpha(-1), is(1F));
        // The gain is shown while the dust flies
        assertThat(AbsorbAnimation.getGainAlpha(0), is(1F));
        assertThat(AbsorbAnimation.getLabelAlpha(0), is(0F));
        assertThat(AbsorbAnimation.getGainAlpha(0.5F), is(1F));
        assertThat(AbsorbAnimation.getLabelAlpha(0.5F), is(0F));
        assertEquals(0.5, AbsorbAnimation.getGainAlpha(0.76F), 1e-5);
        assertThat(AbsorbAnimation.getLabelAlpha(0.76F), is(0F));
        assertThat(AbsorbAnimation.getGainAlpha(0.86F), is(0F));
        assertEquals(0.5, AbsorbAnimation.getLabelAlpha(0.92F), 1e-5);
    }

    @Test
    public void testFill() {
        assertThat(AbsorbAnimation.getFill(10, 0), is(0D));
        assertThat(AbsorbAnimation.getFill(10, 40), is(0.25));
        assertThat(AbsorbAnimation.getFill(50, 40), is(1D));
    }

}
