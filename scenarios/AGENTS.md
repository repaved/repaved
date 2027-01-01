# Scenarios

Searches, drives and bad-signal moments that the app must get right.
They started as real trips. The app's tests read these files, so they
are data, not notes.

| File | What it holds |
| --- | --- |
| `search.json` | What someone types, where they are, and what must come first |
| `routes.json` | Trips and what a good answer looks like |
| `connection.json` | What must still work when the signal, the power or a service fails |
| `places.json` | The starting points and targets, by name |

## How to use them

- A test names the case it covers by its `id`.
- Save each online answer once as a fixture, so tests run without the
  internet. A small nightly run may use the live services to catch
  changes on their end.
- Test the rule, not the exact store or minute. The map changes.
- `want` is the answer in words. When `near` is there, the answer must
  be within `withinKm` of that place. When `kind` is there, it must be
  that kind of place.
- `prototype` says how the December 2026 prototype did: `pass`, `fail`
  or `not run`. It ran in a browser, not in the app. Never edit it to
  match the app.
- `ruleNeeded` says what would fix a failure.
- Cases marked `after 1.0` are not work for today. They are here so the
  design leaves room for them.

## How to add one

Add a case whenever a search or a drive goes wrong. Do it in the pull
request that fixes it, or in one of its own if nobody is fixing it yet.

1. Use a new, plain `id`, such as `gas-in-ocala`.
2. Add any new place to `places.json`, rounded to about a kilometer.
   This repo is public. Never put a home, a workplace or anyone's exact
   spot in it.
3. Write `want` so that someone who has never been there can judge it.

More cases from outside the United States are wanted. The eight here
were written at a desk and have not been run.
