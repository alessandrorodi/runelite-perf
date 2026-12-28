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
    "light": dict(surface="#ffffff", ink="#1f2328", muted="#59636e", grid="#d8dee4", axis="#b7bfc8", main="#257de0", tint="#e8f2fd", upstream="#a3abb4"),
    "dark": dict(surface="#0d1117", ink="#f0f6fc", muted="#9198a1", grid="#21262d", axis="#484f58", main="#338ced", tint="#10233d", upstream="#6e7681"),
}
WIDTH = 800

GROUPS = [  # label, prefixes of the benchmark names
    ("Reading settings", "ConfigReads"),
    ("Matching NPC names", "NameMatching"),
    ("Clickbox outlines", "Clickboxes"),
    ("Tile markers", "TileMarkers"),
    ("Computing hulls", "ConvexHulls"),
    ("Drawing highlights", "Highlights"),
    ("Uploading moving models", "ModelUpload"),
    ("Uploading large crowds", "ActorUpload"),
    ("Overlay renderer", "OverlayRendering"),
    ("Overlay panels", "OverlayPanels"),
    ("Model outlines", "ModelOutlines"),
    ("XP globes", "XpGlobes"),
    ("World map points", "WorldMapPoints"),
    ("Tags in menu text", "MenuTags"),
    ("Plugin loading", "Startup"),
    ("Tile shapes and paths", ("TilePolys", "Pathing")),
    ("Items, icons and numbers", ("ItemLookups", "IconOutline", "Quantities")),
    ("Events and callbacks", ("Event", "SchedulerTick", "ClientThreadDrain", "RenderCallbacks")),
]
FRAMES = [
    ("Crowd", "Frame.run[allocationKb=0,scenario=crowd]"),
    ("Many overlays", "Frame.run[allocationKb=0,scenario=overlays]"),
    ("Turning camera", "Frame.run[allocationKb=0,scenario=camera]"),
    ("Crowd + 0.5 MB garbage", "FrameLatency.run[allocationKb=512,scenario=crowd]"),
    ("Crowd + 1.3 MB garbage", "FrameLatency.run[allocationKb=1331,scenario=crowd]"),
    ("Crowd + 4 MB garbage", "FrameLatency.run[allocationKb=4096,scenario=crowd]"),
    ("Idle", "Frame.run[allocationKb=0,scenario=idle]"),
]


class Chart:
    def __init__(self, theme, title, subtitle, description):
        self.c, self.parts, self.description = theme, [], description
        self.text(0, 26, title, size=26, weight=600)
        self.text(0, 56, subtitle, fill="muted")

    def text(self, x, y, s, size=18, fill="ink", anchor="start", weight=400, halo=True):
        behind = f' stroke="{self.c["surface"]}" stroke-width="4" paint-order="stroke"' if halo else ""
        self.parts.append(f'<text x="{x:.1f}" y="{y:.1f}" font-size="{size}" font-weight="{weight}" '
                          f'text-anchor="{anchor}" fill="{self.c[fill]}"{behind}>{html.escape(s)}</text>')

    def line(self, x1, y1, x2, y2, color="grid", width=1, extra=""):
        self.parts.append(f'<path d="M{x1:.1f} {y1:.1f}L{x2:.1f} {y2:.1f}" stroke="{self.c[color]}" stroke-width="{width}"{extra}/>')

    def bar(self, x, y, w, h, color):
        r = min(4, w)  # rounded at the data end only
        self.parts.append(f'<path d="M{x:.1f} {y:.1f}h{w - r:.1f}q{r:.1f} 0 {r:.1f} {r:.1f}v{h - 2 * r:.1f}q0 {r:.1f} {-r:.1f} {r:.1f}h{r - w:.1f}z" '
                          f'fill="{self.c[color]}"/>')

    def dot(self, x, y, verdict, r=5.5):
        """Filled for a clear result, in grey if nothing changed, and hollow for an inconclusive one."""
        if verdict != "inconclusive":
            self.parts.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="{r}" fill="{self.c["main" if verdict == "faster" else "muted"]}" stroke="{self.c["surface"]}" stroke-width="1.5"/>')
        else:
            self.parts.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="{r - 1}" fill="{self.c["surface"]}" stroke="{self.c["muted"]}" stroke-width="2"/>')

    def swatches(self, x, y, items):
        for color, label in items:
            self.parts.append(f'<rect x="{x}" y="{y - 14}" width="16" height="16" rx="4" fill="{self.c[color]}"/>')
            self.text(x + 24, y, label, fill="muted")
            x += 56 + 9.5 * len(label)

    def verdicts(self, x, y, count):
        for verdict, label in (("faster", "Faster than upstream"), ("same", "Unchanged"), ("inconclusive", "Inconclusive")):
            if count[verdict]:
                label = f"{label} ({count[verdict]})"
                self.dot(x + 6, y - 6, verdict)
                self.text(x + 18, y, label, fill="muted")
                x += 40 + 9.2 * len(label)

    def speedup_axis(self, ticks, at, top, bottom):
        for t in ticks:
            self.line(at(t), top, at(t), bottom, "axis" if t == 1 else "grid", 1.5 if t == 1 else 1)
            self.text(at(t), bottom + 24, f"{t:g}x", fill="muted", anchor="middle")

    def svg(self, height):
        return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {WIDTH} {height:.0f}" width="{WIDTH}" height="{height:.0f}" fill="none" '
                f'role="img" font-family="system-ui,-apple-system,\'Segoe UI\',Helvetica,Arial,sans-serif">'
                f'<title>{html.escape(self.description)}</title>\n' + "\n".join(self.parts) + "\n</svg>\n")


def log_scale(low, high, left, right):
    return lambda v: left + (right - left) * math.log(v / low) / math.log(high / low)


def records_of(name):
    """The same upstream-against-main runs as on the results page: "combined" or "frames"."""
    with open(os.path.join(HERE, "..", "..", "site", "catalog.json")) as fh:
        entry = json.load(fh)[name]
    return {k: r for path in entry["results"] for k, r in page.load(path)["results"].items() if not page.left_out(entry, k)}


def tally(records):
    count = {v: sum(r["verdict"] == v for r in records.values()) for v in ("faster", "slower", "same", "inconclusive")}
    assert not count["slower"], "the legend has no mark for this verdict"
    return count


def benchmarks(theme):
    records = records_of("combined")
    count = tally(records)
    summary = f'{count["faster"]} of {len(records)} benchmarks are faster, none is slower'
    chart = Chart(theme, summary, "Each dot is one benchmark against upstream RuneLite. Logarithmic scale.", summary)
    chart.verdicts(0, 90, count)
    at = log_scale(0.8, 64, 245, 715)
    rows, y, seen = [], 112, 0
    for label, prefix in GROUPS:
        group = sorted((r for k, r in records.items() if k.startswith(prefix)), key=lambda r: r["speedup"])
        seen += len(group)
        placed = []
        for r in group:  # dots that would overlap move to a lane above or below
            x = at(r["speedup"])
            lane = next(n for n in sorted(range(-9, 10), key=abs) if all(abs(x - px) > 10 or n != pn for px, pn in placed))
            placed.append((x, lane))
        lanes = max(abs(n) for _, n in placed)
        height = 32 + 17 * lanes
        rows.append((label, group, placed, y + height / 2))
        y += height
    assert seen == len(records), "every benchmark must be in exactly one group"
    chart.speedup_axis([1, 2, 4, 8, 16, 32, 64], at, 112, y)
    for label, group, placed, middle in rows:
        chart.text(0, middle + 6, label)
        for r, (x, lane) in zip(group, placed):
            chart.dot(x, middle + 9.5 * lane, r["verdict"], 5)
        chart.text(WIDTH, middle + 6, f'{sum(r["verdict"] == "faster" for r in group)} of {len(group)}', fill="muted", anchor="end")
    chart.text(WIDTH, 90, "Faster", fill="muted", anchor="end")
    return chart.svg(y + 36)


def frames(theme):
    records = records_of("frames")
    chart = Chart(theme, "Whole test frames",
                  "Speedup with its 95% interval. No game logic and no GPU, so this is not FPS.",
                  "Speedup of whole synthetic frames with 95% intervals")
    chart.verdicts(0, 90, tally({key: records[key] for _, key in FRAMES}))
    at = log_scale(0.9, 4.8, 245, 715)
    top, step = 112, 40
    chart.speedup_axis([1, 1.5, 2, 3, 4], at, top, top + step * len(FRAMES))
    for i, (label, key) in enumerate(FRAMES):
        r, y = records[key], top + step * (i + 0.5)
        clear = r["verdict"] == "faster"
        chart.text(0, y + 6, label)
        chart.line(at(r["ci95"][0]), y, at(r["ci95"][1]), y, "main" if clear else "muted", 2, ' stroke-linecap="round"')
        chart.dot(at(r["speedup"]), y, r["verdict"])
        chart.text(WIDTH, y + 6, f'{r["speedup"]:.2f}x', anchor="end", weight=600 if clear else 400, fill="ink" if clear else "muted")
    return chart.svg(top + step * len(FRAMES) + 36)


def fixture(name, condition, measure, plugins=None):
    """Median before and after, in seconds, from the raw samples of a startup fixture. A line is: condition, plugins, version, pair, measure=microseconds."""
    samples = {"base": [], "cand": []}
    with open(os.path.join(page.RESULTS, f"startup-{name}-fixture.txt")) as fh:
        for case, count, version, _, value in map(str.split, fh):
            key, number = value.split("=")
            if (case, key) == (condition, measure) and plugins in (None, count):
                samples[version].append(int(number) / 1e6)
    return statistics.median(samples["base"]), statistics.median(samples["cand"])


def loot_login():
    """Median milliseconds that loading 100 saved loot sources blocks input, before and after."""
    samples = {"base": [], "cand": []}
    section = None
    with open(os.path.join(page.RESULTS, "loot-tracker-panel-fixture.txt")) as fh:
        for line in fh:
            if line.startswith("=="):
                section = line.strip("= \n")
            elif section == "100 sources" and " closed: login " in line:
                samples[line[:4]].append(float(line.split()[-1]))
    return statistics.median(samples["base"]), statistics.median(samples["cand"])


def measured():
    """Every before and after in milliseconds that the graphics show."""
    records = records_of("combined")

    def pair(record):
        to_ms = page.SECONDS[record["unit"]] * 1000
        return record["baseline"]["mean"] * to_ms, record["candidate"]["mean"] * to_ms

    def ms(seconds):
        return tuple(1000 * s for s in seconds)

    return dict(
        loot=loot_login(),
        splash=ms(fixture("http-client", "seed0", "splash")),
        core=ms(fixture("class-preload", "wait0", "total")),
        hub=ms(fixture("hub-manifest", "delay50", "total")),
        start=ms(fixture("plugin-list", "warm", "startTotal", "120")),
        clickboxes=pair(records["Highlights.run[count=50,faces=1000,kind=clickbox,still=1]"]),
        names=pair(records["NameMatching.run[names=100,patterns=50]"]),
        tiles=pair(records["TileMarkers.run[moving=false,tiles=40]"]),
        panels=pair(records["OverlayPanels.run[changes=0,gpu=true,lines=6,panels=4]"]),
        models=pair(records["ModelUpload.run[faces=500,mode=sorted,models=200,textured=0.2]"]),
        interface=pair(page.load("2026-12-27-interface-buffer.json")["results"]["interface-upload-3840x2160/persistent"]),
    )


def number(ms):
    return f"{ms:.0f}" if ms >= 100 else f"{ms:.1f}" if ms >= 10 or ms < 1 and ms > 0.5 else f"{ms:.2f}"


WINS = [
    ("loot", "Login with a long loot history", "Input freeze. The panel now fills in over 0.5 s when first opened."),
    ("splash", "Splash screen", "Time until it shows. Startup as a whole gains less."),
    ("clickboxes", "50 highlighted clickboxes", "Per frame, while all of them move"),
    ("names", "Finding NPCs to highlight", "100 names against 50 patterns, when NPCs spawn"),
    ("interface", "Interface at 4K", "Per frame, standalone test of the GPU plugin on an RTX 4090"),
    ("tiles", "40 marked tiles", "Per frame, while the camera is still"),
]


def wins(theme):
    values = measured()
    rows = sorted(WINS, key=lambda w: values[w[0]][1] - values[w[0]][0])
    assert rows == WINS, "keep the list ordered by time saved"
    chart = Chart(theme, "The biggest wins so far", "Milliseconds, shorter is better. Each pair of bars has its own scale.",
                  "The biggest wins, before and after: " + "; ".join(f"{title} {number(values[k][0])} to {number(values[k][1])} ms" for k, title, _ in WINS))
    chart.swatches(0, 92, [("upstream", "RuneLite"), ("main", "This project")])
    top, step, full = 128, 142, 640
    for i, (key, title, note) in enumerate(WINS):
        before, after = values[key]
        y = top + step * i
        chart.line(0, y - 8, WIDTH, y - 8)
        chart.text(0, y + 24, title, size=24, weight=600)
        chart.text(0, y + 50, note, fill="muted")
        for value, color, offset in ((before, "upstream", 62), (after, "main", 90)):
            width = max(4, full * value / before)
            chart.bar(0, y + offset, width, 24, color)
            chart.text(width + 12, y + offset + 20, f"{number(value)} ms", size=22, weight=600 if color == "main" else 400, fill="ink" if color == "main" else "muted")
    return chart.svg(top + step * len(WINS) - 14)


START = [  # step, what was timed, measurement
    ("Java starts", "", None),
    ("Splash screen shows", "", "splash"),
    ("Settings load", "", None),
    ("Core plugins load", "4 cores", "core"),
    ("Hub plugins load", "120 plugins", "hub"),
    ("Plugins start", "250 plugins", "start"),
    ("Login screen", "", None),
    ("You log in", "Long loot history", "loot"),
]
FRAME = [
    ("Game logic", "", None),
    ("Plugins handle events", "", None),
    ("Moving models are prepared", "200 models", "models"),
    ("Clickboxes are drawn", "50, all moving", "clickboxes"),
    ("Tile markers are drawn", "40, camera still", "tiles"),
    ("Info panels are drawn", "4 panels", "panels"),
    ("Interface goes to the GPU", "4K, RTX 4090", "interface"),
    ("The GPU draws the frame", "", None),
]


def diagram(theme):
    values = measured()
    chart = Chart(theme, "Where the time is saved", "Blue steps are faster than in RuneLite. Grey steps have no number here.",
                  "Diagram of the steps of starting the client and of drawing one frame, with the time before and after for each improved step")
    width, height, gap, top = 385, 70, 24, 128
    for x, title, steps in ((0, "Starting the client", START), (WIDTH - width, "Drawing one frame", FRAME)):
        chart.text(x, top - 18, title, size=22, weight=600)
        for i, (name, detail, key) in enumerate(steps):
            y = top + i * (height + gap)
            chart.parts.append(f'<rect x="{x + 1}" y="{y}" width="{width - 2}" height="{height}" rx="10" fill="{chart.c["tint" if key else "surface"]}" '
                               f'stroke="{chart.c["main" if key else "axis"]}" stroke-width="{2 if key else 1.5}"/>')
            if i:
                middle = x + width / 2
                chart.parts.append(f'<path d="M{middle} {y - gap + 3}v{gap - 9}m-6 -6l6 6l6 -6" stroke="{chart.c["muted"]}" stroke-width="2" '
                                   f'stroke-linecap="round" stroke-linejoin="round"/>')
            if key:
                before, after = values[key]
                chart.text(x + 16, y + 28, name, size=20, weight=600, halo=False)
                chart.text(x + 16, y + 55, detail, size=17, fill="muted", halo=False)
                chart.text(x + width - 16, y + 55, f"{number(before)} \u2192 {number(after)} ms", size=20, anchor="end", weight=600, halo=False)
            else:
                chart.text(x + 16, y + 42, name, size=20, fill="muted", halo=False)
    bottom = top + 8 * height + 7 * gap
    chart.text(0, bottom + 32, "Each number comes from its own test, so they do not add up.", fill="muted")
    return chart.svg(bottom + 44)


def main():
    for name, draw in (("wins", wins), ("diagram", diagram), ("benchmarks", benchmarks), ("frames", frames)):
        for theme, colors in THEMES.items():
            with open(os.path.join(HERE, f"{name}-{theme}.svg"), "w", encoding="utf-8") as fh:
                fh.write(draw(colors))


if __name__ == "__main__":
    main()
