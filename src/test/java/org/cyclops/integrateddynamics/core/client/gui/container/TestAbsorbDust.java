package org.cyclops.integrateddynamics.core.client.gui.container;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author rubensworks
 */
public class TestAbsorbDust {

    private static final int SLOT_X = 152;
    private static final int SLOT_Y = 58;
    private static final int BAR_X = 8;
    private static final int BAR_Y = 19;
    private static final int BAR_WIDTH = 160;
    private static final int BAR_HEIGHT = 10;
    private static final AbsorbDust DUST = new AbsorbDust(SLOT_X, SLOT_Y, BAR_X, BAR_Y, BAR_WIDTH, BAR_HEIGHT);

    @Test
    public void testBitsCoverItem() {
        Set<Integer> positions = new HashSet<>();
        for (int bit = 0; bit < AbsorbDust.COUNT; bit++) {
            int u = AbsorbDust.getU(bit);
            int v = AbsorbDust.getV(bit);
            assertTrue(u >= 0 && u < 16 && v >= 0 && v < 16);
            positions.add(v * 16 + u);
        }
        assertThat(positions.size(), is(AbsorbDust.COUNT));
        assertThat(AbsorbDust.COUNT * AbsorbDust.BIT_SIZE * AbsorbDust.BIT_SIZE, is(16 * 16));
    }

    @Test
    public void testBitsStartInSlot() {
        for (int bit = 0; bit < AbsorbDust.COUNT; bit++) {
            assertThat(DUST.getX(bit, 0), is((float) SLOT_X + AbsorbDust.getU(bit)));
            assertThat(DUST.getY(bit, 0), is((float) SLOT_Y + AbsorbDust.getV(bit)));
        }
    }

    @Test
    public void testBitsArriveInBar() {
        for (int bit = 0; bit < AbsorbDust.COUNT; bit++) {
            float x = DUST.getX(bit, 1);
            float y = DUST.getY(bit, 1);
            assertTrue(x >= BAR_X && x + 1 <= BAR_X + BAR_WIDTH, "bit " + bit + " at " + x);
            assertTrue(y >= BAR_Y && y + 1 <= BAR_Y + BAR_HEIGHT, "bit " + bit + " at " + y);
        }
    }

    @Test
    public void testPathsStayInGui() {
        for (int bit = 0; bit < AbsorbDust.COUNT; bit++) {
            for (int i = 0; i <= 100; i++) {
                float x = DUST.getX(bit, i / 100F);
                float y = DUST.getY(bit, i / 100F);
                assertTrue(x >= 0 && x + AbsorbDust.BIT_SIZE <= 176, "bit " + bit + " at " + x);
                assertTrue(y >= 0 && y <= SLOT_Y + 16, "bit " + bit + " at " + y);
            }
        }
    }

    @Test
    public void testFlights() {
        for (int bit = 0; bit < AbsorbDust.COUNT; bit++) {
            assertTrue(AbsorbDust.getFlight(bit, AbsorbDust.SHAKE_END) < 0);
            assertTrue(AbsorbDust.getFlight(bit, 0.1F) < AbsorbDust.getFlight(bit, 0.2F));
            assertTrue(AbsorbDust.getArrival(bit) <= AbsorbDust.END);
            assertTrue(AbsorbDust.getArrival(bit) >= AbsorbAnimation.BAR_START - 0.05F);
            assertTrue(AbsorbDust.getFlight(bit, AbsorbDust.END) >= 1);
        }
    }

    @Test
    public void testFlash() {
        for (int bit = 0; bit < AbsorbDust.COUNT; bit++) {
            float arrival = AbsorbDust.getArrival(bit);
            assertThat(AbsorbDust.getFlash(bit, arrival - 0.01F), is(0F));
            assertThat(AbsorbDust.getFlash(bit, arrival), is(1F));
            assertEquals(0.5, AbsorbDust.getFlash(bit, arrival + AbsorbDust.FLASH_DURATION / 2), 1e-5);
            assertThat(AbsorbDust.getFlash(bit, AbsorbDust.END + AbsorbDust.FLASH_DURATION), is(0F));
        }
    }

    @Test
    public void testShake() {
        assertThat(AbsorbDust.getShake(-1), is(0));
        assertThat(AbsorbDust.getShake(0), is(0));
        assertThat(AbsorbDust.getShake(AbsorbDust.SHAKE_END), is(0));
        boolean shaken = false;
        for (int i = 1; i < 50; i++) {
            int shake = AbsorbDust.getShake(AbsorbDust.SHAKE_END * i / 50);
            assertTrue(Math.abs(shake) <= 1);
            shaken |= shake != 0;
        }
        assertTrue(shaken);
    }

    @Test
    public void testScaleAndTint() {
        assertThat(AbsorbDust.getScale(0), is(1F));
        assertThat(AbsorbDust.getScale(1), is(0.5F));
        assertThat(AbsorbDust.getTint(0), is(0F));
        assertEquals(0.9, AbsorbDust.getTint(1), 1e-5);
    }

    @Test
    public void testRandomIsStable() {
        for (int bit = 0; bit < AbsorbDust.COUNT; bit++) {
            float value = AbsorbDust.random(bit, 3);
            assertThat(AbsorbDust.random(bit, 3), is(value));
            assertTrue(value >= 0 && value < 1);
        }
    }

}
