// Questions that open and close, the first one open.
//
//   <!-- repaved:faq -->
//
//   ### The map is there, but it does not move
//
//   The GPS needs open sky and up to a minute after a cold start.
//
//   <!-- /repaved:faq -->
//
// Each `###` heading is a question, and what follows is its answer.
// The page is built with every answer open, so nothing is hidden with
// the script off. The script closes all but the first.

import { fail, partsOf } from "./shared.js";

// ---- FAQ --------------------------------------------------------------

export default function faq(block) {
  const items = partsOf(block);

  for (const item of items) {
    if (item.body === "") {
      fail(block, `"${item.title}" needs an answer under its heading`);
    }
  }

  return { items };
}
