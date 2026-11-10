#ifdef GL_ES
precision highp float;
#endif
// Cannon Pool sky: gradient, sun / moon, stars and clouds for five times of day.
// uTod: 0 day, 1 evening, 2 morning, 3 night, 4 midnight.  uQ: 0 simple, 1 mid, 2 fancy.
varying vec2 vTextureCoord;
uniform vec4 uArea;      // world rectangle seen by the screen: x, y, w, h
uniform float uTime, uSea, uQ;
uniform vec3 uZen, uMid, uHor, uSunC, uMoonC, uCLit, uCSh;
uniform vec4 uSun, uMoon;      // x across the screen (0..1), height above the horizon (screen heights), visibility
uniform vec3 uMisc;            // stars, glow, cloud cover

float h21(vec2 p) { p = fract(p * vec2(123.34, 456.21)); p += dot(p, p + 45.32); return fract(p.x * p.y); }
float vn(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
  return mix(mix(h21(i), h21(i + vec2(1.0, 0.0)), f.x), mix(h21(i + vec2(0.0, 1.0)), h21(i + vec2(1.0, 1.0)), f.x), f.y); }
float fbm(vec2 p, float oct) {
  float a = 0.5, s = 0.0;
  for (int i = 0; i < 5; i++) { if (float(i) >= oct) break; s += a * vn(p); p = p * 2.03 + vec2(17.1, 9.2); a *= 0.5; }
  return s;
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
  float sglow = exp(-sd * 5.0) * glowK * uSun.z * (uQ > 0.5 ? 1.0 : 0.6);
  float mglow = exp(-md * 9.0) * 0.30 * uMoon.z * (uQ > 0.5 ? 1.0 : 0.6);
  col += sunC * sglow * 0.55 + uMoonC * mglow;
  if (uQ > 1.5) { float hg = exp(-abs(up) * 7.0) * exp(-abs(pp.x - sp0.x) * 0.9) * glowK * 0.35 * uSun.z; col += sunC * hg * above; }   // light on the horizon haze
  float sdisc = smoothstep(sr, sr * 0.88, sd) * above * uSun.z;
  col = mix(col, sunC * 1.5, sdisc);
  vec3 moonCol = uMoonC;
  if (uQ > 0.5) { float cr = vn((pp - mp0) * 90.0 + 3.0) * 0.55 + vn((pp - mp0) * 38.0) * 0.45; moonCol = uMoonC * (0.78 + 0.28 * cr); }
  float mdisc = smoothstep(mr, mr * 0.88, md) * above * uMoon.z;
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
      col = mix(col, mix(cLit, hor, 0.3), wisp);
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
    col = mix(col, cc, dens * (L == 1 ? 0.7 : 0.92));
  }
  gl_FragColor = vec4(col, 1.0);
}
