#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

# Host-specific defaults for this build machine. Override any of them when
# Playwright / Chromium are installed elsewhere.
export PLAYWRIGHT_BROWSERS_PATH="${PLAYWRIGHT_BROWSERS_PATH:-/tmp/pw-browsers}"
export NODE_PATH="${NODE_PATH:-/tmp/mocktest/node_modules}"
export LD_LIBRARY_PATH="${LD_LIBRARY_PATH:-/tmp/xlibs/usr/lib64:/tmp/xlibs/usr/lib}"
export PYTHONPATH="${PYTHONPATH:+$PYTHONPATH:}/home/dev/projects/common/tools/pillow:/home/dev/projects/common/tools/numpy"

node scripts/render-screens.cjs
python3 scripts/compose-device.py
node scripts/render.cjs
node scripts/render-media-poster.cjs
node scripts/render-turbo-poster.cjs
python3 scripts/make-previews.py
