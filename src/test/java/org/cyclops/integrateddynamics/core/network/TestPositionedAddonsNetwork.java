package org.cyclops.integrateddynamics.core.network;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import org.cyclops.cyclopscore.datastructure.DimPos;
import org.cyclops.integrateddynamics.api.network.IPositionedAddonsNetwork;
import org.cyclops.integrateddynamics.api.part.PartPos;
import org.cyclops.integrateddynamics.network.EnergyBatteryNetworkElement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author rubensworks
 */
public class TestPositionedAddonsNetwork {

    private static final DimPos DIM_POS = DimPos.of(ResourceKey.create(Registries.DIMENSION, Identifier.withDefaultNamespace("overworld")), BlockPos.ZERO);
    private static final PartPos POS_NULL = PartPos.of(DIM_POS, null);
    private static final PartPos POS_NORTH = PartPos.of(DIM_POS, Direction.NORTH);

    private PositionedAddonsNetwork network;

    @BeforeEach
    public void beforeEach() {
        network = new PositionedAddonsNetwork() {};
    }

    @Test
    public void testHasPositionAbsent() {
        assertFalse(network.hasPosition(POS_NULL));
    }

    @Test
    public void testHasPositionDefaultChannel() {
        network.addPosition(POS_NULL, 0, IPositionedAddonsNetwork.DEFAULT_CHANNEL);
        assertTrue(network.hasPosition(POS_NULL));
        assertFalse(network.hasPosition(POS_NORTH));
    }

    @Test
    public void testHasPositionWildcardChannel() {
        network.addPosition(POS_NORTH, 0, IPositionedAddonsNetwork.WILDCARD_CHANNEL);
        assertEquals(-1, network.getPositionChannel(POS_NORTH),
                "the wildcard channel can not be told apart from an absent position by its channel");
        assertTrue(network.hasPosition(POS_NORTH));
    }

    @Test
    public void testHasPositionRemoved() {
        network.addPosition(POS_NULL, 0, IPositionedAddonsNetwork.DEFAULT_CHANNEL);
        network.removePosition(POS_NULL);
        assertFalse(network.hasPosition(POS_NULL));
    }

    @Test
    public void testEnergyBatteryPositionedIn() {
        EnergyBatteryNetworkElement element = new EnergyBatteryNetworkElement(DIM_POS);
        assertFalse(element.isPositionedIn(network));

        // A part targeting the battery from a side is not the battery itself
        network.addPosition(POS_NORTH, 0, IPositionedAddonsNetwork.DEFAULT_CHANNEL);
        assertFalse(element.isPositionedIn(network));

        network.addPosition(POS_NULL, 0, IPositionedAddonsNetwork.DEFAULT_CHANNEL);
        assertTrue(element.isPositionedIn(network));
    }

}
