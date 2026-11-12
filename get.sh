#!/bin/bash
# usage: GH_TOKEN=ghp_xxx bash get.sh   -> downloads the 100 parts 16 at a time, resumes, checks, joins, unpacks
set -e
R=gradleworkflows/cannon-pool-java; B=dist; mkdir -p cp_parts && cd cp_parts
seq -f "part_%03g" 0 99 | xargs -P 16 -I{} sh -c 'until curl -fsS -C - -H "Authorization: token $GH_TOKEN" -o {} https://raw.githubusercontent.com/'$R'/'$B'/{}; do sleep 2; done; echo got {}'
curl -fsS -H "Authorization: token $GH_TOKEN" -o SHA256 https://raw.githubusercontent.com/$R/$B/SHA256
sha256sum -c SHA256 --quiet && echo "all 100 parts OK"
cat part_* | tar xJ -C .. && echo "done: unpacked next to cp_parts/"
