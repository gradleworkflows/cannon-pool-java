#!/bin/sh
# compiles the port (src/) and runs a test:  ./build.sh GeoTest [args]
# The tests are compiled against StrictMath (sin, cos, atan2, ... as in the JS engine) so results agree with the JS reference to the last digit; the game itself uses java.lang.Math.
cd "$(dirname "$0")"; T=$1; shift; rm -rf out/cp out/strict; mkdir -p out/cp out/strict
cp -r src out/strict/src
for f in out/strict/src/cp/*.java; do sed -i -E 's/\bMath\.(sin|cos|tan|atan2|atan|asin|acos|exp|log)\(/StrictMath.\1(/g' "$f"; done
javac -nowarn -cp out/gdx.jar:out/jbox2d.jar -d out/cp $(find out/strict/src -name "*.java") test/$T.java $(ls test/PFont.java 2>/dev/null) 2>&1 | grep -v JAVA_TOOL
java $JOPTS -cp out/cp:res:out/gdx.jar:out/jbox2d.jar $T "$@" 2>&1 | grep -v JAVA_TOOL
