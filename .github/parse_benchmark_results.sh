#!/bin/bash
# Parse benchmark results from game tests and convert to JSON format
# for use with benchmark-action/github-action-benchmark

set -e

BENCH_FILE="benchmark_results.json"
RESULTS_FILE="runs/gameTestServer/logs/benchmark_results.txt"

python3 "$(dirname "$0")/benchmark_results.py" parse "$RESULTS_FILE" "$BENCH_FILE"
cat "$BENCH_FILE"
