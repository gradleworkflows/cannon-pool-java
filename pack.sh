#!/bin/sh
# packs the small pictures into atlas pages (res/art/atlas): ./pack.sh   (needs python3 + Pillow)
# The atlas is a build product (like out/): it is not committed; without it the game draws every picture bare, as before.
cd "$(dirname "$0")"; ./build.sh AtlasDump /tmp/cp_keys.tsv && python3 tools/pack_atlas.py /tmp/cp_keys.tsv && ./build.sh AtlasT
