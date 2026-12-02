#ifdef GL_ES
precision highp float;
#endif
// Cannon Pool rain: streaks falling over everything (three layers, near ones longer and brighter), slanted by the wind, with a faint grey mist.
varying vec2 vTextureCoord;
uniform float uTime, uRain, uSlant, uAsp, uSnow, uKind;   // uKind: 0 rain, 1 convective downpour, 2 drizzle, 3 monsoon, 4 sleet, 5 hail, 7 freezing rain
uniform vec3 uTint;
float h21(vec2 p) { p = fract(p * vec2(123.34, 456.21)); p += dot(p, p + 45.32); return fract(p.x * p.y); }
float layer(vec2 uv, float cols, float rows, float speed, float len, float dens, float sk) {
  vec2 p = vec2((uv.x * uAsp + uv.y * uSlant) * cols, uv.y * rows - uTime * speed);
  p.y += h21(vec2(floor(p.x), sk + 2.0)) * 40.0;                 // every column falls out of step with its neighbours
  vec2 id = floor(p), f = fract(p);
  float on = step(1.0 - dens * min(uRain, 1.3), h21(id + sk));
  float xo = 0.25 + 0.5 * h21(id + sk + 7.3), lx = abs(f.x - xo);
  float tail = smoothstep(0.0, len * 0.2, f.y) * (1.0 - smoothstep(len * 0.5, len, f.y));
  return on * smoothstep(0.05, 0.0, lx / max(0.3, 1.0)) * tail * step(f.y, len);
}
// snow: round soft flakes that sway as they fall, three layers (near ones bigger, brighter and quicker)
float flakes(vec2 uv, float cols, float speed, float size, float dens, float sk) {
  vec2 p = vec2((uv.x * uAsp + uv.y * uSlant * 0.6) * cols, uv.y * cols * 0.56 - uTime * speed);
  vec2 id = floor(p), f = fract(p);
  float on = step(1.0 - dens * min(uRain, 1.3), h21(id + sk));
  float sway = 0.5 + 0.28 * sin(uTime * (0.8 + h21(id + sk + 2.0)) + h21(id + sk + 4.0) * 6.28) + (h21(id + sk + 7.0) - 0.5) * 0.3;
  vec2 c = vec2(sway, 0.2 + 0.6 * h21(id + sk + 9.0));
  float d = length((f - c) * vec2(1.0, 1.0));
  return on * smoothstep(size, size * 0.35, d);
}
void main() {
  vec2 uv = vTextureCoord;
  if (uSnow > 0.5) {
    float a = 0.55 * flakes(uv, 150.0, 0.6, 0.30, 0.34, 1.0) + 0.75 * flakes(uv, 80.0, 0.9, 0.30, 0.30, 5.0) + 0.95 * flakes(uv, 38.0, 1.4, 0.26, 0.26, 9.0);
    a = a * min(1.0, uRain * 1.4) + 0.07 * min(uRain, 1.0);
    gl_FragColor = vec4(mix(uTint, vec3(0.93, 0.96, 1.0), 0.8), clamp(a, 0.0, 0.85)); return;
  }
  // each kind of precipitation has its own drops: drizzle is fine and slow, a convective downpour is big and fast, monsoon is dense, hail is round pellets
  float cs = 1.0, sp = 1.0, ln = 1.0, ds = 1.0, al = 1.0;
  if (uKind > 1.5 && uKind < 2.5) { cs = 1.7; sp = 0.55; ln = 0.5; ds = 1.3; al = 0.8; }
  else if (uKind > 0.5 && uKind < 1.5) { cs = 0.6; sp = 1.5; ln = 1.3; ds = 0.8; al = 1.15; }
  else if (uKind > 2.5 && uKind < 3.5) { cs = 1.0; sp = 1.2; ln = 1.1; ds = 1.5; al = 1.2; }
  else if (uKind > 6.5) { cs = 1.3; sp = 1.1; ln = 0.8; ds = 1.0; al = 0.7; }
  if (uKind > 4.5 && uKind < 5.5) {
    float h = 0.7 * flakes(uv, 120.0, 4.0, 0.22, 0.2, 1.0) + 0.9 * flakes(uv, 60.0, 5.5, 0.2, 0.16, 5.0);
    float r = 0.16 * layer(uv, 95.0, 11.0, 9.5, 0.65, 0.26, 5.0) + 0.2 * layer(uv, 48.0, 5.5, 13.0, 0.75, 0.22, 9.0);
    h = h * min(1.0, uRain * 2.0);
    gl_FragColor = vec4(mix(uTint, vec3(0.95, 0.97, 1.0), clamp(h * 1.5, 0.0, 0.9)), clamp(h + r, 0.0, 0.85)); return;
  }
  if (uKind > 3.5 && uKind < 4.5) {
    float sn = 0.6 * flakes(uv, 80.0, 1.8, 0.28, 0.26, 5.0) + 0.7 * flakes(uv, 38.0, 2.4, 0.24, 0.22, 9.0);
    float r = 0.2 * layer(uv, 95.0, 11.0, 9.5, 0.65, 0.26, 5.0) + 0.3 * layer(uv, 48.0, 5.5, 13.0, 0.75, 0.22, 9.0);
    float a2 = (sn + r) * min(1.0, uRain * 1.4) + 0.05 * min(uRain, 1.0);
    gl_FragColor = vec4(mix(uTint, vec3(0.9, 0.95, 1.0), clamp(sn, 0.0, 0.7)), clamp(a2, 0.0, 0.8)); return;
  }
  float a = al * (0.16 * layer(uv, 170.0 * cs, 20.0 * cs, 7.0 * sp, 0.55 * ln, 0.30 * ds, 1.0) + 0.24 * layer(uv, 95.0 * cs, 11.0 * cs, 9.5 * sp, 0.65 * ln, 0.26 * ds, 5.0) + 0.34 * layer(uv, 48.0 * cs, 5.5 * cs, 13.0 * sp, 0.75 * ln, 0.22 * ds, 9.0));
  a = a * min(1.0, uRain * 1.4) + 0.05 * min(uRain, 1.0);
  gl_FragColor = vec4(uKind > 6.5 ? mix(uTint, vec3(0.8, 0.9, 1.0), 0.5) : uTint, clamp(a, 0.0, 0.75));
}
