package org.cyclops.integrateddynamics.core.network;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.cyclops.commoncapabilities.api.capability.inventorystate.IInventoryState;
import org.cyclops.commoncapabilities.api.ingredient.IngredientComponent;
import org.cyclops.commoncapabilities.api.ingredient.storage.DefaultIngredientComponentStorageChangeEmitter;
import org.cyclops.commoncapabilities.api.ingredient.storage.IIngredientComponentStorage;
import org.cyclops.commoncapabilities.api.ingredient.storage.IIngredientComponentStorageChangeEmitter;
import org.cyclops.cyclopscore.datastructure.DimPos;
import org.cyclops.cyclopscore.helper.CyclopsCoreInstance;
import org.cyclops.cyclopscore.ingredient.collection.IngredientArrayList;
import org.cyclops.cyclopscore.ingredient.collection.IngredientCollectionPrototypeMap;
import org.cyclops.integrateddynamics.GeneralConfig;
import org.cyclops.integrateddynamics.ModBaseMocked;
import org.cyclops.integrateddynamics.api.ingredient.IIngredientComponentStorageObservable;
import org.cyclops.integrateddynamics.api.network.PositionedAddonsNetworkIngredientsFilter;
import org.cyclops.integrateddynamics.api.part.PartPos;
import org.cyclops.integrateddynamics.api.part.PrioritizedPartPos;
import org.cyclops.integrateddynamics.core.network.TestStacks.TestStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.cyclops.integrateddynamics.core.network.TestStacks.COMPONENT;
import static org.cyclops.integrateddynamics.core.network.TestStacks.assertInstances;
import static org.cyclops.integrateddynamics.core.network.TestStacks.cobblestone;
import static org.cyclops.integrateddynamics.core.network.TestStacks.dirt;
import static org.cyclops.integrateddynamics.core.network.TestStacks.stone;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for observing storages that push their changes in an ingredient network.
 * @author rubensworks
 */
public class TestIngredientObserverPush {

    private static PartPos P1;
    private static PartPos P2;

    private TestNetwork network;
    private List<IIngredientComponentStorageObservable.StorageChangeEvent<TestStack, Integer>> events;

    @BeforeAll
    public static void init() {
        CyclopsCoreInstance.MOD = new ModBaseMocked();
        P1 = PartPos.of(DimPos.of(Level.OVERWORLD, new BlockPos(1, 0, 0)), Direction.NORTH);
        P2 = PartPos.of(DimPos.of(Level.OVERWORLD, new BlockPos(2, 0, 0)), Direction.NORTH);
    }

    @BeforeEach
    public void beforeEach() {
        GeneralConfig.ingredientNetworkObserverEnablePush = true;
        network = new TestNetwork();
        events = Lists.newArrayList();
        // Polled events may contain collections that are reused by later observations, so we take a snapshot
        network.addObserver(event -> events.add(new IIngredientComponentStorageObservable.StorageChangeEvent<>(
                event.getChannel(), event.getPos(), event.getChangeType(), event.isCompleteChange(),
                new IngredientArrayList<>(COMPONENT, event.getInstances()), event.isInitialChange())));
    }

    @AfterEach
    public void afterEach() {
        GeneralConfig.ingredientNetworkObserverEnablePush = true;
    }

    private long quantity(int channel, TestStack prototype) {
        return network.getChannelIndex(channel).getQuantity(prototype);
    }

    private void assertEvent(IIngredientComponentStorageObservable.StorageChangeEvent<TestStack, Integer> event,
                             PartPos pos, IIngredientComponentStorageObservable.Change change, boolean complete,
                             TestStack... instances) {
        assertEquals(pos, event.getPos().getPartPos());
        assertEquals(change, event.getChangeType());
        assertEquals(complete, event.isCompleteChange());
        assertInstances(event.getInstances(), instances);
    }

    @Test
    public void testPushedStorageIsNotPolled() {
        EmittingStorage storage = new EmittingStorage(stone(10));
        network.addStorage(P1, storage, 0, 0);
        network.observe();
        assertTrue(network.isPushed(P1));
        assertEquals(10L, quantity(0, stone(1)));

        storage.add(stone(5));
        network.observe();
        storage.add(dirt(3));
        storage.remove(stone(2));
        network.observe();
        network.observe();
        network.observe();

        assertEquals(13L, quantity(0, stone(1)));
        assertEquals(3L, quantity(0, dirt(1)));
        // Only the initial contents were read
        assertEquals(1, storage.iterations);
    }

    @Test
    public void testIndexUpdatesOnlyAfterDrain() {
        EmittingStorage storage = new EmittingStorage(stone(10));
        network.addStorage(P1, storage, 0, 0);
        network.observe();
        events.clear();

        storage.add(stone(5));
        assertEquals(10L, quantity(0, stone(1)));
        assertEquals(0, events.size());

        network.observe();
        assertEquals(15L, quantity(0, stone(1)));
        assertEquals(1, events.size());
        assertEvent(events.get(0), P1, IIngredientComponentStorageObservable.Change.ADDITION, false, stone(5));
    }

    @Test
    public void testUnsubscribeOnRemoval() {
        EmittingStorage storage = new EmittingStorage(stone(10));
        network.addStorage(P1, storage, 0, 0);
        network.observe();
        events.clear();

        network.removePosition(P1);
        assertFalse(storage.emitter.hasChangeListeners());
        network.observe();
        assertEquals(0L, quantity(0, stone(1)));
        assertFalse(network.isPushed(P1));
        assertEquals(1, events.size());
        assertEvent(events.get(0), P1, IIngredientComponentStorageObservable.Change.DELETION, true, stone(10));

        storage.add(stone(1));
        network.observe();
        assertEquals(1, events.size());
    }

    @Test
    public void testOrderingWithPushedAndPolledChangesInSameTick() {
        EmittingStorage pushed = new EmittingStorage(stone(10));
        PolledStorage polled = new PolledStorage(dirt(4));
        network.addStorage(P1, pushed, 0, 0);
        network.addStorage(P2, polled, 0, 0);
        network.observe();
        assertFalse(network.isPushed(P2));
        events.clear();

        pushed.add(cobblestone(2));
        pushed.remove(stone(3));
        polled.add(stone(2));
        polled.remove(dirt(4));
        network.observe();

        // Both positions are emitted in the same observation, each with additions before deletions
        assertEquals(4, events.size());
        Map<PartPos, List<IIngredientComponentStorageObservable.StorageChangeEvent<TestStack, Integer>>> perPos = Maps.newHashMap();
        for (IIngredientComponentStorageObservable.StorageChangeEvent<TestStack, Integer> event : events) {
            perPos.computeIfAbsent(event.getPos().getPartPos(), p -> Lists.newArrayList()).add(event);
        }
        assertEvent(perPos.get(P1).get(0), P1, IIngredientComponentStorageObservable.Change.ADDITION, false, cobblestone(2));
        assertEvent(perPos.get(P1).get(1), P1, IIngredientComponentStorageObservable.Change.DELETION, false, stone(3));
        assertEvent(perPos.get(P2).get(0), P2, IIngredientComponentStorageObservable.Change.ADDITION, false, stone(2));
        assertEvent(perPos.get(P2).get(1), P2, IIngredientComponentStorageObservable.Change.DELETION, false, dirt(4));

        assertEquals(9L, quantity(0, stone(1)));
        assertEquals(2L, quantity(0, cobblestone(1)));
        assertEquals(0L, quantity(0, dirt(1)));
    }

    @Test
    public void testPushedAndPolledEmitIdenticalEvents() {
        EmittingStorage pushed = new EmittingStorage(stone(10), dirt(1));
        PolledStorage polled = new PolledStorage(stone(10), dirt(1));
        network.addStorage(P1, pushed, 0, 0);
        network.addStorage(P2, polled, 0, 1);
        network.observe();

        pushed.add(cobblestone(2));
        pushed.remove(dirt(1));
        polled.add(cobblestone(2));
        polled.remove(dirt(1));
        network.observe();
        pushed.remove(stone(10));
        pushed.remove(cobblestone(2));
        polled.remove(stone(10));
        polled.remove(cobblestone(2));
        network.observe();

        List<IIngredientComponentStorageObservable.StorageChangeEvent<TestStack, Integer>> pushedEvents = Lists.newArrayList();
        List<IIngredientComponentStorageObservable.StorageChangeEvent<TestStack, Integer>> polledEvents = Lists.newArrayList();
        for (IIngredientComponentStorageObservable.StorageChangeEvent<TestStack, Integer> event : events) {
            (event.getPos().getPartPos().equals(P1) ? pushedEvents : polledEvents).add(event);
        }
        assertEquals(polledEvents.size(), pushedEvents.size());
        for (int i = 0; i < pushedEvents.size(); i++) {
            IIngredientComponentStorageObservable.StorageChangeEvent<TestStack, Integer> expected = polledEvents.get(i);
            assertEvent(pushedEvents.get(i), P1, expected.getChangeType(), expected.isCompleteChange(),
                    Lists.newArrayList(expected.getInstances()).toArray(new TestStack[0]));
            assertEquals(expected.isInitialChange(), pushedEvents.get(i).isInitialChange());
        }
        assertEquals(0L, quantity(0, stone(1)));
        assertEquals(0L, quantity(1, stone(1)));
    }

    @Test
    public void testPushDisabledFallsBackToPolling() {
        GeneralConfig.ingredientNetworkObserverEnablePush = false;
        EmittingStorage storage = new EmittingStorage(stone(10));
        network.addStorage(P1, storage, 0, 0);
        network.observe();
        storage.add(stone(5));
        network.observe();
        network.observe();

        assertFalse(network.isPushed(P1));
        assertFalse(storage.emitter.hasChangeListeners());
        assertEquals(15L, quantity(0, stone(1)));
        assertTrue(storage.iterations >= 3);
    }

    @Test
    public void testSwitchingPushOffAndOnKeepsIndex() {
        EmittingStorage storage = new EmittingStorage(stone(10));
        network.addStorage(P1, storage, 0, 0);
        network.observe();
        events.clear();

        GeneralConfig.ingredientNetworkObserverEnablePush = false;
        network.observe();
        assertFalse(network.isPushed(P1));
        assertFalse(storage.emitter.hasChangeListeners());
        assertEquals(0, events.size());
        assertEquals(10L, quantity(0, stone(1)));

        storage.add(stone(1));
        network.observe();
        assertEquals(1, events.size());
        assertEvent(events.get(0), P1, IIngredientComponentStorageObservable.Change.ADDITION, false, stone(1));
        events.clear();

        storage.add(stone(1));
        GeneralConfig.ingredientNetworkObserverEnablePush = true;
        network.observe();
        assertTrue(network.isPushed(P1));
        assertTrue(storage.emitter.hasChangeListeners());
        // Only the change that was not polled yet is emitted
        assertEquals(1, events.size());
        assertEvent(events.get(0), P1, IIngredientComponentStorageObservable.Change.ADDITION, false, stone(1));
        assertEquals(12L, quantity(0, stone(1)));
    }

    @Test
    public void testFilteredPushedStorage() {
        EmittingStorage storage = new EmittingStorage(stone(10), dirt(5));
        network.addStorage(P1, storage, 0, 0);
        network.setPositionedStorageFilter(P1, new PositionedAddonsNetworkIngredientsFilter<>(
                stack -> stack.name().equals("stone"), false, true, false));
        network.observe();
        assertEquals(10L, quantity(0, stone(1)));
        assertEquals(0L, quantity(0, dirt(1)));

        storage.add(dirt(1));
        storage.add(stone(1));
        network.observe();
        assertEquals(11L, quantity(0, stone(1)));
        assertEquals(0L, quantity(0, dirt(1)));

        network.setPositionedStorageFilter(P1, new PositionedAddonsNetworkIngredientsFilter<>(
                stack -> stack.name().equals("dirt"), false, true, false));
        network.observe();
        assertEquals(0L, quantity(0, stone(1)));
        assertEquals(6L, quantity(0, dirt(1)));
        assertEquals(2, storage.iterations);
    }

    @Test
    public void testReplacedStorageIsResynchronized() {
        EmittingStorage storage1 = new EmittingStorage(stone(10));
        network.addStorage(P1, storage1, 0, 0);
        network.observe();
        events.clear();

        EmittingStorage storage2 = new EmittingStorage(stone(4), dirt(1));
        network.storages.put(P1, storage2);
        network.observe();
        assertFalse(storage1.emitter.hasChangeListeners());
        assertTrue(storage2.emitter.hasChangeListeners());
        assertEquals(4L, quantity(0, stone(1)));
        assertEquals(1L, quantity(0, dirt(1)));

        storage2.add(dirt(1));
        network.observe();
        assertEquals(2L, quantity(0, dirt(1)));
    }

    @Test
    public void testReplacedByPolledStorage() {
        EmittingStorage storage1 = new EmittingStorage(stone(10));
        network.addStorage(P1, storage1, 0, 0);
        network.observe();

        PolledStorage storage2 = new PolledStorage(stone(3));
        network.storages.put(P1, storage2);
        network.observe();
        assertFalse(network.isPushed(P1));
        assertFalse(storage1.emitter.hasChangeListeners());
        assertEquals(3L, quantity(0, stone(1)));

        storage2.add(stone(1));
        network.observe();
        assertEquals(4L, quantity(0, stone(1)));
    }

    @Test
    public void testPriorityChangeInSameTick() {
        EmittingStorage storage = new EmittingStorage(stone(10));
        network.addStorage(P1, storage, 0, 0);
        network.observe();
        events.clear();

        network.removePosition(P1);
        network.addPosition(P1, 5, 0);
        network.observe();
        assertEquals(10L, quantity(0, stone(1)));
        assertEquals(1, storage.emitter.getListenerCount());
        assertEquals(2, events.size());
        for (IIngredientComponentStorageObservable.StorageChangeEvent<TestStack, Integer> event : events) {
            if (event.getChangeType() == IIngredientComponentStorageObservable.Change.ADDITION) {
                assertEquals(PrioritizedPartPos.of(P1, 5), event.getPos());
            } else {
                assertEquals(PrioritizedPartPos.of(P1, 0), event.getPos());
            }
        }

        storage.add(stone(1));
        network.observe();
        assertEquals(11L, quantity(0, stone(1)));
    }

    @Test
    public void testChannels() {
        EmittingStorage pushed = new EmittingStorage(stone(10));
        PolledStorage polled = new PolledStorage(dirt(4));
        network.addStorage(P1, pushed, 0, 1);
        network.addStorage(P2, polled, 0, 0);
        network.observe();

        assertEquals(10L, quantity(1, stone(1)));
        assertEquals(0L, quantity(0, stone(1)));
        assertEquals(4L, quantity(0, dirt(1)));
        assertEquals(0L, quantity(1, dirt(1)));
    }

    @Test
    public void testBusyPushedStorageIsDrainedAtMostEveryMinimumInterval() {
        int min = GeneralConfig.ingredientNetworkObserverFrequencyMin;
        EmittingStorage storage = new EmittingStorage(stone(10));
        network.addStorage(P1, storage, 0, 0);
        network.observe();
        network.observe();
        events.clear();

        storage.add(stone(1));
        network.observe(1);
        assertEquals(1, events.size());
        assertEquals(11L, quantity(0, stone(1)));

        storage.add(stone(1));
        network.observe(1);
        assertEquals(1, events.size());
        assertEquals(11L, quantity(0, stone(1)));

        network.observe(min - 1);
        assertEquals(2, events.size());
        assertEquals(12L, quantity(0, stone(1)));

        // Changes of idle storages are emitted in the next observation
        network.observe(min);
        storage.add(stone(1));
        network.observe(1);
        assertEquals(3, events.size());
        assertEquals(13L, quantity(0, stone(1)));
    }

    @Test
    public void testForcedObservationOfPushedStorage() {
        EmittingStorage storage = new EmittingStorage(stone(10));
        PolledStorage polled = new PolledStorage(dirt(1));
        network.addStorage(P1, storage, 0, 0);
        network.addStorage(P2, polled, 0, 0);
        network.observe();
        storage.add(stone(1));
        network.observe(1);
        events.clear();
        network.inventoryStateLookups = 0;

        // Forced observations are not limited by the minimum interval
        storage.add(stone(1));
        network.scheduleObservationForced(0, P1);
        assertTrue(network.isObservationForcedPending(0));
        network.observe(1);
        assertFalse(network.isObservationForcedPending(0));
        assertEquals(1, events.size());
        assertEquals(12L, quantity(0, stone(1)));

        // The world proxy is idle when no polled storage is due
        network.observe(1);
        network.observe(1);
        assertEquals(0, network.inventoryStateLookups);
    }

    @Test
    public void testReplacedStorageIsDetectedAfterMaximumInterval() {
        EmittingStorage storage1 = new EmittingStorage(stone(10));
        network.addStorage(P1, storage1, 0, 0);
        network.observe();

        EmittingStorage storage2 = new EmittingStorage(stone(4));
        network.storages.put(P1, storage2);
        network.observe(GeneralConfig.ingredientNetworkObserverFrequencyMax - 1);
        assertTrue(storage1.emitter.hasChangeListeners());
        assertFalse(storage2.emitter.hasChangeListeners());
        assertEquals(10L, quantity(0, stone(1)));

        network.observe(1);
        assertFalse(storage1.emitter.hasChangeListeners());
        assertTrue(storage2.emitter.hasChangeListeners());
        assertEquals(4L, quantity(0, stone(1)));
    }

    @Test
    public void testKillUnsubscribes() {
        EmittingStorage storage = new EmittingStorage(stone(10));
        network.addStorage(P1, storage, 0, 0);
        network.observe();
        network.kill();
        assertFalse(storage.emitter.hasChangeListeners());
        assertFalse(network.isPushed(P1));
    }

    private static class TestNetwork extends PositionedAddonsNetworkIngredients<TestStack, Integer> {

        private final Map<PartPos, IIngredientComponentStorage<TestStack, Integer>> storages = Maps.newHashMap();
        private int tick = 0;
        private int inventoryStateLookups = 0;

        public TestNetwork() {
            super(COMPONENT);
        }

        public void addStorage(PartPos pos, IIngredientComponentStorage<TestStack, Integer> storage, int priority, int channel) {
            storages.put(pos, storage);
            assertTrue(addPosition(pos, priority, channel));
        }

        public void observe() {
            // Make sure that all positions are due
            observe(GeneralConfig.ingredientNetworkObserverFrequencyMax);
        }

        public void observe(int ticks) {
            tick += ticks;
            scheduleObservation();
            runObserverSync();
            // Caches are cleared at the end of each tick
            update();
        }

        public boolean isPushed(PartPos pos) {
            return getIngredientObserver().isPushed(pos);
        }

        @Override
        protected IngredientObserver<TestStack, Integer> createIngredientObserver() {
            return new IngredientObserver<>(this) {
                @Override
                protected int getCurrentTick() {
                    return tick;
                }

                @Override
                protected boolean isPositionLoaded(PartPos pos) {
                    return true;
                }

                @Override
                protected ConcurrentWorldIngredientsProxy<TestStack, Integer> createWorldProxy(Set<PartPos> excludedPositions) {
                    return new ConcurrentWorldIngredientsProxy<>(getNetwork(), excludedPositions) {
                        @Nullable
                        @Override
                        protected IInventoryState getInventoryStateHandler(PartPos pos) {
                            inventoryStateLookups++;
                            return null;
                        }
                    };
                }
            };
        }

        @Nullable
        @Override
        public IIngredientComponentStorage<TestStack, Integer> getPositionedStorageUnsafe(PartPos pos) {
            return storages.get(pos);
        }

        @Override
        public long getRateLimit() {
            return Long.MAX_VALUE;
        }
    }

    private static class PolledStorage implements IIngredientComponentStorage<TestStack, Integer> {

        protected final IngredientCollectionPrototypeMap<TestStack, Integer> contents = new IngredientCollectionPrototypeMap<>(COMPONENT);
        protected int iterations = 0;

        public PolledStorage(TestStack... instances) {
            for (TestStack instance : instances) {
                contents.add(instance);
            }
        }

        public void add(TestStack instance) {
            contents.add(instance);
        }

        public void remove(TestStack instance) {
            assertTrue(contents.remove(instance));
        }

        @Override
        public IngredientComponent<TestStack, Integer> getComponent() {
            return COMPONENT;
        }

        @Override
        public Iterator<TestStack> iterator() {
            iterations++;
            return Lists.newArrayList(contents).iterator();
        }

        @Override
        public Iterator<TestStack> iterator(@Nonnull TestStack prototype, Integer matchCondition) {
            return Lists.newArrayList(contents.iterator(prototype, matchCondition)).iterator();
        }

        @Override
        public long getMaxQuantity() {
            return Long.MAX_VALUE;
        }

        @Override
        public TestStack insert(@Nonnull TestStack ingredient, TransactionContext transaction) {
            return ingredient;
        }

        @Override
        public TestStack extract(@Nonnull TestStack prototype, Integer matchCondition, TransactionContext transaction) {
            return COMPONENT.getMatcher().getEmptyInstance();
        }

        @Override
        public TestStack extract(long maxQuantity, TransactionContext transaction) {
            return COMPONENT.getMatcher().getEmptyInstance();
        }
    }

    private static class EmittingStorage extends PolledStorage implements IIngredientComponentStorageChangeEmitter<TestStack, Integer> {

        private final CountingEmitter emitter = new CountingEmitter();

        public EmittingStorage(TestStack... instances) {
            super(instances);
        }

        @Override
        public void add(TestStack instance) {
            super.add(instance);
            emitter.emitAddition(instance);
        }

        @Override
        public void remove(TestStack instance) {
            super.remove(instance);
            emitter.emitDeletion(instance);
        }

        @Override
        public void addChangeListener(IChangeListener<TestStack, Integer> listener) {
            emitter.addChangeListener(listener);
        }

        @Override
        public void removeChangeListener(IChangeListener<TestStack, Integer> listener) {
            emitter.removeChangeListener(listener);
        }
    }

    private static class CountingEmitter extends DefaultIngredientComponentStorageChangeEmitter<TestStack, Integer> {

        private final Set<IChangeListener<TestStack, Integer>> listeners = Sets.newIdentityHashSet();

        public CountingEmitter() {
            super(COMPONENT);
        }

        @Override
        public void addChangeListener(IChangeListener<TestStack, Integer> listener) {
            super.addChangeListener(listener);
            listeners.add(listener);
        }

        @Override
        public void removeChangeListener(IChangeListener<TestStack, Integer> listener) {
            super.removeChangeListener(listener);
            listeners.remove(listener);
        }

        public int getListenerCount() {
            return listeners.size();
        }
    }

}
