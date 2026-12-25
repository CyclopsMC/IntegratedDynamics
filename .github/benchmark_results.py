#!/usr/bin/env python3
"""
Converts and compares performance benchmark results.

  benchmark_results.py parse <results txt> <output json>
      Convert the results that the performance game tests write
      into the JSON format of benchmark-action/github-action-benchmark (customSmallerIsBetter).

  benchmark_results.py compare --suite <label> <base json glob> <head json glob> [--suite ...] [options]
      Render a markdown comparison of two sets of results in that JSON format, as posted on pull requests.
      Each glob can match the results of several runs of the same commit.
"""

import argparse
import glob
import json
import math
import os
import sys

MARKER = '<!-- performance-comparison -->'

# Metrics in the results file: (field suffix, metric name prefix, unit)
METRICS = [
    ('PostTickTime', 'NETWORK LOAD', 'tick time (ms)'),
    # The former name of PostTickTime, for comparisons against older base commits
    ('NetworkTickTime', 'NETWORK LOAD', 'tick time (ms)'),
    ('OperationTime', 'INDEX LOAD', 'operation time (ms)'),
    ('ServerTickTime', 'SERVER LOAD', 'tick time (ms)'),
    ('ServerAllocation', 'SERVER ALLOCATION', 'allocation per tick (bytes)'),
]

# Per metric prefix, or per full benchmark name to override its prefix:
# the factor and the absolute difference that a change must both exceed to be listed.
# These must exceed the differences between two runs of the same commit on the same runner,
# which can be measured by running the Performance workflow manually, see PERFORMANCE_BENCHMARKING.md.
THRESHOLDS = {
    'NETWORK LOAD': (1.2, 0.005),
    'SERVER LOAD': (1.2, 0.05),
    'SERVER ALLOCATION': (1.15, 50000),
    'INDEX LOAD': (1.25, 0.0001),
    'CLIENT FRAME': (1.25, 1.0),
    'CLIENT BLOCK ENTITIES': (1.25, 0.1),
    # Differs up to 1.9x between launches of the same commit on the same runner
    'CLIENT BLOCK ENTITIES: cables_size_16': (1.5, 0.1),
}
DEFAULT_THRESHOLD = (1.25, 0.0)


def parse(results_file, output_file):
    entries = []
    with open(results_file) as file:
        for line in file:
            fields = dict(field.split('=', 1) for field in line.split() if '=' in field)
            if 'preset' not in fields or 'size' not in fields:
                continue
            for suffix, prefix, unit in METRICS:
                if 'avg' + suffix not in fields:
                    continue
                entry = {
                    'name': '%s: %s_size_%s' % (prefix, fields['preset'], fields['size']),
                    'unit': unit,
                    'value': float(fields['avg' + suffix]),
                }
                # Ignored by github-action-benchmark, but used for comparisons
                if 'min' + suffix in fields and 'max' + suffix in fields:
                    entry['min'] = float(fields['min' + suffix])
                    entry['max'] = float(fields['max' + suffix])
                entries.append(entry)
    with open(output_file, 'w') as file:
        json.dump(entries, file, indent=2)
        file.write('\n')
    print('Parsed %d benchmark results into %s' % (len(entries), output_file))


def load_file(path):
    try:
        with open(path) as file:
            return json.load(file)
    except ValueError:
        # A benchmark that failed halfway leaves incomplete JSON behind
        return None


def load(pattern):
    """
    Load the results of all runs that match the given glob, and combine them per benchmark,
    into the median of their values, and the range of all their rounds,
    or of their values if they have no rounds.
    Return None if no run produced results, otherwise the results and the number of runs.
    """
    runs = [run for run in (load_file(path) for path in sorted(glob.glob(pattern))) if run is not None]
    if not runs:
        return None
    entries = {}
    for run in runs:
        for entry in run:
            entries.setdefault(entry['name'], []).append(entry)
    combined = {}
    for name, run_entries in entries.items():
        values = sorted(entry['value'] for entry in run_entries)
        middle = len(values) // 2
        entry = {
            'name': name,
            'unit': run_entries[0]['unit'],
            'value': values[middle] if len(values) % 2 else (values[middle - 1] + values[middle]) / 2,
        }
        if all('min' in run_entry and 'max' in run_entry for run_entry in run_entries):
            entry['min'] = min(run_entry['min'] for run_entry in run_entries)
            entry['max'] = max(run_entry['max'] for run_entry in run_entries)
        elif len(values) > 1:
            entry['min'] = values[0]
            entry['max'] = values[-1]
        combined[name] = entry
    return combined, len(runs)


def threshold(name):
    return THRESHOLDS.get(name, THRESHOLDS.get(name.split(':', 1)[0], DEFAULT_THRESHOLD))


def change(base, head):
    """
    Return 'slower', 'faster', or None if the difference does not exceed the noise.
    """
    factor, min_difference = threshold(head['name'])
    b, h = base['value'], head['value']
    if h == b or abs(h - b) < min_difference:
        return None
    if min(b, h) > 0 and max(b, h) / min(b, h) < factor:
        return None
    # Overlapping rounds can not be told apart
    if all(key in entry for entry in (base, head) for key in ('min', 'max')):
        if head['min'] <= base['max'] and base['min'] <= head['max']:
            return None
    return 'slower' if h > b else 'faster'


def plural(count, noun):
    return '%d %s%s' % (count, noun, '' if count == 1 else 's')


def format_number(value):
    if value == 0:
        return '0'
    if abs(value) >= 100:
        return '%.0f' % value
    decimals = max(0, 2 - int(math.floor(math.log10(abs(value)))))
    return '%.*f' % (decimals, value)


def format_entry(entry):
    if entry is None:
        return ''
    unit = entry['unit']
    if '(' in unit:
        unit = unit[unit.index('(') + 1:unit.rindex(')')]
    text = '%s %s' % (format_number(entry['value']), unit)
    if 'min' in entry and 'max' in entry:
        text += ' <sub>%s to %s</sub>' % (format_number(entry['min']), format_number(entry['max']))
    return text


def format_ratio(base, head):
    if base is None or head is None:
        return ''
    if base['value'] == 0:
        return 'n/a'
    return '%.2fx' % (head['value'] / base['value'])


def table(rows):
    lines = ['| Benchmark | Base | Head | Ratio | Change |', '|---|--:|--:|--:|---|']
    for name, base, head, status in rows:
        lines.append('| %s | %s | %s | %s | %s |' % (name, format_entry(base), format_entry(head),
                                                     format_ratio(base, head), status or ''))
    return lines


def compare(args):
    rows = []
    notes = []
    runs = []
    for label, base_pattern, head_pattern in args.suite:
        base, head = load(base_pattern), load(head_pattern)
        if head is None:
            notes.append('The %s benchmarks of the head commit produced no results.' % label)
            continue
        head, head_runs = head
        if base is None:
            notes.append('The %s benchmarks of the base commit produced no results.' % label)
            base, base_runs = {}, 0
        else:
            base, base_runs = base
        runs.append('%s: %s of base and %s of head' % (label, plural(base_runs, 'run'), plural(head_runs, 'run')))
        for name, head_entry in head.items():
            base_entry = base.get(name)
            rows.append((name, base_entry, head_entry, change(base_entry, head_entry) if base_entry else 'new'))
        for name, base_entry in base.items():
            if name not in head:
                rows.append((name, base_entry, None, 'removed'))

    slower = sorted([row for row in rows if row[3] == 'slower'], key=lambda row: row[1]['value'] / row[2]['value'])
    faster = sorted([row for row in rows if row[3] == 'faster'], key=lambda row: row[2]['value'] / row[1]['value'])
    differences = slower + faster
    if args.changed_benchmark_files:
        # Base and head run different benchmarks, so a difference is no slowdown or speedup
        relabel = {'slower': 'higher', 'faster': 'lower'}
        rows = [(name, base, head, relabel.get(status, status)) for name, base, head, status in rows]
        differences = [(name, base, head, relabel[status]) for name, base, head, status in differences]

    lines = [MARKER, '### Performance comparison', '']
    lines.append('Head `%s` against base `%s`, both measured alternately on the same runner ([workflow run](%s)).'
                 % (args.head_sha[:7], args.base_sha[:7], args.run_url))
    if runs:
        lines.append('Measured %s.' % '; '.join(runs))
    lines.append('')
    if args.changed_benchmark_files:
        lines.append('> [!WARNING]')
        lines.append('> This pull request changes the benchmarks themselves (%s), so base and head run different '
                     'benchmarks, and the differences below do not show whether performance changed.'
                     % ', '.join('`%s`' % file for file in args.changed_benchmark_files))
        lines.append('')
    for note in notes:
        lines.append('> [!NOTE]')
        lines.append('> ' + note)
        lines.append('')
    if not rows:
        lines.append('No benchmark results to compare.')
        print('\n'.join(lines))
        return
    if differences:
        if args.changed_benchmark_files:
            lines.append('**%s** beyond the noise thresholds:' % plural(len(differences), 'difference'))
        else:
            lines.append('**%d slower, %d faster** beyond the noise thresholds:' % (len(slower), len(faster)))
        lines.append('')
        lines.extend(table(differences))
    else:
        lines.append('No changes beyond the noise thresholds.')
    lines.append('')
    lines.append('<details><summary>All %d benchmarks</summary>' % len(rows))
    lines.append('')
    lines.extend(table(rows))
    lines.append('')
    lines.append('</details>')
    lines.append('')
    lines.append('<sub>Values are the median over all runs of a commit, with the range of all their rounds below them '
                 '(game test benchmarks measure several rounds per run, client benchmarks one). '
                 'A difference is only listed when it exceeds both a factor and an absolute difference per metric, '
                 'and when the ranges of base and head do not overlap.</sub>')
    print('\n'.join(lines))


def main():
    parser = argparse.ArgumentParser(description='Convert and compare performance benchmark results.')
    commands = parser.add_subparsers(dest='command', required=True)

    parse_parser = commands.add_parser('parse')
    parse_parser.add_argument('results_file')
    parse_parser.add_argument('output_file')

    compare_parser = commands.add_parser('compare')
    compare_parser.add_argument('--suite', nargs=3, action='append', required=True,
                                metavar=('LABEL', 'BASE_JSON_GLOB', 'HEAD_JSON_GLOB'))
    compare_parser.add_argument('--head-sha', required=True)
    compare_parser.add_argument('--base-sha', required=True)
    compare_parser.add_argument('--run-url', required=True)
    compare_parser.add_argument('--changed-benchmark-files', nargs='*', default=[])

    args = parser.parse_args()
    if args.command == 'parse':
        if not os.path.isfile(args.results_file):
            sys.exit('Benchmark results file not found at %s' % args.results_file)
        parse(args.results_file, args.output_file)
    else:
        compare(args)


if __name__ == '__main__':
    main()
