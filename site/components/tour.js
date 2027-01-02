// A tour of the app's screens: one screen, with a tab per stop.
//
//   <!-- repaved:tour -->
//
//   ### On the road
//
//   ![Directions running.](docs/screens/drive-us.webp)
//
//   The next turn, the one after it, and when you get there.
//
//   <!-- /repaved:tour -->
//
// Each `###` heading is a stop. Under it come one picture and then
// the caption. On GitHub the reader sees them one after another, and
// so does a visitor with the script off. The script folds them into
// one screen that plays by itself until someone picks a tab.

import { fail, partsOf } from "./shared.js";

// ---- Constants --------------------------------------------------------

// A driving screen that plugins/md-screens.js has drawn live.
const LIVE = /<figure class="live"[\s\S]*?<\/figure>/;

const PICTURE = /<p>\s*(<img [^>]*>)\s*<\/p>/;

// ---- Tour -------------------------------------------------------------

function stopOf(block, part) {
  const live = part.body.match(LIVE);
  const picture = part.body.match(PICTURE);

  if (!live && !picture) {
    fail(block, `"${part.title}" needs a picture under its heading`);
  }

  const found = live ?? picture;
  const media = live ? live[0] : picture[1];
  const caption = part.body.replace(found[0], "").trim();

  if (caption === "") {
    fail(block, `"${part.title}" needs a caption under its picture`);
  }

  return { id: part.id, title: part.title, media, caption };
}

export default function tour(block) {
  const stops = partsOf(block).map((part) => stopOf(block, part));

  return { stops };
}
