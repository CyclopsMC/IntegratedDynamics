# Performance Benchmarking Setup

This document describes the performance benchmarking infrastructure for Integrated Dynamics, which measures the continuous performance of network operations.
Performance results are tracked in https://github.com/CyclopsMC/cyclops-performance-results

## Overview

The performance benchmarking system consists of three main components:

1. **GitHub Workflow** (`.github/workflows/performance.yml`)
   - On pushes to `master*` and `feature*` branches, runs the benchmarks and uses `benchmark-action/github-action-benchmark` to track performance evolution
   - On pull requests, compares the benchmarks of the pull request against its base commit (see [Pull Request Comparison](#pull-request-comparison))

2. **Game Tests** (`src/main/java/org/cyclops/integrateddynamics/gametest/GameTestsPerformance.java`)
   - Generates networks with different presets for benchmarking
   - Measures performance metrics for each preset
   - Writes results to `run/logs/benchmark_results.txt`

   **Ingredient Index Game Tests** (`src/main/java/org/cyclops/integrateddynamics/gametest/GameTestsPerformanceIngredientIndex.java`)
   - Measures the ingredient positions index operations that storage networks perform on every insertion and extraction
   - These are not covered by the network presets above, as those don't contain any storage positions
   - Writes results to the same `benchmark_results.txt` file

3. **Network Generation Command** (`src/main/java/org/cyclops/integrateddynamics/command/CommandGenerateNetwork.java`)
   - Provides `/integrateddynamics generatenetwork` command for manual testing
   - Supports different network presets: `empty`, `idle`, `redstoneioclock`, `redstoneioclockvariables`, `displaypanels`, `clear`
   - Can be used in both single-player and multiplayer environments

## Network Presets

### Empty Network
- **Preset**: `empty`
- **Description**: A cube of logic cables with no parts attached
- **Benchmark**: Measures baseline performance with cable networks only
- **Sizes tested**: 10×10×10

### Large Empty Network
- **Preset**: `empty`
- **Description**: A large cube of logic cables with no parts attached, placed above the test template as it does not fit inside of it
- **Benchmark**: Measures the overhead per cable, which is too small to exceed the noise of the server tick time at smaller sizes
- **Sizes tested**: 32×32×32

### Control
- **Preset**: `control`
- **Description**: No network at all
- **Benchmark**: Measures the server tick time without any network, as baseline for the other benchmarks
- **Sizes tested**: 0

### Idle Network
- **Preset**: `idle`
- **Description**: A cube of logic cables with random parts on all outer surfaces
- **Benchmark**: Measures performance with active network elements (parts)
- **Sizes tested**: 10×10×10

### Redstone IO Clock Network
- **Preset**: `redstoneioclock`
- **Description**: A cube of logic cables with redstone readers on the east side connected to redstone writers on the west side, creating a clock signal
- **Benchmark**: Measures performance with active parts
- **Sizes tested**: 10×10×10

### Redstone IO Clock with Variables Network
- **Preset**: `redstoneioclockvariables`
- **Description**: A cube of logic cables with redstone readers on the east side connected to redstone writers on the west side, creating a clock signal with variables in between.
- **Benchmark**: Measures performance with active parts and operator variables
- **Sizes tested**: 10×10×10

### Display Panels Network
- **Preset**: `displaypanels`
- **Description**: A square wall of logic cables with display panels facing north, each showing a different integer value
- **Benchmark**: Used by the client benchmark to measure the rendering of part overlays
- **Sizes tested**: 12×12

## Performance Metrics

The network benchmarks measure the following metrics per server tick:

- **NETWORK LOAD** (`avgPostTickTime`, ms): The time of the post-tick event at the end of each server tick, in which Integrated Dynamics ticks all networks.
- **SERVER LOAD** (`avgServerTickTime`, ms): The time of the entire server tick, including the network ticking, and the cables or parts that the modification benchmarks add or remove.
- **SERVER ALLOCATION** (`avgServerAllocation`, bytes): The memory that the server thread allocates during a server tick.
  This does not depend on the speed of the machine, so it is the most stable metric across runs.
- **Network Size**: The dimensions of the generated network cube

Next to these, the ingredient index benchmarks measure:

- **INDEX LOAD** (`avgOperationTime`, ms): The time a single ingredient positions index operation takes.
- **Index Size**: The number of distinct instances that is indexed

The following index operations are benchmarked:

| Benchmark | Description |
|-----------|-------------|
| `index_lookup_exact` | Look up the positions of an exact instance, as done when a specific instance is extracted |
| `index_lookup_item` | Look up the positions of an instance while ignoring data components |
| `index_lookup_nonempty_first` | Look up the first non-empty position, as done during quantity-based extractions |
| `index_lookup_nonempty_all` | Iterate over all non-empty positions |
| `index_modification` | Remove and re-add a position, as done when the contents of a storage position change |

## Methodology

The benchmarks are designed so that two runs of the same commit report nearly the same values:

- **Rounds**: Each benchmark is measured in 5 rounds. The reported value is the median of the rounds,
  and the results also contain the fastest and slowest round (`min...` and `max...`), which the pull request comparison uses.
- **Warmup**: Network benchmarks tick 1000 times before measuring, so that the network settles and the JIT has compiled the code.
  Modification benchmarks perform an unmeasured round first. Index benchmarks run their operation for 200 ms before measuring.
- **Duration**: Network benchmarks measure 200 ticks per round. As the game test server does not wait between ticks, this is fast.
  Index benchmarks measure for 200 ms per round, whatever the cost of the operation.
- **Determinism**: Networks with random parts use a fixed seed, so that all runs measure the same network.
- **Isolation**: The structures of finished game tests stay in the world, and their networks keep ticking.
  Therefore, benchmark runs only register the performance tests (`IntegratedDynamics#getGameTestClasses`),
  and not the tests of Cyclops Core (see `build.gradle`).
  Each network benchmark has its own test environment, so that it runs in its own batch.
  Each benchmark removes everything it created, including dropped items, which would otherwise tick in later rounds,
  and logs a warning if networks of earlier tests still exist when it starts.
- **No coverage**: The JaCoCo agent is not attached to benchmark runs, as its instrumentation slows down the measured code.

Even so, separate runs of the same commit can differ more than the rounds within a run, for example when the JIT compiles some code differently.
Results of different machines differ even more, so only compare results that were measured on the same machine in the same job.

## Game Test Execution

The game tests are automatically executed as part of the GitHub workflow:

```bash
PERFORMANCE_BENCHMARK_ENABLED=true ./gradlew runGameTestServer
```

This command:
1. Starts a game test server
2. Runs only the performance game tests (`GameTestsPerformance` and `GameTestsPerformanceIngredientIndex`)
3. Generates networks of different sizes with different presets
4. Measures performance metrics
5. Writes results to `run/logs/benchmark_results.txt`

Without `PERFORMANCE_BENCHMARK_ENABLED=true`, the performance tests run together with all other game tests, and succeed without measuring anything.

To compare two local runs, convert both results files to JSON, and render a comparison:
```bash
python3 .github/benchmark_results.py parse base.txt base.json
python3 .github/benchmark_results.py parse head.txt head.json
python3 .github/benchmark_results.py compare --suite server base.json head.json --head-sha head --base-sha base --run-url local
```

Similarly, if you want to run the fuzzing tests, you can use:
```bash
FUZZING_ITERATIONS=10 ./gradlew runGameTestServer
```

## Result Format

Results are written in the following format:
```
preset=idle size=10 avgPostTickTime=0.710203 minPostTickTime=0.698725 maxPostTickTime=0.736874 avgServerTickTime=0.961585 minServerTickTime=0.946083 maxServerTickTime=1.006337 avgServerAllocation=501195 minServerAllocation=501194 maxServerAllocation=501227
preset=index_lookup_exact size=5000 avgOperationTime=0.000399 minOperationTime=0.000392 maxOperationTime=0.000429
```

Results are then converted by `.github/benchmark_results.py` (called by `.github/parse_benchmark_results.sh`) to JSON format for the benchmark action.
Each metric of a preset becomes a separate entry:
```json
[
  {
    "name": "NETWORK LOAD: idle_size_10",
    "unit": "tick time (ms)",
    "value": 0.710203,
    "min": 0.698725,
    "max": 0.736874
  },
  {
    "name": "INDEX LOAD: index_lookup_exact_size_5000",
    "unit": "operation time (ms)",
    "value": 0.000399,
    "min": 0.000392,
    "max": 0.000429
  }
]
```

## Benchmark Tracking

The `benchmark-action/github-action-benchmark` GitHub action automatically:
- Stores benchmark results in GitHub Pages branch (`gh-pages`)
- Generates historical performance charts
- Alerts when performance degrades beyond 150% of baseline

## Manual Testing

To manually test network performance in a Minecraft world:

1. **Generate an empty network**:
   ```
   /integrateddynamics generatenetwork empty 50
   ```

2. **Generate an idle network**:
   ```
   /integrateddynamics generatenetwork idle 50
   ```

3. **Measure network performance**:
   ```
   /integrateddynamics networkdiagnostics measure 10
   ```

4. **Clear generated networks**:
   ```
   /integrateddynamics generatenetwork clear 100
   ```

## Client Benchmark

Next to the server-side benchmarks above, the `Client Benchmark` job in `.github/workflows/performance.yml`
measures client-side rendering performance, to detect FPS regressions.

The script `.github/client_benchmark.sh` uses [clientdevbridge](https://github.com/CyclopsMC/clientdevbridge-cli)
to launch a headless dev client, generates fixed scenes with the `/integrateddynamics generatenetwork` command,
and measures each scene for 10 seconds with the vanilla client profiler (the same as F3+L).
The scenes are:

- `control`: an empty view, as baseline
- `cables`: a 16×16×16 cube of logic cables without parts
- `displaypanels`: a 12×12 wall of display panels showing values

For each scene, the following metrics are reported as the average time per frame:

- **CLIENT FRAME**: the total time spent in rendering a frame.
  As CI machines have no GPU, rendering happens in software (llvmpipe), so this mostly depends on the rasterization of chunk geometry.
- **CLIENT BLOCK ENTITIES**: the time spent in rendering block entities, such as the cable and part overlay renderers.
  This is the most relevant metric for rendering regressions within the mod.

Screenshots of each scene are uploaded as a workflow artifact, to check what was measured.

The client benchmark can also be executed locally, where `clientdevbridge` is installed:
```bash
CDB=clientdevbridge bash .github/client_benchmark.sh
```

## Pull Request Comparison

On every pull request, the `Benchmark Comparison` and `Client Benchmark Comparison` jobs of `.github/workflows/performance.yml`
check out both the merge commit of the pull request and its first parent, the base branch commit it was merged onto,
and run the benchmarks of both on the same runner.
Results of different runners can not be compared, as their speed differs too much.
The benchmarks of base and head run alternately, three times each (`BENCHMARK_RUNS`),
and the comparison uses the median of their runs.
Their results are never stored.

The `Performance Comparison` job then renders a comparison with `.github/benchmark_results.py compare`,
which is shown in the summary of the workflow run.
The `Performance Comment` workflow (`.github/workflows/performance-comment.yml`) posts it as a comment on the pull request,
and updates that comment on later pushes.
It is a separate workflow, as workflows of pull requests from forks can not comment.
GitHub only runs `workflow_run` workflows from the default branch,
so comments are only posted once that workflow exists on the default branch.

A difference is only listed as slower or faster when it exceeds both a factor and an absolute difference of its metric (see `THRESHOLDS` in `.github/benchmark_results.py`),
and when no round of any run of base overlaps with a round of any run of head.
As the client benchmarks measure a single round per run, their runs must not overlap.
All other differences are noise, which is shown in the full table.
The comparison warns when a pull request changes the benchmarks themselves, as base and head then measure different things.
It then lists differences as higher or lower instead of slower or faster, since they do not show whether performance changed.
The ticks are timed by `TickBenchmark` of CyclopsCore, so a change to it arrives with a new CyclopsCore version, which the comparison does not warn about.

### Calibrating the thresholds

The thresholds must exceed the differences between two runs of the same commit on the same runner.
These can be measured by running the `Performance` workflow manually (`workflow_dispatch`) without a `base` input,
which compares a commit against itself.
Run this several times (manual runs do not cancel each other), and set each threshold above the largest differences of its metric.
The initial thresholds of the game test benchmarks were chosen from 8 runs of the same commit on a single machine,
and the client thresholds are estimates.
A first comparison of a commit against itself on a GitHub runner flagged nothing.
The client benchmarks of four comparisons on GitHub runners, which all rendered the same code on both sides,
showed that `CLIENT BLOCK ENTITIES: cables_size_16` differs up to 1.9x between launches on the same runner,
so it has its own threshold of 1.5x.
Two manual runs with 4 runs of base and head each showed that with 2 runs,
31% and 5% of the comparisons of a commit against itself would list a change,
for example in `INDEX LOAD: index_lookup_item_single_item_size_5000`, which settles at a different speed in each run.
With 3 runs, such series are only listed when all runs of base and all runs of head differ, which happens far less often.
The `base` input can also be set to another commit, branch or tag, to compare against it without a pull request.

## Integration with CI/CD

The performance workflow runs on:
- Pushes to `master*` and `feature*` branches, whose results are tracked over time
- Pull requests, which are compared against their base commit
- Manual runs, which compare a commit against another commit or against itself

Performance degradation is tracked across commits and branches, helping to identify performance regressions early in the development cycle.

## Adding New Benchmarks

To add new network presets or benchmarks:

1. Add a new preset enum value in `CommandGenerateNetwork.NetworkPreset`
2. Add corresponding generation method in `CommandGenerateNetworkExecutor`
3. Add a new `@GameTest` method in `GameTestsPerformance`
4. The workflow will automatically execute and track the new benchmark

To add new ingredient index benchmarks, add a new `@GameTest` method in `GameTestsPerformanceIngredientIndex`.

