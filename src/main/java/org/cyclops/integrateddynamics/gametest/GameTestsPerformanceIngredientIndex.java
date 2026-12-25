package org.cyclops.integrateddynamics.gametest;

import com.google.common.collect.Lists;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.ItemLore;
import org.apache.logging.log4j.Level;
import org.cyclops.commoncapabilities.api.capability.itemhandler.ItemMatch;
import org.cyclops.commoncapabilities.api.ingredient.IngredientComponent;
import org.cyclops.cyclopscore.datastructure.DimPos;
import org.cyclops.cyclopscore.gametest.GameTest;
import org.cyclops.integrateddynamics.IntegratedDynamics;
import org.cyclops.integrateddynamics.Reference;
import org.cyclops.integrateddynamics.api.part.PartPos;
import org.cyclops.integrateddynamics.api.part.PrioritizedPartPos;
import org.cyclops.integrateddynamics.core.network.IngredientPositionsIndex;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.IntUnaryOperator;

/**
 * Performance benchmarks for {@link IngredientPositionsIndex}.
 *
 * These measure the index lookups that storage networks perform on every insertion and extraction.
 * This is not covered by the network tick time benchmarks in {@link GameTestsPerformance},
 * as those do not contain any storage positions.
 * Results are written to runs/gameTestServer/logs/benchmark_results.txt for CI processing.
 *
 * @author rubensworks
 */
public class GameTestsPerformanceIngredientIndex {

    public static final String TEMPLATE_EMPTY = "integrateddynamics:empty10";

    /**
     * The number of distinct instances that is indexed.
     */
    public static final int INSTANCES = 5_000;
    /**
     * The number of positions over which the instances are spread.
     */
    public static final int POSITIONS = 200;
    /**
     * The minimum duration of the unmeasured operations before each benchmark, to warm up the JIT.
     * Durations instead of operation counts make each benchmark long enough, whatever the cost of its operation.
     */
    public static final long WARMUP_NANOS = 200_000_000L;
    /**
     * The minimum duration of each measured round.
     */
    public static final long ROUND_NANOS = 200_000_000L;
    /**
     * The number of times each benchmark is repeated, of which the median is reported.
     * Repeating reduces the effect of garbage collections during a single measurement.
     */
    public static final int ROUNDS = 5;
    /**
     * The number of operations between checks of the elapsed time.
     */
    public static final int BATCH_OPERATIONS = 16;

    static {
        // Make sure that the results file is initialized by GameTestsPerformance before we append to it.
        GameTestsPerformance.isBenchmarkingEnabled();
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 6000, environment = Reference.MOD_ID + ":performance_index")
    public void testPerformanceIndexLookupExact(GameTestHelper helper) {
        // The lookup that is performed when a specific instance is extracted from a storage network
        benchmark(helper, "index_lookup_exact", fixture ->
                i -> fixture.countPositions(fixture.instance(i), IngredientComponent.ITEMSTACK.getMatcher()
                        .getExactMatchNoQuantityCondition()));
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 6000, environment = Reference.MOD_ID + ":performance_index")
    public void testPerformanceIndexLookupItem(GameTestHelper helper) {
        // The lookup that is performed when data components are to be ignored during extraction
        benchmark(helper, "index_lookup_item", fixture ->
                i -> fixture.countPositions(fixture.instance(i), ItemMatch.ITEM));
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 6000, environment = Reference.MOD_ID + ":performance_index")
    public void testPerformanceIndexLookupNonEmptyFirst(GameTestHelper helper) {
        // Quantity-based extractions iterate over the non-empty positions,
        // and stop as soon as a usable position is found.
        benchmark(helper, "index_lookup_nonempty_first", fixture ->
                i -> fixture.getIndex().getNonEmptyPositions().hasNext() ? 1 : 0);
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 6000, environment = Reference.MOD_ID + ":performance_index")
    public void testPerformanceIndexLookupNonEmptyAll(GameTestHelper helper) {
        // Worst case for the non-empty position lookup: all positions are consumed
        benchmark(helper, "index_lookup_nonempty_all", fixture ->
                i -> count(fixture.getIndex().getNonEmptyPositions()));
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 6000, environment = Reference.MOD_ID + ":performance_index")
    public void testPerformanceIndexModification(GameTestHelper helper) {
        // Index updates, as performed when the contents of a storage position change
        benchmark(helper, "index_modification", fixture -> i -> {
            ItemStack instance = fixture.instance(i);
            PrioritizedPartPos pos = fixture.positionOf(i);
            fixture.getIndex().removePosition(instance, pos);
            fixture.getIndex().addPosition(instance, pos);
            return 1;
        });
    }

    // The benchmarks below repeat the two hottest operations over collision-heavy shapes.
    // They are the cases that a component-blind ItemStack hash makes quadratic.

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 6000, environment = Reference.MOD_ID + ":performance_index")
    public void testPerformanceIndexLookupExactSingleItem(GameTestHelper helper) {
        benchmark(helper, "index_lookup_exact", Shape.SINGLE_ITEM, fixture ->
                i -> fixture.countPositions(fixture.instance(i), IngredientComponent.ITEMSTACK.getMatcher()
                        .getExactMatchNoQuantityCondition()));
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 6000, environment = Reference.MOD_ID + ":performance_index")
    public void testPerformanceIndexModificationSingleItem(GameTestHelper helper) {
        benchmark(helper, "index_modification", Shape.SINGLE_ITEM, fixture -> i -> {
            ItemStack instance = fixture.instance(i);
            PrioritizedPartPos pos = fixture.positionOf(i);
            fixture.getIndex().removePosition(instance, pos);
            fixture.getIndex().addPosition(instance, pos);
            return 1;
        });
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 6000, environment = Reference.MOD_ID + ":performance_index")
    public void testPerformanceIndexLookupExactFewItems(GameTestHelper helper) {
        benchmark(helper, "index_lookup_exact", Shape.FEW_ITEMS, fixture ->
                i -> fixture.countPositions(fixture.instance(i), IngredientComponent.ITEMSTACK.getMatcher()
                        .getExactMatchNoQuantityCondition()));
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 6000, environment = Reference.MOD_ID + ":performance_index")
    public void testPerformanceIndexModificationFewItems(GameTestHelper helper) {
        benchmark(helper, "index_modification", Shape.FEW_ITEMS, fixture -> i -> {
            ItemStack instance = fixture.instance(i);
            PrioritizedPartPos pos = fixture.positionOf(i);
            fixture.getIndex().removePosition(instance, pos);
            fixture.getIndex().addPosition(instance, pos);
            return 1;
        });
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 6000, environment = Reference.MOD_ID + ":performance_index")
    public void testPerformanceIndexLookupExactHeavyComponents(GameTestHelper helper) {
        // Guards the opposite risk: a hash that includes components costs more per call
        benchmark(helper, "index_lookup_exact", Shape.HEAVY_COMPONENTS, fixture ->
                i -> fixture.countPositions(fixture.instance(i), IngredientComponent.ITEMSTACK.getMatcher()
                        .getExactMatchNoQuantityCondition()));
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 6000, environment = Reference.MOD_ID + ":performance_index")
    public void testPerformanceIndexModificationHeavyComponents(GameTestHelper helper) {
        benchmark(helper, "index_modification", Shape.HEAVY_COMPONENTS, fixture -> i -> {
            ItemStack instance = fixture.instance(i);
            PrioritizedPartPos pos = fixture.positionOf(i);
            fixture.getIndex().removePosition(instance, pos);
            fixture.getIndex().addPosition(instance, pos);
            return 1;
        });
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 6000, environment = Reference.MOD_ID + ":performance_index")
    public void testPerformanceIndexLookupExactPlain(GameTestHelper helper) {
        benchmark(helper, "index_lookup_exact", Shape.PLAIN, fixture ->
                i -> fixture.countPositions(fixture.instance(i), IngredientComponent.ITEMSTACK.getMatcher()
                        .getExactMatchNoQuantityCondition()));
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 6000, environment = Reference.MOD_ID + ":performance_index")
    public void testPerformanceIndexLookupItemPlain(GameTestHelper helper) {
        benchmark(helper, "index_lookup_item", Shape.PLAIN, fixture ->
                i -> fixture.countPositions(fixture.instance(i), ItemMatch.ITEM));
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 6000, environment = Reference.MOD_ID + ":performance_index")
    public void testPerformanceIndexModificationPlain(GameTestHelper helper) {
        benchmark(helper, "index_modification", Shape.PLAIN, fixture -> i -> {
            ItemStack instance = fixture.instance(i);
            PrioritizedPartPos pos = fixture.positionOf(i);
            fixture.getIndex().removePosition(instance, pos);
            fixture.getIndex().addPosition(instance, pos);
            return 1;
        });
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 6000, environment = Reference.MOD_ID + ":performance_index")
    public void testPerformanceIndexLookupExactMixed(GameTestHelper helper) {
        benchmark(helper, "index_lookup_exact", Shape.MIXED, fixture ->
                i -> fixture.countPositions(fixture.instance(i), IngredientComponent.ITEMSTACK.getMatcher()
                        .getExactMatchNoQuantityCondition()));
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 6000, environment = Reference.MOD_ID + ":performance_index")
    public void testPerformanceIndexLookupItemMixed(GameTestHelper helper) {
        benchmark(helper, "index_lookup_item", Shape.MIXED, fixture ->
                i -> fixture.countPositions(fixture.instance(i), ItemMatch.ITEM));
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 6000, environment = Reference.MOD_ID + ":performance_index")
    public void testPerformanceIndexModificationMixed(GameTestHelper helper) {
        benchmark(helper, "index_modification", Shape.MIXED, fixture -> i -> {
            ItemStack instance = fixture.instance(i);
            PrioritizedPartPos pos = fixture.positionOf(i);
            fixture.getIndex().removePosition(instance, pos);
            fixture.getIndex().addPosition(instance, pos);
            return 1;
        });
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = 6000, environment = Reference.MOD_ID + ":performance_index")
    public void testPerformanceIndexLookupItemSingleItem(GameTestHelper helper) {
        benchmark(helper, "index_lookup_item", Shape.SINGLE_ITEM, fixture ->
                i -> fixture.countPositions(fixture.instance(i), ItemMatch.ITEM));
    }

    protected static int count(Iterator<?> iterator) {
        int count = 0;
        while (iterator.hasNext()) {
            iterator.next();
            count++;
        }
        return count;
    }

    /**
     * Run the given operation on a freshly constructed index,
     * and append its average execution time to the benchmark results.
     *
     * @param helper A game test helper.
     * @param name The benchmark name.
     * @param operationFactory A factory for the operation to measure, taking an operation index.
     */
    protected static void benchmark(GameTestHelper helper, String name,
                                    Function<Fixture, IntUnaryOperator> operationFactory) {
        benchmark(helper, name, Shape.SPREAD, operationFactory);
    }

    protected static void benchmark(GameTestHelper helper, String name, Shape shape,
                                    Function<Fixture, IntUnaryOperator> operationFactory) {
        name = name + shape.benchmarkSuffix();
        if (!GameTestsPerformance.isBenchmarkingEnabled()) {
            IntegratedDynamics.clog(Level.INFO, "Performance benchmarking disabled (PERFORMANCE_BENCHMARK_ENABLED not set)");
            helper.succeed();
            return;
        }

        GameTestsPerformance.ensureResultsDirectory();

        IntUnaryOperator operation = operationFactory.apply(new Fixture(helper, shape));
        // Accumulate all operation results, so that they can not be optimized away
        long checksum = 0;
        int i = 0;
        long warmupStart = System.nanoTime();
        while (System.nanoTime() - warmupStart < WARMUP_NANOS) {
            for (int batch = 0; batch < BATCH_OPERATIONS; batch++) {
                checksum += operation.applyAsInt(i++);
            }
        }

        double[] operationTimes = new double[ROUNDS];
        for (int round = 0; round < ROUNDS; round++) {
            // Collect the garbage of earlier rounds, so that it can't be attributed to this one
            System.gc();

            int operations = 0;
            long elapsed;
            long start = System.nanoTime();
            do {
                for (int batch = 0; batch < BATCH_OPERATIONS; batch++) {
                    checksum += operation.applyAsInt(i++);
                }
                operations += BATCH_OPERATIONS;
            } while ((elapsed = System.nanoTime() - start) < ROUND_NANOS);
            operationTimes[round] = ((double) elapsed / operations) / 1_000_000D;
        }
        if (checksum == Long.MIN_VALUE) {
            throw new IllegalStateException("Unreachable");
        }
        Arrays.sort(operationTimes);

        double averageOperationTime = operationTimes[ROUNDS / 2];
        IntegratedDynamics.clog(Level.INFO, String.format(Locale.ROOT, "Benchmark %s: %.6f ms/op (min: %.6f, max: %.6f)",
                name, averageOperationTime, operationTimes[0], operationTimes[ROUNDS - 1]));
        GameTestsPerformance.writeResults(Lists.newArrayList(String.format(Locale.ROOT,
                "preset=%s size=%d avgOperationTime=%.6f minOperationTime=%.6f maxOperationTime=%.6f",
                name, INSTANCES, averageOperationTime, operationTimes[0], operationTimes[ROUNDS - 1])), true);

        helper.succeed();
    }

    /**
     * How the indexed instances are spread over item types.
     *
     * An ItemStack hash that ignores data components puts every stack of the same item in one
     * bucket, so the shape decides how long the collision chains are. SPREAD is the mildest case
     * and SINGLE_ITEM the worst.
     */
    public enum Shape {
        /**
         * Spread over every registered item, with component variants to reach the target size.
         */
        SPREAD,
        /**
         * Every instance on one item, distinct only by data components.
         * This is what a storage full of enchanted books or damaged tools looks like.
         */
        SINGLE_ITEM,
        /**
         * Spread over a few item types only, distinct by data components within each.
         */
        FEW_ITEMS,
        /**
         * Spread as SPREAD, but each stack carries a large component payload,
         * so that the cost of hashing the components themselves is visible.
         */
        HEAVY_COMPONENTS,
        /**
         * Every instance is a plain stack carrying no data components at all, made distinct by its
         * item and its count. This is what a large modpack's storage mostly looks like: many unique
         * items, few component variants.
         */
        PLAIN,
        /**
         * {@link #MIXED_COMPONENT_FRACTION} of the instances carry a component, the rest are plain.
         * A more realistic modpack storage than either PLAIN or SPREAD: bulk material dominates,
         * with a tail of enchanted, damaged or named items.
         */
        MIXED;

        public String benchmarkSuffix() {
            return this == SPREAD ? "" : "_" + name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * The number of distinct item types used by {@link Shape#FEW_ITEMS}.
     */
    public static final int FEW_ITEMS_COUNT = 50;

    /**
     * One in this many instances carries a component under {@link Shape#MIXED}.
     */
    public static final int MIXED_COMPONENT_FRACTION = 10;

    /**
     * An index that is filled with a large number of instances, spread over a large number of positions.
     */
    protected static class Fixture {

        private final IngredientPositionsIndex<ItemStack, Integer> index;
        private final List<ItemStack> instances;
        private final List<PrioritizedPartPos> positions;

        public Fixture(GameTestHelper helper) {
            this(helper, Shape.SPREAD);
        }

        public Fixture(GameTestHelper helper, Shape shape) {
            this.index = new IngredientPositionsIndex<>(IngredientComponent.ITEMSTACK);
            this.instances = new ArrayList<>(INSTANCES);
            this.positions = new ArrayList<>(POSITIONS);

            for (int i = 0; i < POSITIONS; i++) {
                PartPos partPos = PartPos.of(DimPos.of(helper.getLevel(),
                        helper.absolutePos(new BlockPos(i % 10, 1 + (i / 10) % 10, 1))), Direction.values()[i % 6]);
                this.positions.add(PrioritizedPartPos.of(partPos, i % 4));
            }

            // Air has to be excluded: a stack of it is empty, and an empty stack carries no
            // components, so a fixture built on it would index nothing.
            List<Item> items = BuiltInRegistries.ITEM.stream()
                    .filter(item -> item != Items.AIR)
                    .toList();
            for (int i = 0; i < INSTANCES; i++) {
                ItemStack instance = createInstance(shape, items, i);
                this.instances.add(instance);
                this.index.addPosition(instance, positionOf(i));
            }
        }

        private static ItemStack createInstance(Shape shape, List<Item> items, int i) {
            switch (shape) {
                case SINGLE_ITEM -> {
                    ItemStack instance = new ItemStack(items.get(0));
                    instance.set(DataComponents.CUSTOM_NAME, Component.literal("Variant " + i));
                    return instance;
                }
                case FEW_ITEMS -> {
                    ItemStack instance = new ItemStack(items.get(i % FEW_ITEMS_COUNT));
                    instance.set(DataComponents.CUSTOM_NAME, Component.literal("Variant " + (i / FEW_ITEMS_COUNT)));
                    return instance;
                }
                case HEAVY_COMPONENTS -> {
                    ItemStack instance = new ItemStack(items.get(i % items.size()));
                    instance.set(DataComponents.CUSTOM_NAME, Component.literal("Variant " + (i / items.size())));
                    instance.set(DataComponents.LORE, new ItemLore(List.of(
                            Component.literal("Payload line one for entry " + i),
                            Component.literal("Payload line two for entry " + i),
                            Component.literal("Payload line three for entry " + i))));
                    List<ItemStack> contained = new ArrayList<>(4);
                    for (int c = 0; c < 4; c++) {
                        contained.add(new ItemStack(items.get((i + c) % items.size()), 1 + c));
                    }
                    instance.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(contained));
                    return instance;
                }
                case PLAIN -> {
                    // Distinct by item and count only, so that no stack carries a component patch
                    return new ItemStack(items.get(i % items.size()), 1 + i / items.size());
                }
                case MIXED -> {
                    ItemStack instance = new ItemStack(items.get(i % items.size()), 1 + i / items.size());
                    if (i % MIXED_COMPONENT_FRACTION == 0) {
                        instance.set(DataComponents.CUSTOM_NAME, Component.literal("Variant " + i));
                    }
                    return instance;
                }
                default -> {
                    ItemStack instance = new ItemStack(items.get(i % items.size()));
                    if (i >= items.size()) {
                        instance.set(DataComponents.CUSTOM_NAME, Component.literal("Variant " + (i / items.size())));
                    }
                    return instance;
                }
            }
        }

        public IngredientPositionsIndex<ItemStack, Integer> getIndex() {
            return this.index;
        }

        public ItemStack instance(int i) {
            return this.instances.get(Math.floorMod(i, INSTANCES));
        }

        public PrioritizedPartPos positionOf(int i) {
            return this.positions.get(Math.floorMod(i, INSTANCES) % POSITIONS);
        }

        public int countPositions(ItemStack instance, int matchCondition) {
            return count(this.index.getPositions(instance, matchCondition));
        }
    }

}
