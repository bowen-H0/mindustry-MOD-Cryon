#define HIGHP
uniform sampler2D u_texture;
uniform sampler2D u_depth;
uniform vec2 u_resolution;
varying vec2 v_texCoords;

void main(){
    vec2 uv = v_texCoords;
    float mask = texture2D(u_texture, uv).a;
    if(mask < 0.001) discard;

    // A depth-tested 3D mesh is rendered once for the entire view; floors only mask its visibility.
    vec3 color = texture2D(u_depth, uv).rgb;

    // Only the outer edge of an opening receives a dark lip; adjacent chasm tiles remain seamless.
    vec2 pixel = vec2(3.0) / u_resolution;
    float edge = texture2D(u_texture, uv + vec2(pixel.x, 0.0)).a;
    edge = min(edge, texture2D(u_texture, uv - vec2(pixel.x, 0.0)).a);
    edge = min(edge, texture2D(u_texture, uv + vec2(0.0, pixel.y)).a);
    edge = min(edge, texture2D(u_texture, uv - vec2(0.0, pixel.y)).a);
    color *= mix(0.45, 1.0, smoothstep(0.0, 1.0, edge));
    gl_FragColor = vec4(color, mask);
}
