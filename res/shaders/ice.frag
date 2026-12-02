// Ice of an iceberg: above the water faceted crystal planes, crevice lines, fractures, glitter and a sea-soaked foot; below the water a glacial blue
// with clouds, rising bubble strands, fractures and caustic light that fade with depth. v_uv = position on the berg in pixels (it turns with the berg),
// v_mix >= 2: above the water, v_mix - 2 = height 0 (waterline) .. 1 (top); v_mix < 2: under it, depth 0 .. 1; v_col.rgb tints (night), v_col.a is the opacity.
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
vec2 hash2(vec2 p) { return vec2(hash(p), hash(p + vec2(41.3, 17.9))); }
float vnoise(vec2 p) {
  vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
  return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}
float fbm(vec2 p) { return 0.5 * vnoise(p) + 0.25 * vnoise(p * 2.03 + 7.1) + 0.125 * vnoise(p * 4.1 + 3.3) + 0.0625 * vnoise(p * 8.3 + 1.7); }
// voronoi: x = distance to the nearest point, y = to the second nearest, zw = the nearest cell's id
vec4 voro(vec2 p) {
  vec2 ip = floor(p), fp = fract(p); float d1 = 8.0, d2 = 8.0; vec2 id = vec2(0.0);
  for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
    vec2 g = vec2(float(i), float(j)), o = hash2(ip + g), r = g + o - fp; float d = dot(r, r);
    if (d < d1) { d2 = d1; d1 = d; id = ip + g; } else if (d < d2) d2 = d;
  }
  return vec4(sqrt(d1), sqrt(d2), id);
}

void main() {
  vec3 col; float a = v_col.a;
  if (v_mix >= 1.5) {
    float h = clamp(v_mix - 2.0, 0.0, 1.0);
    vec2 p = v_uv;
    vec2 wp = p + 85.0 * vec2(fbm(p / 110.0 + 4.0) - 0.5, fbm(p / 110.0 + 11.0) - 0.5) + 16.0 * vec2(fbm(p / 28.0 + 8.0) - 0.5, fbm(p / 28.0 + 2.0) - 0.5);          // warped, so nothing runs straight
    vec4 v = voro(wp / 170.0);                                                                      // a few big planes
    vec2 hr = hash2(v.zw);
    float rid = 1.0 - abs(2.0 * fbm(wp / 46.0) - 1.0), rid2 = 1.0 - abs(2.0 * fbm(wp / 17.0 + 5.0) - 1.0);   // ridged crags and small ribs
    float H = 0.65 * rid + 0.35 * rid2;
    float hx = 1.0 - abs(2.0 * fbm((wp + vec2(3.0, 0.0)) / 46.0) - 1.0), hy = 1.0 - abs(2.0 * fbm((wp + vec2(0.0, 3.0)) / 46.0) - 1.0);
    float gx = 1.0 - abs(2.0 * fbm((wp + vec2(2.0, 0.0)) / 17.0 + 5.0) - 1.0), gy = 1.0 - abs(2.0 * fbm((wp + vec2(0.0, 2.0)) / 17.0 + 5.0) - 1.0);
    vec2 grad = vec2(0.65 * (hx - rid) + 0.35 * (gx - rid2), 0.65 * (hy - rid) + 0.35 * (gy - rid2)) / 3.0;
    vec3 n = normalize(vec3((hr.x - 0.5) * 1.1 - grad.x * 14.0, (hr.y - 0.4) * 1.1 - grad.y * 14.0, 0.9));
    vec3 L = normalize(vec3(-0.5, -0.75, 0.55));
    float dif = clamp(dot(n, L), 0.0, 1.0);
    float spec = pow(clamp(dot(reflect(-L, n), vec3(0.0, 0.0, 1.0)), 0.0, 1.0), 22.0);
    vec3 shade = mix(vec3(0.42, 0.58, 0.78), vec3(0.98, 0.99, 1.0), smoothstep(0.1, 0.9, dif));
    col = shade + vec3(spec * 0.3);
    float cav = smoothstep(0.55, 0.15, H);                                // hollows hold blue shadow
    col = mix(col, vec3(0.5, 0.68, 0.88), cav * 0.35);
    float soak = 1.0 - smoothstep(0.0, 0.3, h);                      // the sea has soaked the foot: bluer and glassier
    col = mix(col, vec3(0.42, 0.7, 0.9), soak * 0.5);
    float melt = smoothstep(0.35, 0.75, fbm(vec2(p.x / 14.0, p.y / 160.0) + 2.0)); col = mix(col, vec3(0.78, 0.9, 0.97), melt * 0.25 * (1.0 - h));   // meltwater streaks run down
    col *= 0.95 + 0.1 * fbm(p / 3.0);                                // grain
    float gl = step(0.99, hash(floor(p / 2.2))) * (0.5 + 0.5 * sin(u_time * 3.0 + hash(floor(p / 2.2)) * 40.0));
    col += vec3(gl * 0.6) * dif;
  } else {
    float d = clamp(v_mix, 0.0, 1.0);
    vec2 p = v_uv;
    vec3 shallow = vec3(0.70, 0.90, 0.97), deep = vec3(0.10, 0.36, 0.64);
    col = mix(shallow, deep, pow(d, 0.65));
    float cl = fbm(p / 60.0 + 9.0); col *= 0.78 + 0.5 * cl;                                  // clouds of trapped air
    float str = vnoise(vec2(p.x / 10.0, p.y / 120.0 + u_time * 0.12)); col += vec3(0.5, 0.65, 0.7) * smoothstep(0.62, 0.95, str) * 0.28 * (1.0 - d);   // bubbles rising
    vec4 w = voro(p / 95.0 + 5.1); float fr = 1.0 - smoothstep(0.0, 0.05, w.y - w.x); col = mix(col, vec3(0.62, 0.84, 0.95), fr * 0.4 * (1.0 - 0.7 * d));
    vec4 w2 = voro(p / 38.0 + 1.3); float fr2 = 1.0 - smoothstep(0.0, 0.03, w2.y - w2.x); col = mix(col, deep * 0.8, fr2 * 0.25);
    float cau = sin(p.x * 0.07 + u_time * 0.8 + fbm(p / 40.0) * 6.0) * sin(p.y * 0.05 - u_time * 0.5); col += vec3(0.25, 0.4, 0.4) * max(cau, 0.0) * (1.0 - d) * 0.45;   // light from the surface
    a *= pow(1.0 - d, 1.15) * (0.85 + 0.3 * fbm(p / 25.0 + 2.0)); a = clamp(a + 0.04 * (1.0 - d), 0.0, 1.0);
  }
  vec4 c = vec4(col * v_col.rgb, a * u_alpha); c.rgb *= u_light; gl_FragColor = c;
}
