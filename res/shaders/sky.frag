#ifdef GL_ES
precision highp float;
#endif
// Cannon Pool sky: gradient, sun / moon, stars and clouds for five times of day.
// uTod: 0 day, 1 evening, 2 morning, 3 night, 4 midnight.  uQ: 0 simple, 1 mid, 2 fancy.
varying vec2 vTextureCoord;
uniform vec4 uArea;      // world rectangle seen by the screen: x, y, w, h
uniform float uTime, uSea, uQ;
uniform vec3 uZen, uMid, uHor, uSunC, uMoonC, uCLit, uCSh;
uniform vec4 uSun, uMoon;      // x across the screen (0..1), height above the horizon (screen heights), visibility; uMoon.w: the lunar cycle (0 new, 0.5 full, 1 new again)
uniform vec3 uMisc;            // stars, glow, cloud cover
uniform vec4 uCl0[12];         // the weather's clouds: x (px from the middle), base (px over the horizon), size (px), type
uniform vec4 uCl1[12];         // alpha, seed
uniform vec4 uWx;              // storm darkness, rain, mist, lightning flash
uniform vec4 uWy;              // how much of the old cloud layers show, how much the sun is veiled
uniform vec4 uBolt;            // x across the screen, seed, brightness now, length

float h21(vec2 p) { p = fract(p * vec2(123.34, 456.21)); p += dot(p, p + 45.32); return fract(p.x * p.y); }
float vn(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
  return mix(mix(h21(i), h21(i + vec2(1.0, 0.0)), f.x), mix(h21(i + vec2(0.0, 1.0)), h21(i + vec2(1.0, 1.0)), f.x), f.y); }
// one crater on the moon, lit from the side of the sun: the rim on the lit side is bright, the far wall in shadow, the floor a little darker
float crater(vec2 p, vec2 c, float r, vec2 L) { vec2 v = (p - c) / r; float d = length(v); float rim = smoothstep(0.70, 1.0, d) * (1.0 - smoothstep(1.0, 1.35, d)); return rim * dot(normalize(v + 0.0001), L) * 0.16 - (1.0 - smoothstep(0.0, 1.0, d)) * 0.06; }
float fbm(vec2 p, float oct) {
  float a = 0.5, s = 0.0;
  for (int i = 0; i < 5; i++) { if (float(i) >= oct) break; s += a * vn(p); p = p * 2.03 + vec2(17.1, 9.2); a *= 0.5; }
  return s;
}


// ---------------------------------------------------------------------------------------------------------------------------------
// the cloud kinds (see cp.Weather): a density 0..1 for a point (px across, ay = height over the horizon in px) of cloud i. Decks cover the sky, the others are single clouds.
float band(float y, float a, float b, float f) { return smoothstep(a, a + f, y) * (1.0 - smoothstep(b - f, b, y)); }
float cells(vec2 g, float sd) { vec2 id = floor(g), f = fract(g); vec2 j = vec2(h21(id + sd), h21(id + 3.7 + sd)) - 0.5; return clamp(1.0 - 2.0 * length(f - 0.5 - j * 0.45), 0.0, 1.0); }
float cumul(vec2 p, float sd, float oct) {                       // a bumpy dome standing on a flat base (p in cloud sizes, y up from the base)
  float n = fbm(p * 2.6 + sd, oct);
  float d1 = length(vec2(p.x * 0.85, (p.y - 0.42) * 1.15)) + (n - 0.5) * 0.55;
  float d2 = length(vec2((p.x - 0.55) * 1.3, (p.y - 0.22) * 1.5)) + (fbm(p * 3.1 + sd + 9.0, oct) - 0.5) * 0.5;
  float d3 = length(vec2((p.x + 0.5) * 1.4, (p.y - 0.18) * 1.6)) + (fbm(p * 3.3 + sd + 4.0, oct) - 0.5) * 0.5;
  return max(smoothstep(0.62, 0.38, d1), max(smoothstep(0.62, 0.38, d2), smoothstep(0.62, 0.38, d3))) * smoothstep(-0.03, 0.05, p.y);
}
float tube(float px, float ay, float cy, float R, float len, float sd, float oct) {          // a rolled cloud: a long horizontal tube, swelling and thinning, with a turning surface
  float rv = R * (0.75 + 0.5 * fbm(vec2(px / (R * 14.0) + sd, 3.0), 3.0));
  float yc = cy + R * 0.9 * (fbm(vec2(px / (R * 10.0) + sd * 3.0, 7.0), 3.0) - 0.5);
  float t = (ay - yc) / rv + (fbm(vec2(px / (R * 1.8) + sd, ay / (R * 1.2)), oct) - 0.5) * 0.55;
  float body = clamp(1.0 - t * t, 0.0, 1.0); float ends = smoothstep(len, len * 0.45, abs(px));
  float tex = 0.7 + 0.3 * fbm(vec2(px / (R * 1.6) + sd, t * 1.2 + px / (R * 9.0)), oct);
  return smoothstep(0.0, 0.6, body) * ends * tex;
}
float dens(int ty, float px, float ay, float size, float base, float sd, float oct) {
  if (ty == 0) { float w = fbm(vec2(px / 900.0 + sd, ay / 160.0), 3.0) * 2.2; float n = fbm(vec2(px / 650.0 + sd * 7.1, ay / 42.0 + sin(px * 0.004 + sd) * 1.2 + w), oct); return smoothstep(0.50, 0.80, n) * band(ay, 280.0, 640.0, 90.0) * 0.6; }
  if (ty == 1) { vec2 pg = vec2(px, ay); vec2 wp = (vec2(fbm(pg / 300.0 + sd, 3.0), fbm(pg / 300.0 + sd + 5.0, 3.0)) - 0.5) * 70.0;
    float m = smoothstep(0.42, 0.7, fbm(pg / 380.0 + sd, 3.0));
    float c = max(cells((pg + wp) / 24.0 + sd, sd) * (0.7 + 0.6 * vn(pg / 90.0 + sd)), 0.75 * cells((pg + wp * 1.3) / 12.5 + sd + 4.0, sd + 2.0));
    return m * max(smoothstep(0.1, 0.5, c), 0.18) * band(ay, 260.0, 560.0, 70.0) * 0.7; }
  if (ty == 2) { return (0.26 + 0.14 * fbm(vec2(px / 700.0 + sd, ay / 220.0), 3.0)) * smoothstep(30.0, 300.0, ay); }
  if (ty == 3) { float m = smoothstep(0.30, 0.58, fbm(vec2(px / 520.0 + sd, ay / 200.0), 3.0)); return smoothstep(0.48, 0.72, fbm(vec2(px / 110.0 + sd, ay / 46.0), oct)) * m * band(ay, 150.0, 430.0, 90.0) * 0.8; }
  if (ty == 4) { return (0.52 + 0.2 * fbm(vec2(px / 520.0 + sd, ay / 200.0), 3.0)) * smoothstep(60.0, 220.0, ay); }
  if (ty == 5) { float top = 150.0 + 90.0 * fbm(vec2(px / 600.0 + sd, 1.0), 3.0); return smoothstep(0.0, 40.0, ay) * (1.0 - smoothstep(top * 0.6, top, ay)) * (0.62 + 0.3 * fbm(vec2(px / 260.0 + sd, ay / 60.0), 3.0)); }
  if (ty == 6) { return smoothstep(0.45, 0.66, fbm(vec2(px / 240.0 + sd, ay / 66.0), oct)) * band(ay, 50.0, 250.0, 50.0) * 0.85; }
  if (ty == 7) { float bot = 24.0 + 60.0 * fbm(vec2(px / 260.0 + sd, 2.0), 3.0); return smoothstep(bot, bot + 46.0, ay) * (0.82 + 0.18 * fbm(vec2(px / 200.0 + sd, ay / 120.0), 3.0)); }
  float x = px / size, y = (ay - base) / size;
  if (ty == 8) return cumul(vec2(x, y), sd, oct);
  if (ty == 9) {                                                  // the thunderhead: a stack of billows (cauliflower tower) crowned by a flat anvil
    if (y < -0.02 || y > 2.45) return 0.0;
    float n = fbm(vec2(x * 3.0 + sd, y * 2.0), oct) - 0.5; float d = 0.0;
    for (int k = 0; k < 7; k++) { float fk = float(k); float hh = h21(vec2(fk + 1.0, sd)), h2 = h21(vec2(fk + 9.0, sd));
      float cy = 0.18 + fk * 0.27 + (hh - 0.5) * 0.12; float cx = (h2 - 0.5) * 0.30 * (0.6 + fk * 0.15) + 0.04 * sin(fk * 1.7 + sd); float r = 0.30 + 0.035 * fk + hh * 0.08;
      float q = length(vec2(x - cx, (y - cy) * 1.05)) / r + (fbm(vec2(x * 5.0 + fk * 3.1 + sd, y * 5.0), oct) - 0.5) * 0.55;
      d = max(d, smoothstep(1.0, 0.62, q)); }
    float anv = smoothstep(1.0, 0.45, length(vec2(x / 1.55 * (1.0 + 0.5 * n), (y - 2.02) / 0.19)) + (fbm(vec2(x * 4.0 + sd, y * 6.0), oct) - 0.5) * 0.5);
    float lowE = 240.0 + 70.0 * (fbm(vec2(px / 260.0 + sd, 4.0), 3.0) - 0.5); float ceil = smoothstep(lowE, lowE + 70.0, ay) * smoothstep(size * 4.6, size * 2.4, abs(px) + (fbm(vec2(px / 200.0 + sd, 6.0), 3.0) - 0.5) * size) * (0.85 + 0.15 * fbm(vec2(px / 120.0 + sd, ay / 90.0), 3.0));   // the anvil seen from below: a ceiling over most of the sky
    return max(max(d, anv * 0.95), ceil * 0.92) * smoothstep(0.0, 0.05, y);
  }
  if (ty == 10) { float m = smoothstep(0.30, 0.58, fbm(vec2(px / 520.0 + sd, ay / 200.0), 3.0)); float r = 0.5 + 0.5 * sin((px * 0.92 + ay * 0.38) / 24.0 + fbm(vec2(px / 200.0, ay / 90.0), 3.0) * 4.0);
    return smoothstep(0.35, 0.6, fbm(vec2(px / 160.0 + sd, ay / 70.0), oct)) * m * (0.4 + 0.6 * r) * band(ay, 150.0, 420.0, 90.0) * 0.9; }
  if (ty == 11) { vec2 pg = vec2(px, ay); vec2 wp = (vec2(fbm(pg / 240.0 + sd, 3.0), fbm(pg / 240.0 + sd + 5.0, 3.0)) - 0.5) * 90.0;
    float l = smoothstep(0.32, 0.5, fbm(vec2(px / 350.0 + sd, ay / 100.0), 3.0));
    float hc = cells((pg + wp) / 46.0 + sd, sd) * (0.6 + 0.8 * vn(pg / 120.0 + sd)); float h = mix(0.30, 1.0, smoothstep(0.30, 0.62, 1.0 - hc * 1.1));
    return l * h * band(ay, 110.0, 300.0, 60.0) * 0.9; }
  if (ty == 12) {                                                 // lens-shaped plates piled up over a peak
    float d = 0.0; for (int k = 0; k < 3; k++) { float fk = float(k); vec2 c = vec2(x - (fk - 1.0) * 0.12, (y - fk * 0.17) * 3.4); float q = length(c) + (fbm(vec2(x * 7.0 + sd, fk * 3.0), 3.0) - 0.5) * 0.14; d = max(d, smoothstep(0.55 - fk * 0.07, 0.28 - fk * 0.07, q)); }
    return d * (0.9 + 0.1 * fbm(vec2(px / 30.0 + sd, ay / 14.0), 3.0)); }
  if (ty == 13) { float w = fbm(vec2(px / 210.0 + sd, ay / 110.0), oct); float wave = w + 0.18 * sin(px / 70.0 + 5.0 * w); float mk = smoothstep(0.2, 0.5, fbm(vec2(px / 520.0 + sd * 3.0, ay / 300.0), 3.0));
    return smoothstep(0.36, 0.66, wave) * band(ay, 60.0, 320.0, 120.0) * mk * 0.92; }
  if (ty == 14) {                                                 // pouches hanging from a dark base
    float s0 = size / 5.5; float ci = floor(px / s0); float d = 0.0;
    for (int k = -1; k <= 1; k++) { float c = ci + float(k); float hh = h21(vec2(c, sd)); float cx = (c + 0.5) * s0 + (hh - 0.5) * s0 * 0.35; float r = s0 * (0.42 + 0.25 * hh); float cy = base - r * (0.75 + hh * 0.7);
      float rr = length(vec2(px - cx, (ay - cy) * 0.78)) / r + (fbm(vec2(px / 40.0 + sd, ay / 40.0), 3.0) - 0.5) * 0.35; d = max(d, pow(clamp(1.0 - rr * rr, 0.0, 1.0), 0.55)); }
    float slab = band(ay, base - 2.0, base + 36.0 + 20.0 * fbm(vec2(px / 120.0 + sd, 1.0), 3.0), 26.0) * smoothstep(size * 1.7, size * 1.0, abs(px) + (fbm(vec2(px / 90.0 + sd, 5.0), 3.0) - 0.5) * size * 0.4);
    return max(d * smoothstep(size * 1.6, size * 1.0, abs(px)), slab * 0.3);
  }
  if (ty == 15) {                                                 // arcus shelf: a long low wedge, ragged, with layered ledges
    float hgt = 0.09 + 0.05 * (1.0 - smoothstep(0.0, 0.5, abs(x))); float t = y / hgt; if (t < -0.2 || t > 1.2) return 0.0;
    float rag = fbm(vec2(x * 7.0 + sd, y * 14.0), oct) - 0.5; float st = 0.78 + 0.22 * fbm(vec2(x * 3.0 + sd, y * 40.0), 3.0);
    return smoothstep(0.5, 0.2, abs(x) + rag * 0.25) * smoothstep(1.0, 0.55, t + rag * 0.5) * smoothstep(-0.1, 0.35, t + rag * 0.4) * st;
  }
  if (ty == 16) return tube(px, ay, base + 14.0 * sin(px / 260.0 + sd), 0.028 * size, size * 0.5, sd, oct);
  if (ty == 17) {                                                 // wall cloud: a ragged lowering hanging from the base
    float n = fbm(vec2(x * 4.5 + sd, y * 5.0), oct) - 0.5; float q = length(vec2(x / 0.50, (y + 0.15) / 0.20)) + n * 0.8;
    return smoothstep(1.0, 0.55, q) * smoothstep(0.04, -0.03, y);
  }
  if (ty == 18) {                                                 // tail cloud: broken tapering strands feeding the wall
    float d = 0.0;
    for (int k = 0; k < 3; k++) { float fk = float(k); float nn = fbm(vec2(x * 6.0 + sd + fk * 5.0, fk), 3.0) - 0.5;
      float yc = -0.02 - 0.035 * fk + 0.14 * (0.25 - x) * (0.4 + 0.3 * fk) + nn * 0.05;
      float th = max(0.004, (0.012 + 0.032 * (1.0 - fk * 0.25)) * smoothstep(-0.55, 0.15, x) * (1.0 - smoothstep(0.2, 0.5, x)) * (0.6 + 0.8 * (nn + 0.5)));
      float brk = smoothstep(0.30, 0.55, fbm(vec2(x * 7.0 + sd + fk * 3.0, 2.0 + fk), 3.0) + 0.25);
      d = max(d, smoothstep(th, th * 0.15, abs(y - yc)) * brk); }
    return d * smoothstep(0.52, 0.38, abs(x));
  }
  if (ty == 19) {                                                 // funnel: a thin ragged cone down to the sea
    float v = (base - ay) / base; if (v < 0.0 || v > 1.06) return 0.0; float wv = mix(0.20, 0.022, pow(clamp(v, 0.0, 1.0), 0.65)); float off = sin(v * 3.2 + sd) * 0.05 + v * 0.10 + (fbm(vec2(v * 6.0 + sd, 1.0), 3.0) - 0.5) * 0.04;
    float nz = fbm(vec2((x - off) * 14.0 + sd, v * 9.0), oct);
    float c = smoothstep(wv * (1.0 + 0.5 * (nz - 0.5)), wv * 0.1, abs(x - off)) * (0.7 + 0.3 * nz) * smoothstep(0.0, 0.12, v);
    float spray = smoothstep(0.16, 0.0, abs(x - off - 0.02) * 2.0) * smoothstep(0.10, 0.0, abs(ay - 6.0) / size) * 0.6;
    return max(c * (1.0 - smoothstep(1.0, 1.06, v)), spray);
  }
  if (ty == 20) {                                                 // banner: a plume streaming from the summit (the peak itself is drawn apart)
    float ph = size * 0.85; float u = px / (size * 1.5); if (u < 0.0 || u > 1.0) return 0.0;
    float cy = ph - u * 26.0 + 12.0 * sin(u * 5.0 + sd); float n = fbm(vec2(u * 7.0 + sd, ay / 24.0), oct); float th = max(1.0, size * 0.15 * (0.30 + 0.9 * u) * (1.0 - smoothstep(0.55, 1.0, u)) * (0.65 + 0.7 * fbm(vec2(u * 5.0 + sd, 3.0), 3.0)));
    return smoothstep(th, th * 0.15, abs(ay - cy) + (n - 0.5) * th * 0.8) * 0.95 * smoothstep(0.0, 0.04, u);
  }
  if (ty == 21) return tube(px, ay, base + 10.0 * sin(px / 700.0 + sd) + px * px * 0.00001, 22.0, 2000.0, sd, oct);
  if (ty == 22) { float m = fbm(vec2(px / 260.0 + sd, ay / 70.0), oct); float l = smoothstep(0.48, 0.66, m + 0.25 * sin(px / 120.0 + m * 5.0)); return l * band(ay, 250.0, 470.0, 70.0) * 0.85; }
  return 0.0;
}
// how dark a kind is (0 normal, 1 black): the storm kinds are dark, the high thin ones are white
float darkOf(int ty, float px, float ay, float size, float base) {
  float y = (ay - base) / size;
  if (ty == 7) return 0.30; if (ty == 9) return 0.7 * pow(1.0 - clamp(y / 2.3, 0.0, 1.0), 1.4); if (ty == 14) return 0.25 + 0.3 * smoothstep(base - 30.0, base, ay); if (ty == 15 || ty == 17) return 0.85; if (ty == 16) return 0.35; if (ty == 18) return 0.7;
  if (ty == 19) return 0.35; if (ty == 13) return 0.45; if (ty == 4) return 0.3; if (ty == 5) return 0.2; if (ty == 11) return 0.2; if (ty == 3 || ty == 10) return 0.1; if (ty == 6) return 0.2; if (ty == 12) return 0.0; return 0.0;
}

// ---------------------------------------------------------------------------------------------------------------------------------
// FANCY clouds: every cloud is a thin virtual slab marched in 6 steps along the view ray. The kind's 2D shape is its coverage; the depth profile, the 3D noise that erodes it
// (it moves through its 3rd axis, so the clouds boil and dissolve instead of sliding), Beer-Lambert absorption, a short march toward the sun for self-shadow and a
// Henyey-Greenstein phase for the silver lining are added in 3D.
float h31(vec3 p) { p = fract(p * vec3(0.1031, 0.1030, 0.0973)); p += dot(p, p.yxz + 33.33); return fract((p.x + p.y) * p.z); }
float vn3(vec3 p) { vec3 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
  return mix(mix(mix(h31(i), h31(i + vec3(1.0, 0.0, 0.0)), f.x), mix(h31(i + vec3(0.0, 1.0, 0.0)), h31(i + vec3(1.0, 1.0, 0.0)), f.x), f.y),
                 mix(mix(h31(i + vec3(0.0, 0.0, 1.0)), h31(i + vec3(1.0, 0.0, 1.0)), f.x), mix(h31(i + vec3(0.0, 1.0, 1.0)), h31(i + vec3(1.0, 1.0, 1.0)), f.x), f.y), f.z); }
float fb3(vec3 p) { return 0.62 * vn3(p) + 0.38 * vn3(p * 2.11 + 7.1); }
float extOf(int ty) { if (ty <= 2 || ty == 22) return 1.5; if (ty == 7 || ty == 9 || ty == 14 || ty == 15 || ty == 17 || ty == 18) return 6.0; if (ty == 8 || ty == 12 || ty == 16 || ty == 19 || ty == 21) return 4.5; return 3.0; }
float eroOf(int ty) { if (ty == 8 || ty == 9 || ty == 14 || ty == 17) return 0.85; if (ty == 12 || ty == 15 || ty == 16 || ty == 21 || ty == 22) return 0.4; if (ty <= 2) return 0.5; return 0.65; }
float profOf(int ty, float z) { if (ty <= 2 || ty == 22) return 0.55 + 0.3 * sin(z * 3.14159); if (ty == 7 || ty == 4 || ty == 5) return 0.75 + 0.25 * sin(z * 3.14159); return pow(max(sin(z * 3.14159), 0.0), 0.55); }
float hg(float c, float g) { return (1.0 - g * g) / pow(max(1.0 + g * g - 2.0 * g * c, 0.02), 1.5); }
vec3 h33(vec3 p) { p = fract(p * vec3(0.1031, 0.1030, 0.0973)); p += dot(p, p.yxz + 33.33); return fract((p.xxy + p.yzz) * p.zyx); }
float wor3(vec3 p) {                                              // cellular noise (nearest feature point, 8 candidate cells): 1 in the middle of a billow, 0 in the creases between them
  vec3 i = floor(p), f = fract(p); vec3 b = i + step(0.5, f) - 1.0; float d = 2.0;
  for (int a = 0; a < 2; a++) for (int bb = 0; bb < 2; bb++) for (int c = 0; c < 2; c++) { vec3 cell = b + vec3(float(a), float(bb), float(c)); vec3 r = cell + h33(cell) - p; d = min(d, dot(r, r)); }
  return 1.0 - clamp(sqrt(d) * 1.15, 0.0, 1.0);
}
// the density of one point of the volume: the coverage shape eaten away by billows (cellular) and, finer, by wisps; thin parts are eroded most, cores stay solid
float cdens(float shp, float ero, vec3 q) {
  float wb = 0.6 * wor3(q) + 0.4 * wor3(q * 2.3 + 3.1);
  float pw = mix(wb, 1.0, 0.35 * vn3(q * 0.6 + 5.0));              // perlin-worley: a smooth carrier lifts some billows
  float r = clamp(shp * 1.25 - ero * (1.0 - pw) * 1.15, 0.0, 1.0);
  r = clamp(r - 0.16 * ero * (1.0 - wor3(q * 4.9 + 9.0)) * (1.0 - r), 0.0, 1.0);
  return r * r * (3.0 - 2.0 * r);
}
vec4 cmarch(int ty, vec2 pos, float size, float cover, float sd, float lit, float dk, vec3 amb, vec3 sunL, vec2 toS, float cosT, float zoff) {
  cover *= 0.82 + 0.36 * vn3(vec3(pos / 420.0, uTime * 0.03 + sd));      // condensation: thin parts appear out of clear air and fade back
  float ero = eroOf(ty), ext = extOf(ty);
  vec3 pc = vec3(pos / 90.0, uTime * 0.02 + sd); float e = 0.5;           // curl advection: a divergence-free swirl bends the coordinates the noise is read at
  vec2 curl = vec2(vn3(pc + vec3(0.0, e, 0.0)) - vn3(pc - vec3(0.0, e, 0.0)), -(vn3(pc + vec3(e, 0.0, 0.0)) - vn3(pc - vec3(e, 0.0, 0.0)))) * 0.5;
  float up = (ty == 8 || ty == 9) ? uTime * 9.0 : 0.0;                    // the towers boil upward
  float ns = clamp(size * 0.075, 62.0, 130.0); vec3 q0 = vec3(pos.x / ns, (pos.y - up) / ns, sd * 0.37) + vec3(curl, 0.0);
  float T = 1.0; vec3 Lc = vec3(0.0); const float N = 24.0; float dz = 1.0 / N; float macro = mix(0.78, 1.0, lit);
  float ph = hg(cosT, 0.5) * 0.7 + hg(cosT, -0.25) * 0.3; ph = 0.45 + 0.4 * min(ph, 2.6);
  for (int k = 0; k < 24; k++) {
    float z = (float(k) + 0.5) * dz; float shp = cover * profOf(ty, z); if (shp < 0.02) continue;
    vec3 q = q0 + vec3(toS * (z - 0.5) * -0.55, z * 1.7 + uTime * 0.06 + zoff);          // a little shear with depth gives the volume parallax
    float rho = cdens(shp, ero, q); if (rho < 0.01) continue;
    float od = 0.0;                                                        // short march toward the sun: the cloud's own shadow
    for (int m = 1; m <= 3; m++) { float dd = float(m) * 0.09; vec3 qs = q + vec3(toS * dd * 1.6, dd * 1.1); od += cdens(cover * profOf(ty, clamp(z + dd * 0.6, 0.0, 1.0)), ero, qs) * dd; }
    float tr = exp(-od * ext * 1.5); float shade = (tr * 0.8 + 0.2 * exp(-od * ext * 0.3)) * macro * (0.55 + 0.45 * (1.0 - exp(-rho * ext * 2.2)));   // beer + powder
    float a = 1.0 - exp(-rho * ext * 0.62 * dz * 1.9);
    vec3 sc = amb * (1.0 - 0.55 * dk) * (0.42 + 0.58 * z) + sunL * shade * ph * (1.0 - 0.6 * dk);
    Lc += T * a * sc; T *= 1.0 - a; if (T < 0.03) break;
  }
  return vec4(Lc, 1.0 - T);
}

void main() {
  vec2 uv = vTextureCoord;                                   // 0..1, v runs down the screen like the world
  vec2 w = uArea.xy + uv * uArea.zw;
  vec2 cam = uArea.xy + uArea.zw * 0.5;
  float hz = (uSea - uArea.y) / uArea.w;                     // screen v of the horizon (may be off screen)
  float up = (hz - uv.y);                                    // > 0 above the horizon, in screen heights
  float g = clamp(up / max(hz, 0.35), 0.0, 1.0);             // 0 at the horizon .. 1 high in the sky
  float asp = uArea.z / uArea.w;
  // The sky is infinitely far: sun, moon, stars and clouds are fixed to the SCREEN and never move or scale when the camera zooms
  // (clouds only slide slowly with panning). hzr is the reference horizon height on the screen they are laid out against.
  float hzr = 0.62; vec2 sc0 = (uv - vec2(0.5)) * vec2(1280.0, 720.0); float gC = clamp((hzr - uv.y) / hzr, 0.0, 1.0);

  vec3 zen = uZen, mid = uMid, hor = uHor, sunC = uSunC, cLit = uCLit, cSh = uCSh;
  float stars = uMisc.x, glowK = uMisc.y, cover = uMisc.z;
  vec3 col = mix(hor, mid, smoothstep(0.0, 0.35, g)); col = mix(col, zen, smoothstep(0.25, 1.0, g));
  if (up < 0.0) col = hor;
  float above = step(0.0, up);

  // sun and moon sit on the screen: x across, height above the horizon (they cross the sky as the hours pass)
  vec2 pp = vec2(uv.x * asp, uv.y);
  vec2 sp0 = vec2(uSun.x * asp, max(hzr - uSun.y, 0.03)), mp0 = vec2(uMoon.x * asp, max(hzr - uMoon.y, 0.03));
  float sd = length(pp - sp0), md = length(pp - mp0);
  float sr = 0.030 + 0.020 * (1.0 - clamp(uSun.y / 0.4, 0.0, 1.0)), mr = 0.034;       // the sun looks bigger low on the horizon
  float sglow = exp(-sd * 5.0) * glowK * uSun.z * (uQ > 0.5 ? 1.0 : 0.6) * (1.0 - 0.7 * uWy.y);
  float mglow = exp(-md * 9.0) * 0.30 * (0.25 + 0.375 * (1.0 - cos(6.28318 * uMoon.w))) * uMoon.z * (uQ > 0.5 ? 1.0 : 0.6);
  col += sunC * sglow * 0.55 + uMoonC * mglow;
  if (uQ > 1.5) { float hg = exp(-abs(up) * 7.0) * exp(-abs(pp.x - sp0.x) * 0.9) * glowK * 0.35 * uSun.z; col += sunC * hg * above; }   // light on the horizon haze
  float sdisc = smoothstep(sr, sr * 0.88, sd) * above * uSun.z * (1.0 - 0.9 * uWy.y);
  col = mix(col, sunC * 1.5, sdisc);
  vec3 moonCol = uMoonC; float mdisc;
  {   // the moon as a lit ball: maria, craters with ray systems, limb darkening, a soft terminator, and earthshine on the night side
    vec2 spU = vec2(uSun.x * asp, hzr - uSun.y), dsm = spU - mp0; vec2 ax = length(dsm) > 0.001 ? normalize(dsm) : vec2(1.0, 0.0);
    float mR = mr * 1.18; vec2 pm = (pp - mp0) / mR; float r2 = dot(pm, pm), zz = sqrt(max(0.0, 1.0 - r2)), ph = 6.28318 * uMoon.w;
    vec3 Ls = vec3(abs(sin(ph)) * ax, -cos(ph)), nrm = vec3(pm, zz);
    float albedo = 0.9;
    if (uQ > 0.5) {
      float m1 = vn(pm * 1.9 + vec2(1.3, 6.1)) * 0.55 + vn(pm * 3.6 + vec2(2.7, 9.2)) * 0.30 + vn(pm * 7.0 + 1.9) * 0.15;
      float maria = smoothstep(0.47, 0.55, m1) * smoothstep(1.0, 0.82, sqrt(r2));
      albedo = mix(0.93, 0.50, maria) * (0.94 + 0.12 * vn(pm * 11.0 + 5.0));
      // craters: a bright rim and a darker floor each, plus the great ray crater in the south
      vec2 L2 = ax;
      albedo += crater(pm, vec2(-0.35, 0.30), 0.11, L2) + crater(pm, vec2(0.28, -0.40), 0.08, L2) + crater(pm, vec2(-0.05, -0.15), 0.06, L2) + crater(pm, vec2(0.45, 0.25), 0.09, L2) + crater(pm, vec2(-0.55, -0.20), 0.07, L2) + crater(pm, vec2(0.10, 0.55), 0.05, L2) + crater(pm, vec2(-0.20, 0.60), 0.06, L2) + crater(pm, vec2(0.62, -0.05), 0.045, L2) + crater(pm, vec2(-0.42, 0.05), 0.04, L2) + crater(pm, vec2(0.05, 0.12), 0.05, L2) + crater(pm, vec2(0.33, 0.62), 0.04, L2) + crater(pm, vec2(-0.12, -0.55), 0.045, L2);
      albedo += (vn(pm * 26.0 + 2.0) - 0.5) * 0.10 + (vn(pm * 52.0 + 9.0) - 0.5) * 0.05;
      vec2 ty = pm - vec2(0.12, 0.62); float tr = length(ty), ang = atan(ty.y, ty.x); float rays = pow(abs(sin(ang * 9.0 + 1.3)), 8.0) * exp(-tr * 3.6) * 0.16 + exp(-tr * tr / 0.0016) * 0.22; albedo += rays;
    }
    float lam = clamp(dot(nrm, Ls) * 1.15 + 0.08, 0.0, 1.0); lam = smoothstep(0.0, 1.0, lam);       // soft terminator
    float lightK = (0.05 + 0.95 * lam);
    float limb = 0.78 + 0.22 * pow(zz, 0.35);
    moonCol = mix(uMoonC, vec3(0.97, 0.94, 0.86), 0.45) * albedo * limb * lightK * 1.45 + vec3(0.10, 0.13, 0.22) * 0.20 * (1.0 - lam) * (0.4 + 0.6 * zz);
    mdisc = smoothstep(mR, mR - 0.0012, md) * above * uMoon.z * (1.0 - 0.9 * uWy.y);
  }
  col = mix(col, moonCol, mdisc);
  float disc = max(sdisc, mdisc);
  float wS = uSun.z / (uSun.z + uMoon.z + 0.0001);   // the body that lights the clouds: blended by how visible each is, so the light does not jump from the sun to the moon
  vec2 bp = mix(mp0, sp0, wS);
  float bd = mix(md, sd, wS);
  float moon = 1.0 - wS;

  // ---- stars
  if (stars > 0.01 && up > 0.0 && uQ > 0.0) {
    vec2 sp = uv * vec2(asp, 1.0) * (uQ > 1.5 ? 170.0 : 110.0) + floor(cam * 0.0);
    vec2 si = floor(sp), sf = fract(sp) - 0.5;
    float r = h21(si), r2 = h21(si + 7.7);
    float on = step(0.93, r) * smoothstep(0.30, 0.05, length(sf + (vec2(r2, h21(si + 3.1)) - 0.5) * 0.5));
    float tw = uQ > 1.5 ? 0.65 + 0.35 * sin(uTime * (1.5 + r2 * 3.0) + r * 40.0) : 1.0;
    col += vec3(0.85, 0.90, 1.0) * on * (0.4 + 0.6 * r2) * tw * stars * smoothstep(0.02, 0.25, gC) * (1.0 - disc);
  }

  // ---- clouds: part of the static backdrop, like the sky gradient. They are fixed to the viewport (no parallax, no reaction to zoom or
  // panning); the only motion is a slow drift with the wind. DRIFT = 0.0 freezes them completely.
  const float DRIFT = 1.0;
  for (int L = 0; L < 3; L++) {
    if (L == 2 && uQ < 1.5) break;
    if (L == 1 && uQ < 0.5) break;
    float dp = L == 0 ? 0.30 : (L == 1 ? 0.60 : 0.12);          // 0 main cumulus, 1 near puffs, 2 high wisps
    float ay = (hzr - uv.y) * 720.0;                             // height above the reference horizon in screen pixels
    if (ay < -10.0) continue;
    vec2 q = vec2(sc0.x - uTime * DRIFT * (2.0 + 8.0 * dp), ay);
    if (L == 2) {
      vec2 q2 = vec2(q.x / 900.0, ay / 70.0);
      float d3 = fbm(q2, 4.0); float wisp = smoothstep(0.52, 0.85, d3) * smoothstep(100.0, 330.0, ay) * (1.0 - smoothstep(380.0, 560.0, ay)) * 0.45;
      col = mix(col, mix(cLit, hor, 0.3), wisp * uWy.x);
      continue;
    }
    float big = L == 1 ? 1.5 : 1.0;
    vec2 sc = vec2(1.0 / (520.0 * big), 1.0 / (230.0 * big));
    float band = smoothstep(0.0, 50.0, ay) * (1.0 - smoothstep(260.0 * big, 700.0 * big, ay) * 0.75);
    float oct = uQ > 1.5 ? 5.0 : (uQ > 0.5 ? 3.0 : 2.0);
    float d = fbm((q + vec2(L == 1 ? 3300.0 : 0.0, 0.0)) * sc, oct);
    float cov = cover + 0.10 * sin(q.x * 0.0004 + 1.3) - (L == 1 ? 0.20 : 0.0);
    float dens = smoothstep(1.0 - cov - 0.10, 1.0 - cov + 0.16, d) * band;
    dens *= 0.55 + 0.45 * smoothstep(0.0, 220.0, ay + 60.0);       // flatter, brighter underside near the horizon
    float lit = 0.5;
    if (uQ > 0.5) {
      vec2 toS = normalize(vec2(bp.x - pp.x, bp.y - pp.y) + vec2(0.0001));
      float d2 = fbm((q + vec2(L == 1 ? 3300.0 : 0.0, 0.0) + toS * 45.0) * sc, oct);
      lit = clamp(0.55 + (d - d2) * 3.2, 0.0, 1.0);
    }
    vec3 cc = mix(cSh, cLit, lit);
    float sunNear = exp(-bd * 4.0) * mix(0.5, 0.15, moon) * max(uSun.z, uMoon.z);       // silver lining
    cc += sunC * sunNear * (1.0 - lit * 0.3) * 0.4;
    cc = mix(cc, hor, smoothstep(160.0, 0.0, ay) * 0.35);          // far clouds melt into the haze
    col = mix(col, cc, dens * (L == 1 ? 0.7 : 0.92) * uWy.x);
  }

  // ---- the weather: the kinds of cloud placed by cp.Weather, the halo, mist, fog bow, lightning
  float cacc = 0.0, haloK = 0.0;
  { float oct = uQ > 1.5 ? 4.0 : (uQ > 0.5 ? 3.0 : 2.0);
    vec2 toS = normalize(vec2(bp.x - pp.x, -(bp.y - pp.y)) + vec2(0.0001));
    for (int i = 0; i < 12; i++) {
      float al = uCl1[i].x; if (al < 0.003) continue; int ty = int(uCl0[i].w + 0.5); float cx = uCl0[i].x, base = uCl0[i].y, size = uCl0[i].z, sd = uCl1[i].y;
      if (uQ < 0.5 && (ty == 0 || ty == 1 || ty == 22 || ty == 11 || ty == 10)) continue;
      float ay = (hzr - uv.y) * 720.0; if (ay < -5.0) continue; float px = sc0.x - cx;
      bool local = !(ty <= 7 || ty == 10 || ty == 11 || ty == 13 || ty == 22);
      if (local) { float rx = ty == 9 ? size * 4.6 : ty == 14 ? size * 1.8 : ty == 17 ? size * 0.8 : ty == 18 ? size * 0.8 : ty == 15 || ty == 16 ? size * 0.55 : ty == 20 ? size * 1.6 : ty == 21 ? 2400.0 : size * 1.3; float top = ty == 9 ? base + size * 2.4 : ty == 12 ? base + size * 0.9 : ty == 8 ? base + size * 1.1 : ty == 20 ? size * 1.2 : base + size * 1.3; if (abs(px) > rx || ay > top + 20.0 || ay < -5.0) continue; }
      float d = dens(ty, px, ay, size, base, sd, oct); if (d < 0.004) continue;
      float lit = 0.5;
      if (uQ > 0.5) { float d2 = dens(ty, px + toS.x * 36.0, ay + toS.y * 36.0, size, base, sd, oct); lit = clamp(0.58 + (d - d2) * 3.0, 0.0, 1.0); }
      float yy = ty == 9 ? clamp((ay - base) / (size * 2.3), 0.0, 1.0) : 0.5; if (ty == 9) lit = mix(lit, 1.0, yy * 0.7);
      float dk = darkOf(ty, px, ay, size, base) + uWx.x * (ty == 7 || ty == 4 || ty == 5 ? 0.9 : ty >= 8 && ty != 12 ? 0.55 : 0.6);
      vec3 cc = mix(cSh, cLit, lit); cc = mix(cc, cSh * 0.32, clamp(dk, 0.0, 0.97));
      if (ty == 22) { float ph = fbm(vec2(px / 200.0 + sd, ay / 60.0), 3.0) * 6.2832 + ay * 0.02 + dot(normalize(vec2(sc0.x, 90.0)), vec2(1.0, 0.0)) * 1.2; vec3 iri = 0.62 + 0.38 * cos(ph + vec3(0.0, 2.1, 4.2)); cc = mix(vec3(0.9), iri, 0.7) * (0.8 + 0.4 * (1.0 - uSun.z)); }
      float a2 = d * al * (ty == 4 || ty == 7 || ty == 2 ? 1.0 : 0.95);
      if (uQ > 1.5) {
        vec3 amb = mix(cSh, cLit, ty == 4 || ty == 5 || ty == 7 ? 0.35 : 0.55); if (ty == 22) amb = cc; float sk = ty == 4 ? 0.4 : ty == 5 ? 0.55 : ty == 7 ? 0.3 : 1.0;
        vec3 sunL = mix(sunC, uMoonC * 0.8, moon) * 0.82 * sk * max(uSun.z, uMoon.z * 0.6) + cLit * 0.06;
        vec3 vdir = normalize(vec3(pp.x - asp * 0.5, hzr - pp.y, 1.15)), sdir = normalize(vec3(bp.x - asp * 0.5, hzr - bp.y, 1.15));
        amb = mix(amb, col, 0.2);                                     // the cloud takes the colour of the sky it sits in
        vec4 vm = cmarch(ty, vec2(px, ay), size, d * al, sd, lit, dk, amb, sunL, toS, dot(vdir, sdir), 0.0);
        float hz2 = smoothstep(240.0, 0.0, ay) * (ty == 9 || ty == 7 ? 0.25 : 0.5); vm.rgb = mix(vm.rgb, hor * vm.a, hz2); vm.a *= 1.0 - 0.3 * smoothstep(70.0, 0.0, ay);   // aerial perspective: far clouds melt into the haze
        vm.rgb *= 1.04;
        col = col * (1.0 - vm.a) + vm.rgb; cacc += vm.a; if (ty == 2) haloK += al;
      } else {
        float sunNear = exp(-bd * 4.0) * mix(0.5, 0.15, moon) * max(uSun.z, uMoon.z); cc += sunC * sunNear * (1.0 - lit * 0.3) * 0.35 * (1.0 - dk);
        cc = mix(cc, hor, smoothstep(160.0, 0.0, ay) * 0.30 * (ty == 7 || ty == 9 ? 0.4 : 1.0));
        col = mix(col, cc, a2); cacc += a2; if (ty == 2) haloK += al;
      }
      if (ty == 20) { }
    }
    // the lone peak behind the banner cloud: a hazy blue shape on the horizon
    for (int i = 0; i < 12; i++) { if (int(uCl0[i].w + 0.5) != 20 || uCl1[i].x < 0.003) continue; float size = uCl0[i].z, px = sc0.x - uCl0[i].x, ay = (hzr - uv.y) * 720.0; float ph = size * 0.85, ax = abs(px) / (size * 0.75); if (ax > 1.0 || ay < 0.0) continue;
      float hh = ph * pow(1.0 - ax, 1.1) + (fbm(vec2(px / 38.0 + uCl1[i].y, 1.0), 4.0) - 0.5) * 30.0 * (1.0 - ax); float m = smoothstep(1.5, -1.0, ay - hh); if (m < 0.003) continue;
      float lt = clamp(0.5 + 0.5 * (uSun.x < 0.5 ? -1.0 : 1.0) * sign(px) * (0.5 + 0.5 * fbm(vec2(px / 20.0, ay / 30.0), 2.0)) + (fbm(vec2(px / 14.0, ay / 18.0), 3.0) - 0.5) * 0.5, 0.0, 1.0);
      vec3 rock = mix(vec3(0.20, 0.25, 0.34), vec3(0.46, 0.52, 0.60), lt) * (0.55 + 0.45 * max(uSun.z, 0.3));
      float snow = smoothstep(0.62, 0.78, ay / ph + (fbm(vec2(px / 17.0, ay / 17.0), 3.0) - 0.5) * 0.25); rock = mix(rock, vec3(0.92, 0.94, 0.98) * (0.45 + 0.55 * lt), snow * 0.9);
      rock = mix(rock, hor, clamp(smoothstep(ph * 0.55, 0.0, ay) * 0.55 + uWx.x * 0.3, 0.0, 1.0));
      col = mix(col, rock, m * uCl1[i].x * (1.0 - uWx.z * 0.5)); }
  }
  // the ring round the sun or moon that a thin veil makes
  if (haloK > 0.01 && uQ > 0.5) { float hr = abs(bd - 0.19); float ring = exp(-hr * hr / 0.0006) * clamp(haloK, 0.0, 1.0) * max(uSun.z, uMoon.z) * above; col += mix(vec3(1.0, 0.92, 0.8), vec3(0.8, 0.9, 1.0), clamp((bd - 0.19) * 30.0 + 0.5, 0.0, 1.0)) * ring * (0.07 + 0.05 * (1.0 - moon)); }
  // mist lying on the sea, and the fog bow it can show opposite the low sun
  if (uWx.z > 0.01) {
    col = mix(col, hor * 1.04 + vec3(0.03), uWx.z * smoothstep(0.26, 0.0, up) * 0.85 * above);
    if (uQ > 0.5 && uSun.z > 0.1 && uSun.y < 0.34) { vec2 ac = vec2((1.0 - uSun.x) * asp, hzr + max(uSun.y, 0.0)); float dd = length(pp - ac); float rr = 0.40; float ring = exp(-pow((dd - rr) / 0.020, 2.0)); float red = exp(-pow((dd - rr - 0.022) / 0.012, 2.0)); float blu = exp(-pow((dd - rr + 0.020) / 0.010, 2.0));
      float k = uWx.z * smoothstep(0.34, 0.12, uSun.y) * smoothstep(0.35, 0.0, up) * above * uSun.z; col += (vec3(0.85, 0.88, 0.92) * ring * 0.34 + vec3(0.40, 0.08, 0.04) * red * 0.18 + vec3(0.05, 0.12, 0.30) * blu * 0.15) * k; }
  }
  // lightning: the bolt itself (a jagged path from the cloud base to the sea) and the glow it puts in the clouds
  if (uBolt.z > 0.01) {
    float y0 = hzr - 0.62, y1 = hzr + 0.0; float t = clamp((uv.y - y0) / (y1 - y0), 0.0, 1.0); float inb = step(y0, uv.y) * step(uv.y, y1 + 0.003); float len = uBolt.w;
    float jag = (fbm(vec2(uv.y * 22.0, uBolt.y), 3.0) - 0.5) * 0.16 + (fbm(vec2(uv.y * 70.0, uBolt.y + 5.0), 2.0) - 0.5) * 0.03; float bx = uBolt.x * asp + jag + (t - 0.5) * 0.04;
    float dxb = abs(pp.x - bx); float core = exp(-dxb * dxb / 0.0000035); float glow = exp(-dxb * 38.0);
    float br = inb * (1.0 - smoothstep(len, len + 0.08, t));
    float jag2 = (fbm(vec2(uv.y * 30.0 + 3.0, uBolt.y + 11.0), 2.0) - 0.5) * 0.12; float bx2 = bx + (t - 0.35) * 0.09 + jag2 * 0.6; float d2 = abs(pp.x - bx2); float br2 = inb * smoothstep(0.35, 0.55, t) * smoothstep(0.95, 0.7, t); float core2 = exp(-d2 * d2 / 0.000004);
    col += vec3(0.86, 0.9, 1.0) * (core * br + core2 * br2 * 0.7) * uBolt.z * 1.6; col += vec3(0.5, 0.58, 0.9) * glow * inb * uBolt.z * 0.16;
    col += vec3(0.55, 0.62, 0.95) * cacc * exp(-abs(pp.x - bx) * 2.2) * uBolt.z * 0.35;
  }
  gl_FragColor = vec4(col, 1.0);
}
