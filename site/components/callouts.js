// A picture of a screen with numbered markers on it, and the list
// that says what each marker points at.
//
//   <!-- repaved:callouts {"at": [[1.5, 72], [34.5, 7]]} -->
//
//   ![Directions running.](screens/drive-us.webp)
//
//   1. **Left bar.** Map, your favorites and all apps.
//   2. **Next turn.** Dressed like the signs outside.
//
//   <!-- /repaved:callouts -->
//
// `at` holds one `[left, top]` pair per item, in percent of the
// picture, for the marker's top left corner.

import { fail, itemsOf } from "./shared.js";

// ---- Constants --------------------------------------------------------

// A driving screen that plugins/md-screens.js has drawn live.
const LIVE = /<figure class="live"[\s\S]*?<\/figure>/;

const PICTURE = /<p>\s*(<img [^>]*>)\s*<\/p>/;

// ---- Callouts ---------------------------------------------------------

function isPlace(place) {
  if (!Array.isArray(place)) {
    return false;
  }

  if (place.length !== 2) {
    return false;
  }

  return place.every((number) => typeof number === "number");
}

export default function callouts(block) {
  const live = block.html.match(LIVE);
  const picture = block.html.match(PICTURE);
  const found = live ?? picture;
  const items = itemsOf(block.html);
  const places = block.options.at ?? [];

  if (!found) {
    fail(block, "needs a picture before the list");
  }

  if (items.length === 0) {
    fail(block, "needs a numbered list after the picture");
  }

  if (places.length !== items.length) {
    fail(block, `"at" needs one [left, top] pair per item: ${items.length}`);
  }

  if (!places.every(isPlace)) {
    fail(block, '"at" must be pairs of numbers, such as [[1.5, 72]]');
  }

  return {
    media: live ? live[0] : picture[1],
    notes: items.map((html, index) => {
      return {
        number: index + 1,
        html,
        left: places[index][0],
        top: places[index][1],
      };
    }),
  };
}
