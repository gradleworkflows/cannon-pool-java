#ifdef GL_ES
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
#endif
// The per-pixel light of a ship's inside: the colour of the light that reaches this spot (sun, moon and lamps, with shadows, from the light field picture), and a bump from the picture's own
// brightness, so carvings, planks, door frames and gold catch the light from the strongest light's side and fall into shadow on the other.
varying vec2 v_uv; varying vec4 v_col; varying float v_mix; varying vec2 v_pos;
uniform sampler2D u_tex; uniform sampler2D u_lmap; uniform sampler2D u_ldir;
uniform float u_map; uniform vec3 u_sun; uniform float u_alpha; uniform vec3 u_light; uniform vec3 u_lm0; uniform vec3 u_lm1; uniform vec2 u_texel;
float lum(vec4 c) { return dot(c.rgb, vec3(0.3, 0.59, 0.11)); }
void main() {
  vec4 t = texture2D(u_tex, v_uv); vec4 tt = v_mix > 1.5 ? vec4(1.0, 1.0, 1.0, t.a) : t; vec4 c = v_col * mix(vec4(1.0), tt, min(v_mix, 1.0)); c.a *= u_alpha;
  vec2 q = vec2(u_lm0.x * v_pos.x + u_lm0.y * v_pos.y + u_lm0.z, u_lm1.x * v_pos.x + u_lm1.y * v_pos.y + u_lm1.z);
  vec3 L = vec3(1.0); float bump = 1.0;
  if (u_map < 0.5) {
    if (v_mix > 0.5 && v_mix < 1.5 && t.a > 0.9 && u_sun.z > 0.02) {
      vec4 tl = texture2D(u_tex, v_uv - vec2(u_texel.x, 0.0)), tr = texture2D(u_tex, v_uv + vec2(u_texel.x, 0.0)), tu = texture2D(u_tex, v_uv - vec2(0.0, u_texel.y)), td = texture2D(u_tex, v_uv + vec2(0.0, u_texel.y));
      if (tl.a > 0.9 && tr.a > 0.9 && tu.a > 0.9 && td.a > 0.9) {
        float gx = lum(tr) - lum(tl), gy = lum(td) - lum(tu);
        vec3 n = normalize(vec3(-gx * 3.0, -gy * 3.0, 1.0)); vec3 ld = normalize(vec3(u_sun.xy * 0.9, 0.55));
        bump = mix(1.0, clamp(dot(n, ld) / ld.z, 0.7, 1.3), u_sun.z * 0.7);
      }
    }
  } else if (q.x >= 0.0 && q.x <= 1.0 && q.y >= 0.0 && q.y <= 1.0) {
    L = texture2D(u_lmap, q).rgb * 1.25; vec4 D = texture2D(u_ldir, q);
    if (v_mix > 0.5 && v_mix < 1.5 && t.a > 0.9 && D.b > 0.02) {
      vec4 tl = texture2D(u_tex, v_uv - vec2(u_texel.x, 0.0)), tr = texture2D(u_tex, v_uv + vec2(u_texel.x, 0.0)), tu = texture2D(u_tex, v_uv - vec2(0.0, u_texel.y)), td = texture2D(u_tex, v_uv + vec2(0.0, u_texel.y));
      if (tl.a > 0.9 && tr.a > 0.9 && tu.a > 0.9 && td.a > 0.9) {
        float gx = lum(tr) - lum(tl), gy = lum(td) - lum(tu);
        vec3 n = normalize(vec3(-gx * 3.0, -gy * 3.0, 1.0)); vec3 ld = normalize(vec3((D.rg * 2.0 - 1.0) * 0.9, 0.55));
        bump = mix(1.0, clamp(dot(n, ld) / ld.z, 0.55, 1.5), D.b * 0.85);
      }
    }
  }
  c.rgb *= u_light * L * bump; gl_FragColor = c;
}
