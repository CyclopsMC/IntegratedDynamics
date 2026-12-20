package org.cyclops.integrateddynamics.core.client.gui.container;

import org.junit.jupiter.api.Test;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;

/**
 * @author rubensworks
 */
public class TestFillPercentage {

    @Test
    public void testEmpty() {
        assertThat(FillPercentage.format(0), is("0%"));
    }

    @Test
    public void testFull() {
        assertThat(FillPercentage.format(1), is("100%"));
    }

    @Test
    public void testOutOfRange() {
        assertThat(FillPercentage.format(-0.5), is("0%"));
        assertThat(FillPercentage.format(1.5), is("100%"));
    }

    @Test
    public void testTinyFillIsNotZero() {
        assertThat(FillPercentage.format(1D / 4096), is("<0.1%"));
        assertThat(FillPercentage.format(1D / Integer.MAX_VALUE), is("<0.1%"));
    }

    @Test
    public void testAlmostFullIsNotHundred() {
        assertThat(FillPercentage.format(4095D / 4096), is("99.9%"));
        assertThat(FillPercentage.format((Integer.MAX_VALUE - 1D) / Integer.MAX_VALUE), is("99.9%"));
    }

    @Test
    public void testRoundsDown() {
        assertThat(FillPercentage.format(1925D / 4096), is("46.9%"));
        assertThat(FillPercentage.format(0.0999), is("9.9%"));
    }

    @Test
    public void testExactValues() {
        assertThat(FillPercentage.format(0.5), is("50.0%"));
        assertThat(FillPercentage.format(0.123), is("12.3%"));
        assertThat(FillPercentage.format(0.001), is("0.1%"));
        assertThat(FillPercentage.format(0.7), is("70.0%"));
    }

}
