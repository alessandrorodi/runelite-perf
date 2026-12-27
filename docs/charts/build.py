#!/usr/bin/env python3
"""Draw the README's charts from the lab's result files.

  python3 docs/charts/build.py

Writes a light and a dark SVG of each chart next to this script. Every number comes from benchmarks/results.
Run it again after changing which files or benchmarks a chart shows, and commit the SVGs.
"""
import html
import importlib.util
import json
import math
import os
import statistics

HERE = os.path.dirname(os.path.abspath(__file__))
SITE = os.path.join(HERE, "..", "..", "site", "build.py")
spec = importlib.util.spec_from_file_location("results_page", SITE)
page = importlib.util.module_from_spec(spec)
spec.loader.exec_module(page)  # shares the results page's reader, so both show the same numbers

THEMES = {
    # GitHub's own page colours. The background stays transparent, "surface" only separates marks and text from what is behind them.
    "light": dict(surface="#ffffff", ink="#1f2328", muted="#59636e", grid="#e4e8ec", axis="#b7bfc8", main="#257de0", upstream="#a3abb4"),
    "dark": dict(surface="#0d1117", ink="#f0f6fc", muted="#9198a1", grid="#21262d", axis="#484f58", main="#338ced", upstream="#6e7681"),
}
WIDTH = 800

GROUPS = [  # label, prefixes of the benchmark names
    ("Whole test frames", "Frame"),
    ("Reading settings", "ConfigReads"),
    ("Matching NPC names", "NameMatching"),
    ("Clickbox outlines", "Clickboxes"),
    ("Tile markers", "TileMarkers"),
    ("Computing hulls", "ConvexHulls"),
    ("Drawing highlights", "Highlights"),
    ("Uploading moving models*", "ModelUpload"),
    ("Overlay renderer", "OverlayRendering"),
    ("Overlay panels", "OverlayPanels"),
    ("Plugin loading", "Startup"),
    ("Model outlines", "ModelOutlines"),
    ("Tile shapes and paths", ("TileOverlay", "TilePolys", "Pathing")),
    ("Items, icons and numbers", ("ItemLookups", "IconOutline", "Quantities")),
    ("Events and callbacks", ("Event", "SchedulerTick", "ClientThreadDrain", "RenderCallbacks")),
]
OPERATIONS = [
    ("10 clickboxes, 1,000 faces each", "Clickboxes.run[count=10,faces=1000]"),
    ("100 NPC names, 50 patterns", "NameMatching.run[names=100,patterns=50]"),
    ("40 tile markers, camera still", "TileMarkers.run[moving=false,tiles=40]"),
    ("40 tile markers, camera turning", "TileMarkers.run[moving=true,tiles=40]"),
    ("50 hulls, 1,000 faces each", "ConvexHulls.run[count=50,faces=1000]"),
    ("100 overlays, whole renderer", "OverlayRendering.run[overlays=100,throwing=0]"),
    ("4 panels, GPU plugin on", "OverlayPanels.run[changes=0,gpu=true,lines=6,panels=4]"),
]
FRAMES = [
    ("Idle", "Frame.run[allocationKb=0,scenario=idle]"),
    ("Crowd", "Frame.run[allocationKb=0,scenario=crowd]"),
    ("Many overlays", "Frame.run[allocationKb=0,scenario=overlays]"),
    ("Turning camera", "Frame.run[allocationKb=0,scenario=camera]"),
    ("Crowd, 0.5 MB garbage per frame", "FrameLatency.run[allocationKb=512,scenario=crowd]"),
    ("Crowd, 1.3 MB garbage per frame", "FrameLatency.run[allocationKb=1331,scenario=crowd]"),
    ("Crowd, 4 MB garbage per frame", "FrameLatency.run[allocationKb=4096,scenario=crowd]"),
]
NAMES = [("upstream", "Upstream"), ("main", "This project")]


class Chart:
    def __init__(self, theme, title, subtitle, description):
        self.c, self.parts, self.description = theme, [], description
        self.text(0, 20, title, size=18, weight=600)
        self.text(0, 43, subtitle, fill="muted")

    def text(self, x, y, s, size=14, fill="ink", anchor="start", weight=400):
        self.parts.append(f'<text x="{x:.1f}" y="{y:.1f}" font-size="{size}" font-weight="{weight}" '
                          f'text-anchor="{anchor}" fill="{self.c[fill]}" stroke="{self.c["surface"]}" stroke-width="4" paint-order="stroke">{html.escape(s)}</text>')

    def line(self, x1, y1, x2, y2, color="grid", width=1, extra=""):
        self.parts.append(f'<path d="M{x1:.1f} {y1:.1f}L{x2:.1f} {y2:.1f}" stroke="{self.c[color]}" stroke-width="{width}"{extra}/>')

    def bar(self, x, y, w, h, color):
        r = min(4, w)  # rounded at the data end only
        self.parts.append(f'<path d="M{x:.1f} {y:.1f}h{w - r:.1f}q{r:.1f} 0 {r:.1f} {r:.1f}v{h - 2 * r:.1f}q0 {r:.1f} {-r:.1f} {r:.1f}h{r - w:.1f}z" '
                          f'fill="{self.c[color]}"/>')

    def dot(self, x, y, clear, r=5.5):
        """Filled for a clear difference, hollow for an inconclusive one."""
        if clear:
            self.parts.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="{r}" fill="{self.c["main"]}" stroke="{self.c["surface"]}" stroke-width="1.5"/>')
        else:
            self.parts.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="{r - 1}" fill="{self.c["surface"]}" stroke="{self.c["muted"]}" stroke-width="2"/>')

    def swatches(self, x, y, items):
        for color, label in items:
            self.parts.append(f'<rect x="{x}" y="{y - 10}" width="12" height="12" rx="3" fill="{self.c[color]}"/>')
            self.text(x + 18, y, label, fill="muted")
            x += 40 + 7.5 * len(label)

    def verdicts(self, x, y):
        self.dot(x + 6, y - 5, True)
        self.text(x + 18, y, "Faster than upstream", fill="muted")
        self.dot(x + 192, y - 5, False)
        self.text(x + 204, y, "Inconclusive", fill="muted")

    def speedup_axis(self, ticks, at, top, bottom):
        for t in ticks:
            self.line(at(t), top, at(t), bottom, "axis" if t == 1 else "grid", 1.5 if t == 1 else 1)
            self.text(at(t), bottom + 20, f"{t:g}x", fill="muted", anchor="middle")

    def svg(self, height):
        return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {WIDTH} {height:.0f}" width="{WIDTH}" height="{height:.0f}" fill="none" '
                f'role="img" font-family="system-ui,-apple-system,\'Segoe UI\',Helvetica,Arial,sans-serif">'
                f'<title>{html.escape(self.description)}</title>\n' + "\n".join(self.parts) + "\n</svg>\n")


def log_scale(low, high, left, right):
    return lambda v: left + (right - left) * math.log(v / low) / math.log(high / low)


def combined():
    """The same upstream-against-main run as on the results page."""
    with open(os.path.join(HERE, "..", "..", "site", "catalog.json")) as fh:
        files = json.load(fh)["combined"]["results"]
    return {k: r for path in files for k, r in page.load(path)["results"].items()}


def benchmarks(theme):
    records = combined()
    count = {v: sum(r["verdict"] == v for r in records.values()) for v in ("faster", "slower", "same", "inconclusive")}
    assert not count["slower"] and not count["same"], "the legend has no mark for these verdicts"
    summary = f'{count["faster"]} of {len(records)} benchmarks are faster, none is slower, {count["inconclusive"]} are inconclusive'
    chart = Chart(theme, summary, "Speedup of each benchmark over upstream RuneLite, logarithmic scale", summary)
    chart.verdicts(0, 72)
    at = log_scale(0.8, 64, 200, 690)
    rows, y, seen = [], 92, 0
    for label, prefix in GROUPS:
        group = sorted((r for k, r in records.items() if k.startswith(prefix)), key=lambda r: r["speedup"])
        seen += len(group)
        placed = []
        for r in group:  # dots that would overlap move to a lane above or below
            x = at(r["speedup"])
            lane = next(n for n in sorted(range(-9, 10), key=abs) if all(abs(x - px) > 10 or n != pn for px, pn in placed))
            placed.append((x, lane))
        lanes = max(abs(n) for _, n in placed)
        height = 28 + 17 * lanes
        rows.append((label, group, placed, y + height / 2))
        y += height
    assert seen == len(records), "every benchmark must be in exactly one group"
    chart.speedup_axis([1, 2, 4, 8, 16, 32, 64], at, 92, y)
    for label, group, placed, middle in rows:
        chart.text(0, middle + 5, label)
        for r, (x, lane) in zip(group, placed):
            chart.dot(x, middle + 9.5 * lane, r["verdict"] == "faster", 5)
        chart.text(WIDTH, middle + 5, f'{sum(r["verdict"] == "faster" for r in group)} of {len(group)}', fill="muted", anchor="end")
    chart.text(WIDTH, 72, "Faster", fill="muted", anchor="end")
    chart.text(0, y + 46, "* The first version of this change. A later version replaced it.", size=13, fill="muted")
    return chart.svg(y + 54)


def frames(theme):
    records = combined()
    chart = Chart(theme, "Whole test frames gain far less than single operations",
                  "Speedup over upstream with its 95% interval. No game logic and no GPU, so this is not FPS.",
                  "Speedup of whole synthetic frames with 95% intervals")
    chart.verdicts(0, 72)
    at = log_scale(0.8, 2.2, 250, 720)
    top, step = 92, 32
    chart.speedup_axis([0.8, 1, 1.25, 1.5, 2], at, top, top + step * len(FRAMES))
    for i, (label, key) in enumerate(FRAMES):
        r, y = records[key], top + step * (i + 0.5)
        clear = r["verdict"] == "faster"
        chart.text(0, y + 5, label)
        chart.line(at(r["ci95"][0]), y, at(r["ci95"][1]), y, "main" if clear else "muted", 2, ' stroke-linecap="round"')
        chart.dot(at(r["speedup"]), y, clear)
        chart.text(WIDTH, y + 5, f'{r["speedup"]:.2f}x', anchor="end", weight=600 if clear else 400, fill="ink" if clear else "muted")
    return chart.svg(top + step * len(FRAMES) + 30)


def bars(theme, title, subtitle, names, rows, limit, tick, unit="ms"):
    chart = Chart(theme, title, subtitle, title)
    chart.swatches(0, 72, names)
    left, right, top, step = 250, 725, 92, 50
    at = lambda v: left + (right - left) * v / limit
    bottom = top + step * len(rows)
    for n in range(int(limit / tick) + 1):
        chart.line(at(n * tick), top, at(n * tick), bottom, "grid" if n else "axis")
        chart.text(at(n * tick), bottom + 20, f"{n * tick:g} {unit}", fill="muted", anchor="middle")
    for i, (label, before, after) in enumerate(rows):
        y = top + step * i + 7
        chart.text(0, y + 23, label)
        for value, color, offset in ((before, "upstream", 0), (after, "main", 19)):
            chart.bar(left, y + offset, at(value) - left, 17, color)
            chart.text(at(value) + 7, y + offset + 13.5, f"{value:.2f} {unit}", size=13, fill="ink" if color == "main" else "muted")
    return chart.svg(bottom + 30)


def operations(theme):
    records = combined()
    rows = []
    for label, key in OPERATIONS:
        r = records[key]
        to_ms = page.SECONDS[r["unit"]] * 1000
        rows.append((label, r["baseline"]["mean"] * to_ms, r["candidate"]["mean"] * to_ms))
    return bars(theme, "Time per operation, before and after", "Mean of 5 JVMs per version on Java 17, on a 4-core cloud machine. Shorter is better.",
                NAMES, rows, 3, 0.5)


def interface(theme):
    records = page.load("2026-12-27-interface-buffer.json")["results"]
    rows = []
    for size, label in (("3840x2160", "4K (3840 x 2160)"), ("1920x1080", "1080p (1920 x 1080)")):
        r = records[f"interface-upload-{size}/persistent"]
        rows.append((label, r["baseline"]["mean"], r["candidate"]["mean"]))
    return bars(theme, "Uploading the interface to the GPU", "Median time of a test frame that does nothing else, RTX 4090. Not run in the client yet.",
                NAMES, rows, 5, 1)


def fixture(name, condition, measure):
    """Median before and after, in seconds, from the raw samples of a startup fixture. A line is: condition, plugins, version, pair, measure=microseconds."""
    samples = {"base": [], "cand": []}
    with open(os.path.join(page.RESULTS, f"startup-{name}-fixture.txt")) as fh:
        for case, _, version, _, value in map(str.split, fh):
            key, number = value.split("=")
            if (case, key) == (condition, measure):
                samples[version].append(int(number) / 1e6)
    return statistics.median(samples["base"]), statistics.median(samples["cand"])


def startup(theme):
    rows = [
        ("Until the splash screen shows", *fixture("http-client", "seed0", "splash")),
        ("Core plugin classes loaded early", *fixture("class-preload", "wait0", "total")),
        ("Plugin hub list requested early", *fixture("hub-manifest", "delay50", "total")),
    ]
    return bars(theme, "Parts of startup, before and after", "Median times with a mocked game client and 4 cores. Three separate tests, not one full launch.",
                NAMES, rows, 2, 0.5, "s")


def main():
    for name, draw in (("benchmarks", benchmarks), ("frames", frames), ("operations", operations), ("interface-upload", interface), ("startup", startup)):
        for theme, colors in THEMES.items():
            with open(os.path.join(HERE, f"{name}-{theme}.svg"), "w", encoding="utf-8") as fh:
                fh.write(draw(colors))


if __name__ == "__main__":
    main()
