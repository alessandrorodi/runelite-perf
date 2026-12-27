# Default profile switch at login

**Status:** accepted
**Baseline:** `main` at 79d3290 (the method is unchanged from upstream)
**Result files:** [login-profile-lock-fixture.txt](../../benchmarks/results/login-profile-lock-fixture.txt)

## Bottleneck

When the logged-in account or its save profile changes, `ConfigManager` looks up whether a config profile is the default for that account. It does this on the client thread, and needs the lock file that protects `profiles.json`. Two problems follow:

- A second RuneLite client can hold the lock. It keeps it while it saves synced settings, which includes a network request. The first client then freezes at login until that request is done.
- If the same client is saving at that moment, taking the lock throws an exception and the default profile is not used. The same happens when the profile switch, which is started while the lock is still held, begins before the lock is released.

## Alternatives

- `tryLock` on the client thread. Without a retry the default profile would be skipped, and the file is still read and written on the client thread.
- Shorter locking while saving. It would help more callers, but changes how several clients agree on the profile version.

## Chosen solution

The whole lookup runs on the background executor, for the account named in the event. Saving and switching profiles already run there, one after another, so they can no longer overlap.

## Measurements

The real `ConfigManager` and `ProfileManager` with a stub game client and four profiles, each the default of one account. Five fresh Java 17 JVMs per build in alternating order. The lock was held for 300 ms, which stands in for a slow request:

| Lock held by | Client thread before | after | Default profile used before | after |
|---|---|---|---|---|
| Nobody | 1.8 to 5.0 ms | 0.04 to 0.7 ms | 1 of 10 | 10 of 10 |
| Another client | 302 ms | 0.06 to 0.17 ms | 0 of 5 | 5 of 5 |
| This client | 0.1 ms, exception | 0.03 ms | 0 of 5 | 5 of 5 |

Where the cost moves: the background executor now waits for the lock, so other background tasks wait too. It already did that whenever it saved settings.

## Correctness

- A new test in `ConfigManagerTest` checks that the event does not take the lock on the calling thread, and that the task activates the right profile.
- Different from before: the default profile is now used in cases where it was lost before. If two account changes follow each other quickly, both are handled in order, and the last one wins.

## Limitations

- "Nobody" fails more often here than in a real client. There, more work runs before the switch takes the lock, so the first lock is more likely to be released in time. How often it goes wrong for players is not known.
- The freeze needs two clients open, with synced profiles, at the wrong moment.
- Not run in a real client.
