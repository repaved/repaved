#!/bin/sh
# Makes the map's letter files from the fonts in app/map/fonts/, and
# puts them in app/src/main/assets/map/glyphs/.
#
#     sh app/map/make.glyphs.sh
#
# The map engine reads letters as small pictures, 256 letters to a
# file, one folder for each name in the style's "text-font". Run this
# again only when a font here changes. Then commit the folder.
#
# It needs build_pbf_glyphs 1.5.1, which is made with Rust:
#
#     cargo install build_pbf_glyphs --version 1.5.1 --locked
#
# Every one of the 256 files is kept, even the ones with no letters in
# them. When the engine asks for a file that is not there, it never
# finishes that piece of the map, and the piece stays blank.

set -eu

here=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
fonts=$here/fonts
out=$here/../src/main/assets/map/glyphs
work=$(mktemp -d)

trap 'rm -rf "$work"' EXIT

# Which fonts fill each folder. A letter comes from the first font on
# the list that has it. Names are drawn in the 500 weight. Arabic and
# Hebrew are here because the engine can only put right-to-left
# letters in order when it reads them from these files. Road numbers
# are drawn in the 700 weight.
cat > "$work/stacks.json" <<'JSON'
{
  "dinish-500": [
    "DINish-Medium",
    "NotoSansArabic-Medium",
    "NotoSansHebrew-Medium"
  ],
  "dinish-700": ["DINish-Bold"]
}
JSON

build_pbf_glyphs --combinations "$work/stacks.json" "$fonts" "$work/out"

rm -rf "$out"
mkdir -p "$out"

cp -r "$work/out/dinish-500" "$work/out/dinish-700" "$out/"

echo "Wrote $(find "$out" -name '*.pbf' | wc -l) files to $out"
