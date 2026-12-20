package org.cyclops.integrateddynamics.api.network;

/**
 * A network element that adds its own block as a position to positioned addons networks,
 * such as a battery in an energy network.
 *
 * Parts that target a block through a network (such as interfaces) can use this
 * to avoid adding a block that is already present in that network.
 * @author rubensworks
 */
public interface IPositionedAddonNetworkElement extends INetworkElement {

    /**
     * @param network A positioned addons network.
     * @return If this element's own block is present as a position in the given network.
     */
    public boolean isPositionedIn(IPositionedAddonsNetwork network);

}
