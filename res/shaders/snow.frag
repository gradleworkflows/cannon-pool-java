// Snow lying on roofs, ground, pier and decks: soft lumpy powder lit from the upper left, blue in the hollows and at the foot, glints, a fluffy top edge.
// v_uv = position in pixels (noise space), v_mix = 0 at the foot of the drift .. 1 at its top surface, v_col.rgb tints (haze, night), v_col.a opacity.
#ifdef GL_ES
precision highp float;
#endif
varying vec2 v_uv;
varying vec4 v_col;
varying float v_mix;
uniform float u_alpha;
uniform vec3 u_light;
uniform float u_time;

float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
float vnoise(vec2 p) {
  vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
  return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}
float fbm(vec2 p) { return 0.5 * vnoise(p) + 0.25 * vnoise(p * 2.03 + 7.1) + 0.125 * vnoise(p * 4.1 + 3.3); }
float hgt(vec2 p) { return 0.6 * fbm(p / 9.0) + 0.4 * fbm(p / 3.2 + 4.0); }

void main() {
  vec2 p = v_uv; float h = clamp(v_mix, 0.0, 1.0);
  float c0 = hgt(p), cx = hgt(p + vec2(1.5, 0.0)), cy = hgt(p + vec2(0.0, 1.5));
  vec3 n = normalize(vec3((c0 - cx) * 6.0, (c0 - cy) * 6.0 - 0.35 * (1.0 - h), 1.0));           // little drifts and powder
  vec3 L = normalize(vec3(-0.5, -0.7, 0.6));
  float dif = clamp(dot(n, L), 0.0, 1.0);
  vec3 col = mix(vec3(0.60, 0.71, 0.88), vec3(1.0), 0.35 + 0.65 * dif);
  float foot = 1.0 - smoothstep(0.0, 0.5, h);                                      // the foot sits in shadow, blue
  col = mix(col, vec3(0.55, 0.68, 0.87), foot * 0.55);
  col = mix(col, vec3(0.80, 0.88, 0.97), (1.0 - smoothstep(0.35, 0.7, c0)) * 0.25);     // hollows
  float g = hash(floor(p / 1.6)); float gl = step(0.985, g) * (0.5 + 0.5 * sin(u_time * 2.5 + g * 90.0)); col += vec3(gl * 0.7) * dif;
  float a = v_col.a * (1.0 - smoothstep(0.9, 1.0, h + (fbm(p / 3.5) - 0.5) * 0.12)) ;       // a soft, fluffy top edge
  a = max(a, v_col.a * 0.0); a = clamp(a * 1.25, 0.0, v_col.a);
  vec4 c = vec4(col * v_col.rgb, a * u_alpha); c.rgb *= u_light; gl_FragColor = c;
}
