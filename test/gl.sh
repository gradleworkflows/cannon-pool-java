#!/bin/sh
# real OpenGL test under xvfb + mesa (needs the libGDX lwjgl3 jars in $GDXLIBS, default /tmp/gdxlibs):  test/gl.sh GlCreatures out.png   (the PNG comes out upside down: framebuffer order)
cd "$(dirname "$0")/.."; G=${GDXLIBS:-/tmp/gdxlibs}; CP=$(ls $G/*.jar | grep -v -E "arm|3.4.1" | tr '\n' ':'); T=$1; shift; mkdir -p out/gl
javac -nowarn -cp $CP:out/jbox2d.jar -d out/gl $(find src -name "*.java") test/$T.java 2>&1 | grep -v -E "^Note|JAVA_TOOL"
xvfb-run -a -s "-screen 0 1280x720x24" java -cp out/gl:res:$CP:out/jbox2d.jar $T "$@" 2>&1 | grep -v -E "JAVA_TOOL|javazoom|audio|^\s+at |\.\.\. "
