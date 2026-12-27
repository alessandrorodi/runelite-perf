# Merging upstream releases

RuneLite tags each stable release `runelite-parent-X.Y.Z`. Commits between tags are snapshots and are not merged. A daily check looks for a new tag.

1. **Look.** Run `ci/upstream-release.sh` in a full clone. Exit code 0 means there is nothing to do. If it warns that `master` cannot be fast-forwarded, stop.
2. **Merge** the release commit into a branch from `main` with `git merge --no-ff`. Never squash it, because the merge base of `master` and `main` has to stay the release that `main` is built on.
3. **Resolve conflicts in upstream's favour.** One of our changes survives only if it still gives the same output as the new upstream code. Otherwise take upstream's version and record the removal in the changelog.
4. **Review the overlap.** Read upstream's change to every file that the script lists. A merge without conflicts proves little: when upstream fixes a method that we replaced elsewhere, git keeps both and the fix has no effect. Add a test for each behaviour change in replaced code, and check that it fails without upstream's change.
5. **Update the lab** if library versions changed (`benchmarks/build.gradle.kts` and `verification-metadata.xml`) or if it no longer compiles.
6. **Check**, with full commit hashes, for both slices:
   ```sh
   ./lab verify --slice core --repo .. --baseline <release> --candidate <merge>
   ./lab selftest --slice core --repo .. --baseline <release>
   ```
   Compare with the new release, not the previous one, because upstream's own changes may alter the output. Run `./ci/build.sh` too, or open a draft pull request and wait for its CI build. The pull request's lab check compares with the old `main`, so it can report differences that come from upstream.
7. **Land.** Push `main` as a fast-forward, then fast-forward `master` to the release commit. Never force either. If `main` moved in the meantime, merge it into the branch and check again.
8. **Record.** Add the release to `UPSTREAM` in `site/build.py` and update the baseline line in `CHANGELOG.md`, as part of the merge branch.

If a conflict is unclear or a check fails, `main` stays as it is.

Published results are not relabelled. Each result file names the upstream commit it was measured against, and that commit stays in `master`'s history.
