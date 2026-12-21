package org.cyclops.integrateddynamics.core.network;

import com.google.common.collect.Maps;
import org.cyclops.commoncapabilities.api.ingredient.IIngredientMatcher;
import org.cyclops.commoncapabilities.api.ingredient.IngredientComponent;
import org.cyclops.commoncapabilities.api.ingredient.storage.IIngredientComponentStorageChangeEmitter;
import org.cyclops.cyclopscore.ingredient.collection.IIngredientCollection;
import org.cyclops.cyclopscore.ingredient.collection.IngredientArrayList;
import org.cyclops.cyclopscore.ingredient.collection.IngredientCollectionPrototypeMap;
import org.cyclops.cyclopscore.ingredient.collection.diff.IngredientCollectionDiff;
import org.cyclops.integrateddynamics.api.network.PositionedAddonsNetworkIngredientsFilter;
import org.cyclops.integrateddynamics.api.part.PartPos;
import org.cyclops.integrateddynamics.api.part.PrioritizedPartPos;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Iterator;
import java.util.Map;

/**
 * Tracks the contents of a storage that emits change events,
 * so that the {@link IngredientObserver} does not have to poll it.
 *
 * Changes are accumulated as net quantities per channel and prioritized position
 * until the observer drains them.
 *
 * Listener callbacks happen on the mutating thread, draining may happen on an observer thread.
 *
 * @param <T> The instance type.
 * @param <M> The matching condition parameter.
 * @author rubensworks
 */
public class IngredientObserverPushedStorage<T, M> implements IIngredientComponentStorageChangeEmitter.IChangeListener<T, M> {

    private final IngredientComponent<T, M> component;
    private final PartPos pos;
    private final Map<Registration, IngredientCollectionPrototypeMap<T, M>> pendingChanges;
    private IngredientCollectionPrototypeMap<T, M> contents;
    @Nullable
    private IIngredientComponentStorageChangeEmitter<T, M> emitter;
    @Nullable
    private PositionedAddonsNetworkIngredientsFilter<T> filter;
    private int nextCheckTick;

    public IngredientObserverPushedStorage(IngredientComponent<T, M> component, PartPos pos) {
        this.component = component;
        this.pos = pos;
        this.pendingChanges = Maps.newHashMap();
        this.contents = createMap();
    }

    public PartPos getPos() {
        return pos;
    }

    /**
     * @return The tick at which the observer must check again if the storage or filter at this position has changed.
     */
    public int getNextCheckTick() {
        return nextCheckTick;
    }

    public void setNextCheckTick(int nextCheckTick) {
        this.nextCheckTick = nextCheckTick;
    }

    protected IngredientCollectionPrototypeMap<T, M> createMap() {
        return new IngredientCollectionPrototypeMap<>(component, true);
    }

    /**
     * Start listening to the given emitter, and resynchronize with its current contents.
     * Only the difference with the previously tracked contents will be emitted.
     * This must be called on the thread that mutates the emitter, so that no changes are missed in between.
     * @param emitter The change emitter.
     * @param filter An optional filter that must be applied to the contents and all changes.
     * @param currentInstances The current instances in the storage, already filtered.
     */
    public synchronized void subscribe(IIngredientComponentStorageChangeEmitter<T, M> emitter,
                                       @Nullable PositionedAddonsNetworkIngredientsFilter<T> filter,
                                       Iterator<T> currentInstances) {
        unsubscribe();
        IngredientCollectionPrototypeMap<T, M> newContents = createMap();
        IIngredientMatcher<T, M> matcher = component.getMatcher();
        while (currentInstances.hasNext()) {
            T instance = currentInstances.next();
            if (!matcher.isEmpty(instance)) {
                newContents.add(matcher.copy(instance));
            }
        }
        for (IngredientCollectionPrototypeMap<T, M> pending : pendingChanges.values()) {
            addQuantities(pending, newContents, 1);
            addQuantities(pending, contents, -1);
        }
        this.contents = newContents;
        this.emitter = emitter;
        this.filter = filter;
        emitter.addChangeListener(this);
    }

    /**
     * Stop listening to changes.
     * Tracked contents and pending changes are kept, so they can still be drained.
     */
    public synchronized void unsubscribe() {
        if (this.emitter != null) {
            this.emitter.removeChangeListener(this);
            this.emitter = null;
        }
    }

    public synchronized boolean isSubscribed() {
        return this.emitter != null;
    }

    public synchronized boolean isSubscribedTo(IIngredientComponentStorageChangeEmitter<T, M> emitter,
                                               @Nullable PositionedAddonsNetworkIngredientsFilter<T> filter) {
        return emitter.equals(this.emitter) && this.filter == filter;
    }

    /**
     * @return If this is not subscribed anymore and has nothing left to drain.
     */
    public synchronized boolean isUnused() {
        return this.emitter == null && this.pendingChanges.isEmpty();
    }

    /**
     * Start tracking a position for which the given contents have already been emitted,
     * for example by polling it before.
     * @param channel A channel.
     * @param pos A prioritized position.
     * @param emittedContents The contents that have already been emitted for the given channel and position.
     */
    public synchronized void register(int channel, PrioritizedPartPos pos, IngredientCollectionPrototypeMap<T, M> emittedContents) {
        IngredientCollectionPrototypeMap<T, M> pending = createMap();
        addQuantities(pending, contents, 1);
        addQuantities(pending, emittedContents, -1);
        pendingChanges.put(new Registration(channel, pos), pending);
    }

    /**
     * Take all changes that were not emitted yet for the given channel and position.
     * The first call for a channel and position yields all current contents as additions.
     * @param channel A channel.
     * @param pos A prioritized position.
     * @return The pending changes.
     */
    public synchronized IngredientCollectionDiff<T, M> drain(int channel, PrioritizedPartPos pos) {
        Registration registration = new Registration(channel, pos);
        IngredientCollectionPrototypeMap<T, M> pending = pendingChanges.get(registration);
        if (pending == null) {
            pending = createMap();
            addQuantities(pending, contents, 1);
        } else if (pending.isEmpty()) {
            return new IngredientCollectionDiff<>(null, null, contents.isEmpty());
        }
        pendingChanges.put(registration, createMap());

        IngredientArrayList<T, M> additions = new IngredientArrayList<>(component);
        IngredientArrayList<T, M> deletions = new IngredientArrayList<>(component);
        Iterator<Map.Entry<T, Long>> it = pending.prototypeIterator();
        while (it.hasNext()) {
            Map.Entry<T, Long> entry = it.next();
            long quantity = entry.getValue();
            if (quantity > 0) {
                addSplit(additions, entry.getKey(), quantity);
            } else if (quantity < 0) {
                addSplit(deletions, entry.getKey(), -quantity);
            }
        }
        return new IngredientCollectionDiff<>(additions, deletions, contents.isEmpty());
    }

    /**
     * Stop tracking the given position, and take everything that was emitted for it in the given channel.
     * Registrations of this position in other channels are dropped as well.
     * @param channel A channel.
     * @param pos A prioritized position.
     * @return The instances that must be deleted.
     */
    public synchronized IIngredientCollection<T, M> drainRemoval(int channel, PrioritizedPartPos pos) {
        IngredientArrayList<T, M> deletions = new IngredientArrayList<>(component);
        IngredientCollectionPrototypeMap<T, M> pending = pendingChanges.get(new Registration(channel, pos));
        if (pending != null) {
            IngredientCollectionPrototypeMap<T, M> emitted = getEmittedContents(pending);
            Iterator<Map.Entry<T, Long>> it = emitted.prototypeIterator();
            while (it.hasNext()) {
                Map.Entry<T, Long> entry = it.next();
                if (entry.getValue() > 0) {
                    addSplit(deletions, entry.getKey(), entry.getValue());
                }
            }
        }
        pendingChanges.keySet().removeIf(registration -> registration.pos().equals(pos));
        return deletions;
    }

    /**
     * Stop listening, and take everything that was emitted for each channel and position,
     * so that polling can continue from there.
     * @return The emitted contents per channel and position.
     */
    public synchronized Map<Registration, IngredientCollectionPrototypeMap<T, M>> unsubscribeAndTakeEmittedContents() {
        unsubscribe();
        Map<Registration, IngredientCollectionPrototypeMap<T, M>> emitted = Maps.newHashMap();
        for (Map.Entry<Registration, IngredientCollectionPrototypeMap<T, M>> entry : pendingChanges.entrySet()) {
            emitted.put(entry.getKey(), getEmittedContents(entry.getValue()));
        }
        pendingChanges.clear();
        return emitted;
    }

    protected IngredientCollectionPrototypeMap<T, M> getEmittedContents(IngredientCollectionPrototypeMap<T, M> pending) {
        IngredientCollectionPrototypeMap<T, M> emitted = createMap();
        addQuantities(emitted, contents, 1);
        addQuantities(emitted, pending, -1);
        return emitted;
    }

    @Override
    public synchronized void onChange(IIngredientComponentStorageChangeEmitter.Change change, Collection<T> instances) {
        IIngredientMatcher<T, M> matcher = component.getMatcher();
        int sign = change == IIngredientComponentStorageChangeEmitter.Change.ADDITION ? 1 : -1;
        for (T instance : instances) {
            if (filter == null || filter.testView(instance)) {
                long quantity = sign * matcher.getQuantity(instance);
                addQuantity(contents, instance, quantity);
                for (IngredientCollectionPrototypeMap<T, M> pending : pendingChanges.values()) {
                    addQuantity(pending, instance, quantity);
                }
            }
        }
    }

    protected static <T, M> void addQuantity(IngredientCollectionPrototypeMap<T, M> target, T instance, long quantity) {
        target.setQuantity(instance, Math.addExact(target.getQuantity(instance), quantity));
    }

    protected static <T, M> void addQuantities(IngredientCollectionPrototypeMap<T, M> target,
                                               IngredientCollectionPrototypeMap<T, M> source, int sign) {
        Iterator<Map.Entry<T, Long>> it = source.prototypeIterator();
        while (it.hasNext()) {
            Map.Entry<T, Long> entry = it.next();
            addQuantity(target, entry.getKey(), sign * entry.getValue());
        }
    }

    protected void addSplit(IngredientArrayList<T, M> instances, T prototype, long quantity) {
        IIngredientMatcher<T, M> matcher = component.getMatcher();
        long maxQuantity = matcher.getMaximumQuantity();
        while (quantity > 0) {
            long chunk = Math.min(quantity, maxQuantity);
            instances.add(matcher.withQuantity(prototype, chunk));
            quantity -= chunk;
        }
    }

    /**
     * A channel and prioritized position for which changes are tracked separately.
     * @param channel A channel.
     * @param pos A prioritized position.
     */
    public static record Registration(int channel, PrioritizedPartPos pos) {}

}
