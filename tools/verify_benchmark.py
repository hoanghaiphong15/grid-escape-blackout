"""Validate complete experiment coverage and paired results before a report consumes CSVs."""
from pathlib import Path
import argparse
import csv
import hashlib
import itertools
import math
import json
import zipfile

parser = argparse.ArgumentParser()
parser.add_argument('directory', nargs='?', default='evidence/coursework')
parser.add_argument('--quick', action='store_true')
args = parser.parse_args()
root = Path(__file__).resolve().parents[1]
out = Path(args.directory)
def read(name):
    with (out / name).open(encoding='utf-8-sig', newline='') as stream:
        return list(csv.DictReader(stream))

sizes = [50] if args.quick else [50, 100, 250, 500]
seeds = range(1 if args.quick else 3)
reps = range(1 if args.quick else 2)
queries = range(8 if args.quick else 40)
agents = [20] if args.quick else [20, 50, 100]
methods = ['ASTAR', 'DIJKSTRA']
workloads = ['open_unit', 'weighted_obstacles']
raw = read('queries.csv')
expected_keys = set(itertools.product(sizes, workloads, methods, seeds, reps, queries))
actual = {}
for r in raw:
    key = (int(r['size']), r['workload'], r['algorithm'], int(r['seed']), int(r['repetition']), int(r['query']))
    assert key not in actual, ('Duplicate static query', key)
    assert float(r['elapsed_ms']) >= 0
    actual[key] = r
assert set(actual) == expected_keys, 'Static coverage mismatch'
for key, r in actual.items():
    paired = actual[key[:2] + ('DIJKSTRA' if key[2] == 'ASTAR' else 'ASTAR',) + key[3:]]
    assert all(r[k] == paired[k] for k in ('source', 'goal', 'cost')), ('Paired static mismatch', key)
summary = read('benchmark.csv')
assert len(summary) == len(sizes) * len(workloads) * 2
assert {(int(r['size']), r['workload'], r['algorithm']) for r in summary} == set(itertools.product(sizes, workloads, methods))
for r in summary:
    assert int(r['queries']) == len(seeds) * len(reps) * len(queries)
    assert int(r['cost_agreements']) == int(r['queries'])
    assert 0 <= int(r['found']) <= int(r['queries'])
    group = [v for k, v in actual.items() if k[:3] == (int(r['size']), r['workload'], r['algorithm'])]
    times = sorted(float(v['elapsed_ms']) for v in group)
    for field, expected in [('mean_ms', sum(times) / len(times)), ('p50_ms', times[math.ceil(.5 * len(times)) - 1]), ('p95_ms', times[math.ceil(.95 * len(times)) - 1])]:
        assert abs(float(r[field]) - expected) < .000002, ('Aggregate differs from raw queries', field)
    assert abs(float(r['mean_expanded']) - sum(int(v['expanded']) for v in group) / len(group)) <= .0051
    assert int(r['found']) == sum(int(v['cost']) >= 0 for v in group)
    assert int(r['peak_open']) == max(int(v['peak_open']) for v in group)

expected_batch = set(itertools.product(sizes, seeds, methods, agents, [1., 4., 16.]))
def batch_key(r):
    return (int(r['grid']), int(r['seed']), r['algorithm'], int(r['agents']), float(r['budget_ms']))
batch_rows = read('frame-summary.csv')
assert len(batch_rows) == len(expected_batch) and {batch_key(r) for r in batch_rows} == expected_batch
frames = {}
for r in read('frames.csv'):
    frames.setdefault(batch_key(r), []).append(r)
assert set(frames) == expected_batch
for r in batch_rows:
    group = frames[batch_key(r)]
    assert [int(f['frame']) for f in group] == list(range(1, len(group) + 1))
    assert len(group) == int(r['frames'])
    assert sum(int(f['completed']) for f in group) == int(r['agents']) == int(r['completed'])
    assert int(group[-1]['pending']) == 0
    assert sum(f['over_budget'] == 'true' for f in group) == int(r['overruns'])
    remaining = int(r['agents'])
    for f in group:
        remaining -= int(f['completed'])
        assert int(f['pending']) == remaining >= 0
    assert abs(sum(float(f['elapsed_ms']) for f in group) - float(r['total_ms'])) < max(.001, len(group) * 1e-6)
dynamic = read('dynamic.csv')
assert len(dynamic) == len(seeds) * 100
assert {(int(r['seed']), int(r['change'])) for r in dynamic} == set(itertools.product(seeds, range(1, 101)))
assert all(r['astar_cost'] == r['dijkstra_cost'] for r in dynamic)

files = ['benchmark.csv', 'queries.csv', 'frames.csv', 'frame-summary.csv', 'dynamic.csv', 'environment.txt']
core_hashes = json.loads((out / 'measured-core.json').read_text(encoding='utf-8'))
with zipfile.ZipFile(root / 'GridEscape.jar') as current:
    assert all(n in core_hashes for n in ('Grid.class', 'Pathfinder.class', 'BatchScheduler.class'))
    assert all(hashlib.sha256(current.read(n)).hexdigest() == digest for n, digest in core_hashes.items()), 'Measured algorithm bytecode differs: rerun benchmark'
files.append('measured-core.json')
metadata = {
    'schema': 1, 'mode': 'quick' if args.quick else 'full',
    'static_queries': len(raw), 'paired_queries': len(raw) // 2,
    'batch_configurations': len(batch_rows), 'batch_completed_queries': sum(int(r['completed']) for r in batch_rows),
    'dynamic_edits': len(dynamic),
    'sha256': {name: hashlib.sha256((out / name).read_bytes()).hexdigest() for name in files},
    'source_sha256': {p.relative_to(root).as_posix(): hashlib.sha256(p.read_bytes()).hexdigest() for p in sorted((root / 'src').glob('*.java'))},
    'game_jar_sha256': hashlib.sha256((root / 'GridEscape.jar').read_bytes()).hexdigest(),
    'measured_core_class_sha256': core_hashes,
}
(out / 'validation.json').write_text(json.dumps(metadata, indent=2), encoding='utf-8')
print(f"PASS benchmark: {len(raw)} static queries, {len(batch_rows)} batch configurations, {metadata['batch_completed_queries']} completed batch routes, {len(dynamic)} edits; coverage/pairs/frame accounting and SHA-256 verified")
