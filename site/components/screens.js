// Draws the driving screen for a country, from the template in
// screens/drive.ejs. The words come from screens/drive-words.json and
// the sign's colors, units and speed limit come from signs/.
//
// A screen drawn this way is live: the script can swap it for another
// country's when the visitor picks one. See plugins/md-screens.js for
// how a page asks for one.

import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";

import ejs from "ejs";

// ---- Constants --------------------------------------------------------

const TEMPLATE_PATH = fileURLToPath(
  new URL("./screens/drive.ejs", import.meta.url),
);

const WORDS_PATH = new URL("./screens/drive-words.json", import.meta.url);

// The number in a speed limit ring. Japan prints it in blue.
const LIMIT_INK = "#14181d";

const LIMIT_INKS = {
  jp: "#14387f",
};

// ---- Reading ----------------------------------------------------------

const template = ejs.compile(readFileSync(TEMPLATE_PATH, "utf8"), {
  filename: TEMPLATE_PATH,
});

const words = JSON.parse(readFileSync(WORDS_PATH, "utf8"));

// ---- Drawing ----------------------------------------------------------

export function hasWords(sign) {
  return Object.hasOwn(words, sign.id);
}

// What the drawing shows, for a reader who cannot see it.
function altOf(screen) {
  return (
    "A drawing of Repaved with directions running. Next turn: " +
    `${screen.turn} in ${screen.dist}. Music and weather on the right.`
  );
}

// The driving screen in one country's sign, units and words.
export function drawScreen(sign, root) {
  if (!hasWords(sign)) {
    throw new Error(
      `site/components/screens/drive-words.json has no "${sign.id}"`,
    );
  }

  return template({
    country: sign.id,
    root,
    alt: altOf(words[sign.id]),
    words: words[sign.id],
    speedLimit: sign.speedLimit,
    limitInk: LIMIT_INKS[sign.id] ?? LIMIT_INK,
  });
}

// One screen per country, for the script to swap in. They sit in
// <template> elements, so the browser draws none of them.
export function screenTemplates(signs, root) {
  return signs.map((sign) => {
    return (
      `<template data-screen="${sign.id}">\n` +
      `${drawScreen(sign, root)}</template>\n`
    );
  }).join("");
}
