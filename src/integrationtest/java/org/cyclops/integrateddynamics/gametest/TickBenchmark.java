package org.cyclops.integrateddynamics.gametest;

import com.google.common.collect.Lists;
import com.sun.management.ThreadMXBean;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;
import java.util.function.ToDoubleFunction;

/**
 * Runs a benchmark as a sequence of phases that each last a fixed number of server ticks,
 * and measures the ticks of the measured phases, of which each forms a round.
 *
 * Ticks are timed by tick event listeners of the highest and lowest priority,
 * as the tick times that Minecraft records exclude the post-tick event, in which networks are ticked.
 * Within the game test server, Integrated Dynamics is the only listener of the post-tick event,
 * so its duration is the network tick time.
 *
 * @author rubensworks
 */
public class TickBenchmark {

    private static final ThreadMXBean THREAD_MX_BEAN = (ThreadMXBean) ManagementFactory.getThreadMXBean();

    private static TickBenchmark active;
    private static boolean listening;

    private final List<Phase> phases;
    private final List<Round> rounds = Lists.newArrayList();
    private int phaseIndex = 0;
    private int phaseTick = 0;
    private boolean inTick = false;
    private long tickStart;
    private long postTickStart;
    private long allocationStart;
    private long serverNanos;
    private long networkNanos;
    private long allocatedBytes;

    private TickBenchmark(List<Phase> phases) {
        this.phases = phases;
    }

    /**
     * Start a benchmark from the next server tick onwards.
     * A benchmark that is still active, such as one of a failed test, is abandoned.
     * @param phases The phases to run.
     * @return The started benchmark.
     */
    public static TickBenchmark start(List<Phase> phases) {
        if (!listening) {
            NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ServerTickEvent.Pre.class, event -> {
                if (active != null) {
                    active.onTickStart();
                }
            });
            NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ServerTickEvent.Post.class, event -> {
                if (active != null) {
                    active.onPostTickStart();
                }
            });
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ServerTickEvent.Post.class, event -> {
                if (active != null) {
                    active.onTickEnd();
                }
            });
            listening = true;
        }
        active = new TickBenchmark(phases);
        return active;
    }

    private void onTickStart() {
        Phase phase = this.phases.get(this.phaseIndex);
        if (this.phaseTick == 0) {
            phase.onStart().run();
        }
        this.inTick = true;
        this.allocationStart = THREAD_MX_BEAN.getCurrentThreadAllocatedBytes();
        this.tickStart = System.nanoTime();
        phase.onTick().accept(this.phaseTick);
    }

    private void onPostTickStart() {
        this.postTickStart = System.nanoTime();
    }

    private void onTickEnd() {
        long tickEnd = System.nanoTime();
        long allocationEnd = THREAD_MX_BEAN.getCurrentThreadAllocatedBytes();
        // The benchmark starts within a tick, of which the remainder is skipped
        if (!this.inTick) {
            return;
        }
        this.inTick = false;

        Phase phase = this.phases.get(this.phaseIndex);
        if (phase.measured()) {
            this.serverNanos += tickEnd - this.tickStart;
            this.networkNanos += tickEnd - this.postTickStart;
            this.allocatedBytes += allocationEnd - this.allocationStart;
        }
        if (++this.phaseTick == phase.ticks()) {
            if (phase.measured()) {
                this.rounds.add(new Round(
                        (double) this.serverNanos / phase.ticks() / 1_000_000D,
                        (double) this.networkNanos / phase.ticks() / 1_000_000D,
                        (double) this.allocatedBytes / phase.ticks()));
                this.serverNanos = 0;
                this.networkNanos = 0;
                this.allocatedBytes = 0;
            }
            phase.onEnd().run();
            this.phaseTick = 0;
            if (++this.phaseIndex == this.phases.size()) {
                active = null;
            }
        }
    }

    public boolean isDone() {
        return this.phaseIndex == this.phases.size();
    }

    /**
     * @param preset The benchmark preset.
     * @param size The benchmark size.
     * @return A results line with the median, minimum and maximum of each metric over all rounds.
     */
    public String formatResults(String preset, int size) {
        return String.format(Locale.ROOT, "preset=%s size=%d %s %s %s", preset, size,
                formatMetric("NetworkTickTime", Round::networkTickTime, "%.6f"),
                formatMetric("ServerTickTime", Round::serverTickTime, "%.6f"),
                formatMetric("ServerAllocation", Round::allocatedBytes, "%.0f"));
    }

    private String formatMetric(String name, ToDoubleFunction<Round> metric, String format) {
        double[] values = this.rounds.stream().mapToDouble(metric).toArray();
        Arrays.sort(values);
        return String.format(Locale.ROOT, "avg%s=" + format + " min%s=" + format + " max%s=" + format,
                name, values[values.length / 2], name, values[0], name, values[values.length - 1]);
    }

    /**
     * A part of a benchmark.
     * @param ticks The number of ticks that it lasts.
     * @param measured If its ticks are measured.
     * @param onStart Called before the first tick, outside of the measurement.
     * @param onTick Called at the start of each tick with its index within the phase.
     * @param onEnd Called after the last tick, outside of the measurement.
     */
    public record Phase(int ticks, boolean measured, Runnable onStart, IntConsumer onTick, Runnable onEnd) {
        public static Phase unmeasured(int ticks) {
            return new Phase(ticks, false, () -> {}, tick -> {}, () -> {});
        }

        public static Phase measured(int ticks) {
            return new Phase(ticks, true, () -> {}, tick -> {}, () -> {});
        }
    }

    /**
     * The measurements of a round.
     * @param serverTickTime The average duration of a server tick in milliseconds.
     * @param networkTickTime The average duration of the post-tick event of a server tick in milliseconds.
     * @param allocatedBytes The average number of bytes that the server thread allocated per tick.
     */
    public record Round(double serverTickTime, double networkTickTime, double allocatedBytes) {
    }

}
