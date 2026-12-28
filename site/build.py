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
import re
import string
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
RESULTS = os.path.join(ROOT, "benchmarks", "results")
REPO = "https://github.com/alessandrorodi/runelite-perf"
LOW, HIGH = 0.5, 16  # ends of the speedup axis
TICKS = [0.5, 1, 2, 4, 8, 16]
SECONDS = {"ns/op": 1e-9, "us/op": 1e-6, "ms/op": 1e-3, "ms": 1e-3, "s/op": 1}
# Upstream versions that results were measured against. Add each merged release, and keep the old ones for older results.
UPSTREAM = {
    "188cf9ea33a66a2e47582f8c0ff746c28b57e7a9": "after 1.13.10",
}
esc = html.escape


def at(speedup):
    """Position on the logarithmic axis, in percent."""
    clamped = min(max(speedup, LOW), HIGH)
    return 100 * math.log(clamped / LOW) / math.log(HIGH / LOW)


def duration(seconds):
    size = abs(seconds)
    unit, factor = ("s", 1) if size >= 1 else ("ms", 1e3) if size >= 1e-3 else ("µs", 1e6) if size >= 1e-6 else ("ns", 1e9)
    return f"{seconds * factor:.3g} {unit}"


def load(path, kind="compare"):
    with open(os.path.join(RESULTS, path)) as fh:
        data = json.load(fh)
    if "renderer" in data:
        return load_gpu(data)
    assert data["kind"] == kind, f"{path} is not of kind {kind}"
    return data


def load_gpu(data):
    """Bring a file of the offscreen GPU benchmark into the shape of a lab comparison. Times are of whole test frames."""
    results = {}
    for work in data["workloads"]:
        times = {v["name"]: v["frame_ms"] for v in work["variants"]}
        for name, t in times.items():
            if name != "upstream":
                verdict = "faster" if t["low"] > 1.03 else "slower" if t["high"] < 0.97 else "inconclusive"
                results[f"{work['name']}/{name}"] = dict(
                    unit="ms", speedup=t["speedup"], ci95=[t["low"], t["high"]], verdict=verdict,
                    baseline={"mean": times["upstream"]["median"]}, candidate={"mean": t["median"]})
    return dict(data, results=results, rounds=data["workloads"][0]["rounds"])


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
    if "renderer" in data:
        return (f'<p class="source">Offscreen GPU benchmark on real hardware, {esc(data["renderer"].split("/")[0])}, Java {esc(data["java"])}. '
                f'Against upstream ({UPSTREAM[data["baseline"]]}) <code>{data["baseline"][:9]}</code>, {data["rounds"]} rounds, medians. '
                f'<a href="{REPO}/blob/main/benchmarks/results/{esc(path)}">Raw data</a></p>')
    v, m = data["variants"], data["machine"]
    release = UPSTREAM.get(v["baseline"]["sha"])
    before = f"Upstream ({release})" if release else "<code>main</code> before this change,"
    return (f'<p class="source">{before} <code>{v["baseline"]["sha"][:9]}</code> against <code>{v["candidate"]["sha"][:9]}</code>, '
            f'{data["rounds"]} JVMs each, {esc(data["date"])}. {esc(m["cpu"])}, {m["cores"]} cores, {esc(m["java"])}. '
            f'<a href="{REPO}/blob/main/benchmarks/results/{esc(path)}">Raw data</a></p>')


def change(entry):
    pr = f'<a href="{REPO}/pull/{entry["pr"]}">PR {entry["pr"]}</a>'
    docs = f' · <a href="{REPO}/blob/main/{esc(entry["writeup"])}">{esc(entry.get("writeup_label", "Write-up"))}</a>' if "writeup" in entry else ""
    runs = [(run["results"], load(run["results"]), run["benchmarks"]) for run in entry["runs"]]
    for path, data, _ in runs:
        base = data["baseline"] if "renderer" in data else data["variants"]["baseline"]["sha"]
        assert (base in UPSTREAM) != (entry.get("against") == "main"), f"{path}: say in the catalog what it was compared against"
    rows = [row(data["results"][key], label) for _, data, shown in runs for key, label in shown.items()]
    sources = "".join(source(data, path) for path, data, _ in runs)
    return (f'<section class="change"><h3>{esc(entry["title"])}</h3><p>{esc(entry["what"])} Times are per {esc(entry["per"])}.</p>{table(rows)}'
            f'<p class="limit"><b>Limits:</b> {esc(entry["limits"])}</p>{sources}<p class="source">{pr}{docs}</p></section>')


def headline(entries, together):
    """The clearest win of each merged change, named with its workload so it cannot pass for the whole client.

    The combined run is newer than the runs of single changes, so its numbers take precedence.
    """
    newest = {k: r for path in (together or {}).get("results", []) for k, r in load(path)["results"].items()}
    best = []
    for entry in entries:
        main = entry.get("against") == "main"  # these need a result against upstream from the combined run
        if not entry.get("headline", not main):
            continue
        shown = [(newest.get(k) or load(run["results"])["results"][k], label) for run in entry["runs"] for k, label in run["benchmarks"].items()
                 if k in newest or not main]
        wins = [(record["speedup"], label) for record, label in shown if record["verdict"] == "faster"]
        if wins:
            best.append((*max(wins), entry.get("headline_title", entry["title"])))
    best.sort(reverse=True)
    if not best:
        return "Measured against upstream RuneLite", ""
    cells = "".join(f'<li><b>{s:.1f}x</b><strong>{esc(t)}</strong><span>{esc(l)}</span></li>' for s, l, t in best)
    return f"Up to {best[0][0]:.1f}x faster than upstream RuneLite, one operation at a time", f'<ul class="wins">{cells}</ul>'


def label_of(key):
    name, _, params = key.partition("[")
    words = name.split(".")[0]
    params = params.rstrip("]").replace("=", " ").replace(",", ", ")
    if words == "Highlights":  # "still" counts the frames before the camera and the NPCs move again
        params = params.replace("still 1", "always moving").replace("still 5", "moving every 5 frames")
    return words + (f" ({params})" if params else "")


def left_out(entry, key):
    """Whether a workload of a run was measured wrongly, and is shown from a newer run instead."""
    return "left_out" in entry and re.match(entry["left_out"], key) is not None


def combined(entry):
    files = [(p, load(p)) for p in entry["results"]]
    shas = {(d["variants"]["baseline"]["sha"], d["variants"]["candidate"]["sha"]) for _, d in files}
    assert len(shas) == 1, "a combined run must compare the same two versions throughout"
    records = {k: r for _, d in files for k, r in d["results"].items() if not left_out(entry, k)}
    # Clear results first, then by time saved, because the largest ratios belong to operations that hardly cost anything.
    order = sorted(records, key=lambda k: (
        records[k]["verdict"] not in ("faster", "slower"),
        SECONDS[records[k]["unit"]] * (records[k]["candidate"]["mean"] - records[k]["baseline"]["mean"])))
    count = {v: sum(r["verdict"] == v for r in records.values()) for v in ("faster", "slower", "same", "inconclusive")}
    tally = "".join(f'<div><b>{count[v]}</b><span>{t}</span></div>' for v, t in
                    (("faster", "faster"), ("slower", "slower"), ("same", "unchanged"), ("inconclusive", "no clear difference")))
    sha = files[0][1]["variants"]["candidate"]["sha"]
    small = [label_of(k) for k in order if records[k]["verdict"] != "slower" and (records[k]["ci95"] or [1, 1])[1] < 1]
    leaning = f" Not counted as slower, but with an interval entirely below 1: {esc('; '.join(small))}." if small else ""
    return (f'<p>Upstream against <a href="{REPO}/commit/{sha}"><code>{sha[:9]}</code></a>, ordered by time saved per call. {esc(entry["note"])}</p>'
            + f'<div class="tally">{tally}</div>'
            + f'<p>Faster or slower means that the whole interval is more than 3% away from no change.{leaning}</p>' + table([row(records[k], label_of(k)) for k in order])
            + source(files[0][1], files[0][0]) + noise(entry.get("noise", []), records) + warmup(entry.get("warmup", []), shas, entry))


def noise(paths, records):
    """How far apart two runs of the same version come out."""
    if not paths:
        return ""
    checked = {k: r for p in paths for k, r in load(p, "aa")["results"].items()}
    results = list(checked.values())
    gains = [k for k, r in records.items() if r["verdict"] == "faster"]
    unchecked = sum(k not in checked for k in gains)
    rest = f"{unchecked} of the {len(gains)} gains above are in workloads that have not had this check yet." if unchecked else "Every gain above is in one of them."
    wrong = sum(r["verdict"] in ("faster", "slower") for r in results)
    most = max(max(r["speedup"], 1 / r["speedup"]) for r in results) - 1
    links = ", ".join(f'<a href="{REPO}/blob/main/benchmarks/results/{esc(p)}">{i}</a>' for i, p in enumerate(paths, 1))
    return (f"<h3>How much of this is noise</h3><p>Upstream was also compared with itself on {len(results)} of these workloads. "
            f"The two sides differed by at most {100 * most:.1f}%, and {wrong or 'none'} of them was called faster or slower. "
            f"{rest}</p>"
            f'<p class="source">Raw data: {links}</p>')


def warmup(paths, shas, entry):
    """Where the merged code is slower than upstream before the JVM has compiled it."""
    if not paths:
        return ""
    files = [(p, load(p)) for p in paths]
    assert {(d["variants"]["baseline"]["sha"], d["variants"]["candidate"]["sha"]) for _, d in files} == shas, \
        "the warmup must compare the same two versions as the combined run"
    records = {k: r for _, d in files for k, r in d["results"].items() if not left_out(entry, k)}
    # The verdict "slower" needs an interval that lies more than 3% below 1. Show weaker signs of a slowdown too.
    windows = [(k, r["unit"], w) for k, r in sorted(records.items()) for w in r["windows"]]
    doubtful = [(k, u, w) for k, u, w in windows if w["ci95"][1] < 1 or w["speedup"] < 0.85]
    below = sum(w["ci95"][1] < 1 for _, _, w in doubtful)
    rows = [row(dict(w, unit=u, baseline={"mean": w["baseline"]}, candidate={"mean": w["candidate"]}),
                f'{label_of(k)}, {w["start"]:g} to {w["end"]:g} s') for k, u, w in doubtful]
    text = (f"The first four seconds of a fresh JVM were compared for {len(records)} workloads, each cut into six windows. "
            f"In {below} of the {len(windows)} windows the whole interval lies below 1, so upstream may be faster there. By chance alone, about {len(windows) / 40:.0f} would look like that. "
            f"Another {len(doubtful) - below} came out more than 15% slower, but with too much noise for a verdict. All of them are listed here.") if doubtful else (
        f"The first four seconds of a fresh JVM were compared for {len(records)} workloads, each cut into six windows. "
        f"{sum(w['verdict'] == 'faster' for _, _, w in windows)} of the {len(windows)} windows are faster than upstream, and none leans slower.")
    text = esc(text) + (f" {esc(entry['warmup_rerun'])}" if "warmup_rerun" in entry else "")
    return f"<h3>Right after launch</h3><p>{text}</p>" + (table(rows) if rows else "") + source(files[0][1], files[0][0])


def main():
    with open(os.path.join(HERE, "catalog.json")) as fh:
        catalog = json.load(fh)
    merged = "".join(change(e) for e in catalog["merged"]) or "<p>No optimization has been merged yet.</p>"
    whole = combined(catalog["combined"]) if catalog.get("combined") else "<p>Not measured yet.</p>"
    if catalog.get("frames"):
        whole += f"<h3>Whole frames</h3>{combined(catalog['frames'])}"
    rejected = "".join(f'<li><b>{esc(r["title"])}.</b> {esc(r["why"])} <a href="{REPO}/{esc(r["link"])}">Details</a></li>'
                       for r in catalog["rejected"])
    unmeasured = "".join(f'<li><b>{esc(r["title"])}.</b> {esc(r["why"])} <a href="{REPO}/{esc(r["link"])}">Details</a></li>'
                         for r in catalog["unmeasured"])
    title, wins = headline(catalog["merged"], catalog.get("combined"))
    with open(os.path.join(HERE, "template.html")) as fh:
        page = string.Template(fh.read()).substitute(title=title, wins=wins, merged=merged, combined=whole, rejected=rejected, unmeasured=unmeasured, repo=REPO)
    out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "dist")
    os.makedirs(out, exist_ok=True)
    with open(os.path.join(out, "index.html"), "w") as fh:
        fh.write(page)


if __name__ == "__main__":
    main()
