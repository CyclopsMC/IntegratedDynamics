package org.cyclops.integrateddynamics.core.network;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.Iterables;
import com.google.common.collect.Iterators;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntLinkedOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.cyclops.commoncapabilities.api.ingredient.storage.IIngredientComponentStorage;
import org.cyclops.commoncapabilities.api.ingredient.storage.IIngredientComponentStorageChangeEmitter;
import org.cyclops.cyclopscore.ingredient.collection.IIngredientCollection;
import org.cyclops.cyclopscore.ingredient.collection.IngredientCollectionPrototypeMap;
import org.cyclops.cyclopscore.ingredient.collection.diff.IngredientCollectionDiff;
import org.cyclops.cyclopscore.ingredient.collection.diff.IngredientCollectionDiffManager;
import org.cyclops.integrateddynamics.GeneralConfig;
import org.cyclops.integrateddynamics.api.ingredient.IIngredientComponentStorageObservable;
import org.cyclops.integrateddynamics.api.network.IPositionedAddonsNetworkIngredients;
import org.cyclops.integrateddynamics.api.network.PositionedAddonsNetworkIngredientsFilter;
import org.cyclops.integrateddynamics.api.part.PartPos;
import org.cyclops.integrateddynamics.api.part.PartTarget;
import org.cyclops.integrateddynamics.api.part.PrioritizedPartPos;
import org.cyclops.integrateddynamics.core.network.diagnostics.NetworkDiagnostics;

import javax.annotation.Nullable;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Consumer;

/**
 * Instances of this class are able to watch ingredient positions and emit diffs.
 *
 * @author rubensworks
 */
public class IngredientObserver<T, M> {

    // Daemon threads, so they don't prevent the client JVM from exiting.
    private static final ExecutorService WORKER_POOL = Executors.newFixedThreadPool(
            GeneralConfig.ingredientNetworkObserverThreads,
            new ThreadFactoryBuilder()
                    .setNameFormat("IntegratedDynamics Ingredient Observer #%d")
                    .setDaemon(true)
                    .build()
    );
    static {
        NeoForge.EVENT_BUS.addListener((Consumer<ServerStoppingEvent>) event -> {
            if (event.getServer().isDedicatedServer()) {
                WORKER_POOL.shutdown();
            }
        });
    }

    @VisibleForTesting
    public static ExecutorService getWorkerPool() {
        return WORKER_POOL;
    }

    private final IPositionedAddonsNetworkIngredients<T, M> network;
    private final ConcurrentWorldIngredientsProxy<T, M> worldProxy;

    private final List<IIngredientComponentStorageObservable.IIndexChangeObserver<T, M>> changeObservers;
    private final Int2ObjectMap<Map<PartPos, Integer>> observeTargetTickIntervals;
    private final Int2ObjectMap<Map<PartPos, Integer>> observeTargetTicks;
    private final Int2ObjectMap<Map<PrioritizedPartPos, IngredientCollectionDiffManager<T, M>>> channeledDiffManagers;
    private final Int2ObjectMap<Set<PartPos>> pendingTickResets;

    private final Int2ObjectMap<List<PrioritizedPartPos>> lastRemoved;
    private final Map<PartPos, Integer> lastInventoryStates;
    private final Map<PartPos, IngredientObserverPushedStorage<T, M>> pushedStorages;
    private final Set<PartPos> pendingPushChecks;
    private boolean pushWasEnabled;
    private Future<?> lastObserverBarrier;
    private boolean runningObserverSync;
    private boolean initialObservation;

    public IngredientObserver(IPositionedAddonsNetworkIngredients<T, M> network) {
        this.network = network;
        this.pushedStorages = new ConcurrentHashMap<>();
        this.pendingPushChecks = ConcurrentHashMap.newKeySet();
        this.worldProxy = createWorldProxy(this.pushedStorages.keySet());
        this.changeObservers = Lists.newArrayList();
        this.observeTargetTickIntervals = new Int2ObjectOpenHashMap<>();
        this.observeTargetTicks = new Int2ObjectOpenHashMap<>();
        this.channeledDiffManagers = new Int2ObjectOpenHashMap<>();
        this.pendingTickResets = new Int2ObjectOpenHashMap<>();
        this.lastRemoved = new Int2ObjectOpenHashMap<>();
        this.lastInventoryStates = Maps.newHashMap();

        this.lastObserverBarrier = null;
        this.runningObserverSync = false;
        this.initialObservation = true;
    }

    public IPositionedAddonsNetworkIngredients<T, M> getNetwork() {
        return network;
    }

    protected ConcurrentWorldIngredientsProxy<T, M> createWorldProxy(Set<PartPos> excludedPositions) {
        return new ConcurrentWorldIngredientsProxy<>(network, excludedPositions);
    }

    /**
     * @param pos A position.
     * @return If the given position is observed through pushed changes instead of polling.
     */
    public boolean isPushed(PartPos pos) {
        return this.pushedStorages.containsKey(pos);
    }

    public void onPositionAdded(int channel, PrioritizedPartPos pos) {
        this.pendingPushChecks.add(pos.getPartPos());
    }

    @Nullable
    public List<PrioritizedPartPos> getLastRemoved(int channel) {
        return lastRemoved.get(channel);
    }

    public void onPositionRemoved(int channel, PrioritizedPartPos pos) {
        List<PrioritizedPartPos> positions = this.lastRemoved.get(channel);
        if (positions == null) {
            positions = Lists.newLinkedList();
            this.lastRemoved.put(channel, positions);
        }
        positions.add(pos);
        this.lastInventoryStates.remove(pos.getPartPos());

        this.pendingPushChecks.remove(pos.getPartPos());
        IngredientObserverPushedStorage<T, M> pushedStorage = this.pushedStorages.get(pos.getPartPos());
        if (pushedStorage != null) {
            pushedStorage.unsubscribe();
        }
    }

    /**
     * Stop listening to all storages that push their changes.
     */
    public void unsubscribeAll() {
        for (IngredientObserverPushedStorage<T, M> pushedStorage : this.pushedStorages.values()) {
            pushedStorage.unsubscribe();
        }
        this.pushedStorages.clear();
        this.pendingPushChecks.clear();
    }

    /**
     * Add an observer for listing to index change events.
     * @param observer An index change observer.
     */
    public synchronized void addChangeObserver(IIngredientComponentStorageObservable.IIndexChangeObserver<T, M> observer) {
        if (!changeObservers.contains(observer)) {
            changeObservers.add(observer);
        }
    }

    /**
     * Remove the given index change observer.
     * This will silently fail if the given observer was not registered.
     * @param observer An index change observer.
     */
    public synchronized void removeChangeObserver(IIngredientComponentStorageObservable.IIndexChangeObserver<T, M> observer) {
        changeObservers.remove(observer);
    }

    protected int getCurrentTick() {
        return ServerLifecycleHooks.getCurrentServer().getTickCount();
    }

    protected boolean isPositionLoaded(PartPos pos) {
        return pos.getPos().isLoaded();
    }

    protected void emitEvent(IIngredientComponentStorageObservable.StorageChangeEvent<T, M> event, boolean forceSync) {
        if (GeneralConfig.ingredientNetworkObserverEnableMultithreading && !forceSync) {
            // Make sure we are running on the main server thread to avoid concurrency exceptions
            ServerLifecycleHooks.getCurrentServer().submitAsync(() -> {
                for (IIngredientComponentStorageObservable.IIndexChangeObserver<T, M> observer : getObserversCopy()) {
                    observer.onChange(event);
                }
            });
        } else {
            for (IIngredientComponentStorageObservable.IIndexChangeObserver<T, M> observer : getObserversCopy()) {
                observer.onChange(event);
            }
        }
    }

    protected synchronized List<IIngredientComponentStorageObservable.IIndexChangeObserver<T, M>> getObserversCopy() {
        return Lists.newArrayList(this.changeObservers);
    }

    protected int[] getChannels() {
        int[] networkChannels = getNetwork().getChannels();
        IntSet lastRemovedChannels = this.lastRemoved.keySet();
        if (lastRemovedChannels.size() == 0) {
            return networkChannels;
        }
        // We use a set that maintains insertion order,
        // because we MUST iterate over the channels that have removals first!
        IntSet uniqueChannels = new IntLinkedOpenHashSet();
        for (int lastRemovedChannel : lastRemovedChannels) {
            uniqueChannels.add(lastRemovedChannel);
        }
        for (int networkChannel : networkChannels) {
            uniqueChannels.add(networkChannel);
        }
        return uniqueChannels.toIntArray();
    }

    /**
     * @param forceSync If observation should happen synchronously.
     * @return If an observation job was successfully started if it was needed.
     */
    protected boolean observe(boolean forceSync) {
        if (!this.changeObservers.isEmpty()) {
            // If we forcefully observe sync, make sure that no async observers are still running
            if (forceSync && GeneralConfig.ingredientNetworkObserverEnableMultithreading
                    && this.lastObserverBarrier != null && !this.lastObserverBarrier.isDone()) {
                try {
                    this.lastObserverBarrier.get();
                } catch (InterruptedException | ExecutionException e) {
                    e.printStackTrace();
                }
            }

            if (GeneralConfig.ingredientNetworkObserverEnableMultithreading && !forceSync) {
                // If we still have an uncompleted job (sync or async) from the previous tick, don't start a new one yet!
                if ((this.lastObserverBarrier != null && !this.lastObserverBarrier.isDone()) || this.runningObserverSync) {
                    return false;
                }

                // Run the world proxy in the world thread
                syncPushedStorages();
                this.worldProxy.onWorldTick();

                // Schedule the observation job
                this.lastObserverBarrier = WORKER_POOL.submit(() -> {
                    for (int channel : getChannels()) {
                        observe(channel, false);
                    }
                    this.initialObservation = false;
                });
            } else {
                // If we have an uncompleted sync observer, don't start a new one yet!
                if (this.runningObserverSync) {
                    return false;
                }

                // Run the world proxy in the world thread
                syncPushedStorages();
                this.worldProxy.onWorldTick();

                this.runningObserverSync = true;
                for (int channel : getChannels()) {
                    observe(channel, true);
                }
                this.runningObserverSync = false;
                this.initialObservation = false;
            }
        }
        return true;
    }

    protected synchronized Set<PrioritizedPartPos> getPositionsCopy(int channel) {
        return Sets.newHashSet(getNetwork().getPrioritizedPositions(channel));
    }

    protected void observe(int channel, boolean forceSync) {
        int currentTick = getCurrentTick();

        // Prepare ticking collections
        Map<PartPos, Integer> channelTargetTicks = observeTargetTicks.get(channel);
        if (channelTargetTicks == null) {
            channelTargetTicks = Maps.newHashMap();
        }
        Map<PartPos, Integer> channelIntervals = this.observeTargetTickIntervals.get(channel);
        if (channelIntervals == null) {
            channelIntervals = Maps.newHashMap();
        }

        // Calculate diff of all positions
        Map<PrioritizedPartPos, IngredientCollectionDiffManager<T, M>> diffManagers = this.channeledDiffManagers.get(channel);
        if (diffManagers == null) {
            diffManagers = Maps.newHashMap();
            this.channeledDiffManagers.put(channel, diffManagers);
        }

        // Check if we should diagnoze the observer
        boolean isBeingDiagnozed = NetworkDiagnostics.getInstance().isBeingDiagnozed();
        Map<PartPos, Long> lastSecondDurations = network.getLastSecondDurationIndex();
        if (!isBeingDiagnozed && !lastSecondDurations.isEmpty()) {
            // Make sure we aren't using any unnecessary memory.
            lastSecondDurations.clear();
        }

        // Emit diffs for all current positions
        Set<PrioritizedPartPos> positions = getPositionsCopy(channel);
        for (PrioritizedPartPos partPos : positions) {
            // Get current time if diagnostics are enabled
            long startTime = 0;
            if (isBeingDiagnozed) {
                startTime = System.nanoTime();
            }

            // Check if we should observe this position in this tick
            int lastTick = channelTargetTicks.getOrDefault(partPos.getPartPos(), currentTick);
            if (lastTick <= currentTick) {
                // Remove this position from the pending tick reset set
                synchronized (this.pendingTickResets) {
                    Set<PartPos> pendingTickResetsChannel = this.pendingTickResets.get(channel);
                    if (pendingTickResetsChannel != null) {
                        pendingTickResetsChannel.remove(partPos.getPartPos());
                        if (pendingTickResetsChannel.isEmpty()) {
                            this.pendingTickResets.remove(channel);
                        }
                    }
                }

                // If an inventory state is exposed, check if it has changed since the last observation call.
                boolean skipPosition = false;

                // Pushed storages are never polled, only their received changes are emitted
                IngredientObserverPushedStorage<T, M> pushedStorage = this.pushedStorages.get(partPos.getPartPos());
                if (pushedStorage != null) {
                    // Limit the event rate of busy storages to that of polled storages
                    if (emitDiff(channel, partPos, pushedStorage.drain(channel, partPos), forceSync)) {
                        channelTargetTicks.put(partPos.getPartPos(), currentTick + GeneralConfig.ingredientNetworkObserverFrequencyMin);
                    }
                    skipPosition = true;
                }

                // Skip position forcefully if it is not loaded
                if (!skipPosition && !isPositionLoaded(partPos.getPartPos())) {
                    skipPosition = true;
                }

                if (!skipPosition) {
                    Optional<Integer> newInventoryStateBoxed = this.worldProxy.getInventoryState(partPos.getPartPos());
                    if (newInventoryStateBoxed.isPresent()) {
                        Integer lastState = this.lastInventoryStates.get(partPos.getPartPos());
                        int newState = newInventoryStateBoxed.get();
                        if (lastState != null && lastState == newState) {
                            // Skip this position if it hasn't not changed
                            skipPosition = true;
                        } else {
                            this.lastInventoryStates.put(partPos.getPartPos(), newState);
                        }
                    }
                }

                if (!skipPosition) {
                    IngredientCollectionDiffManager<T, M> diffManager = diffManagers.get(partPos);
                    if (diffManager == null) {
                        diffManager = new IngredientCollectionDiffManager<>(network.getComponent());
                        diffManagers.put(partPos, diffManager);
                    }

                    // Emit event of diff
                    Iterator<T> instances = this.worldProxy.getInstances(partPos.getPartPos()).iterator();
                    IngredientCollectionDiff<T, M> diff = diffManager.onChange(instances);
                    boolean hasChanges = emitDiff(channel, partPos, diff, forceSync);

                    // Update the next tick value
                    int tickInterval = channelIntervals.getOrDefault(partPos.getPartPos(), GeneralConfig.ingredientNetworkObserverFrequencyMax);
                    // Decrease the frequency when changes were detected
                    // Increase the frequency when no changes were detected
                    // This will make it so that quickly changing storages will be observed
                    // more frequently than slowly changing storages
                    boolean tickIntervalChanged = false;
                    if (hasChanges) {
                        if (tickInterval > GeneralConfig.ingredientNetworkObserverFrequencyMin) {
                            tickIntervalChanged = true;
                            tickInterval = Math.max(GeneralConfig.ingredientNetworkObserverFrequencyMin, tickInterval - GeneralConfig.ingredientNetworkObserverFrequencyDecreaseFactor);
                        }
                    } else {
                        if (tickInterval < GeneralConfig.ingredientNetworkObserverFrequencyMax) {
                            tickIntervalChanged = true;
                            tickInterval = Math.min(GeneralConfig.ingredientNetworkObserverFrequencyMax, tickInterval + GeneralConfig.ingredientNetworkObserverFrequencyIncreaseFactor);
                        }
                    }
                    // No need to store the interval if it == 1, as the previous or default value will
                    // definitely also cause this part to tick in next tick.
                    // This makes these cases slightly faster, as no map updates are needed.
                    if (tickInterval != 1) {
                        channelTargetTicks.put(partPos.getPartPos(), currentTick + tickInterval);

                    }
                    // Only update when the interval has changed.
                    // In most cases, this will remain the same.
                    if (tickIntervalChanged) {
                        if (tickInterval != GeneralConfig.ingredientNetworkObserverFrequencyMax) {
                            channelIntervals.put(partPos.getPartPos(), tickInterval);
                        } else {
                            channelIntervals.remove(partPos.getPartPos());
                        }
                    }
                }
            }

            // Calculate duration if diagnostics are enabled
            if (isBeingDiagnozed) {
                long duration = System.nanoTime() - startTime;
                PartPos interfacePos = PartTarget.fromCenter(partPos.getPartPos()).getTarget();
                Long lastDuration = lastSecondDurations.get(interfacePos);
                if (lastDuration != null) {
                    duration = duration + lastDuration;
                }
                lastSecondDurations.put(interfacePos, duration);
            }
        }

        // Emit deletions for all removed positions
        List<PrioritizedPartPos> lastRemovedPositions = this.lastRemoved.get(channel);
        if (lastRemovedPositions != null) {
            for (PrioritizedPartPos partPos : lastRemovedPositions) {
                IngredientObserverPushedStorage<T, M> pushedStorage = this.pushedStorages.get(partPos.getPartPos());
                if (pushedStorage != null) {
                    IIngredientCollection<T, M> deletions = pushedStorage.drainRemoval(channel, partPos);
                    if (!deletions.isEmpty()) {
                        this.emitEvent(new IIngredientComponentStorageObservable.StorageChangeEvent<>(channel, partPos,
                                IIngredientComponentStorageObservable.Change.DELETION, true, deletions, this.initialObservation), forceSync);
                    }
                    if (pushedStorage.isUnused()) {
                        this.pushedStorages.remove(partPos.getPartPos(), pushedStorage);
                    }
                }

                IngredientCollectionDiffManager<T, M> diffManager = diffManagers.get(partPos);
                if (diffManager != null) {
                    // Emit event of diff with *empty* iterator
                    IngredientCollectionDiff<T, M> diff = diffManager.onChange(Iterators.forArray());
                    // No additions are possible
                    if (diff.hasDeletions()) {
                        this.emitEvent(new IIngredientComponentStorageObservable.StorageChangeEvent<>(channel, partPos,
                                IIngredientComponentStorageObservable.Change.DELETION, diff.isCompletelyEmpty(), diff.getDeletions(), this.initialObservation), forceSync);
                    }
                }
            }
            this.lastRemoved.remove(channel);
        }

        // Store our new ticking collections
        if (!channelTargetTicks.isEmpty()) {
            observeTargetTicks.put(channel, channelTargetTicks);
        }
        if (!channelIntervals.isEmpty()) {
            observeTargetTickIntervals.put(channel, channelIntervals);
        }
    }

    /**
     * @return If any changes were emitted.
     */
    protected boolean emitDiff(int channel, PrioritizedPartPos partPos, IngredientCollectionDiff<T, M> diff, boolean forceSync) {
        boolean hasChanges = false;
        if (diff.hasAdditions()) {
            hasChanges = true;
            this.emitEvent(new IIngredientComponentStorageObservable.StorageChangeEvent<>(channel, partPos,
                    IIngredientComponentStorageObservable.Change.ADDITION, false, diff.getAdditions(), this.initialObservation), forceSync);
        }
        if (diff.hasDeletions()) {
            hasChanges = true;
            this.emitEvent(new IIngredientComponentStorageObservable.StorageChangeEvent<>(channel, partPos,
                    IIngredientComponentStorageObservable.Change.DELETION, diff.isCompletelyEmpty(), diff.getDeletions(), this.initialObservation), forceSync);
        }
        return hasChanges;
    }

    /**
     * Start, update or stop listening to storages that push their changes.
     * This must be called on the server thread while no observation job is running.
     */
    protected void syncPushedStorages() {
        boolean pushEnabled = GeneralConfig.ingredientNetworkObserverEnablePush;
        if (pushEnabled && !this.pushWasEnabled) {
            // Existing positions may have been polled while push was disabled
            Iterables.addAll(this.pendingPushChecks, this.network.getPositions());
        }
        this.pushWasEnabled = pushEnabled;
        if (!this.pendingPushChecks.isEmpty()) {
            List<PartPos> positions = Lists.newArrayList(this.pendingPushChecks);
            this.pendingPushChecks.removeAll(positions);
            for (PartPos pos : positions) {
                syncPushedStorage(pos, pushEnabled);
            }
        }
        int currentTick = getCurrentTick();
        for (IngredientObserverPushedStorage<T, M> pushedStorage : Lists.newArrayList(this.pushedStorages.values())) {
            // Removed positions are only kept until their deletions have been emitted
            if (pushedStorage.isSubscribed() && (!pushEnabled || pushedStorage.getNextCheckTick() <= currentTick)) {
                syncPushedStorage(pushedStorage.getPos(), pushEnabled);
            }
        }
    }

    protected void syncPushedStorage(PartPos pos, boolean pushEnabled) {
        IngredientObserverPushedStorage<T, M> pushedStorage = this.pushedStorages.get(pos);
        if (!pushEnabled) {
            if (pushedStorage != null) {
                switchToPolling(pushedStorage);
            }
            return;
        }
        if (!isPositionLoaded(pos)) {
            // Unloaded positions keep their current state, and new ones are checked again later
            if (pushedStorage == null) {
                this.pendingPushChecks.add(pos);
            }
            return;
        }

        IIngredientComponentStorage<T, M> storage = this.network.getPositionedStorage(pos);
        if (storage instanceof IIngredientComponentStorageChangeEmitter) {
            IIngredientComponentStorageChangeEmitter<T, M> emitter = (IIngredientComponentStorageChangeEmitter<T, M>) storage;
            PositionedAddonsNetworkIngredientsFilter<T> filter = this.network.getPositionedStorageFilter(pos);
            if (pushedStorage == null) {
                pushedStorage = new IngredientObserverPushedStorage<>(this.network.getComponent(), pos);
                pushedStorage.subscribe(emitter, filter, this.network.getRawInstances(pos));
                switchFromPolling(pushedStorage);
                this.pushedStorages.put(pos, pushedStorage);
            } else if (!pushedStorage.isSubscribedTo(emitter, filter)) {
                // The storage or filter has changed, so resynchronize
                pushedStorage.subscribe(emitter, filter, this.network.getRawInstances(pos));
            }
            // Replaced storages are detected at the same rate as idle polled storages are read
            pushedStorage.setNextCheckTick(getCurrentTick() + GeneralConfig.ingredientNetworkObserverFrequencyMax);
        } else if (pushedStorage != null) {
            switchToPolling(pushedStorage);
        }
    }

    /**
     * Continue from what was polled before for the given storage's position.
     * @param pushedStorage A pushed storage.
     */
    protected void switchFromPolling(IngredientObserverPushedStorage<T, M> pushedStorage) {
        PartPos pos = pushedStorage.getPos();
        for (Int2ObjectMap.Entry<Map<PrioritizedPartPos, IngredientCollectionDiffManager<T, M>>> channelEntry : this.channeledDiffManagers.int2ObjectEntrySet()) {
            Iterator<Map.Entry<PrioritizedPartPos, IngredientCollectionDiffManager<T, M>>> it = channelEntry.getValue().entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<PrioritizedPartPos, IngredientCollectionDiffManager<T, M>> entry = it.next();
                if (entry.getKey().getPartPos().equals(pos)) {
                    pushedStorage.register(channelEntry.getIntKey(), entry.getKey(), entry.getValue().getInstancesCache());
                    it.remove();
                }
            }
        }
        for (Map<PartPos, Integer> channelTargetTicks : this.observeTargetTicks.values()) {
            channelTargetTicks.remove(pos);
        }
        for (Map<PartPos, Integer> channelIntervals : this.observeTargetTickIntervals.values()) {
            channelIntervals.remove(pos);
        }
        this.lastInventoryStates.remove(pos);
    }

    /**
     * Stop listening to the given storage, and continue polling from what was emitted for it.
     * @param pushedStorage A pushed storage.
     */
    protected void switchToPolling(IngredientObserverPushedStorage<T, M> pushedStorage) {
        this.pushedStorages.remove(pushedStorage.getPos());
        for (Map.Entry<IngredientObserverPushedStorage.Registration, IngredientCollectionPrototypeMap<T, M>> entry : pushedStorage.unsubscribeAndTakeEmittedContents().entrySet()) {
            IngredientCollectionDiffManager<T, M> diffManager = new IngredientCollectionDiffManager<>(this.network.getComponent());
            IngredientCollectionPrototypeMap<T, M> instancesCache = diffManager.getInstancesCache();
            Iterator<Map.Entry<T, Long>> it = entry.getValue().prototypeIterator();
            while (it.hasNext()) {
                Map.Entry<T, Long> instanceEntry = it.next();
                instancesCache.setQuantity(instanceEntry.getKey(), instanceEntry.getValue());
            }
            Map<PrioritizedPartPos, IngredientCollectionDiffManager<T, M>> diffManagers = this.channeledDiffManagers.get(entry.getKey().channel());
            if (diffManagers == null) {
                diffManagers = Maps.newHashMap();
                this.channeledDiffManagers.put(entry.getKey().channel(), diffManagers);
            }
            diffManagers.put(entry.getKey().pos(), diffManager);
        }
    }

    public void resetTickInterval(int channel, PartPos targetPos) {
        // Reset the world proxy
        this.worldProxy.setRead(targetPos);

        // Reset the channel ticks
        Map<PartPos, Integer> channelTicks = this.observeTargetTicks.get(channel);
        if (channelTicks == null) {
            channelTicks = Maps.newHashMap();
            this.observeTargetTicks.put(channel, channelTicks);
        }
        channelTicks.put(targetPos, getCurrentTick() + GeneralConfig.ingredientNetworkObserverFrequencyForced);

        // Keep an overview of the pending positions per channel that require tick resets
        synchronized (this.pendingTickResets) {
            Set<PartPos> pendingTickResetsChannel = this.pendingTickResets.get(channel);
            if (pendingTickResetsChannel == null) {
                pendingTickResetsChannel = Sets.newHashSet();
                this.pendingTickResets.put(channel, pendingTickResetsChannel);
            }
            pendingTickResetsChannel.add(targetPos);
        }
    }

    public boolean isTickResetPending(int channel) {
        synchronized (this.pendingTickResets) {
            return this.pendingTickResets.containsKey(channel);
        }
    }

}
