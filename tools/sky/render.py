"""Renders res/shaders/sky.frag headlessly (Xvfb + Mesa) for the scenarios dumped by test/WxDump.java.
   xvfb-run -a python3 tools/sky/render.py /tmp/wx.json /tmp/sky_out [only-substring]   -> one PNG per scenario + sheet.png"""
import sys, json, os, ctypes, glfw, numpy as np
from OpenGL.GL import *
from PIL import Image, ImageDraw
W, H = 640, 360
src = open(os.path.join(os.path.dirname(__file__), '../../res/shaders/sky.frag')).read()
vs = "#version 120\nattribute vec2 a_position; attribute vec2 a_texCoord0; varying vec2 vTextureCoord; void main(){ vTextureCoord=a_texCoord0; gl_Position=vec4(a_position,0.0,1.0);} "
def main():
    scen = json.load(open(sys.argv[1])); out = sys.argv[2]; only = sys.argv[3] if len(sys.argv) > 3 else ''
    os.makedirs(out, exist_ok=True)
    glfw.init(); glfw.window_hint(glfw.VISIBLE, False); win = glfw.create_window(W, H, 'x', None, None); glfw.make_context_current(win)
    def comp(t, s):
        o = glCreateShader(t); glShaderSource(o, s); glCompileShader(o)
        if not glGetShaderiv(o, GL_COMPILE_STATUS): print(glGetShaderInfoLog(o).decode()); sys.exit(1)
        return o
    p = glCreateProgram(); glAttachShader(p, comp(GL_VERTEX_SHADER, vs)); glAttachShader(p, comp(GL_FRAGMENT_SHADER, "#version 120\n" + src)); glLinkProgram(p)
    if not glGetProgramiv(p, GL_LINK_STATUS): print(glGetProgramInfoLog(p).decode()); sys.exit(1)
    rsrc = open(os.path.join(os.path.dirname(__file__), '../../res/shaders/rain.frag')).read(); rp = glCreateProgram(); glAttachShader(rp, comp(GL_VERTEX_SHADER, vs)); glAttachShader(rp, comp(GL_FRAGMENT_SHADER, "#version 120\n" + rsrc)); glLinkProgram(rp)
    if not glGetProgramiv(rp, GL_LINK_STATUS): print(glGetProgramInfoLog(rp).decode()); sys.exit(1)
    glUseProgram(p); print('shader ok')
    fbo = glGenFramebuffers(1); glBindFramebuffer(GL_FRAMEBUFFER, fbo); tex = glGenTextures(1); glBindTexture(GL_TEXTURE_2D, tex)
    glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, W, H, 0, GL_RGBA, GL_UNSIGNED_BYTE, None); glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, tex, 0); glViewport(0, 0, W, H)
    quad = np.array([-1,-1,0,1, 1,-1,1,1, 1,1,1,0, -1,1,0,0], dtype=np.float32)   # v runs down the screen
    loc = glGetAttribLocation(p, 'a_position'), glGetAttribLocation(p, 'a_texCoord0')
    vbo = glGenBuffers(1); glBindBuffer(GL_ARRAY_BUFFER, vbo); glBufferData(GL_ARRAY_BUFFER, quad.nbytes, quad, GL_STATIC_DRAW)
    ims = []
    for sc in scen:
        if only and only.lower() not in sc['name'].lower(): continue
        u = sc['u']; glUniform4f(glGetUniformLocation(p, 'uArea'), 0, 0, 1280, 720); glUniform1f(glGetUniformLocation(p, 'uTime'), float(os.environ.get('SKY_T', '10'))); glUniform1f(glGetUniformLocation(p, 'uSea'), 0.62 * 720); glUniform1f(glGetUniformLocation(p, 'uQ'), 2.0)
        for k, v in u.items():
            l = glGetUniformLocation(p, k)
            if l < 0: print('MISSING uniform', k); continue
            if k in ('uCl0', 'uCl1'): glUniform4fv(l, 12, np.array(v, dtype=np.float32))
            else: {2: glUniform2f, 3: glUniform3f, 4: glUniform4f}[len(v)](l, *v)
        glClearColor(1, 0, 1, 1); glClear(GL_COLOR_BUFFER_BIT)
        glEnableVertexAttribArray(loc[0]); glEnableVertexAttribArray(loc[1]); glVertexAttribPointer(loc[0], 2, GL_FLOAT, False, 16, ctypes.c_void_p(0)); glVertexAttribPointer(loc[1], 2, GL_FLOAT, False, 16, ctypes.c_void_p(8))
        glDrawArrays(GL_TRIANGLE_FAN, 0, 4)
        if sc.get('rain', 0) > 0.02:
            glUseProgram(rp); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glUniform1f(glGetUniformLocation(rp, 'uTime'), 10.0); glUniform1f(glGetUniformLocation(rp, 'uRain'), sc['rain']); glUniform1f(glGetUniformLocation(rp, 'uSlant'), 0.2); glUniform1f(glGetUniformLocation(rp, 'uAsp'), 16 / 9)
            t = sc['tint']; glUniform3f(glGetUniformLocation(rp, 'uTint'), min(1, t[0] * .5 + .35), min(1, t[1] * .5 + .38), min(1, t[2] * .5 + .45))
            l2 = glGetAttribLocation(rp, 'a_position'), glGetAttribLocation(rp, 'a_texCoord0'); glEnableVertexAttribArray(l2[0]); glEnableVertexAttribArray(l2[1]); glVertexAttribPointer(l2[0], 2, GL_FLOAT, False, 16, ctypes.c_void_p(0)); glVertexAttribPointer(l2[1], 2, GL_FLOAT, False, 16, ctypes.c_void_p(8)); glDrawArrays(GL_TRIANGLE_FAN, 0, 4); glDisable(GL_BLEND); glUseProgram(p)
        px = glReadPixels(0, 0, W, H, GL_RGB, GL_UNSIGNED_BYTE); im = Image.frombytes('RGB', (W, H), px).transpose(Image.FLIP_TOP_BOTTOM)
        fn = sc['name'].replace(' ', '_').replace('(', '').replace(')', '').replace('/', '-'); im.save(f'{out}/{fn}.png'); ims.append((sc['name'], im))
    cols = 3; rows = (len(ims) + cols - 1) // cols; sheet = Image.new('RGB', (cols * W // 2, rows * (H // 2 + 14)), (20, 20, 20)); d = ImageDraw.Draw(sheet)
    for i, (n, im) in enumerate(ims):
        x, y = (i % cols) * W // 2, (i // cols) * (H // 2 + 14); sheet.paste(im.resize((W // 2, H // 2)), (x, y + 14)); d.text((x + 4, y + 1), n, fill=(255, 255, 255))
    sheet.save(f'{out}/sheet.png'); print('wrote', len(ims))
main()
