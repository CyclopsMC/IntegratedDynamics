package org.cyclops.integrateddynamics.gametest;

import com.google.common.collect.Lists;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.apache.logging.log4j.Level;
import org.cyclops.cyclopscore.datastructure.Wrapper;
import org.cyclops.cyclopscore.gametest.TickBenchmark;
import org.cyclops.integrateddynamics.IntegratedDynamics;
import org.cyclops.integrateddynamics.blockentity.BlockEntityVariablestore;
import org.cyclops.integrateddynamics.Reference;
import org.cyclops.integrateddynamics.command.CommandGenerateNetwork;
import org.cyclops.integrateddynamics.core.persist.world.NetworkWorldStorage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.IntConsumer;

/**
 * Game tests for performance benchmarking of network operations.
 * These tests generate networks with different presets and measure their performance.
 * Results are written to runs/gameTestServer/logs/benchmark_results.txt for CI processing.
 * @author rubensworks
 */
@GameTestHolder(GameTestsPerformance.NAMESPACE)
@PrefixGameTestTemplate(false)
public class GameTestsPerformance {

    /**
     * The template namespace of all performance tests, so that benchmark runs can enable them without the other tests,
     * as the structures of finished tests stay in the world and keep ticking.
     */
    public static final String NAMESPACE = Reference.MOD_ID + "_performance";

    /**
     * The number of unmeasured ticks after generating a network, to let it settle and to warm up the JIT.
     * The game test server does not wait between ticks, so ticks are cheap.
     */
    public static final int WARMUP_TICKS = 1000;
    /**
     * The number of measured rounds, of which the median is reported.
     */
    public static final int ROUNDS = 5;
    /**
     * The number of ticks of each measured round.
     */
    public static final int ROUND_TICKS = 200;
    /**
     * The number of cables or parts that modification benchmarks add or remove in each round, one per tick.
     */
    public static final int MODIFICATION_COUNT = 100;
    /**
     * The number of unmeasured ticks after generating the network in each round of a modification benchmark.
     */
    public static final int MODIFICATION_SETTLE_TICKS = 100;
    /**
     * The seed of the random parts, so that all runs measure the same network.
     */
    public static final long SEED = 0;
    public static final int TIMEOUT_TICKS = WARMUP_TICKS + ROUNDS * ROUND_TICKS + 200;
    // Modification benchmarks start with an unmeasured round
    public static final int MODIFICATION_TIMEOUT_TICKS = (ROUNDS + 1) * (MODIFICATION_SETTLE_TICKS + MODIFICATION_COUNT) + 200;
    public static final int RADIUS = 10; // Max 10, as it would otherwise leak out of the template.
    public static final String TEMPLATE_EMPTY = "empty10";
    public static final BlockPos START_POS = BlockPos.ZERO.offset(1, 1, 1);
    // Large enough for the cost per cable to exceed the noise of the server tick time.
    public static final int LARGE_SIZE = 32;
    // Placed above the template, as it does not fit inside of it.
    public static final BlockPos LARGE_START_POS = BlockPos.ZERO.offset(1, 20, 1);

    private static final String RESULTS_FILE = "logs/benchmark_results.txt";

    /**
     * Check if performance benchmarking is enabled via environment variable.
     *
     * @return true if PERFORMANCE_BENCHMARK_ENABLED environment variable is set to "true"
     */
    static boolean isBenchmarkingEnabled() {
        // Check environment variable first
        String envVar = System.getenv("PERFORMANCE_BENCHMARK_ENABLED");
        if (envVar != null && "true".equalsIgnoreCase(envVar)) {
            return true;
        }

        // Check system property as fallback
        String sysProp = System.getProperty("PERFORMANCE_BENCHMARK_ENABLED");
        return sysProp != null && "true".equalsIgnoreCase(sysProp);
    }

    static {
        if (isBenchmarkingEnabled()) {
            // Initialize empty file
            writeResults(new ArrayList<>(), false);
        }
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = TIMEOUT_TICKS, batch = "performance_empty")
    public void testPerformanceEmptyNetwork(GameTestHelper helper) {
        benchmarkSteadyState(helper, "empty", RADIUS, () -> CommandGenerateNetwork.NetworkGenerationHelper.generateEmptyNetwork(helper.getLevel(), helper.absolutePos(START_POS), RADIUS), () -> clearNetwork(helper));
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = TIMEOUT_TICKS, batch = "performance_empty_large")
    public void testPerformanceEmptyNetworkLarge(GameTestHelper helper) {
        BlockPos startPos = helper.absolutePos(LARGE_START_POS);
        BlockPos endPos = startPos.offset(LARGE_SIZE - 1, LARGE_SIZE - 1, LARGE_SIZE - 1);
        benchmarkSteadyState(helper, "empty", LARGE_SIZE, () -> {
            setChunksForced(helper, startPos, endPos, true);
            CommandGenerateNetwork.NetworkGenerationHelper.generateEmptyNetwork(helper.getLevel(), startPos, LARGE_SIZE);
        }, () -> {
            CommandGenerateNetwork.NetworkGenerationHelper.clearCables(helper.getLevel(), startPos, endPos);
            setChunksForced(helper, startPos, endPos, false);
        });
    }

    /**
     * Measure without any network, as baseline for the other benchmarks.
     */
    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = TIMEOUT_TICKS, batch = "performance_control")
    public void testPerformanceControl(GameTestHelper helper) {
        benchmarkSteadyState(helper, "control", 0, () -> {}, () -> {});
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = TIMEOUT_TICKS, batch = "performance_idle")
    public void testPerformanceIdleNetwork(GameTestHelper helper) {
        benchmarkSteadyState(helper, "idle", RADIUS, () -> CommandGenerateNetwork.NetworkGenerationHelper.generateIdleNetwork(helper.getLevel(), helper.absolutePos(START_POS), RADIUS, new Random(SEED)), () -> clearNetwork(helper));
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = TIMEOUT_TICKS, batch = "performance_redstoneioclock")
    public void testPerformanceRedstoneNetwork(GameTestHelper helper) {
        benchmarkSteadyState(helper, "redstoneioclock", RADIUS, () -> CommandGenerateNetwork.NetworkGenerationHelper.generateRedstoneNetwork(helper.getLevel(), helper.absolutePos(START_POS), RADIUS), () -> clearNetwork(helper));
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = TIMEOUT_TICKS, batch = "performance_redstoneioclockvariables")
    public void testPerformanceRedstoneNetworkVariables(GameTestHelper helper) {
        benchmarkSteadyState(helper, "redstoneioclock_choice", RADIUS, () -> CommandGenerateNetwork.NetworkGenerationHelper.generateRedstoneNetworkVariables(helper.getLevel(), helper.absolutePos(START_POS), RADIUS), () -> {
            clearNetwork(helper);
            clearVariableStores(helper);
        });
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = MODIFICATION_TIMEOUT_TICKS, batch = "performance_empty_append")
    public void testPerformanceEmptyNetworkAppend(GameTestHelper helper) {
        benchmarkModification(helper, "empty_append",
                () -> CommandGenerateNetwork.NetworkGenerationHelper.generateEmptyNetwork(helper.getLevel(), helper.absolutePos(START_POS), RADIUS),
                index -> CommandGenerateNetwork.NetworkGenerationHelper.placeCable(helper.getLevel(), getAppendedCablePos(helper, index)));
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = MODIFICATION_TIMEOUT_TICKS, batch = "performance_redstoneioclock_append")
    public void testPerformanceIdleNetworkAppend(GameTestHelper helper) {
        benchmarkModification(helper, "redstoneioclock_append",
                () -> CommandGenerateNetwork.NetworkGenerationHelper.generateRedstoneNetwork(helper.getLevel(), helper.absolutePos(START_POS), RADIUS),
                index -> CommandGenerateNetwork.NetworkGenerationHelper.placeCable(helper.getLevel(), getAppendedCablePos(helper, index)));
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = MODIFICATION_TIMEOUT_TICKS, batch = "performance_empty_remove")
    public void testPerformanceEmptyNetworkRemove(GameTestHelper helper) {
        benchmarkModification(helper, "empty_remove",
                () -> CommandGenerateNetwork.NetworkGenerationHelper.generateEmptyNetwork(helper.getLevel(), helper.absolutePos(START_POS), RADIUS),
                index -> helper.destroyBlock(getModifiedCablePos(index)));
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = MODIFICATION_TIMEOUT_TICKS, batch = "performance_redstoneioclock_remove")
    public void testPerformanceRedstoneNetworkRemove(GameTestHelper helper) {
        benchmarkModification(helper, "redstoneioclock_remove",
                () -> CommandGenerateNetwork.NetworkGenerationHelper.generateRedstoneNetwork(helper.getLevel(), helper.absolutePos(START_POS), RADIUS),
                index -> helper.destroyBlock(getModifiedCablePos(index)));
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = MODIFICATION_TIMEOUT_TICKS, batch = "performance_empty_appendparts")
    public void testPerformanceEmptyNetworkAppendParts(GameTestHelper helper) {
        Wrapper<Random> random = new Wrapper<>();
        benchmarkModification(helper, "empty_appendparts", () -> {
            CommandGenerateNetwork.NetworkGenerationHelper.generateEmptyNetwork(helper.getLevel(), helper.absolutePos(START_POS), RADIUS);
            random.set(new Random(SEED));
        }, index -> CommandGenerateNetwork.NetworkGenerationHelper.addPartToNorthFace(helper.getLevel(), helper.absolutePos(getModifiedCablePos(index)), random.get()));
    }

    @GameTest(template = TEMPLATE_EMPTY, timeoutTicks = MODIFICATION_TIMEOUT_TICKS, batch = "performance_redstoneioclock_appendparts")
    public void testPerformanceRedstoneNetworkAppendParts(GameTestHelper helper) {
        Wrapper<Random> random = new Wrapper<>();
        benchmarkModification(helper, "redstoneioclock_appendparts", () -> {
            CommandGenerateNetwork.NetworkGenerationHelper.generateRedstoneNetwork(helper.getLevel(), helper.absolutePos(START_POS), RADIUS);
            random.set(new Random(SEED));
        }, index -> CommandGenerateNetwork.NetworkGenerationHelper.addPartToNorthFace(helper.getLevel(), helper.absolutePos(getModifiedCablePos(index)), random.get()));
    }

    /**
     * Measure a network that does not change, over several rounds after a warmup.
     * @param helper The game test helper.
     * @param preset The benchmark preset.
     * @param size The benchmark size.
     * @param setup Generates the network.
     * @param cleanup Removes the network.
     */
    public static void benchmarkSteadyState(GameTestHelper helper, String preset, int size, Runnable setup, Runnable cleanup) {
        if (!isBenchmarkingEnabled()) {
            IntegratedDynamics.clog(Level.INFO, "Performance benchmarking disabled (PERFORMANCE_BENCHMARK_ENABLED not set)");
            helper.succeed();
            return;
        }

        logExistingNetworks(preset);
        setup.run();
        List<TickBenchmark.Phase> phases = Lists.newArrayList(TickBenchmark.Phase.unmeasured(WARMUP_TICKS));
        for (int round = 0; round < ROUNDS; round++) {
            phases.add(TickBenchmark.Phase.measured(ROUND_TICKS));
        }
        succeedWhenDone(helper, TickBenchmark.start(phases), preset, size, cleanup);
    }

    /**
     * Measure the ticks in which a network is modified, by adding or removing a cable or part in each tick.
     * Each round starts from a newly generated network, of which the first round is not measured.
     * @param helper The game test helper.
     * @param preset The benchmark preset.
     * @param setup Generates the network.
     * @param modification Modifies the network, taking the index of the modification within the round.
     */
    public static void benchmarkModification(GameTestHelper helper, String preset, Runnable setup, IntConsumer modification) {
        if (!isBenchmarkingEnabled()) {
            IntegratedDynamics.clog(Level.INFO, "Performance benchmarking disabled (PERFORMANCE_BENCHMARK_ENABLED not set)");
            helper.succeed();
            return;
        }

        logExistingNetworks(preset);
        List<TickBenchmark.Phase> phases = Lists.newArrayList();
        for (int round = 0; round <= ROUNDS; round++) {
            phases.add(new TickBenchmark.Phase(MODIFICATION_SETTLE_TICKS, false, setup, tick -> {}, () -> {}));
            phases.add(new TickBenchmark.Phase(MODIFICATION_COUNT, round > 0, () -> {}, modification, () -> clearNetwork(helper)));
        }
        succeedWhenDone(helper, TickBenchmark.start(phases), preset, RADIUS, () -> {});
    }

    private static void succeedWhenDone(GameTestHelper helper, TickBenchmark benchmark, String preset, int size, Runnable cleanup) {
        helper.succeedWhen(() -> {
            if (!benchmark.isDone()) {
                throw new GameTestAssertException("Benchmark did not complete in time: " + preset);
            }

            ensureResultsDirectory();
            writeResults(List.of(benchmark.formatResults(preset, size)), true);
            cleanup.run();
        });
    }

    // Networks of other tests would be measured as well
    private static void logExistingNetworks(String preset) {
        int networks = NetworkWorldStorage.getInstance(IntegratedDynamics._instance).getNetworks().size();
        IntegratedDynamics.clog(networks > 0 ? Level.WARN : Level.INFO, String.format("Benchmark %s starts next to %s existing networks", preset, networks));
    }

    private static void clearNetwork(GameTestHelper helper) {
        CommandGenerateNetwork.NetworkGenerationHelper.clearCables(helper.getLevel(), helper.absolutePos(START_POS), RADIUS);
        clearAppendedCables(helper);
        // Parts drop their variables, which would otherwise accumulate and tick in later rounds
        helper.killAllEntitiesOfClass(ItemEntity.class);
    }

    // The stores are stacked outside of the cube, so clearing the cables would leave them as a network
    private static void clearVariableStores(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(START_POS.offset(0, 0, RADIUS));
        while (helper.getLevel().getBlockEntity(pos) instanceof BlockEntityVariablestore variableStore) {
            variableStore.getInventory().clearContent();
            helper.getLevel().destroyBlock(pos, false);
            pos = pos.above();
        }
    }

    private static void setChunksForced(GameTestHelper helper, BlockPos from, BlockPos to, boolean forced) {
        for (int x = from.getX() >> 4; x <= to.getX() >> 4; x++) {
            for (int z = from.getZ() >> 4; z <= to.getZ() >> 4; z++) {
                helper.getLevel().setChunkForced(x, z, forced);
            }
        }
    }

    static void ensureResultsDirectory() {
        try {
            Files.createDirectories(Paths.get("logs"));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    static synchronized void writeResults(List<String> results, boolean append) {
        try {
            String content = String.join("\n", results);
            if (append && Files.exists(Paths.get(RESULTS_FILE))) {
                String existingString = Files.readString(Paths.get(RESULTS_FILE));
                content = (existingString.isEmpty() ? content : existingString + content) + "\n";
            }
            Files.write(Paths.get(RESULTS_FILE), content.getBytes());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * The position of the cable that append benchmarks add to the network at the given index.
     * Note that these are placed outside of the generated network cube.
     */
    private static BlockPos getAppendedCablePos(GameTestHelper helper, int index) {
        return helper.absolutePos(START_POS).offset(0, index, - 1);
    }

    /**
     * The relative position of the cable on the north face of the generated network cube
     * that remove benchmarks remove, and to which part append benchmarks add a part, at the given index.
     */
    private static BlockPos getModifiedCablePos(int index) {
        return START_POS.offset(index / RADIUS, index % RADIUS, 0);
    }

    /**
     * Remove the cables that append benchmarks appended to the network.
     *
     * These are placed outside of the generated network cube,
     * so they are not covered by the regular cleanup of that cube.
     * Leaving them behind would keep their network alive for the remainder of the server run,
     * which distorts the measurements of all tests that run afterwards,
     * and would persist into subsequent runs that reuse the same world.
     */
    private static void clearAppendedCables(GameTestHelper helper) {
        CommandGenerateNetwork.NetworkGenerationHelper.clearCables(helper.getLevel(),
                getAppendedCablePos(helper, 0), getAppendedCablePos(helper, MODIFICATION_COUNT - 1));
    }
}
