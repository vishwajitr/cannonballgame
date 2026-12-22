#version 300 es
layout(location=0) in vec3 position;
layout(location=1) in vec3 normal;
uniform mat4 model,projection;
out vec3 world,N,local;
void main(){
    local=position;
    world=(model*vec4(position,1.)).xyz;
    N=mat3(model)*normal;
    gl_Position=projection*vec4(world,1.);
}
