// The Repaved site's one script, linked by site/layouts/head.ejs
// with `defer`. Every page reads and works without it. It adds:
//
// - The country choice: the list of signs in the masthead and the
//   country buttons on a page. A pick recolors the site, redraws the
//   live driving screens, and is remembered in this browser only.
//   Nothing is sent anywhere.
// - The tour: one screen with a tab per stop, which plays by itself
//   until someone picks a tab.
// - Questions that close, all but the first.
// - A Copy button on shell code blocks. That part is adapted from
//   site/static/onsite.js in hermes-onsite, at commit 9e305ce.

// ---- Constants --------------------------------------------------------

// The key the country is saved under. The short script in
// site/layouts/head.ejs reads the same key before the page paints.
const STORE_KEY = "repaved-signs";

// How long the tour rests on its first screen, and on each one after.
const TOUR_FIRST_MS = 6200;

const TOUR_NEXT_MS = 5200;

// How soon the tour moves on after someone presses Play.
const TOUR_RESUME_MS = 400;

const CALM_QUERY = "(prefers-reduced-motion: reduce)";

const LAY_NOW = "tour__lay-now";

const LAY_WAS = "tour__lay-was";

const LAY_WIPE = "tour__lay-wipe";

const LAY_FIRST = "tour__lay-first";

const RESET_AFTER_MS = 2400;

// ---- Country ----------------------------------------------------------

function currentCountry() {
  return document.documentElement.dataset.theme;
}

function saveCountry(id) {
  try {
    localStorage.setItem(STORE_KEY, id);
  } catch {
    // No storage: the choice lasts for this page only.
  }
}

// Which country a live screen shows. Most follow the visitor. An
// "away" screen shows a country of its own, to show a border being
// crossed, unless the visitor is already there.
function countryFor(figure, id) {
  if (figure.dataset.live === "follow") {
    return id;
  }

  if (figure.dataset.liveCountry === id) {
    return figure.dataset.liveElse;
  }

  return figure.dataset.liveCountry;
}

// The screens are drawn once per country at the foot of the page, in
// <template> elements. Swapping one in needs no request.
function drawLiveScreens(id) {
  for (const figure of document.querySelectorAll("[data-live]")) {
    const country = countryFor(figure, id);
    const drawn = figure.querySelector("[data-theme]");

    if (drawn?.dataset.theme === country) {
      continue;
    }

    const template = document.querySelector(
      `template[data-screen="${country}"]`,
    );

    if (!template) {
      continue;
    }

    figure.replaceChildren(template.content.cloneNode(true));
  }
}

function markControls(id) {
  for (const select of document.querySelectorAll("[data-signs-select]")) {
    select.value = id;
  }

  for (const button of document.querySelectorAll("[data-country]")) {
    const pressed = button.dataset.country === id;

    button.setAttribute("aria-pressed", String(pressed));
  }
}

function showCountry(id) {
  document.documentElement.dataset.theme = id;

  markControls(id);
  drawLiveScreens(id);
}

function pickCountry(id) {
  saveCountry(id);
  showCountry(id);
}

function setUpCountry() {
  for (const select of document.querySelectorAll("[data-signs-select]")) {
    select.addEventListener("change", () => pickCountry(select.value));
  }

  for (const button of document.querySelectorAll("[data-country]")) {
    button.addEventListener("click", () => {
      pickCountry(button.dataset.country);
    });
  }

  showCountry(currentCountry());
}

// ---- Tour -------------------------------------------------------------

function makeButton(className, label) {
  const button = document.createElement("button");

  button.type = "button";
  button.className = className;
  button.textContent = label;

  return button;
}

// Lays the chosen screen over the one before it. The stylesheet does
// the wipe, and does none for a reader who asked for less motion.
function showStop(state, index) {
  if (index === state.index) {
    return;
  }

  for (const lay of state.lays) {
    lay.classList.remove(LAY_NOW, LAY_WAS, LAY_WIPE, LAY_FIRST);
  }

  state.lays[state.index].classList.add(LAY_WAS);
  state.lays[index].classList.add(LAY_NOW, LAY_WIPE);

  state.tabs.forEach((tab, at) => {
    tab.setAttribute("aria-pressed", String(at === index));
  });

  state.captions.forEach((caption, at) => {
    caption.hidden = at !== index;
  });

  state.index = index;
}

function stopTour(state) {
  clearTimeout(state.timer);

  state.playing = false;
  state.play.textContent = state.playLabel;

  // A caption that someone asked for is read out. One that changes
  // by itself is not.
  state.words.setAttribute("aria-live", "polite");
}

function playTour(state, wait) {
  clearTimeout(state.timer);

  state.timer = setTimeout(() => {
    showStop(state, (state.index + 1) % state.lays.length);
    playTour(state, TOUR_NEXT_MS);
  }, wait);

  state.playing = true;
  state.play.textContent = state.pauseLabel;
  state.words.setAttribute("aria-live", "off");
}

function toggleTour(state) {
  if (state.playing) {
    stopTour(state);

    return;
  }

  playTour(state, TOUR_RESUME_MS);
}

// With less motion asked for, the tour never plays and has no Play
// button. The tabs still work.
function followCalm(state, calm) {
  state.play.hidden = calm.matches;

  if (calm.matches) {
    stopTour(state);
  }
}

// Folds the stops, which the page lists one under another, into one
// screen with a row of tabs and one caption.
function setUpTour(tour) {
  const stops = [...tour.querySelectorAll("[data-tour-stop]")];

  if (stops.length < 2) {
    return;
  }

  const bezel = stops[0].querySelector(".tour__bezel");
  const stage = bezel.querySelector(".tour__stage");
  const row = document.createElement("div");
  const words = document.createElement("div");
  const calm = matchMedia(CALM_QUERY);

  const state = {
    index: 0,
    timer: null,
    playing: false,
    lays: stops.map((stop) => stop.querySelector(".tour__lay")),
    captions: stops.map((stop) => stop.querySelector(".tour__caption")),
    tabs: [],
    play: makeButton("tour__tab tour__play", tour.dataset.playLabel),
    playLabel: tour.dataset.playLabel,
    pauseLabel: tour.dataset.pauseLabel,
    words,
  };

  row.className = "tour__tabs";
  row.setAttribute("role", "group");
  row.setAttribute("aria-label", tour.dataset.tabsLabel);

  stops.forEach((stop, index) => {
    const title = stop.querySelector(".tour__title");
    const tab = makeButton("tour__tab", title.textContent);

    // The tab takes the heading's anchor, so a link to it still lands.
    tab.id = title.id;
    tab.setAttribute("aria-pressed", String(index === 0));
    tab.addEventListener("click", () => {
      stopTour(state);
      showStop(state, index);
    });

    state.tabs.push(tab);
    state.captions[index].hidden = index !== 0;
  });

  state.lays[0].classList.add(LAY_NOW, LAY_FIRST);
  state.play.addEventListener("click", () => toggleTour(state));

  stage.replaceChildren(...state.lays);
  row.append(...state.tabs, state.play);
  words.append(...state.captions);
  tour.replaceChildren(bezel, row, words);
  tour.dataset.ready = "";

  calm.addEventListener("change", () => followCalm(state, calm));
  followCalm(state, calm);

  if (!calm.matches) {
    playTour(state, TOUR_FIRST_MS);
  }
}

// ---- Questions --------------------------------------------------------

// The page is built with every answer open. Close all but the first,
// and open them all again for a printer.
function setUpQuestions(list) {
  const items = [...list.querySelectorAll("details")];

  for (const item of items.slice(1)) {
    item.open = false;
  }

  addEventListener("beforeprint", () => {
    for (const item of items) {
      item.open = true;
    }
  });
}

// ---- Copy buttons -----------------------------------------------------

function selectText(source) {
  const range = document.createRange();

  range.selectNodeContents(source);

  const selection = getSelection();

  selection.removeAllRanges();
  selection.addRange(range);
}

// The button's words come from the block, which the build wrote
// them on. The script holds none of its own.
async function copyFrom(button, block, source) {
  try {
    await navigator.clipboard.writeText(source.textContent.trimEnd());
    button.textContent = block.dataset.copiedLabel;
  } catch {
    selectText(source);
    button.textContent = block.dataset.failedLabel;
  }

  setTimeout(() => {
    button.textContent = block.dataset.copyLabel;
  }, RESET_AFTER_MS);
}

function addCopyButton(block) {
  const source = block.querySelector("code");
  const button = makeButton("code__copy", block.dataset.copyLabel);

  button.addEventListener("click", () => copyFrom(button, block, source));

  block.append(button);
}

// ---- Run --------------------------------------------------------------

setUpCountry();

for (const tour of document.querySelectorAll("[data-tour]")) {
  setUpTour(tour);
}

for (const list of document.querySelectorAll("[data-faq]")) {
  setUpQuestions(list);
}

for (const block of document.querySelectorAll(".code[data-copy]")) {
  addCopyButton(block);
}
