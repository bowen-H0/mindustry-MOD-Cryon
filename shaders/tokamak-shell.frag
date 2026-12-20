uniform sampler2D u_texture;
uniform int u_portCount;
uniform vec2 u_ports[8];
uniform float u_radius;
varying vec4 v_color;
varying vec2 v_texCoords;
varying vec2 v_local;
void main(){
    for(int i = 0; i < 8; i++){
        if(i < u_portCount){
            vec2 port = u_ports[i];
            float t = clamp(dot(v_local, port) / max(dot(port, port), 0.001), 0.0, 1.0);
            if(length(v_local - port * t) < u_radius) discard;
        }
    }
    gl_FragColor = texture2D(u_texture, v_texCoords) * v_color;
}
