"""Reject tampered/partial experiment data without modifying the real evidence."""
from pathlib import Path
import argparse
import csv
import json
import shutil
import subprocess
import sys
import tempfile

parser = argparse.ArgumentParser()
parser.add_argument('directory', nargs='?', default='evidence/coursework')
parser.add_argument('--quick', action='store_true')
args = parser.parse_args()
source = Path(args.directory).resolve()
validator = Path(__file__).with_name('verify_benchmark.py')
with tempfile.TemporaryDirectory(prefix='blackout evidence validation ') as directory:
    fixture = Path(directory)
    def reset():
        for p in source.iterdir():
            if p.is_file() and p.suffix in ('.csv', '.json', '.txt'):
                shutil.copyfile(p, fixture / p.name)
    def must_reject(label):
        command = [sys.executable, str(validator), str(fixture)] + (['--quick'] if args.quick else [])
        result = subprocess.run(command, capture_output=True, text=True)
        if result.returncode == 0:
            raise AssertionError('Corruption accepted: ' + label)
        print('PASS rejection:', label)
    reset()
    p = fixture / 'queries.csv'
    with p.open(newline='', encoding='utf-8') as stream:
        reader = csv.DictReader(stream)
        rows, fields = list(reader), reader.fieldnames
    rows[0]['cost'] = str(int(rows[0]['cost']) + 1)
    with p.open('w', newline='', encoding='utf-8') as stream:
        writer = csv.DictWriter(stream, fieldnames=fields)
        writer.writeheader()
        writer.writerows(rows)
    must_reject('paired cost changed')
    reset()
    p = fixture / 'benchmark.csv'
    with p.open(newline='', encoding='utf-8') as stream:
        reader = csv.DictReader(stream)
        rows, fields = list(reader), reader.fieldnames
    rows[0]['mean_ms'] = str(float(rows[0]['mean_ms']) + 1)
    with p.open('w', newline='', encoding='utf-8') as stream:
        writer = csv.DictWriter(stream, fieldnames=fields)
        writer.writeheader()
        writer.writerows(rows)
    must_reject('aggregate changed without raw queries')
    reset()
    p = fixture / 'frame-summary.csv'
    p.write_text('\n'.join(p.read_text(encoding='utf-8').splitlines()[:-1]) + '\n', encoding='utf-8')
    must_reject('batch configuration missing')
    reset()
    p = fixture / 'measured-core.json'
    values = json.loads(p.read_text(encoding='utf-8'))
    values['Pathfinder.class'] = '0' * 64
    p.write_text(json.dumps(values), encoding='utf-8')
    must_reject('measured bytecode mismatch')
print('PASS benchmark corruption regressions')
