#!/bin/bash
# Says whether RuneLite has a stable release that main does not have yet, and what to check by hand before merging it.
# Only reads. Run it in a full clone. See docs/upstream-releases.md.
#
#   ci/upstream-release.sh            look for a new release
#   ci/upstream-release.sh <commit>   review another upstream commit in its place
#
# Exits with 0 if there is nothing to merge and 10 if there is.

set -euo pipefail

URL=https://github.com/runelite/runelite.git
main=$(git rev-parse --verify 'origin/main^{commit}')

if [ $# -gt 0 ]; then
	name=$1
	new=$(git rev-parse --verify "$1^{commit}")
else
	# Upstream tags each release runelite-parent-X.Y.Z. The commits between tags are snapshots.
	name=$(git ls-remote --tags --refs "$URL" 'runelite-parent-*' | sed 's|.*refs/tags/||' \
		| grep -E '^runelite-parent-[0-9]+(\.[0-9]+)+$' | sort -V | tail -n 1)
	[ -n "$name" ] || { echo "no release tags found" >&2; exit 1; }
	git fetch -q --no-tags "$URL" "refs/tags/$name"
	new=$(git rev-parse --verify 'FETCH_HEAD^{commit}')
fi

if git merge-base --is-ancestor "$new" "$main"; then
	echo "nothing to merge: main has $name ($new)"
	exit 0
fi

old=$(git merge-base "$main" "$new")
echo "new: $name"
echo "commit: $new"
echo "main has upstream up to: $old"
if ! git merge-base --is-ancestor "$(git rev-parse origin/master)" "$new"; then
	echo "WARNING: master is not an ancestor of this commit, so it cannot be fast-forwarded to it"
fi
echo
git log --no-merges --format='%h %s' "$old..$new"

theirs=$(mktemp)
ours=$(mktemp)
trap 'rm -f "$theirs" "$ours"' EXIT
git diff --no-renames --name-only "$old" "$new" | sort > "$theirs"
git diff --no-renames --name-only "$old" "$main" | sort > "$ours"

echo
echo "Changed by upstream and by this project. Compare the behaviour even where git merges them without a conflict:"
comm -12 "$theirs" "$ours" | sed 's/^/  /'

# Our replacements copy or rely on the behaviour of upstream classes that they mention.
echo
echo "Changed by upstream only, but mentioned in classes that this project changed:"
java=()
while IFS= read -r f; do
	if [[ $f == runelite-*.java ]] && git cat-file -e "$main:$f" 2> /dev/null; then
		java+=("$f")
	fi
done < "$ours"
if [ ${#java[@]} -gt 0 ]; then
	comm -23 "$theirs" "$ours" | { grep '\.java$' || true; } | while IFS= read -r f; do
		users=$(git grep -lw -e "$(basename "$f" .java)" "$main" -- "${java[@]}" | sed 's|.*/||; s|\.java$||' | paste -sd ' ' || true)
		if [ -n "$users" ]; then
			echo "  $f (in: $users)"
		fi
	done
fi

if grep -qx libs.versions.toml "$theirs"; then
	echo
	echo "Library versions changed. Update benchmarks/build.gradle.kts and its verification-metadata.xml to match."
fi
exit 10
