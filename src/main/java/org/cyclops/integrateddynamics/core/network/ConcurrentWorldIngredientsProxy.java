package org.cyclops.integrateddynamics.core.network;

import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import org.cyclops.commoncapabilities.api.capability.Capabilities;
import org.cyclops.commoncapabilities.api.capability.inventorystate.IInventoryState;
import org.cyclops.cyclopscore.helper.BlockEntityHelpers;
import org.cyclops.integrateddynamics.api.network.IPositionedAddonsNetworkIngredients;
import org.cyclops.integrateddynamics.api.part.PartPos;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A thread-safe proxy for reading ingredients within a world.
 * @author rubensworks
 */
public class ConcurrentWorldIngredientsProxy<T, M> {

    private final IPositionedAddonsNetworkIngredients<T, M> network;
    private final Set<PartPos> excludedPositions;
    private Set<PartPos> oldPositions;
    private final Map<PartPos, Integer> states;
    private final Map<PartPos, Collection<T>> instances;
    private final Set<PartPos> readStates;
    private final Set<PartPos> readInstances;

    /**
     * @deprecated Use {@link #ConcurrentWorldIngredientsProxy(IPositionedAddonsNetworkIngredients, Set)} instead.
     */
    @Deprecated // TODO: rm in next major
    public ConcurrentWorldIngredientsProxy(IPositionedAddonsNetworkIngredients<T, M> network) {
        this(network, Collections.emptySet());
    }

    /**
     * @param network The network.
     * @param excludedPositions A live view of positions that must not be read.
     */
    public ConcurrentWorldIngredientsProxy(IPositionedAddonsNetworkIngredients<T, M> network, Set<PartPos> excludedPositions) {
        this.network = network;
        this.excludedPositions = excludedPositions;
        this.oldPositions = Sets.newHashSet();
        this.states = new ConcurrentHashMap<>();
        this.instances = new ConcurrentHashMap<>();
        this.readStates = Collections.newSetFromMap(new ConcurrentHashMap<>());
        this.readInstances = Collections.newSetFromMap(new ConcurrentHashMap<>());
    }

    public IPositionedAddonsNetworkIngredients<T, M> getNetwork() {
        return network;
    }

    public Optional<Integer> getInventoryState(PartPos pos) {
        Optional<Integer> value = Optional.ofNullable(this.states.get(pos));
        this.readStates.add(pos);
        return value;
    }

    public void setRead(PartPos pos) {
        // Excluded positions are never read, so they would never be cleared
        if (!this.excludedPositions.contains(pos)) {
            this.readInstances.add(pos);
        }
    }

    public Collection<T> getInstances(PartPos pos) {
        Collection<T> value = instances.getOrDefault(pos, Collections.emptyList());
        this.setRead(pos);
        return value;
    }

    protected Set<PartPos> getPositions() {
        Set<PartPos> positions = Sets.newHashSet(getNetwork().getPositions());
        if (!this.excludedPositions.isEmpty()) {
            positions.removeAll(this.excludedPositions);
        }
        return positions;
    }

    @Nullable
    protected IInventoryState getInventoryStateHandler(PartPos pos) {
        return BlockEntityHelpers
                .getCapability(pos.getPos(), pos.getSide(), Capabilities.InventoryState.BLOCK)
                .orElse(null);
    }

    public void onWorldTick() {
        Set<PartPos> newPositions = getPositions();

        // Do nothing if nothing was read, and no positions were changed
        boolean positionsChanged = newPositions.size() != this.oldPositions.size() || !newPositions.containsAll(this.oldPositions);
        if (this.readStates.isEmpty() && this.readInstances.isEmpty() && !positionsChanged) {
            return;
        }

        // Update states and ingredients for all positions
        for (PartPos pos : newPositions) {
            if (positionsChanged) {
                this.oldPositions.remove(pos);
            }

            // Fetch inventory states
            if (this.readStates.contains(pos) || !this.states.containsKey(pos)) {
                IInventoryState inventoryState = getInventoryStateHandler(pos);
                if (inventoryState != null) {
                    int newState = inventoryState.getState();
                    Integer previousState = this.states.put(pos, newState);

                    // If we find a state change, make sure that we also reload the instances in this iteration
                    if (previousState == null || newState != previousState) {
                        this.readInstances.add(pos);
                    }
                } else {
                    this.states.remove(pos);
                }
                this.readStates.remove(pos);
            }

            // Fetch ingredient instances
            if (this.readInstances.contains(pos) || !this.instances.containsKey(pos)) {
                ArrayList<T> instances = Lists.newArrayList(getNetwork().getRawInstances(pos));
                this.instances.put(pos, instances);
                this.readInstances.remove(pos);
            }
        }

        // Remove positions that are not in the network anymore
        if (positionsChanged) {
            for (PartPos oldPosition : this.oldPositions) {
                this.readStates.remove(oldPosition);
                this.readInstances.remove(oldPosition);
                this.states.remove(oldPosition);
                this.instances.remove(oldPosition);
            }
            this.oldPositions = newPositions;
        }
    }

}
