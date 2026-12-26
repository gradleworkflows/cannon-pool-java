#!/bin/sh
# packlibs.sh [outdir]: compile and pack the game into several small jars by area (lib packs), reproducibly, so only the jars that changed need to be sent.
#   fight = the duel code that changes most (Crew, Tissue, Squad, Roster, FightPuppet, CrewDraw, DuelRing)
#   core  = the rest of cp/*      draw  = cp/draw      app = cp/app      yard = the shipyard      sys = audio, port, desktop launcher
# Output: <outdir>/cp-<name>.jar and <outdir>/libs.txt (sha1 + size of each). Prints what changed since the last libs.txt in that folder.
# Same bytes in = same jar out (fixed dates, sorted entries), so an untouched pack is byte-identical and need not be downloaded again.
set -e
cd "$(dirname "$0")"; OUT=${1:-/tmp/cplibs}; mkdir -p "$OUT"; W=$(mktemp -d /tmp/packN.XXXXXX)
G=${GDX:-/tmp/gdxlibs}; CP=$(ls $G/*.jar | grep -v -E "arm|3.4.1" | tr '\n' ':')
javac -nowarn --release 17 -cp "$CP:out/jbox2d.jar" -d "$W/cls" $(find src -name "*.java") project/desktop/src/cp/desktop/DesktopLauncher.java 2>&1 | grep -v "^Note\|Picked" || true
cd "$W/cls"; find . -type f | sed 's|^\./||' | LC_ALL=C sort > ../all.txt
grp() { f=$1; case "$f" in
  cp/Crew*.class|cp/Tissue*.class|cp/Squad*.class|cp/Roster*.class|cp/draw/FightPuppet*.class|cp/draw/CrewDraw*.class|cp/app/DuelRing*.class) echo fight;;
  cp/yard/*) echo yard;; cp/draw/*) echo draw;; cp/app/*) echo app;; cp/audio/*|cp/port/*|cp/desktop/*) echo sys;; *) echo core;; esac; }
for f in $(cat ../all.txt); do echo "$(grp $f) $f"; done > ../groups.txt
[ -f "$OUT/libs.txt" ] && cp "$OUT/libs.txt" "$W/old.txt" || : > "$W/old.txt"
: > "$W/new.txt"; changed=""
for g in fight core draw app yard sys; do
  grep "^$g " ../groups.txt | cut -d' ' -f2 > ../$g.list; [ -s ../$g.list ] || continue
  jar --create --no-manifest --date=2001-01-01T00:00:00Z --file "$W/cp-$g.jar" @../$g.list
  h=$(sha1sum "$W/cp-$g.jar" | cut -c1-12); s=$(stat -c %s "$W/cp-$g.jar"); echo "cp-$g.jar $h $s" >> "$W/new.txt"
  if ! grep -q "^cp-$g.jar $h " "$W/old.txt"; then changed="$changed cp-$g.jar"; cp "$W/cp-$g.jar" "$OUT/cp-$g.jar"; fi
done
cp "$W/new.txt" "$OUT/libs.txt"; echo "packs:"; cat "$OUT/libs.txt"; echo "changed since last pack:${changed:- none}"; rm -rf "$W"
