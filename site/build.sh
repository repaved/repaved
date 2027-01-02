#!/usr/bin/env bash
#
# Runs Eleventy from the repo's root, where the Markdown is, with the
# config and the packages that live in this folder. Extra arguments
# pass through: `./build.sh --serve`. Copied from the file of the same
# name in hermes-onsite, at commit 9e305ce.

set -euo pipefail

cd "$(dirname "$0")/.."

exec site/node_modules/.bin/eleventy \
  --config=site/eleventy.config.js \
  "$@"
