// Numbered steps, each with an aside on the right.
//
//   <!-- repaved:steps {"asides": {"1": "home-app"}} -->
//
//   ### Make it your home screen
//
//   Open Repaved and tap **Set as home**.
//
//   ### Say yes to two questions
//
//   Without them the map cannot follow you.
//
//   - **Location.** Moves the map.
//   - **Notification access.** Shows what is playing.
//
//   <!-- /repaved:steps -->
//
// Each `###` heading is a step. The paragraphs under it are the
// step's text. Whatever follows them is its aside: a list whose items
// open with a bold lead becomes a card of terms, and another block,
// such as `keys`, is drawn as it is.
//
// `asides` gives a step a drawing instead, by the step's number. The
// drawings are the files in site/components/asides/.

import { existsSync } from "node:fs";
import { fileURLToPath } from "node:url";

import { fail, itemsOf, leadOf, partsOf } from "./shared.js";

// ---- Constants --------------------------------------------------------

const ASIDES_DIR = new URL("./asides/", import.meta.url);

// The paragraphs that open a step, then everything after them.
const TEXT_THEN_REST = /^((?:\s*<p>[\s\S]*?<\/p>)*)([\s\S]*)$/;

const LIST = /^<ul>[\s\S]*<\/ul>$/;

// ---- Asides -----------------------------------------------------------

function drawingOf(block, name) {
  const path = fileURLToPath(new URL(`${name}.ejs`, ASIDES_DIR));

  if (!existsSync(path)) {
    fail(block, `"${name}" is not a drawing in site/components/asides/`);
  }

  return name;
}

// A list of terms, or null when the HTML is anything else.
function termsOf(html) {
  if (!LIST.test(html)) {
    return null;
  }

  const terms = itemsOf(html).map(leadOf);

  if (terms.some((term) => term === null)) {
    return null;
  }

  return terms;
}

// ---- Steps ------------------------------------------------------------

function stepOf(block, part, number) {
  const [, text, rest] = part.body.match(TEXT_THEN_REST);
  const extra = rest.trim();
  const name = block.options.asides?.[String(number)];

  const step = {
    number,
    id: part.id,
    title: part.title,
    text: text.trim(),
    drawing: null,
    terms: null,
    extra: "",
  };

  if (name !== undefined) {
    step.drawing = drawingOf(block, name);
  }

  step.terms = termsOf(extra);

  if (step.terms === null) {
    step.extra = extra;
  }

  return step;
}

export default function steps(block) {
  const list = partsOf(block).map((part, index) => {
    return stepOf(block, part, index + 1);
  });

  return { steps: list };
}
