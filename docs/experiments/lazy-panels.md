# Building sidebar panels when they are opened

## Bottleneck

No sidebar panel is open when the client starts, but each plugin with a panel builds all of it while it starts, on the event thread. Starting the core plugins and 120 synthetic ones took 848 ms, and the largest parts were the configuration, skill calculator and time tracking plugins.

## Chosen solution

- The plugin list, the skill calculator and the tabs of time tracking are built when their panel is first opened. The plugin list is also built when something opens a plugin's settings directly.
- Until then, changes need no work. The list is built from the current state.
- The popup menu of a plugin's name in the configuration panel is created when it is first clicked. There were 250 of them.

## Measurements

Java 17, a 768 MB heap, 4 cores and a virtual display. Fresh JVMs in alternating order, 14 pairs with 250 rows in the plugin list and 8 pairs with 130. The game client is mocked. The saving is the median of the pairs, with a 95% interval ([raw samples](../../benchmarks/results/startup-lazy-panels-fixture.txt)). The lab doesn't cover this.

| Measured | Rows | Baseline | Candidate | Saving |
|---|--:|--:|--:|--:|
| Starting all plugins | 250 | 848 ms | 590 ms | 259 ms (248 to 297) |
| Starting all plugins | 130 | 631 ms | 514 ms | 145 ms (86 to 167) |

The first opening of each panel takes longer, once per launch:

| First opening | Rows | Baseline | Candidate | Added |
|---|--:|--:|--:|--:|
| Configuration | 250 | 71 ms | 159 ms | 89 ms (82 to 100) |
| Configuration | 130 | 57 ms | 117 ms | 61 ms (53 to 65) |
| Skill calculator | | 11 ms | 44 ms | 34 ms (32 to 35) |
| Time tracking | | 5 ms | 37 ms | 33 ms (32 to 40) |

Later openings take the same time as before.

## Alternatives

| Option | Verdict |
|---|---|
| Build the panels in the background after startup | Swing components have to be built on the event thread, so it would block input at a random moment instead of on a click |
| Create the popup menus up front as before | Makes the first opening of the configuration panel 34 ms (1 to 38) slower |
| Other panels, such as the XP tracker and screen markers | Not done. They are smaller, and some receive updates while closed |

## Correctness

- In all 44 runs, the opened panels had the same components, sizes, colours, texts and tooltips with and without the change, and so did the popup menus of all plugins.
- New tests cover changes before the first opening, opening twice, and opening a plugin's settings directly.
- The reviewer repeated this with 249 plugins: 313 ms (222 to 380) less over 9 pairs, about 100 ms more for the first opening of the plugin list, and about 35 ms more for the other two. The panels were also identical after plugin, hub, profile and timer changes made before the first opening.

## Limitations

- After switching profiles before time tracking is first opened, it opens on the tab saved in the new profile. Before, it kept the tab from startup.
