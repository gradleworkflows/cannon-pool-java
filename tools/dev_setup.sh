#!/bin/sh
# For a fresh dev sandbox (not needed to play): brings in libs/, out/*.jar and the JS test baselines from the dev-data branch.
cd "$(dirname "$0")/.." && git fetch -q --depth 1 origin dev-data && git archive FETCH_HEAD | tar x --exclude=README.md
