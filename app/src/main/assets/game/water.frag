#version 300 es
precision highp float;
in vec2 uv;
out vec4 color;
uniform sampler2D sea,objects;
uniform float time;
uniform vec4 deck; // cosine, sine, half width, half depth
uniform vec4 camera; // screen center, eye line and projection scales
void main(){
    vec4 object=texture(objects,uv);
    if(object.a>.999){color=object;return;}

    float wave=sin(uv.y*570.+sin(uv.x*29.+time)*1.9+time*2.)+
               .55*sin(uv.y*940.+uv.x*45.-time*2.6);
    float ripple=smoothstep(.0,.12,.43-uv.y);
    vec3 lagoon=texture(sea,vec2(uv.x,1.-uv.y)+vec2(.0017,.00065)*wave*ripple).rgb;
    // Find the nearest deck edge under this screen column. Both the contact
    // shadow and reflected image follow the deck through a full revolution.
    if(uv.y<camera.y && uv.y>.16){
        float k=(uv.x-camera.x)/(18.*camera.z);
        vec2 origin=18.*vec2(deck.y,-deck.x);
        vec2 dir=vec2(deck.x*k-deck.y,deck.y*k+deck.x);
        vec2 inv=mix(vec2(-1.),vec2(1.),greaterThanEqual(dir,vec2(0.)))/max(abs(dir),vec2(.00001));
        vec2 t0=(-deck.zw-origin)*inv,t1=(deck.zw-origin)*inv;
        vec2 entry=min(t0,t1),exitRay=max(t0,t1);
        float nearZ=max(entry.x,entry.y);
        float span=min(exitRay.x,exitRay.y)-nearZ;
        if(span>0.){
        float line=camera.y-6.16*camera.w*18./nearZ;
        float d=line-uv.y;
        float coverage=smoothstep(0.,.38,span);
        lagoon*=1.-.31*coverage*(1.-smoothstep(.0,.028,abs(d)));
        vec2 mirror=vec2(uv.x+wave*(.003+d*.11),line+d*1.8+.004*wave);
        vec4 ref=texture(objects,mirror);
        float fade=coverage*(1.-smoothstep(.005,.16,d))*smoothstep(-.01,.003,d);
        lagoon=mix(lagoon,ref.rgb,ref.a*fade*(.38+.15*wave));
        lagoon+=vec3(.56,.95,1.)*smoothstep(1.28,1.55,wave)*fade*.30;
        }
    }
    color=vec4(object.rgb+lagoon*(1.-object.a),1.);
}
