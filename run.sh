#!/bin/sh
# runs the game from a fresh clone (needs JDK 17 and Gradle 8+ on the PATH; the first run downloads libGDX from Maven)
cd "$(dirname "$0")/project" && exec gradle desktop:run "$@"
