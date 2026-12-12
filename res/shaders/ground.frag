// The ground of a port or island: sand, dirt, rocky soil, stone and dark rock blended per pixel by depth below the surface, height above the sea and noise,
// so the layers wander like real strata and never show a seam. The same code runs on desktop GL and GLES2.
#ifdef GL_ES
precision highp float;
#endif
varying vec2 v_uv;      // world position in pixels (x with the camera added, y on screen)
varying vec4 v_col;     // r = height above the sea ((r*800)-400), g = slope / 2
varying float v_mix;    // depth below the surface, in pixels
uniform sampler2D u_sand;
uniform sampler2D u_dirt;
uniform sampler2D u_rock;
uniform sampler2D u_stone;
uniform vec2 u_sz[4];   // picture size in pixels of each texture
uniform vec3 u_light;
uniform float u_alpha;
uniform float u_time;
uniform float u_tide;   // the moon's tide: the real water level above the nominal sea line (world units)
const float K = 1.15;   // texture scale

float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
float vnoise(vec2 p) {
  vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
  return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}
float fbm(vec2 p) { return 0.5 * vnoise(p) + 0.25 * vnoise(p * 2.03) + 0.125 * vnoise(p * 4.1) + 0.0625 * vnoise(p * 8.3); }
float lum(vec3 c) { return dot(c, vec3(0.3, 0.59, 0.11)); }
// a blend weight w (0..1) pushed by the picture's own brightness: the lighter stones of the next layer poke through first, like a real seam
float edge(float w, vec3 over) { return smoothstep(0.08, 0.92, w + (lum(over) - 0.45) * 0.3 * sin(w * 3.14159)); }

// The pictures are short strips, so a plain repeat shows rows. Instead two copies of the picture, each shifted by a random amount that changes smoothly
// across the ground, are cross-faded where the noise says so: there is no grid and no period anywhere (the "no tiling" trick of iq's).
vec3 tex1(sampler2D s, vec2 p, vec2 sz, float salt, float scale) {
  vec2 uv = p / (K * scale * sz);
  float k = clamp((vnoise(p * 0.014 / scale + salt * 13.0) - 0.5) * 2.0 + 0.5, 0.0, 0.999) * 8.0, f = fract(k), ia = floor(k) + salt * 5.0, ib = ia + 1.0;
  vec2 ua = uv, ub = uv;
  if (hash(vec2(ia, salt)) > 0.5) ua.x = -ua.x;                                                          // UV mirroring: every second patch is a mirror image
  if (hash(vec2(ib, salt)) > 0.5) ub.x = -ub.x;
  vec3 a = texture2D(s, ua + sin(vec2(3.0, 7.0) * ia)).rgb, b = texture2D(s, ub + sin(vec2(3.0, 7.0) * ib)).rgb;
  return mix(a, b, smoothstep(0.25, 0.75, f - 0.1 * (lum(a) - lum(b))));
}
// Multi-scale octaves: the picture at its own size plus a finer copy, so pebbles come in two sizes instead of one; the finer one is cross-faded in patches.
vec3 tex(sampler2D s, vec2 p, vec2 sz, float salt) {
  vec3 big = tex1(s, p, sz, salt, 1.0), fine = tex1(s, p, sz, salt + 7.0, 0.42);
  float m = smoothstep(0.3, 0.7, vnoise(p * 0.02 + salt * 5.0));
  return mix(big, mix(big, fine * 1.08, 0.7), m * 0.8 + 0.1);
}
// The light the surface ripples focus onto the bed: bright, slowly crawling threads (a tiling caustic, drifting and breathing with time).
float caustic(vec2 uv, float t) {
  vec2 p = mod(uv * 6.28318, 6.28318) - 250.0, i = p; float c = 1.0;
  for (int n = 0; n < 4; n++) { float tt = t * (1.0 - 3.5 / float(n + 1)); i = p + vec2(cos(tt - i.x) + sin(tt + i.y), sin(tt - i.y) + cos(tt + i.x)); c += 1.0 / length(vec2(p.x / (sin(i.x + tt) / 0.005), p.y / (cos(i.y + tt) / 0.005))); }
  c /= 4.0; c = 1.17 - pow(c, 1.4); return pow(abs(c), 6.0);
}
void main() {
  float hm = v_col.r * 800.0 - 400.0, slope = v_col.g * 2.0, dep = v_mix;
  float hw = hm - u_tide;                                                                                  // the ground's height under the real water surface: negative = submerged
  vec2 p = v_uv;
  float nl = fbm(p * 0.011), nm = fbm(p * 0.031 + 7.0);
  vec3 sand = tex(u_sand, p, u_sz[0], 1.0), dirt = tex(u_dirt, p, u_sz[1], 2.0), rock = tex(u_rock, p, u_sz[2], 3.0), stone = tex(u_stone, p, u_sz[3], 4.0);
  float seaK = smoothstep(-2.0, -14.0, hw);                                                              // 1 on the sea bed
  float beachK = smoothstep(16.0, -34.0, hm);                                                             // sand thickens gradually from the dry beach down into the water: no seam at the tide line
  float d = dep * (1.0 - 0.75 * beachK) + (nl - 0.5) * 90.0 + (nm - 0.5) * 22.0;                          // the bed under the water is sand a long way down, not bare rock
  float wd = edge(smoothstep(-8.0, 46.0, hm + (nm - 0.5) * 10.0), dirt);          // beach sand -> earth, as the land rises
  wd = max(wd, smoothstep(6.0, 70.0, dep * (1.0 - 0.85 * beachK) + (nm - 0.5) * 20.0));                  // sand is a skin: below it the earth, so a steep bank has no hard sand/earth seam
  vec3 c = mix(sand, dirt, wd);
  c = mix(c, rock * 0.9, edge(smoothstep(70.0, 230.0, d), rock));
  c = mix(c, stone * 0.78, edge(smoothstep(180.0, 380.0, d), stone));
  c = mix(c, vec3(0.29, 0.275, 0.26), smoothstep(340.0, 470.0, d));                                     // the deep rock
  float mac = fbm(p * 0.0042 + 31.0);                                                                    // macro shading: broad light and dark patches, a slight warm / cool drift
  c *= (0.8 + 0.4 * mac) * mix(vec3(1.04, 1.0, 0.94), vec3(0.95, 0.99, 1.04), fbm(p * 0.0029 + 5.0));
  c *= 1.0 - 0.15 * (1.0 - smoothstep(0.0, 22.0, dep));                                                 // shade just under the surface
  c = mix(c, c + vec3(0.12, 0.1, 0.07), 1.0 - smoothstep(0.0, 3.0, dep));                               // lit lip
  float sea = seaK;
  c = mix(c, vec3(0.08, 0.31, 0.43), sea * (0.05 + 0.3 * min(1.0, -hw / 120.0)));
  c *= 1.0 - 0.22 * smoothstep(-3.0, 3.0, hw) * (1.0 - smoothstep(3.0, 14.0, hw)) * (1.0 - smoothstep(0.0, 18.0, dep));  // wet sand above the tide line                       // sea bed seen through the water
  c *= exp(-max(0.0, -hw) * vec3(1.0 / 45.0, 1.0 / 95.0, 1.0 / 170.0));                                  // the water above eats the light: red first, then green, so the bed goes dark teal with depth
  float shallow = (1.0 - smoothstep(0.0, 80.0, -hw)) * smoothstep(6.0, -26.0, hw);                         // the threads of light are strongest in the shallows and fade out where the water is deep
  float ca = caustic(p / 190.0 + vec2(u_time * 0.012, 0.0), u_time * 0.55) * 0.7 + caustic(p / 120.0 + 0.37, u_time * 0.4 + 9.0) * 0.4;
  c += vec3(0.95, 1.0, 0.85) * ca * shallow * 0.75 * exp(-max(0.0, -hw) / 150.0);
  gl_FragColor = vec4(c * u_light, u_alpha);
}
