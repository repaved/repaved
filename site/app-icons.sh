#!/usr/bin/env bash
#
# Makes the icon files that browsers and phones ask for by name, from
# the icon that `npm run icons` draws. Run it after the United States
# sign changes:
#
#   ./app-icons.sh
#
# It needs `rsvg-convert` and ImageMagick's `magick` on this machine.
# Nothing else needs them: the files it writes are checked in, and the
# site's build only copies them.
#
# It also writes app-icons.sha256, the fingerprint of the icon it
# drew from. `npm test` compares that with the icon as it is today,
# so a sign that changes without this script being run fails the
# tests.
#
# The icon outside the app is always the United States one.

set -euo pipefail

cd "$(dirname "$0")"

SOURCE="../docs/brand/icons/us.svg"

OUT="static"

SUM="app-icons.sha256"

FAVICON_SIZES=(16 32 48)

WORK="$(mktemp -d)"

trap 'rm -rf "$WORK"' EXIT

draw() {
  rsvg-convert --width "$1" --height "$1" "$SOURCE" --output "$2"
}

draw 180 "$OUT/apple-touch-icon.png"
draw 192 "$OUT/icon-192.png"
draw 512 "$OUT/icon-512.png"

for size in "${FAVICON_SIZES[@]}"; do
  draw "$size" "$WORK/$size.png"
done

magick "$WORK/16.png" "$WORK/32.png" "$WORK/48.png" "$OUT/favicon.ico"

sha256sum "$SOURCE" | cut -d " " -f 1 > "$SUM"
