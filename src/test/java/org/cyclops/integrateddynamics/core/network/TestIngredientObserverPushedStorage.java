package org.cyclops.integrateddynamics.core.network;

import com.google.common.collect.Lists;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.cyclops.commoncapabilities.api.ingredient.storage.DefaultIngredientComponentStorageChangeEmitter;
import org.cyclops.cyclopscore.datastructure.DimPos;
import org.cyclops.cyclopscore.helper.CyclopsCoreInstance;
import org.cyclops.cyclopscore.ingredient.collection.IngredientCollectionPrototypeMap;
import org.cyclops.cyclopscore.ingredient.collection.diff.IngredientCollectionDiff;
import org.cyclops.integrateddynamics.ModBaseMocked;
import org.cyclops.integrateddynamics.api.network.PositionedAddonsNetworkIngredientsFilter;
import org.cyclops.integrateddynamics.api.part.PartPos;
import org.cyclops.integrateddynamics.api.part.PrioritizedPartPos;
import org.cyclops.integrateddynamics.core.network.TestStacks.TestStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.cyclops.integrateddynamics.core.network.TestStacks.COMPONENT;
import static org.cyclops.integrateddynamics.core.network.TestStacks.assertInstances;
import static org.cyclops.integrateddynamics.core.network.TestStacks.cobblestone;
import static org.cyclops.integrateddynamics.core.network.TestStacks.dirt;
import static org.cyclops.integrateddynamics.core.network.TestStacks.stone;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author rubensworks
 */
public class TestIngredientObserverPushedStorage {

    private static PartPos POS;
    private static PrioritizedPartPos PPOS;
    private static PrioritizedPartPos PPOS_OTHER_PRIORITY;

    private DefaultIngredientComponentStorageChangeEmitter<TestStack, Integer> emitter;
    private IngredientObserverPushedStorage<TestStack, Integer> pushed;

    @BeforeAll
    public static void init() {
        CyclopsCoreInstance.MOD = new ModBaseMocked();
        POS = PartPos.of(DimPos.of(Level.OVERWORLD, BlockPos.ZERO), Direction.NORTH);
        PPOS = PrioritizedPartPos.of(POS, 0);
        PPOS_OTHER_PRIORITY = PrioritizedPartPos.of(POS, 1);
    }

    @BeforeEach
    public void beforeEach() {
        emitter = new DefaultIngredientComponentStorageChangeEmitter<>(COMPONENT);
        pushed = new IngredientObserverPushedStorage<>(COMPONENT, POS);
    }

    static void assertDiff(IngredientCollectionDiff<TestStack, Integer> diff, TestStack[] additions, TestStack[] deletions) {
        assertInstances(diff.getAdditions(), additions);
        assertInstances(diff.getDeletions(), deletions);
    }

    static TestStack[] stacks(TestStack... stacks) {
        return stacks;
    }

    private void subscribe(TestStack... contents) {
        pushed.subscribe(emitter, null, Lists.newArrayList(contents).iterator());
    }

    @Test
    public void testSubscribe() {
        subscribe(stone(10), dirt(5));
        assertTrue(emitter.hasChangeListeners());
        assertTrue(pushed.isSubscribed());
        assertTrue(pushed.isSubscribedTo(emitter, null));

        IngredientCollectionDiff<TestStack, Integer> diff = pushed.drain(0, PPOS);
        assertDiff(diff, stacks(stone(10), dirt(5)), stacks());
        assertFalse(diff.isCompletelyEmpty());
    }

    @Test
    public void testSubscribeEmpty() {
        subscribe();
        IngredientCollectionDiff<TestStack, Integer> diff = pushed.drain(0, PPOS);
        assertDiff(diff, stacks(), stacks());
        assertTrue(diff.isCompletelyEmpty());
    }

    @Test
    public void testDrainTwiceEmitsNothing() {
        subscribe(stone(10));
        pushed.drain(0, PPOS);
        assertDiff(pushed.drain(0, PPOS), stacks(), stacks());
    }

    @Test
    public void testChangesAreAccumulatedAsNetQuantities() {
        subscribe(stone(1));
        pushed.drain(0, PPOS);

        emitter.emitAddition(stone(10));
        emitter.emitAddition(stone(5));
        emitter.emitDeletion(stone(3));
        emitter.emitAddition(dirt(4));
        emitter.emitDeletion(dirt(4));

        assertDiff(pushed.drain(0, PPOS), stacks(stone(12)), stacks());
    }

    @Test
    public void testDeletionUntilCompletelyEmpty() {
        subscribe(stone(10), dirt(1));
        pushed.drain(0, PPOS);

        emitter.emitDeletion(stone(10));
        IngredientCollectionDiff<TestStack, Integer> diff = pushed.drain(0, PPOS);
        assertDiff(diff, stacks(), stacks(stone(10)));
        assertFalse(diff.isCompletelyEmpty());

        emitter.emitDeletion(dirt(1));
        diff = pushed.drain(0, PPOS);
        assertDiff(diff, stacks(), stacks(dirt(1)));
        assertTrue(diff.isCompletelyEmpty());
    }

    @Test
    public void testRegistrationsAreIndependent() {
        subscribe(stone(1));
        pushed.drain(0, PPOS);

        emitter.emitAddition(stone(2));
        assertDiff(pushed.drain(1, PPOS), stacks(stone(3)), stacks());
        assertDiff(pushed.drain(0, PPOS_OTHER_PRIORITY), stacks(stone(3)), stacks());
        assertDiff(pushed.drain(0, PPOS), stacks(stone(2)), stacks());

        emitter.emitDeletion(stone(1));
        assertDiff(pushed.drain(1, PPOS), stacks(), stacks(stone(1)));
        assertDiff(pushed.drain(0, PPOS), stacks(), stacks(stone(1)));
    }

    @Test
    public void testFilterAppliesToChanges() {
        PositionedAddonsNetworkIngredientsFilter<TestStack> filter = new PositionedAddonsNetworkIngredientsFilter<>(
                stack -> stack.name().equals("stone"), false, true, false);
        pushed.subscribe(emitter, filter, Lists.newArrayList(stone(1)).iterator());
        assertTrue(pushed.isSubscribedTo(emitter, filter));
        assertFalse(pushed.isSubscribedTo(emitter, null));
        pushed.drain(0, PPOS);

        emitter.emitAddition(dirt(5));
        emitter.emitAddition(stone(2));
        assertDiff(pushed.drain(0, PPOS), stacks(stone(2)), stacks());
    }

    @Test
    public void testResubscribeEmitsDifference() {
        subscribe(stone(10), dirt(5));
        pushed.drain(0, PPOS);

        DefaultIngredientComponentStorageChangeEmitter<TestStack, Integer> emitter2 =
                new DefaultIngredientComponentStorageChangeEmitter<>(COMPONENT);
        pushed.subscribe(emitter2, null, Lists.newArrayList(stone(7), cobblestone(1)).iterator());
        assertFalse(emitter.hasChangeListeners());
        assertTrue(emitter2.hasChangeListeners());
        assertFalse(pushed.isSubscribedTo(emitter, null));
        assertTrue(pushed.isSubscribedTo(emitter2, null));

        assertDiff(pushed.drain(0, PPOS), stacks(cobblestone(1)), stacks(stone(3), dirt(5)));
    }

    @Test
    public void testResubscribeKeepsUndrainedChanges() {
        subscribe(stone(10));
        pushed.drain(0, PPOS);
        emitter.emitAddition(dirt(1));

        pushed.subscribe(emitter, null, Lists.newArrayList(stone(10), dirt(1), cobblestone(2)).iterator());
        assertDiff(pushed.drain(0, PPOS), stacks(dirt(1), cobblestone(2)), stacks());
    }

    @Test
    public void testUnsubscribe() {
        subscribe(stone(10));
        pushed.drain(0, PPOS);
        pushed.unsubscribe();

        assertFalse(emitter.hasChangeListeners());
        assertFalse(pushed.isSubscribed());
        assertFalse(pushed.isUnused());
    }

    @Test
    public void testDrainRemoval() {
        subscribe(stone(10));
        pushed.drain(0, PPOS);
        pushed.drain(1, PPOS);
        pushed.drain(0, PPOS_OTHER_PRIORITY);
        emitter.emitAddition(stone(5));
        pushed.unsubscribe();

        // Only what was emitted before must be deleted
        assertInstances(pushed.drainRemoval(0, PPOS), stone(10));
        // The registration in channel 1 is dropped as well
        assertInstances(pushed.drainRemoval(1, PPOS));
        assertFalse(pushed.isUnused());
        assertInstances(pushed.drainRemoval(0, PPOS_OTHER_PRIORITY), stone(10));
        assertTrue(pushed.isUnused());
    }

    @Test
    public void testDrainRemovalWithoutDrain() {
        subscribe(stone(10));
        assertInstances(pushed.drainRemoval(0, PPOS));
    }

    @Test
    public void testRegisterFromPolledContents() {
        subscribe(stone(10), dirt(2));
        IngredientCollectionPrototypeMap<TestStack, Integer> polled = new IngredientCollectionPrototypeMap<>(COMPONENT);
        polled.add(stone(8));
        polled.add(cobblestone(1));
        pushed.register(0, PPOS, polled);

        assertDiff(pushed.drain(0, PPOS), stacks(stone(2), dirt(2)), stacks(cobblestone(1)));
    }

    @Test
    public void testUnsubscribeAndTakeEmittedContents() {
        subscribe(stone(10));
        pushed.drain(0, PPOS);
        emitter.emitAddition(stone(5));

        Map<IngredientObserverPushedStorage.Registration, IngredientCollectionPrototypeMap<TestStack, Integer>> emitted =
                pushed.unsubscribeAndTakeEmittedContents();
        assertEquals(1, emitted.size());
        IngredientCollectionPrototypeMap<TestStack, Integer> contents = emitted.get(new IngredientObserverPushedStorage.Registration(0, PPOS));
        assertEquals(10L, contents.getQuantity(stone(1)));
        assertFalse(emitter.hasChangeListeners());
        assertTrue(pushed.isUnused());
    }

    @Test
    public void testQuantitiesAboveMaximumAreSplit() {
        subscribe();
        pushed.drain(0, PPOS);

        emitter.emitAddition(stone(1), Integer.MAX_VALUE * 2L + 1);
        assertDiff(pushed.drain(0, PPOS), stacks(stone(Integer.MAX_VALUE), stone(Integer.MAX_VALUE), stone(1)), stacks());
    }

}
