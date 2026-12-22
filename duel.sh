#!/bin/sh
# starts the game straight in the duel ring (one against one, a bare room) to test the fighting; the same as pressing F2 on the menu
cd "$(dirname "$0")/project" && exec gradle desktop:run --args=duel "$@"
