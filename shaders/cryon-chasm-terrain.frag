#define HIGHP
uniform vec3 u_eye;
varying vec3 v_position;
varying vec3 v_normal;
varying vec4 v_color;
void main(){
    vec3 normal = normalize(v_normal);
    float light = 0.30 + 0.70 * max(dot(normal, normalize(vec3(-0.5, 0.8, 0.35))), 0.0);
    vec3 color = v_color.rgb * light;
    float fog = clamp((distance(u_eye, v_position) - 110.0) / 260.0, 0.0, 0.65);
    color = mix(color, vec3(0.018, 0.035, 0.043), fog);
    gl_FragColor = vec4(color, 1.0);
}
