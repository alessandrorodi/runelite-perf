#!/usr/bin/env python3
"""Build the results page from the lab's JSON files.

  python3 site/build.py [output folder]

Every number on the page comes from a file in benchmarks/results that `lab` wrote. The catalog only says
which file and which benchmarks belong to which change. A page without a measurement shows none.
"""
import html
import json
import math
import os
import string
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
RESULTS = os.path.join(ROOT, "benchmarks", "results")
REPO = "https://github.com/alessandrorodi/runelite-perf"
LOW, HIGH = 0.5, 16  # ends of the speedup axis
TICKS = [0.5, 1, 2, 4, 8, 16]
SECONDS = {"ns/op": 1e-9, "us/op": 1e-6, "ms/op": 1e-3, "s/op": 1}
esc = html.escape


def at(speedup):
    """Position on the logarithmic axis, in percent."""
    clamped = min(max(speedup, LOW), HIGH)
    return 100 * math.log(clamped / LOW) / math.log(HIGH / LOW)


def duration(seconds):
    size = abs(seconds)
    unit, factor = ("ms", 1e3) if size >= 1e-3 else ("µs", 1e6) if size >= 1e-6 else ("ns", 1e9)
    return f"{seconds * factor:.3g} {unit}"


def load(path):
    with open(os.path.join(RESULTS, path)) as fh:
        data = json.load(fh)
    assert data["kind"] == "compare", f"{path} is not a comparison"
    return data


def row(record, label):
    lo, hi = record["ci95"] or (None, None)
    speed, verdict = record["speedup"], record["verdict"]
    unit = SECONDS[record["unit"]]
    before, after = record["baseline"]["mean"] * unit, record["candidate"]["mean"] * unit
    known = verdict in ("faster", "slower")
    interval = f"{lo:.2f} to {hi:.2f}" if lo else "not measured"
    tip = f"{label}: {duration(before)} before, {duration(after)} after. Speedup {speed:.2f}x, 95% interval {interval}."
    bar = f'<i class="ci" style="left:{at(lo):.2f}%;width:{at(hi) - at(lo):.2f}%"></i>' if lo else ""
    return (f'<tr class="{esc(verdict.replace(" ", "-"))}"><th scope="row">{esc(label)}</th>'
            f'<td class="plot" tabindex="0" data-tip="{esc(tip)}"><i class="one"></i>{bar}'
            f'<i class="dot" style="left:{at(speed):.2f}%"></i></td>'
            f'<td class="n strong">{speed:.2f}x</td><td class="n ci-text">{interval}</td>'
            f'<td class="n times">{duration(before)} → {duration(after)}</td>'
            f'<td class="n">{duration(before - after) if known else "–"}</td><td class="verdict">{esc(verdict)}</td></tr>')


def table(rows):
    ticks = "".join(f'<span style="left:{at(t):.2f}%">{t:g}x</span>' for t in TICKS)
    return (f'<table><thead><tr><th scope="col">Workload</th><th scope="col" class="axis">{ticks}</th>'
            f'<th scope="col" class="n">Speedup</th><th scope="col" class="n ci-text">95% interval</th>'
            f'<th scope="col" class="n times">Time</th><th scope="col" class="n">Saved</th>'
            f'<th scope="col">Verdict</th></tr></thead><tbody>{"".join(rows)}</tbody></table>')


def source(data, path):
    v, m = data["variants"], data["machine"]
    return (f'<p class="source">Upstream <code>{v["baseline"]["sha"][:9]}</code> against <code>{v["candidate"]["sha"][:9]}</code>, '
            f'{data["rounds"]} JVMs each, {esc(data["date"])}. {esc(m["cpu"])}, {m["cores"]} cores, {esc(m["java"])}. '
            f'<a href="{REPO}/blob/main/benchmarks/results/{esc(path)}">Raw data</a></p>')


def change(entry):
    pr = f'<a href="{REPO}/pull/{entry["pr"]}">PR {entry["pr"]}</a>'
    docs = f' · <a href="{REPO}/blob/main/{esc(entry["writeup"])}">{esc(entry.get("writeup_label", "Write-up"))}</a>' if "writeup" in entry else ""
    runs = [(run["results"], load(run["results"]), run["benchmarks"]) for run in entry["runs"]]
    rows = [row(data["results"][key], label) for _, data, shown in runs for key, label in shown.items()]
    sources = "".join(source(data, path) for path, data, _ in runs)
    return (f'<section class="change"><h3>{esc(entry["title"])}</h3><p>{esc(entry["what"])} Times are per {esc(entry["per"])}.</p>{table(rows)}'
            f'<p class="limit"><b>Limits:</b> {esc(entry["limits"])}</p>{sources}<p class="source">{pr}{docs}</p></section>')


def headline(entries):
    """The clearest win of each merged change, named with its workload so it cannot pass for the whole client."""
    best = []
    for entry in entries:
        shown = [(load(run["results"])["results"][k], label) for run in entry["runs"] for k, label in run["benchmarks"].items()]
        wins = [(record["speedup"], label) for record, label in shown if record["verdict"] == "faster"]
        if wins:
            best.append((*max(wins), entry["title"]))
    best.sort(reverse=True)
    if not best:
        return "Measured against upstream RuneLite", ""
    cells = "".join(f'<li><b>{s:.1f}x</b><strong>{esc(t)}</strong><span>{esc(l)}</span></li>' for s, l, t in best)
    return f"Up to {best[0][0]:.1f}x faster than upstream RuneLite, one operation at a time", f'<ul class="wins">{cells}</ul>'


def label_of(key):
    name, _, params = key.partition("[")
    words = name.split(".")[0]
    params = params.rstrip("]").replace("=", " ").replace(",", ", ")
    return words + (f" ({params})" if params else "")


def combined(entry):
    files = [(p, load(p)) for p in entry["results"]]
    shas = {(d["variants"]["baseline"]["sha"], d["variants"]["candidate"]["sha"]) for _, d in files}
    assert len(shas) == 1, "a combined run must compare the same two versions throughout"
    records = {k: r for _, d in files for k, r in d["results"].items()}
    order = sorted(records, key=lambda k: -records[k]["speedup"])
    count = {v: sum(r["verdict"] == v for r in records.values()) for v in ("faster", "slower", "same", "inconclusive")}
    tally = "".join(f'<div><b>{count[v]}</b><span>{t}</span></div>' for v, t in
                    (("faster", "faster"), ("slower", "slower"), ("same", "unchanged"), ("inconclusive", "too noisy to say")))
    return (f'<div class="tally">{tally}</div>' + table([row(records[k], label_of(k)) for k in order])
            + source(files[0][1], files[0][0]))


def main():
    with open(os.path.join(HERE, "catalog.json")) as fh:
        catalog = json.load(fh)
    merged = "".join(change(e) for e in catalog["merged"]) or "<p>No optimization has been merged yet.</p>"
    whole = combined(catalog["combined"]) if catalog.get("combined") else "<p>Not measured yet.</p>"
    rejected = "".join(f'<li><b>{esc(r["title"])}.</b> {esc(r["why"])} <a href="{REPO}/{esc(r["link"])}">Details</a></li>'
                       for r in catalog["rejected"])
    title, wins = headline(catalog["merged"])
    with open(os.path.join(HERE, "template.html")) as fh:
        page = string.Template(fh.read()).substitute(title=title, wins=wins, merged=merged, combined=whole, rejected=rejected, repo=REPO)
    out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "dist")
    os.makedirs(out, exist_ok=True)
    with open(os.path.join(out, "index.html"), "w") as fh:
        fh.write(page)


if __name__ == "__main__":
    main()
