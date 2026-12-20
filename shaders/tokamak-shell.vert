attribute vec4 a_position;
attribute vec4 a_color;
attribute vec2 a_texCoord0;
uniform mat4 u_projTrans;
uniform vec2 u_center;
varying vec4 v_color;
varying vec2 v_texCoords;
varying vec2 v_local;
void main(){
    v_color = a_color;
    v_color.a *= 255.0 / 254.0;
    v_texCoords = a_texCoord0;
    v_local = a_position.xy - u_center;
    gl_Position = u_projTrans * a_position;
}
