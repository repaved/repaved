// Three cards, each with a close-up cut from a picture of a screen.
//
//   <!-- repaved:features {"crops": ["music", "search", "focus"]} -->
//
//   - **Plays along with anything.** Whatever app is playing, the
//     card shows its artwork and its own buttons.
//
//   <!-- /repaved:features -->
//
// Each item opens with a bold lead, which becomes the card's heading.
// `crops` names one close-up per item, in order. The stylesheet holds
// where each close-up sits in its picture, under "Features".

import { rootOf } from "../plugins/md-links.js";

import { words } from "../words.js";

import { fail, itemsOf, leadOf } from "./shared.js";

// ---- Constants --------------------------------------------------------

const SCREENS_PATH = "docs/screens/";

const PAGE_PATH = "./README.md";

// The picture each close-up is cut from. What each cut shows, in
// words, is under "crops" in site/words.json.
const CROPS = {
  music: "cruising.webp",
  search: "search.webp",
  focus: "focus-ring.webp",
};

// ---- Features ---------------------------------------------------------

function cardOf(block, item, name, root) {
  const halves = leadOf(item);

  if (!halves) {
    fail(block, "each item must open with a bold lead");
  }

  if (!Object.hasOwn(CROPS, name)) {
    const known = Object.keys(CROPS).join(", ");

    fail(block, `"${name}" is not a crop. Use one of: ${known}`);
  }

  return {
    title: halves.lead,
    text: halves.rest,
    crop: name,
    src: root + SCREENS_PATH + CROPS[name],
    alt: words.crops[name],
  };
}

export default function features(block) {
  const items = itemsOf(block.html);
  const crops = block.options.crops ?? [];

  if (items.length === 0) {
    fail(block, "needs a list inside the block");
  }

  if (crops.length !== items.length) {
    fail(block, `"crops" needs one name per item: ${items.length}`);
  }

  const root = rootOf(block.env?.page?.inputPath ?? PAGE_PATH);

  const cards = items.map((item, index) => {
    return cardOf(block, item, crops[index], root);
  });

  return { cards };
}
