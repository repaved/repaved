// The site's own words: what its menus, buttons and drawings say, as
// opposed to what a page says. They sit in words.json, so that a
// translation of the site has one file to work from. Page text lives
// in README.md and docs/, never here.
//
// The words inside the drawn driving screen are the exception. They
// change with the country, so they sit beside its template, in
// components/screens/drive-words.json.

import { readFileSync } from "node:fs";

// ---- Constants --------------------------------------------------------

const WORDS_PATH = new URL("./words.json", import.meta.url);

// A blank in a line of words, such as {name}.
const BLANK = /\{([a-z]+)\}/g;

// ---- Words ------------------------------------------------------------

export const words = JSON.parse(readFileSync(WORDS_PATH, "utf8"));

// Fills the blanks in a line of words: `fill("{name} docs", { name })`.
// A blank with no value stops the build, so a typo cannot ship.
export function fill(line, values) {
  return line.replace(BLANK, (blank, name) => {
    if (!Object.hasOwn(values, name)) {
      throw new Error(`site/words.json: nothing to put in ${blank}`);
    }

    return values[name];
  });
}
