#!/usr/bin/env python3
"""Runs the REAL libGDX game headless (Xvfb + Mesa software GL), plays a script of inputs and takes screenshots / a video.
Needs: the libGDX jars (gdx, gdx-backend-lwjgl3, gdx-platform natives, gdx-jnigen-loader, lwjgl 3.3.3 + natives-linux) in LIBS (default /tmp/gdxlibs), Xvfb, ffmpeg, python-xlib.
usage: live.py script.txt out_dir      script lines:  wait S | click X Y | key NAME | keydown NAME | keyup NAME | move X Y | shot NAME | rec NAME | stop | text STRING
(screen 1280x720; the game window fills it)"""
import os, subprocess, sys, time, glob
from Xlib import X, display, XK
from Xlib.ext import xtest
LIBS = os.environ.get('LIBS', '/tmp/gdxlibs'); ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
def main():
    script, out = sys.argv[1], sys.argv[2]; os.makedirs(out, exist_ok=True)
    cpjars = [LIBS + '/' + n for n in ['gdx-1.14.2.jar', 'gdx-backend-lwjgl3-1.14.2.jar', 'gdx-platform-1.14.2-natives-desktop.jar', 'gdx-jnigen-loader-2.5.2.jar']] + sorted(glob.glob(LIBS + '/lwjgl-*3.3.3.jar') + glob.glob(LIBS + '/lwjgl-*3.3.3-natives-linux.jar')) + [ROOT + '/out/jbox2d.jar']
    classes = os.environ.get('CLASSES', '/tmp/real/classes')
    env = dict(os.environ, LIBGL_ALWAYS_SOFTWARE='1', MESA_GL_VERSION_OVERRIDE='3.3', MESA_GLSL_VERSION_OVERRIDE='330')
    xv = subprocess.Popen(['Xvfb', ':77', '-screen', '0', '1280x720x24', '+extension', 'GLX', '+render', '-noreset'], stderr=subprocess.DEVNULL); time.sleep(1.5)
    env['DISPLAY'] = ':77'
    log = open(out + '/game.log', 'w')
    game = subprocess.Popen(['java', '-Xmx1500m', '-cp', ':'.join(cpjars + [classes, '.']), 'cp.desktop.DesktopLauncher'], cwd=ROOT + '/res', env=env, stdout=log, stderr=subprocess.STDOUT)
    d = display.Display(':77'); rec = None
    def key(name, down=None):
        ks = XK.string_to_keysym(name); kc = d.keysym_to_keycode(ks)
        if down is None: xtest.fake_input(d, X.KeyPress, kc); d.sync(); time.sleep(0.05); xtest.fake_input(d, X.KeyRelease, kc)
        else: xtest.fake_input(d, X.KeyPress if down else X.KeyRelease, kc)
        d.sync()
    def move(x, y): xtest.fake_input(d, X.MotionNotify, x=int(x), y=int(y)); d.sync()
    try:
        for line in open(script):
            p = line.strip().split(' ', 1)
            if not p[0] or p[0].startswith('#'): continue
            c, a = p[0], (p[1].split() if len(p) > 1 else [])
            if game.poll() is not None: print('game exited with', game.returncode); break
            if c == 'wait': time.sleep(float(a[0]))
            elif c == 'move': move(a[0], a[1])
            elif c == 'click':
                move(a[0], a[1]); time.sleep(0.15); xtest.fake_input(d, X.ButtonPress, 1); d.sync(); time.sleep(0.08); xtest.fake_input(d, X.ButtonRelease, 1); d.sync()
            elif c == 'mousedown': xtest.fake_input(d, X.ButtonPress, int(a[0]) if a else 1); d.sync()
            elif c == 'mouseup': xtest.fake_input(d, X.ButtonRelease, int(a[0]) if a else 1); d.sync()
            elif c == 'key': key(a[0])
            elif c == 'keydown': key(a[0], True)
            elif c == 'keyup': key(a[0], False)
            elif c == 'text':
                for ch in p[1]: key('space' if ch == ' ' else ch)
            elif c == 'shot': subprocess.run(['import', '-display', ':77', '-window', 'root', out + '/' + a[0] + '.png'])
            elif c == 'rec': rec = subprocess.Popen(['ffmpeg', '-y', '-loglevel', 'error', '-f', 'x11grab', '-framerate', '15', '-video_size', '1280x720', '-i', ':77', '-vf', 'scale=640:360', '-c:v', 'libx264', '-preset', 'veryfast', '-crf', '30', '-pix_fmt', 'yuv420p', out + '/' + a[0] + '.mp4'])
            elif c == 'stop' and rec: rec.terminate(); rec.wait(); rec = None
    finally:
        if rec: rec.terminate(); rec.wait()
        game.terminate(); time.sleep(0.5); game.kill(); xv.terminate()
main()
