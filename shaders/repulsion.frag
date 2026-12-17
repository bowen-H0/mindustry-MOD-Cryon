varying vec2 v_texCoords;
varying vec4 v_color;
uniform sampler2D u_texture;
uniform vec3 u_tint;
uniform float u_amount;

void main(){
    vec4 pixel = texture2D(u_texture, v_texCoords);
    vec3 rgb = mix(pixel.rgb, u_tint, u_amount);
    gl_FragColor = vec4(vec3(1.0) - rgb, pixel.a) * v_color;
}
