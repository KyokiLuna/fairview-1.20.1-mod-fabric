#version 150
uniform sampler2D DiffuseSampler;
uniform vec2 OutSize;
uniform vec3 Grade;
in vec2 texCoord;
out vec4 fragColor;
void main(){
    vec2 uv=texCoord,px=1.0/OutSize;
    vec3 c=texture(DiffuseSampler,uv).rgb;
    float lum=dot(c,vec3(.25,.65,.10));
    vec3 faded=mix(vec3(lum),c,.85);
    c=(faded-.4)*1.055+.406;
    c*=Grade;
    c+=vec3(.007,.012,.021)*(1.-lum);
    float border=dot(uv-.5,uv-.5);
    c*=1.-.46*border;
    if(Grade.b>1.04){
        vec3 glow=vec3(0.);
        for(int k=1;k<=5;k++){
            vec3 p=texture(DiffuseSampler,uv+px*vec2(0.,float(k*k))).rgb;
            glow+=max(p-.73,vec3(0.));
        }
        c+=glow*.123;
    }
    float grain=fract(52.982*fract(dot(gl_FragCoord.xy,vec2(.06711,.00584))));
    fragColor=vec4(c+(grain-.5)*.013,1.);
}
