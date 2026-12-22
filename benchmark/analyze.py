"""Compare two five-minute Tower Battery Test runs from the same phone."""
import argparse
import csv
import statistics

parser = argparse.ArgumentParser()
parser.add_argument("csv")
parser.add_argument("--capacity", type=float, required=True, help="Battery capacity in mAh")
args = parser.parse_args()
if args.capacity <= 0:
    parser.error("Positive capacity required")
with open(args.csv, newline="") as stream:
    samples = list(csv.DictReader(stream))

runs = []
for name in ("Canvas", "OpenGL ES"):
    rows = [{k: int(v) for k, v in row.items() if k != "renderer"}
            for row in samples if row["renderer"] == name]
    if len(rows) != 301 or rows[-1]["shots"] != 60:
        raise SystemExit(f"{name}: partial run or unexpected shot count")
    if any(row["current_uA"] == -2147483648 for row in rows):
        raise SystemExit("Current sensor unsupported")
    elapsed = [row["elapsed_ms"] / 1000 for row in rows]
    if any(abs(t - i) > 1 for i, t in enumerate(elapsed)):
        raise SystemExit("Irregular sampling, inspect raw file")
    # Weight current by elapsed time, using both ends of each interval.
    currents = [-r["current_uA"] / 1000 for r in rows]
    draws = [r["frames"] for r in rows]
    capacity = [r["capacity_pct"] for r in rows]
    temps = [r["temp_deciC"] / 10 for r in rows]
    areas = [(currents[i] + currents[i-1]) * (elapsed[i]-elapsed[i-1]) / 2
             for i in range(1, len(rows))]
    duration = elapsed[-1] - elapsed[0]
    rate = sum(areas) / duration
    if rate <= 0:
        raise SystemExit("Unexpected current sign or charging")
    cycles = [sum(areas[i:i+30]) / (elapsed[i+30]-elapsed[i]) for i in range(0,300,30)]
    runs.append((rate, cycles))
    print(f"{name}: {duration:.2f}s, {rows[-1]['shots']} shots, {draws[-1]/duration:.1f} draws/s")
    print(f"  {sum(areas)/3600:.2f} mAh integrated, {rate:.1f} mA, {100*rate/args.capacity:.2f} pp/h")
    print(f"  {capacity[0]}% to {capacity[-1]}%, {temps[0]} to {temps[-1]} C, peak {max(temps)} C")
    print("  Raw counter drop (uAh):", rows[0]["charge_uAh"]-rows[-1]["charge_uAh"])
    print("  Per 30s cycle (mA):", [round(x) for x in cycles])
a,b = runs
diff = b[0]-a[0]
print(f"GL minus Canvas: {diff:+.1f} mA, {100*diff/args.capacity:+.2f} pp/h, {100*diff/a[0]:+.1f}% relative")
deltas = [100*(y-x)/args.capacity for x,y in zip(a[1],b[1])]
print(f"Cycle deltas (pp/h): {min(deltas):+.2f} to {max(deltas):+.2f}, median {statistics.median(deltas):+.2f}")
