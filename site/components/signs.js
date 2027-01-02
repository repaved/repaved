// The country picker, from the table of countries.
//
//   <!-- repaved:signs -->
//
//   | Sign | Country | Speed limit |
//   | --- | --- | --- |
//   | ![Green square](docs/brand/icons/us.svg) | United States | Box |
//
//   <!-- /repaved:signs -->
//
// On the site it is a button per country beside a close-up of the
// turn sign, and picking one changes the whole site. With
// `{"layout": "row"}` it is the plain row of icons that the signs
// page uses. `hint` is a line that shows under that row, only when
// the buttons work.
//
// With the script off, the buttons would do nothing, so the table
// shows instead.
//
// The table needs the columns "Sign" and "Country". Each country's
// name must match a file in signs/, which is where its colors come
// from. `npm test` checks the other columns against those files.

import { rootOf } from "../plugins/md-links.js";
import { countrySigns, DEFAULT_SIGN } from "../themes.js";

import { drawScreen } from "./screens.js";
import { fail, needColumns, plainCell } from "./shared.js";

// ---- Constants --------------------------------------------------------

const COLUMNS = ["Sign", "Country"];

const LAYOUTS = ["picker", "row"];

const PAGE_PATH = "./README.md";

// ---- Signs ------------------------------------------------------------

function countryOf(block, signs, row, htmlRow) {
  const name = plainCell(row.Country);
  const sign = signs.find((one) => one.name === name);

  if (!sign) {
    fail(block, `"${name}" is not the name of a country in signs/`);
  }

  return { id: sign.id, name: sign.name, icon: htmlRow.Sign };
}

export default function signs(block) {
  const layout = block.options.layout ?? "picker";

  if (!LAYOUTS.includes(layout)) {
    fail(block, `"layout" must be picker or row, not "${layout}"`);
  }

  needColumns(block, COLUMNS);

  const all = countrySigns();
  const root = rootOf(block.env?.page?.inputPath ?? PAGE_PATH);
  const home = all.find((sign) => sign.id === DEFAULT_SIGN);

  const countries = block.table.rows.map((row, index) => {
    return countryOf(block, all, row, block.table.htmlRows[index]);
  });

  return {
    layout,
    hint: block.options.hint ?? "",
    countries,
    table: block.html,
    screen: layout === "picker" ? drawScreen(home, root) : "",
  };
}
