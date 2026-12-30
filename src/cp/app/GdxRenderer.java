package cp.app;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.graphics.glutils.*;
import com.badlogic.gdx.math.Matrix4;
import cp.Data;
import cp.draw.*;
import java.util.*;

/** Draws a SceneView + the Ui with libGDX (OpenGL ES 2.0 compatible). Every Batch2 is one retained Mesh; a ship's hull mesh is only re-uploaded when it was rebuilt.
 *  NOT run in this environment (no GL here): it is compile-checked only. */
public final class GdxRenderer {
  static final String VERT = "attribute vec2 a_position;\nattribute vec2 a_texCoord0;\nattribute vec4 a_color;\nattribute float a_mix;\n"
    + "uniform mat4 u_proj;\nvarying vec2 v_uv;\nvarying vec4 v_col;\nvarying float v_mix;\n"
    + "void main() { v_uv = a_texCoord0; v_col = a_color; v_mix = a_mix; gl_Position = u_proj * vec4(a_position, 0.0, 1.0); }\n";
  static final String FRAG = "#ifdef GL_ES\nprecision mediump float;\n#endif\n"
    + "varying vec2 v_uv;\nvarying vec4 v_col;\nvarying float v_mix;\nuniform sampler2D u_tex;\nuniform float u_alpha;\nuniform vec3 u_light;\n"
    + "void main() { vec4 t = texture2D(u_tex, v_uv); vec4 tt = v_mix > 1.5 ? vec4(1.0, 1.0, 1.0, t.a) : t; vec4 c = v_col * mix(vec4(1.0), tt, min(v_mix, 1.0)); c.a *= u_alpha; c.rgb *= u_light; gl_FragColor = c; }\n";

  // the water shader of water.js (WATER_FRAG), the PIXI filter sampler replaced by a y-flipped read of the water framebuffer
  static final String WVERT = "attribute vec2 a_position;\nattribute vec2 a_texCoord0;\nvarying vec2 vTextureCoord;\n"
    + "void main() { vTextureCoord = a_texCoord0; gl_Position = vec4(a_position, 0.0, 1.0); }\n";
  static final String WFRAG = "#ifdef GL_ES\n#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\n#endif\n"
    + "varying vec2 vTextureCoord;\nuniform sampler2D uSampler;\nuniform vec4 uArea;\nuniform float uTime, uSea, uQ, uBack, uHas, uMul;\nuniform vec3 uLight, uHor, uMid, uSunC, uMoonC;\nuniform vec4 uSun, uMoon;\nuniform sampler2D uTex;\n"
    + "vec4 S(vec2 p) { return texture2D(uSampler, vec2(p.x, 1.0 - p.y)); }\n"
    + "float h21(vec2 p) { p = fract(p * vec2(123.34, 456.21)); p += dot(p, p + 45.32); return fract(p.x * p.y); }\n"
    + "float vn(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);\n"
    + "  return mix(mix(h21(i), h21(i + vec2(1.0, 0.0)), f.x), mix(h21(i + vec2(0.0, 1.0)), h21(i + vec2(1.0, 1.0)), f.x), f.y); }\n"
    + "float ridge(vec2 p) { return 1.0 - abs(2.0 * vn(p) - 1.0); }\n"
    + "void main() {\n  vec4 c = S(vTextureCoord);\n  if (c.a < 0.004) { gl_FragColor = c; return; }\n"
    + "  vec2 w = uArea.xy + vTextureCoord * uArea.zw, px = 1.0 / uArea.zw;\n  float t = uTime, depth = max(0.0, w.y - uSea);\n  float ds = 60.0;\n"
    + "  for (int i = 1; i <= 30; i++) {\n    float yy = vTextureCoord.y - float(i) * 2.0 * px.y;\n    if (yy < 0.0) break;\n    if (S(vec2(vTextureCoord.x, yy)).a < 0.02) { ds = float(i) * 2.0 - 1.0; break; }\n  }\n"
    + "  vec3 add = vec3(0.0);\n  float near = exp(-depth / 240.0);\n"
    + "  if (uHas > 0.5) {\n    vec3 t1 = texture2D(uTex, w / 1100.0 + vec2(t * 0.010, t * 0.003)).rgb;\n    vec3 t2 = texture2D(uTex, w / vec2(1700.0, 1450.0) + vec2(0.37 - t * 0.006, 0.61)).rgb;\n"
    + "    vec3 tc = mix(t1, t2, 0.4);\n    float lum = dot(tc, vec3(0.299, 0.587, 0.114)), st = exp(-depth / 650.0) * (1.0 - 0.45 * uBack);\n"
    + "    c.rgb *= 1.0 + (lum - 0.30) * 2.4 * st;\n    c.rgb += (tc - vec3(lum)) * 0.35 * st * c.a;\n    add += vec3(0.85, 0.95, 1.0) * smoothstep(0.50, 0.85, lum) * 0.55 * st;\n  }\n"
    + "  float rp = vn(w * vec2(0.045, 0.09) + vec2(t * 0.35, t * 0.12)) * 0.6 + vn(w * vec2(0.11, 0.2) - vec2(t * 0.5, 0.0)) * 0.4;\n"
    + "  add += (rp - 0.5) * 0.035 * exp(-depth / 600.0) * vec3(0.6, 0.85, 1.0);\n"
    + "  if (uQ > 1.5) {\n    vec2 q = w * vec2(0.02, 0.026);\n    float ca = ridge(q + vec2(t * 0.06, t * 0.035)) * ridge(q * 1.7 - vec2(t * 0.045, -t * 0.05) + 7.3);\n    ca = pow(ca, 3.2);\n"
    + "    add += vec3(0.55, 0.9, 1.0) * ca * 0.32 * near * smoothstep(3.0, 30.0, ds) * (1.0 - 0.6 * uBack);\n"
    + "    float sh = vn(vec2(w.x * 0.0042 + w.y * 0.0016, t * 0.04)) * vn(vec2(w.x * 0.011 + w.y * 0.0045 + 3.0, -t * 0.03));\n"
    + "    add += vec3(0.35, 0.65, 0.85) * pow(sh * 1.9, 2.4) * 0.12 * exp(-depth / 420.0) * smoothstep(2.0, 40.0, ds);\n  }\n"
    + "  c.rgb += add * c.a * (1.0 - 0.35 * uBack);\n  c.rgb *= vec3(uLight.r, uLight.g, uLight.b + max(0.0, uLight.r - uLight.b) * 0.5);   // warm light must not turn the sea olive\n  // the sea mirrors the sky: horizon haze, a softer reflection of the sky colour, and the sun / moon glitter path\n  float hzv = (uSea - uArea.y) / uArea.w, dv = max(vTextureCoord.y - hzv, 0.0), asp = uArea.z / uArea.w;\n  vec3 refl = mix(uHor, uMid, smoothstep(0.0, 700.0, depth));\n  float kr = (0.05 + 0.45 * exp(-depth / 170.0)) * (1.0 - 0.25 * uBack);\n  c.rgb = mix(c.rgb, refl * c.a, kr);\n  if (uQ > 0.5) {\n    float g1 = vn(w * vec2(0.06, 0.55) + vec2(t * 0.55, t * 0.2)) * vn(w * vec2(0.17, 1.3) - vec2(t * 0.7, 0.0));\n    float glint = smoothstep(0.16, 0.42, g1);\n    float dxs = (vTextureCoord.x - uSun.x) * asp, dxm = (vTextureCoord.x - uMoon.x) * asp;\n    float ws = 0.014 + dv * 0.60, wm = 0.010 + dv * 0.45;\n    float ps = exp(-dxs * dxs / (ws * ws)) * uSun.z * exp(-dv * 1.6) * (1.2 - clamp(uSun.y / 0.5, 0.0, 1.0) * 0.7);\n    float pm = exp(-dxm * dxm / (wm * wm)) * uMoon.z * exp(-dv * 1.8) * 0.55;\n    c.rgb += (uSunC * ps * 1.1 + uMoonC * pm) * (0.25 + 0.95 * glint) * c.a * step(0.0005, dv);\n  }\n  gl_FragColor = c * uMul;\n}\n";

  /** F10: the frame time split into the passes (the GPU is waited for after each one, so the numbers are what each pass really costs; the game runs slower while it is on) */
  public boolean perf = Boolean.getBoolean("cp.perf"); final double[] pass = new double[6]; double passT, passN; long tp; public String perfTxt = ""; double perfLog; static final String[] PASS = { "sky", "back+sea", "ships+fx", "front sea", "rain+gui", "text" };
  final int[] passC = new int[6], passV = new int[6]; int mc, mv;
  void mark(int i) { if (!perf) return; Gdx.gl.glFinish(); long n = System.nanoTime(); pass[i] += (n - tp) / 1e6; tp = n; passC[i] = drawCalls - mc; passV[i] = vertsDrawn - mv; mc = drawCalls; mv = vertsDrawn; }
  boolean perfHead; double worstMs; int slowN; long gcMs0 = -1;
  static long gcMs() { long t = 0; for (java.lang.management.GarbageCollectorMXBean g : java.lang.management.ManagementFactory.getGarbageCollectorMXBeans()) t += Math.max(0, g.getCollectionTime()); return t; }
  void perfFrame(SceneView sv) {
    double dms = Gdx.graphics.getDeltaTime() * 1000; if (perf) { worstMs = Math.max(worstMs, dms); if (dms > 25) slowN++; }
    passN++; passT += dms; if (passN < 30) return;
    StringBuilder b = new StringBuilder(String.format("%d fps  frame %.1f ms  draw calls %d  verts %d%n", Gdx.graphics.getFramesPerSecond(), passT / passN, drawCalls, vertsDrawn));
    long gc = gcMs(); if (gcMs0 < 0) gcMs0 = gc; b.append(String.format("worst %.0f ms, frames over 25 ms %d, gc %d ms total   ", worstMs, slowN, gc - gcMs0)); worstMs = 0; slowN = 0; gcMs0 = gc;
    for (int i = 0; i < pass.length; i++) { b.append(String.format("%s %.1f ms (%d calls, %d verts)   ", PASS[i], pass[i] / passN, passC[i], passV[i])); pass[i] = 0; }
    perfTxt = b.toString(); perfLog += passT / 1000; passT = 0; passN = 0;
    if (perfLog > 5) { perfLog = 0; try { if (!perfHead) { perfHead = true; java.nio.file.Files.write(java.nio.file.Paths.get(System.getProperty("user.home"), "CannonPool_perf.txt"), ("GL " + Gdx.gl.glGetString(GL20.GL_RENDERER) + " | " + Gdx.gl.glGetString(GL20.GL_VERSION) + " | java " + System.getProperty("java.version") + " | cpus " + Runtime.getRuntime().availableProcessors() + "\n").getBytes("UTF-8"), java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND); } java.nio.file.Files.write(java.nio.file.Paths.get(System.getProperty("user.home"), "CannonPool_perf.txt"), (java.time.LocalTime.now().withNano(0) + "  " + perfTxt.replace("\n", " | ") + "\n").getBytes("UTF-8"), java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND); } catch (Exception e) { } }
  }
  public int vertsDrawn;
  static final class Cached { Mesh mesh; int cap, version = -1, lastUsed; cp.draw.Atlas.Packed pk; }

  final String artDir;                       // asset folder of the pictures, e.g. "art"
  ShaderProgram lsh, sh, wsh, ssh, gsh, rsh, ish, nsh; double iceT; boolean waterOk = true, skyOk = false; final float[] cl0 = new float[48], cl1 = new float[48];
  // time of day (0 day, 1 evening, 2 morning, 3 night, 4 midnight): the light on the ships and sea, and the sky's horizon colour
  cp.draw.SkyState lastSky;
  float[] curLight = { 1f, 1f, 1f }; float[] curSun = { 0f, -1f, 0f }; Batch2 uiB; /** the sun's bump light on all art of the world (not the HUD): on while the light shader works */ public static boolean WORLD_LIT = true;
  final HashMap<String, Texture> tex = new HashMap<>();
  final IdentityHashMap<Batch2, Cached> meshes = new IdentityHashMap<>();
  final VertexAttributes attrs = new VertexAttributes(new VertexAttribute(VertexAttributes.Usage.Position, 2, "a_position"),
    new VertexAttribute(VertexAttributes.Usage.TextureCoordinates, 2, "a_texCoord0"), new VertexAttribute(VertexAttributes.Usage.ColorPacked, 4, "a_color"),
    new VertexAttribute(VertexAttributes.Usage.Generic, 1, "a_mix"));
  final Matrix4 proj = new Matrix4(), model = new Matrix4(), comb = new Matrix4();
  FrameBuffer fbo; int fw, fh; Mesh quad;
  SpriteBatch sb; BitmapFont font, titleFont; double fontK = 1; final GlyphLayout gl = new GlyphLayout(); int frameNo;
  public int drawCalls;                      // statistics of the last frame

  public GdxRenderer(String artDir) {
    this.artDir = artDir;
    sh = new ShaderProgram(VERT, FRAG); if (!sh.isCompiled()) throw new RuntimeException("shader: " + sh.getLog());
    try { if (Gdx.files.internal("shaders/lit.frag").exists()) { lsh = new ShaderProgram(VERT.replace("varying float v_mix;\n", "varying float v_mix;\nvarying vec2 v_pos;\n").replace("v_mix = a_mix;", "v_mix = a_mix; v_pos = a_position;"), Gdx.files.internal("shaders/lit.frag").readString("UTF-8"));
      if (!lsh.isCompiled()) { Gdx.app.error("cp", "light shader: " + lsh.getLog()); lsh = null; } else cp.draw.LightField.GL = true; } } catch (RuntimeException e) { Gdx.app.error("cp", "light shader: " + e); lsh = null; cp.draw.LightField.GL = false; }
    wsh = new ShaderProgram(WVERT, WFRAG); if (!wsh.isCompiled()) { Gdx.app.error("cp", "water shader: " + wsh.getLog()); waterOk = false; }
    try {
      if (Gdx.files.internal("shaders/sky.frag").exists()) { ssh = new ShaderProgram(WVERT, Gdx.files.internal("shaders/sky.frag").readString("UTF-8")); skyOk = ssh.isCompiled(); if (!skyOk) Gdx.app.error("cp", "sky shader: " + ssh.getLog()); }
    } catch (RuntimeException e) { Gdx.app.error("cp", "sky shader: " + e.getMessage()); skyOk = false; }
    try {
      if (Gdx.files.internal("shaders/rain.frag").exists()) { rsh = new ShaderProgram(WVERT, Gdx.files.internal("shaders/rain.frag").readString("UTF-8")); if (!rsh.isCompiled()) { Gdx.app.error("cp", "rain shader: " + rsh.getLog()); rsh = null; } }
    } catch (RuntimeException e) { Gdx.app.error("cp", "rain shader: " + e.getMessage()); rsh = null; }
    try {
      if (Gdx.files.internal("shaders/ground.frag").exists()) { gsh = new ShaderProgram(VERT, Gdx.files.internal("shaders/ground.frag").readString("UTF-8")); if (!gsh.isCompiled()) { Gdx.app.error("cp", "ground shader: " + gsh.getLog()); gsh = null; } }
    } catch (RuntimeException e) { Gdx.app.error("cp", "ground shader: " + e.getMessage()); gsh = null; }
    try { if (Gdx.files.internal("shaders/ice.frag").exists()) { ish = new ShaderProgram(VERT, Gdx.files.internal("shaders/ice.frag").readString("UTF-8")); if (!ish.isCompiled()) { Gdx.app.error("cp", "ice shader: " + ish.getLog()); ish = null; } } } catch (RuntimeException e) { Gdx.app.error("cp", "ice shader: " + e.getMessage()); ish = null; }
    Batch2.ICE_SHADER = ish != null;
    try { if (Gdx.files.internal("shaders/snow.frag").exists()) { nsh = new ShaderProgram(VERT, Gdx.files.internal("shaders/snow.frag").readString("UTF-8")); if (!nsh.isCompiled()) { Gdx.app.error("cp", "snow shader: " + nsh.getLog()); nsh = null; } } } catch (RuntimeException e) { Gdx.app.error("cp", "snow shader: " + e.getMessage()); nsh = null; }
    Batch2.SNOW_SHADER = nsh != null && System.getenv("NOSN") == null;
    sb = new SpriteBatch(); if (Gdx.files.internal("font/ui.fnt").exists()) {      // baked at 48 px, drawn smaller: mip-mapped so it stays smooth instead of pixelated
      com.badlogic.gdx.graphics.Texture ft = new com.badlogic.gdx.graphics.Texture(Gdx.files.internal("font/ui.png"), true); ft.setFilter(com.badlogic.gdx.graphics.Texture.TextureFilter.MipMapLinearLinear, com.badlogic.gdx.graphics.Texture.TextureFilter.Linear);
      font = new BitmapFont(Gdx.files.internal("font/ui.fnt"), new com.badlogic.gdx.graphics.g2d.TextureRegion(ft), false); fontK = 15 * 1.25 / 48; } else font = new BitmapFont();
    font.setUseIntegerPositions(false);
    if (Gdx.files.internal("font/title.fnt").exists()) { com.badlogic.gdx.graphics.Texture tt = new com.badlogic.gdx.graphics.Texture(Gdx.files.internal("font/title.png"), true); tt.setFilter(com.badlogic.gdx.graphics.Texture.TextureFilter.MipMapLinearLinear, com.badlogic.gdx.graphics.Texture.TextureFilter.Linear);
      titleFont = new BitmapFont(Gdx.files.internal("font/title.fnt"), new com.badlogic.gdx.graphics.g2d.TextureRegion(tt), false); titleFont.setUseIntegerPositions(false); } else titleFont = font;
    quad = new Mesh(true, 4, 0, new VertexAttribute(VertexAttributes.Usage.Position, 2, "a_position"), new VertexAttribute(VertexAttributes.Usage.TextureCoordinates, 2, "a_texCoord0"));
    quad.setVertices(new float[] { -1, -1, 0, 1, 1, -1, 1, 1, 1, 1, 1, 0, -1, 1, 0, 0 });   // v runs top-down (the water shader wants y = 0 at the top)
    report();
  }
  /** what this machine's OpenGL did with the shaders, to the console and to cp_gl.txt next to the game: if the sky, the water or the ground look flat, this file says why */
  void report() {
    StringBuilder b = new StringBuilder();
    try { b.append("GL ").append(Gdx.gl.glGetString(GL20.GL_VERSION)).append(" | ").append(Gdx.gl.glGetString(GL20.GL_RENDERER)).append(" | GLSL ").append(Gdx.gl.glGetString(GL20.GL_SHADING_LANGUAGE_VERSION)).append('\n'); } catch (RuntimeException e) { b.append("GL info: ").append(e).append('\n'); }
    b.append("main shader: ").append(sh.isCompiled()).append('\n');
    b.append("water shader: ").append(waterOk).append(waterOk ? "" : "  " + wsh.getLog()).append('\n');
    b.append("sky shader: ").append(skyOk).append(ssh == null ? "  (not loaded: shaders/sky.frag not found from the working folder)" : skyOk ? "" : "  " + ssh.getLog()).append('\n');
    b.append("ground shader: ").append(gsh != null).append(gsh == null ? "  (missing or failed: the ground falls back to one flat texture)" : "").append('\n');
    b.append("water texture: ").append(Art.tex("water") != null).append("  ground textures: ").append(Art.tex("port:S_ground_dirt") != null).append('\n');
    Gdx.app.log("cp", b.toString()); try { Gdx.files.local("cp_gl.txt").writeString(b.toString(), false); } catch (RuntimeException e) { /* read-only folder: the console has it */ }
  }

  // ---- textures ----
  static int pot(int x) { int p = 1; while (p < x) p <<= 1; return p; }
  Texture texture(String key) {
    for (String rk; (rk = Art.RETIRED.poll()) != null; ) { Texture rt = tex.remove(rk); if (rt != null) rt.dispose(); }
    Texture t = tex.get(key); if (t != null) return t;
    if (key.equals("white")) { Pixmap p = new Pixmap(2, 2, Pixmap.Format.RGBA8888); p.setColor(Color.WHITE); p.fill(); t = new Texture(p); p.dispose(); tex.put(key, t); return t; }
    Art.Tex info = Art.tex(key); if (info == null) return texture("white");
    Pixmap p0 = info.png != null ? new Pixmap(info.png, 0, info.png.length) : new Pixmap(Gdx.files.internal(artDir + "/" + info.file)); Pixmap p = p0;
    boolean wrap = info.wrap != Art.CLAMP;
    if (wrap && (pot(p0.getWidth()) != p0.getWidth() || pot(p0.getHeight()) != p0.getHeight())) {      // GLES2 only repeats power-of-two pictures
      p = new Pixmap(pot(p0.getWidth()), pot(p0.getHeight()), Pixmap.Format.RGBA8888); p.setFilter(Pixmap.Filter.BiLinear);
      p.drawPixmap(p0, 0, 0, p0.getWidth(), p0.getHeight(), 0, 0, p.getWidth(), p.getHeight()); p0.dispose();
    }
    boolean mip = wrap && pot(p.getWidth()) == p.getWidth() && pot(p.getHeight()) == p.getHeight() && (key.startsWith("wood:") || key.startsWith("sail:") || key.equals("water"));
    t = new Texture(p, Pixmap.Format.RGBA8888, mip); p.dispose();
    t.setFilter(mip ? Texture.TextureFilter.MipMapLinearLinear : Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
    Texture.TextureWrap w = info.wrap == Art.REPEAT ? Texture.TextureWrap.Repeat : info.wrap == Art.MIRROR ? Texture.TextureWrap.MirroredRepeat : Texture.TextureWrap.ClampToEdge;
    t.setWrap(w, w); tex.put(key, t); return t;
  }

  // ---- far layers of a port island, kept as pictures ----
  static final class FarT { com.badlogic.gdx.graphics.glutils.FrameBuffer fb; long ver = Long.MIN_VALUE; int last; }
  final HashMap<Integer, FarT> far = new HashMap<>(); Mesh farMesh; final float[] farV = new float[6 * Batch2.STRIDE];
  /** the tiles of the far layers: each is drawn into its own texture once (again only when the light, the haze or the zoom changes) and then blitted as one quad instead of hundreds of draw calls and a score of screens of overdraw */
  void drawFar(SceneView sv, int vx, int vy, int vw, int vh) {
    if (sv.farTiles.isEmpty()) return;
    float[] cl = curLight; long lq = (((long) (cl[0] * 64) * 131 + (long) (cl[1] * 64)) * 131 + (long) (cl[2] * 64)); double ppw = vw / sv.viewW; int built = 0, staleBuilt = 0;
    for (int pass = 0; pass < 2; pass++) for (SceneView.FarTile ft : sv.farTiles) {
      if ((pass == 1) != ft.ahead) continue; FarT e = far.get(ft.id); long ver = ft.ver * 1000003L + lq * 31 + Math.round(ppw * 100);
      if (e == null || e.ver != ver) { if (ft.ahead && built > 0) continue; if (e != null && e.fb != null && staleBuilt >= 1) { e.last = frameNo; continue; }      // the light changed: the old picture stays up while the tiles are redone one per frame
        if (e == null) { e = new FarT(); far.put(ft.id, e); } else if (e.fb != null) staleBuilt++; buildFar(e, ft, ppw, vx, vy, vw, vh); e.ver = ver; built++; }
      e.last = frameNo;
    }
    if (far.size() > 8) { Integer old = null; int oldest = Integer.MAX_VALUE; for (Map.Entry<Integer, FarT> en : far.entrySet()) if (en.getValue().last < oldest) { oldest = en.getValue().last; old = en.getKey(); } if (old != null && oldest < frameNo) { FarT d = far.remove(old); if (d.fb != null) d.fb.dispose(); } }
    if (farMesh == null) farMesh = new Mesh(false, 6, 0, attrs);
    sh.bind(); Gdx.gl.glBlendFunc(GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA); sh.setUniformMatrix("u_proj", proj); sh.setUniformf("u_alpha", 1f); sh.setUniformf("u_light", 1f, 1f, 1f);
    for (SceneView.FarTile ft : sv.farTiles) { if (ft.ahead) continue; FarT e = far.get(ft.id); if (e == null || e.fb == null) continue;
      double u0 = (ft.qx0 - ft.x0) / (ft.x1 - ft.x0), u1 = (ft.qx1 - ft.x0) / (ft.x1 - ft.x0); float cf = Color.toFloatBits(1f, 1f, 1f, 1f); int S = Batch2.STRIDE;
      double left = sv.camX - sv.viewW / 2, top = sv.camY - sv.viewH / 2;       // the quad sits on whole screen pixels, so each saved texel lands on one pixel and nothing is blurred by filtering
      double ax = left + Math.round((ft.qx0 - left) * ppw) / ppw, bx = left + Math.round((ft.qx1 - left) * ppw) / ppw, ay = top + Math.round((ft.y0 - top) * ppw) / ppw, by = top + Math.round((ft.y1 - top) * ppw) / ppw;
      double[][] q = { { ax, ay, u0, 1 }, { bx, ay, u1, 1 }, { bx, by, u1, 0 }, { ax, by, u0, 0 } }; int[] ix = { 0, 1, 2, 0, 2, 3 };
      for (int k = 0; k < 6; k++) { double[] c = q[ix[k]]; farV[k * S] = (float) c[0]; farV[k * S + 1] = (float) c[1]; farV[k * S + 2] = (float) c[2]; farV[k * S + 3] = (float) c[3]; farV[k * S + 4] = cf; farV[k * S + 5] = 1f; }
      farMesh.setVertices(farV, 0, 6 * S); e.fb.getColorBufferTexture().bind(0); sh.setUniformi("u_tex", 0); farMesh.render(sh, GL20.GL_TRIANGLES, 0, 6); drawCalls++; vertsDrawn += 6;
    }
    Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
  }
  /** the far layers do not stop at the waterline: the part of each tile below the moving surface is laid over the water again, dim and teal, so the land behind runs on down under the water to the floor in front of it (the front water alone is too opaque to show it) */
  Mesh underMesh; float[] underV = new float[6 * Batch2.STRIDE * 160];
  Mesh fogMesh; float[] fogV;
  /** water fog: the sea is a volume, not a sheet. Below the moving surface everything (the sunken far layers, the sea bed, hulls, the wading captain's legs) fades into deep water colour with depth:
   *  clear at the top, a third gone after ~60 world units, most of it by ~300. Lit by the same light as the sea, so it does not glow at night. */
  void waterFog() {
    double[] XS = cp.draw.WaterGfx.SX, YS = cp.draw.WaterGfx.SY; if (XS == null || XS.length < 2) return; int S = Batch2.STRIDE, cols = XS.length - 1;
    if (fogV == null || fogV.length < cols * 12 * S) { fogV = new float[cols * 12 * S]; if (fogMesh != null) fogMesh.dispose(); fogMesh = new Mesh(false, cols * 12, 0, attrs); }
    double[] dz = { 0, 70, 320 }, al = { 0, 0.20, 0.50 }; float lr = Math.min(1f, curLight[0]), lg = Math.min(1f, curLight[1]), lb = Math.min(1f, curLight[2]); int n = 0;
    for (int i = 0; i < cols; i++) for (int b = 0; b < 2; b++) { double xa = XS[i], xb = XS[i + 1], ya = YS[i] + dz[b], yb = YS[i + 1] + dz[b], yc = YS[i + 1] + dz[b + 1] + (b == 1 ? 900 : 0), yd = YS[i] + dz[b + 1] + (b == 1 ? 900 : 0);
      float c0 = fogCol(al[b], lr, lg, lb), c1 = fogCol(al[b + 1], lr, lg, lb); double[][] q = { { xa, ya, c0 }, { xb, yb, c0 }, { xb, yc, c1 }, { xa, yd, c1 } }; int[] ix = { 0, 1, 2, 0, 2, 3 };
      for (int k = 0; k < 6; k++) { double[] c = q[ix[k]]; int o = n * S; fogV[o] = (float) c[0]; fogV[o + 1] = (float) c[1]; fogV[o + 2] = 0; fogV[o + 3] = 0; fogV[o + 4] = (float) c[2]; fogV[o + 5] = 0f; n++; } }
    sh.bind(); Gdx.gl.glBlendFunc(GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA); sh.setUniformMatrix("u_proj", proj); sh.setUniformf("u_alpha", 1f); sh.setUniformf("u_light", 1f, 1f, 1f);
    texture("white").bind(0); sh.setUniformi("u_tex", 0); fogMesh.setVertices(fogV, 0, n * S); fogMesh.render(sh, GL20.GL_TRIANGLES, 0, n); drawCalls++; vertsDrawn += n;
    Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
  }
  static float fogCol(double a, float lr, float lg, float lb) { return Color.toFloatBits((float) (0.03 * lr * a), (float) (0.16 * lg * a), (float) (0.23 * lb * a), (float) a); }
  void drawFarUnder(SceneView sv, int vx, int vy, int vw, int vh) {
    double[] XS = cp.draw.WaterGfx.SX, YS = cp.draw.WaterGfx.SY; if (sv.farTiles.isEmpty() || farMesh == null || XS == null || XS.length < 2) return;
    if (underMesh == null) underMesh = new Mesh(false, 6 * 160, 0, attrs);
    sh.bind(); Gdx.gl.glBlendFunc(GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA); sh.setUniformMatrix("u_proj", proj); sh.setUniformf("u_alpha", 1f); sh.setUniformf("u_light", 1f, 1f, 1f);
    float a = 0.62f, cf = Color.toFloatBits(0.46f * a, 0.66f * a, 0.72f * a, a); int S = Batch2.STRIDE;
    for (SceneView.FarTile ft : sv.farTiles) { if (ft.ahead) continue; FarT e = far.get(ft.id); if (e == null || e.fb == null) continue;
      double h = ft.y1 - ft.y0, w = ft.x1 - ft.x0; int n = 0;
      for (int i = 0; i + 1 < XS.length && n < 160; i++) { double xa = XS[i], xb = XS[i + 1]; if (xb < ft.qx0 || xa > ft.qx1) continue; xa = Math.max(xa, ft.qx0); xb = Math.min(xb, ft.qx1); if (xb <= xa) continue;
        double ya = Math.max(ft.y0, Math.min(ft.y1, YS[i])), yb = Math.max(ft.y0, Math.min(ft.y1, YS[i + 1]));      // the surface is the top edge: the land is drawn only under the moving waterline
        double[][] q = { { xa, ya, (xa - ft.x0) / w, 1 - (ya - ft.y0) / h }, { xb, yb, (xb - ft.x0) / w, 1 - (yb - ft.y0) / h }, { xb, ft.y1, (xb - ft.x0) / w, 0 }, { xa, ft.y1, (xa - ft.x0) / w, 0 } }; int[] ix = { 0, 1, 2, 0, 2, 3 };
        for (int k = 0; k < 6; k++) { double[] c = q[ix[k]]; int o = (n * 6 + k) * S; underV[o] = (float) c[0]; underV[o + 1] = (float) c[1]; underV[o + 2] = (float) c[2]; underV[o + 3] = (float) c[3]; underV[o + 4] = cf; underV[o + 5] = 1f; } n++; }
      if (n == 0) continue; underMesh.setVertices(underV, 0, n * 6 * S); e.fb.getColorBufferTexture().bind(0); sh.setUniformi("u_tex", 0); underMesh.render(sh, GL20.GL_TRIANGLES, 0, n * 6); drawCalls++; vertsDrawn += n * 6;
    }
    Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
  }
  void buildFar(FarT e, SceneView.FarTile ft, double ppw, int vx, int vy, int vw, int vh) {
    int w = Math.min(8192, (int) Math.round((ft.x1 - ft.x0) * ppw)), h = Math.min(4096, (int) Math.round((ft.y1 - ft.y0) * ppw));
    if (e.fb == null || e.fb.getWidth() != w || e.fb.getHeight() != h) { if (e.fb != null) e.fb.dispose(); e.fb = new com.badlogic.gdx.graphics.glutils.FrameBuffer(Pixmap.Format.RGBA8888, w, h, false); e.fb.getColorBufferTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear); e.fb.getColorBufferTexture().setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge); }
    Batch2 g = ft.geo.get(); com.badlogic.gdx.math.Matrix4 keep = new com.badlogic.gdx.math.Matrix4(proj);
    e.fb.begin(); Gdx.gl.glClearColor(0, 0, 0, 0); Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT); Gdx.gl.glEnable(GL20.GL_BLEND); Gdx.gl.glBlendFuncSeparate(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA, GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA);
    proj.setToOrtho((float) ft.x0, (float) ft.x1, (float) ft.y1, (float) ft.y0, -1, 1); sh.bind(); draw(g, sh, null, 1);
    e.fb.end(vx, vy, vw, vh); proj.set(keep); Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    Cached c = meshes.remove(g); if (c != null && c.mesh != null) c.mesh.dispose();
  }

  // ---- meshes ----
  void upload(Batch2 b, Cached c) {
    if (c.mesh == null || c.cap < b.n) { if (c.mesh != null) c.mesh.dispose(); c.cap = Math.max(b.n + b.n / 4, 256); c.mesh = new Mesh(false, c.cap, 0, attrs); c.version = -1; }
    if (c.version != b.version) {
      if (cp.draw.Atlas.on()) { if (c.pk == null) c.pk = new cp.draw.Atlas.Packed(); cp.draw.Atlas.pack(b, c.pk); c.mesh.setVertices(c.pk.v, 0, b.n * Batch2.STRIDE); }
      else c.mesh.setVertices(b.v, 0, b.n * Batch2.STRIDE);
      c.version = b.version; }
  }
  void draw(Batch2 b, ShaderProgram s, double[] m, double alpha) {
    if (b == null || b.n == 0) return;
    Cached c = meshes.get(b); if (c == null) { c = new Cached(); meshes.put(b, c); } c.lastUsed = frameNo; upload(b, c);
    if (m == null) comb.set(proj); else { setAffine(model, m); comb.set(proj).mul(model); }
    boolean litB = s == sh && lsh != null && b.lit != null && b.litM != null && b.lit.litL != null; boolean sunB = !litB && s == sh && lsh != null && WORLD_LIT && b != uiB && curSun[2] > 0.02f; boolean lsB = litB || sunB; if (lsB) { s = lsh; s.bind(); s.setUniformf("u_map", litB ? 1f : 0f); s.setUniformf("u_sun", curSun[0], curSun[1], curSun[2]); }
    s.setUniformMatrix("u_proj", comb); s.setUniformf("u_alpha", (float) alpha); if (s == sh || s == lsh) s.setUniformf("u_light", curLight[0], curLight[1], curLight[2]);
    if (lsB && !litB) { s.setUniformf("u_lm0", 0f, 0f, 0f); s.setUniformf("u_lm1", 0f, 0f, 0f); texture("white").bind(1); texture("white").bind(2); s.setUniformi("u_lmap", 1); s.setUniformi("u_ldir", 2); Gdx.gl.glActiveTexture(GL20.GL_TEXTURE0); }
    if (litB) { double[] lm = b.litM; s.setUniformf("u_lm0", (float) lm[0], (float) lm[2], (float) lm[4]); s.setUniformf("u_lm1", (float) lm[1], (float) lm[3], (float) lm[5]);
      texture(b.lit.litL).bind(1); texture(b.lit.litD).bind(2); s.setUniformi("u_lmap", 1); s.setUniformi("u_ldir", 2); Gdx.gl.glActiveTexture(GL20.GL_TEXTURE0); }
    for (Batch2.Run r : (cp.draw.Atlas.on() && c.pk != null ? c.pk.runs : b.runs)) { if (r.count == 0) continue;
      if (r.tex.equals("@snow")) { drawSnow(c, r, alpha); s.bind(); continue; }
      if (r.tex.equals("@ice")) { drawIce(c, r, alpha); s.bind(); continue; }
      if (r.tex.equals("@ground")) { drawGround(c, r, alpha); if (s == sh || s == lsh) { s.bind(); } continue; }
      Texture rt0 = texture(r.tex); rt0.bind(0); s.setUniformi("u_tex", 0); if (lsB) s.setUniformf("u_texel", 1f / rt0.getWidth(), 1f / rt0.getHeight()); c.mesh.render(s, GL20.GL_TRIANGLES, r.first, r.count); drawCalls++; vertsDrawn += r.count; }
    if (lsB) sh.bind();
  }
  void drawSnow(Cached c, Batch2.Run r, double alpha) {
    if (nsh == null) return; nsh.bind(); nsh.setUniformMatrix("u_proj", comb); nsh.setUniformf("u_alpha", (float) alpha); nsh.setUniformf("u_light", curLight[0], curLight[1], curLight[2]); nsh.setUniformf("u_time", (float) (iceT % 600));
    c.mesh.render(nsh, GL20.GL_TRIANGLES, r.first, r.count); drawCalls++;
  }
  /** a run of iceberg polygons drawn by the ice shader */
  void drawIce(Cached c, Batch2.Run r, double alpha) {
    if (ish == null) return; ish.bind(); ish.setUniformMatrix("u_proj", comb); ish.setUniformf("u_alpha", (float) alpha); ish.setUniformf("u_light", curLight[0], curLight[1], curLight[2]); ish.setUniformf("u_time", (float) (iceT % 600));
    c.mesh.render(ish, GL20.GL_TRIANGLES, r.first, r.count); drawCalls++;
  }
  static final String[] GROUND = { "port:S_ground_sand", "port:S_ground_dirt", "port:S_ground_rocky", "port:S_ground_stone" };
  /** a run of ground columns: the ground shader blends the four ground pictures per pixel; without it (shader failed) they are drawn as plain dirt */
  void drawGround(Cached c, Batch2.Run r, double alpha) {
    if (gsh == null) { sh.bind(); texture("port:S_ground_dirt").bind(0); sh.setUniformi("u_tex", 0); c.mesh.render(sh, GL20.GL_TRIANGLES, r.first, r.count); return; }
    gsh.bind(); gsh.setUniformMatrix("u_proj", comb); gsh.setUniformf("u_alpha", (float) alpha); gsh.setUniformf("u_time", (float) (iceT % 6000)); gsh.setUniformf("u_tide", (float) cp.draw.WaterGfx.LEVEL); gsh.setUniformf("u_light", curLight[0], curLight[1], curLight[2]);
    float[] sz = new float[8]; for (int i = 0; i < 4; i++) { texture(GROUND[i]).bind(i); gsh.setUniformi(new String[] { "u_sand", "u_dirt", "u_rock", "u_stone" }[i], i); Art.Tex t = Art.tex(GROUND[i]); sz[i * 2] = t == null ? 256 : t.w; sz[i * 2 + 1] = t == null ? 256 : t.h; }
    gsh.setUniform2fv("u_sz", sz, 0, 8); Gdx.gl.glActiveTexture(GL20.GL_TEXTURE0);
    c.mesh.render(gsh, GL20.GL_TRIANGLES, r.first, r.count); drawCalls++;
  }
  /** PIXI matrix {a, b, c, d, tx, ty} -> column-major 4x4 */
  static void setAffine(Matrix4 M, double[] m) {
    M.idt(); M.val[Matrix4.M00] = (float) m[0]; M.val[Matrix4.M10] = (float) m[1]; M.val[Matrix4.M01] = (float) m[2]; M.val[Matrix4.M11] = (float) m[3]; M.val[Matrix4.M03] = (float) m[4]; M.val[Matrix4.M13] = (float) m[5];
  }
  void sweep() {
    if (frameNo % 120 != 0) return;
    for (Iterator<Map.Entry<Batch2, Cached>> it = meshes.entrySet().iterator(); it.hasNext();) { Cached c = it.next().getValue(); if (frameNo - c.lastUsed > 240) { if (c.mesh != null) c.mesh.dispose(); it.remove(); } }
  }

  // ---- water passes ----
  void ensureFbo(int w, int h) {
    if (fbo != null && fw == w && fh == h) return;
    if (fbo != null) fbo.dispose(); fw = w; fh = h; fbo = new FrameBuffer(Pixmap.Format.RGBA8888, w, h, false);
    fbo.getColorBufferTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear); fbo.getColorBufferTexture().setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
  }
  void waterPass(Batch2 b, SceneView sv, double t, boolean back, int vx, int vy, int vw, int vh) {
    if (b.n == 0) return;
    if (!waterOk) { Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA); sh.bind(); draw(b, sh, null, 1); return; }
    ensureFbo(vw, vh);
    fbo.begin(); Gdx.gl.glViewport(0, 0, vw, vh); Gdx.gl.glClearColor(0, 0, 0, 0); Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
    Gdx.gl.glBlendFuncSeparate(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA, GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA);     // premultiplied result
    float[] keep = curLight; curLight = new float[] { 1f, 1f, 1f }; sh.bind(); draw(b, sh, null, 1); curLight = keep;     // the water shader applies the light itself
    fbo.end(vx, vy, vw, vh);
    Gdx.gl.glBlendFunc(GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA);
    wsh.bind(); fbo.getColorBufferTexture().bind(0); wsh.setUniformi("uSampler", 0); texture("water").bind(1); wsh.setUniformi("uTex", 1); Gdx.gl.glActiveTexture(GL20.GL_TEXTURE0);
    wsh.setUniformf("uArea", (float) (sv.camX - sv.viewW / 2), (float) (sv.camY - sv.viewH / 2), (float) sv.viewW, (float) sv.viewH);
    wsh.setUniformf("uTime", (float) t); wsh.setUniformf("uSea", (float) Data.SEA); wsh.setUniformf("uQ", 2f); wsh.setUniformf("uBack", back ? 1f : 0f); wsh.setUniformf("uMul", back ? 1f : (float) sv.waterMul); wsh.setUniformf("uHas", 1f); wsh.setUniformf("uLight", curLight[0], curLight[1], curLight[2]);
    cp.draw.SkyState k = lastSky; if (k == null || !sv.sky) k = cp.draw.SkyState.at(12);
    wsh.setUniformf("uHor", k.hor[0], k.hor[1], k.hor[2]); wsh.setUniformf("uMid", k.mid[0], k.mid[1], k.mid[2]); wsh.setUniformf("uSunC", k.sunC[0], k.sunC[1], k.sunC[2]); wsh.setUniformf("uMoonC", k.moonC[0], k.moonC[1], k.moonC[2]);
    wsh.setUniformf("uSun", k.sunX, k.sunE, sv.sky ? k.sunV : 0f, 0f); wsh.setUniformf("uMoon", k.moonX, k.moonE, sv.sky ? k.moonV : 0f, 0f);
    quad.render(wsh, GL20.GL_TRIANGLE_FAN); drawCalls++;
    Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
  }

  /** draws one frame into the window area (vx, vy, vw, vh) (the 16:9 letterbox); t = game time for the water */
  public void render(SceneView sv, Ui ui, double t, int vx, int vy, int vw, int vh) {
    iceT = t;
    frameNo++; drawCalls = 0; vertsDrawn = 0; mc = 0; mv = 0; if (perf) { Gdx.gl.glFinish(); tp = System.nanoTime(); }
    boolean useSky = sv.sky && skyOk; cp.Weather wx = sv.weather; cp.draw.SkyState sky = cp.draw.SkyState.at(sv.hour); if (sv.sky && wx != null) sky = sky.storm(wx.darkness(), wx.flash); lastSky = sky;
    float[] hc = useSky ? sky.hor : new float[] { 150 / 255f, 200 / 255f, 235 / 255f };
    Gdx.gl.glViewport(vx, vy, vw, vh); Gdx.gl.glClearColor(hc[0], hc[1], hc[2], 1); Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
    curLight = sv.sky ? sky.light : new float[] { 1f, 1f, 1f }; uiB = ui.rects;
    { double[] sd = cp.draw.LightField.dirOf(sky.sunV > 0.05f ? sky.sunX : sky.moonX, sky.sunV > 0.05f ? sky.sunE : sky.moonE); float stg = sv.sky ? Math.min(1f, sky.sunV > 0.05f ? sky.sunV : sky.moonV * 0.35f) : 0f; curSun = new float[] { (float) sd[0], (float) sd[1], stg * (1f - 0.8f * (sv.weather != null ? (float) Math.min(1, sv.weather.darkness()) : 0f)) }; }
    Gdx.gl.glEnable(GL20.GL_BLEND); Gdx.gl.glDisable(GL20.GL_DEPTH_TEST); Gdx.gl.glDisable(GL20.GL_CULL_FACE);
    Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    double hw = sv.viewW / 2, hh = sv.viewH / 2;
    proj.setToOrtho((float) (sv.camX - hw), (float) (sv.camX + hw), (float) (sv.camY + hh), (float) (sv.camY - hh), -1, 1);       // world y runs down
    if (useSky) {                                   // the sky: one full-screen pass behind everything
      Gdx.gl.glDisable(GL20.GL_BLEND); ssh.bind();
      ssh.setUniformf("uArea", (float) (sv.camX - sv.viewW / 2), (float) (sv.camY - sv.viewH / 2), (float) sv.viewW, (float) sv.viewH);
      ssh.setUniformf("uTime", (float) t); ssh.setUniformf("uSea", (float) Data.SEA); ssh.setUniformf("uQ", sv.skyQ);
      ssh.setUniformf("uZen", sky.zen[0], sky.zen[1], sky.zen[2]); ssh.setUniformf("uMid", sky.mid[0], sky.mid[1], sky.mid[2]); ssh.setUniformf("uHor", sky.hor[0], sky.hor[1], sky.hor[2]);
      ssh.setUniformf("uSunC", sky.sunC[0], sky.sunC[1], sky.sunC[2]); ssh.setUniformf("uMoonC", sky.moonC[0], sky.moonC[1], sky.moonC[2]); ssh.setUniformf("uCLit", sky.cLit[0], sky.cLit[1], sky.cLit[2]); ssh.setUniformf("uCSh", sky.cSh[0], sky.cSh[1], sky.cSh[2]);
      ssh.setUniformf("uSun", sky.sunX, sky.sunE, sky.sunV, 0f); ssh.setUniformf("uMoon", sky.moonX, sky.moonE, sky.moonV, sky.moonF); ssh.setUniformf("uMisc", sky.stars, sky.glow, sky.cover);
      wx.pack(cl0, cl1); ssh.setUniform4fv("uCl0", cl0, 0, 48); ssh.setUniform4fv("uCl1", cl1, 0, 48);
      ssh.setUniformf("uWx", (float) wx.darkness(), (float) wx.rain(), (float) wx.fog, (float) wx.flash); ssh.setUniformf("uWy", (float) wx.baseK(), (float) wx.veil(), 0f, 0f);
      ssh.setUniformf("uBolt", (float) wx.boltX, (float) wx.boltSeed, (float) wx.bolt(), (float) wx.boltLen);
      quad.render(ssh, GL20.GL_TRIANGLE_FAN); drawCalls++; Gdx.gl.glEnable(GL20.GL_BLEND);
    }
    mark(0);
    if (sv.back.n > 0) { sh.bind(); draw(sv.back, sh, null, 1); }
    drawFar(sv, vx, vy, vw, vh);
    waterPass(sv.waterBack, sv, t, true, vx, vy, vw, vh);
    mark(1); sh.bind(); draw(sv.shadow, sh, null, 1);
    draw(sv.critters, sh, null, 1);
    for (SceneView.ShipDraw d : sv.ships) { double a = d.alpha / 255; draw(d.v.stat, sh, d.v.model, a); draw(d.v.dyn, sh, null, a); }
    draw(sv.shade, sh, null, 1);
    draw(sv.top, sh, null, 1);
    curLight = new float[] { 1f, 1f, 1f }; Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE); draw(sv.add, sh, null, 1);
    Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    draw(sv.shots, sh, null, 1); curLight = sv.sky ? sky.light : curLight; draw(sv.puffs, sh, null, 1);
    mark(2); waterPass(sv.waterFront, sv, t, false, vx, vy, vw, vh); drawFarUnder(sv, vx, vy, vw, vh); waterFog(); mark(3);
    curLight = new float[] { 1f, 1f, 1f };
    if (sv.sky && rsh != null && wx != null && wx.rain() > 0.02) {                // the rain, over the sea and the ships, under the interface
      Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA); rsh.bind(); float k = 0.55f + 0.45f * (float) (1 - wx.darkness());
      rsh.setUniformf("uTime", (float) t); rsh.setUniformf("uRain", (float) wx.rain()); rsh.setUniformf("uSlant", 0.14f + 0.03f * (float) wx.sev); rsh.setUniformf("uAsp", 16f / 9f); int pc = wx.precip(); rsh.setUniformf("uSnow", pc == 6 ? 1f : 0f); rsh.setUniformf("uKind", pc);
      rsh.setUniformf("uTint", Math.min(1f, sky.hor[0] * 0.5f + 0.40f * k), Math.min(1f, sky.hor[1] * 0.5f + 0.44f * k), Math.min(1f, sky.hor[2] * 0.5f + 0.50f * k));
      quad.render(rsh, GL20.GL_TRIANGLE_FAN); drawCalls++; Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }
    // HUD in the game's 1280 x 720 screen units
    Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA); sh.bind();
    proj.setToOrtho(0, 1280, 720, 0, -1, 1); draw(ui.rects, sh, null, 1);
    sb.getProjectionMatrix().setToOrtho2D(0, 0, 1280, 720); sb.begin();
    ui.fitTexts();
    for (Ui.Text x : ui.texts) {
      BitmapFont f = x.head ? titleFont : font;
      f.getData().setScale((float) (x.size / 15.0 * fontK)); f.setColor((float) (x.col[0] / 255), (float) (x.col[1] / 255), (float) (x.col[2] / 255), 1);
      float ly = 0; for (String line : x.s.split("\n")) {
        gl.setText(f, line); f.draw(sb, line, (float) (x.center ? x.x - gl.width / 2 : x.x), (float) (720 - x.y) - ly); ly += f.getLineHeight();
      }
    }
    sb.end();
    mark(4);
    if (perf) { sb.begin(); font.getData().setScale(0.8f); font.setColor(1f, 1f, 0.4f, 1f); float ly = 0; for (String line : perfTxt.split("\n")) { font.draw(sb, line, 12, 706 - ly); ly += font.getLineHeight(); } sb.end(); }
    mark(5); perfFrame(sv); sweep();
  }

  public void dispose() {
    for (Texture t : tex.values()) t.dispose(); for (Cached c : meshes.values()) if (c.mesh != null) c.mesh.dispose();
    for (FarT f : far.values()) if (f.fb != null) f.fb.dispose(); if (farMesh != null) farMesh.dispose();
    if (fbo != null) fbo.dispose(); sh.dispose(); wsh.dispose(); sb.dispose(); font.dispose(); if (titleFont != font) titleFont.dispose(); quad.dispose();
  }
}
