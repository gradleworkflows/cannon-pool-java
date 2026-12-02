#ifdef GL_ES
precision highp float;
#endif
// Cannon Pool rain: streaks falling over everything (three layers, near ones longer and brighter), slanted by the wind, with a faint grey mist.
varying vec2 vTextureCoord;
uniform float uTime, uRain, uSlant, uAsp, uSnow;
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
  float a = 0.16 * layer(uv, 170.0, 20.0, 7.0, 0.55, 0.30, 1.0) + 0.24 * layer(uv, 95.0, 11.0, 9.5, 0.65, 0.26, 5.0) + 0.34 * layer(uv, 48.0, 5.5, 13.0, 0.75, 0.22, 9.0);
  a = a * min(1.0, uRain * 1.4) + 0.05 * min(uRain, 1.0);
  gl_FragColor = vec4(uTint, clamp(a, 0.0, 0.75));
}
