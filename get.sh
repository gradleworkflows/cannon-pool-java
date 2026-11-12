#!/bin/bash
# usage: bash get.sh   (optional: GH_TOKEN=ghp_xxx bash get.sh)   -> downloads the 100 parts 16 at a time, resumes, checks, joins, unpacks
set -e
# no token needed if git already knows your login (or the repo is public): try git's saved credential first
if [ -z "$GH_TOKEN" ]; then GH_TOKEN=$(printf 'protocol=https\nhost=github.com\n\n' | git credential fill 2>/dev/null | sed -n 's/^password=//p'); fi
H=""; [ -n "$GH_TOKEN" ] && H="Authorization: token $GH_TOKEN"; export H
R=gradleworkflows/cannon-pool-java; B=dist; mkdir -p cp_parts && cd cp_parts
seq -f "part_%03g" 0 99 | xargs -P 16 -I{} sh -c 'until curl -fsS -C - -H "$H" -o {} https://raw.githubusercontent.com/'$R'/'$B'/{}; do sleep 2; done; echo got {}'
curl -fsS -H "$H" -o SHA256 https://raw.githubusercontent.com/$R/$B/SHA256
sha256sum -c SHA256 --quiet && echo "all 100 parts OK"
cat part_* | tar xJ -C .. && echo "done: unpacked next to cp_parts/"
