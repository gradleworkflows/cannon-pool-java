#!/bin/sh
# real OpenGL screenshot of a port under xvfb + mesa:  tools/glshot.sh out.png portId x hour
cd "$(dirname "$0")/.."; CP="$(ls /tmp/gdxlibs/*.jar | grep -v arm | tr '\n' ':')out/jbox2d.jar"; mkdir -p /tmp/glout
javac -nowarn -cp "$CP" -d /tmp/glout $(find src -name "*.java") test/GlShot.java test/PFont.java 2>&1 | grep -v "JAVA_TOOL\|Note:"
timeout 300 xvfb-run -a -s "-screen 0 1280x720x24" java -Dframes=${FRAMES:-40} -Dorg.lwjgl.opengl.libname=libGL.so.1 -cp "/tmp/glout:res:$CP" GlShot "$@" 2>&1 | grep -i "exception\|error:\|^HIT\|^WEATHER" | grep -v LWJGL
python3 -c "
from PIL import Image,ImageOps
import sys; ImageOps.flip(Image.open('$1')).save('$1')"
