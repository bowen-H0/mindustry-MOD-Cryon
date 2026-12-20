attribute vec4 a_position;
attribute vec3 a_normal;
attribute vec4 a_color;
uniform mat4 u_proj;
varying vec3 v_position;
varying vec3 v_normal;
varying vec4 v_color;
void main(){
    v_position = a_position.xyz;
    v_normal = a_normal;
    v_color = a_color;
    gl_Position = u_proj * a_position;
}
