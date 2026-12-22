#version 300 es
precision highp float;
uniform highp sampler2DShadow shadows;
uniform mat4 sun,model;
uniform float halfWidth;
uniform vec3 tint;
uniform sampler2D face;
uniform int material;
uniform float water;
in vec3 world,N,local;
out vec4 color;

float exposure(vec3 n){
    vec3 uv=(sun*vec4(world+n*.027,1.)).xyz*.5+.5;
    if(any(greaterThan(abs(uv.xy-.5),vec2(.495)))) return 1.;
    float s=0.;
    for(int i=-1;i<=1;i++) for(int j=-1;j<=1;j++)
        s+=texture(shadows,uv+vec3(vec2(i,j)*.00155,-.00065));
    return s/9.;
}
void main(){
    bool gun=material==4 || material==5;
    bool enamel=material<=1 || material==6;
    if(!gun && world.y<water) discard;
    vec3 n=normalize(N);
    // A subtle crown on each enamel face bends the reflected highlights.
    // Use the true face normal for the bevels and the shadow bias.
    vec3 surface=n;
    vec3 tangent=mat3(model)*vec3(local.x*.5/max(.5,halfWidth),local.yz);
    tangent-=n*dot(tangent,n);
    if(enamel) n=normalize(n+tangent*.34);
    vec3 v=gun?vec3(0.,0.,-1.):normalize(vec3(0.,5.4,-18.)-world);
    vec3 l=normalize(vec3(-4.,9.,-5.));
    vec3 r=reflect(-v,n);
    float light=gun?1.:exposure(surface);
    float diffuse=max(0.,dot(n,l));
    float edge=pow(1.-max(0.,dot(n,v)),3.);
    float gloss=max(0.,dot(n,normalize(v+l)));
    vec3 base=tint;
    if(material==6 && local.z<-.45) base=texture(face,local.xy*vec2(.5/halfWidth,-1.)+.5).rgb;
    if(material==1){
        // Keep each icon upright when looking directly at any local face.
        vec3 a=abs(local);
        vec2 uv;
        if(a.z>=max(a.x,a.y)) uv=vec2(-sign(local.z)*local.x,-local.y);
        else if(a.x>=a.y) uv=vec2(sign(local.x)*local.z,-local.y);
        else uv=vec2(local.x,-sign(local.y)*local.z);
        base=texture(face,clamp(uv+.5,.047,.953)).rgb;
    }
    if(material==2){
        // Honey-coloured wood, with grain running along the deck.
        float grain=local.y*68.+local.z*43.+sin(local.x*2.3+local.y*10.);
        base*=.98+.035*sin(grain)+.018*sin(grain*2.7);
    }
    vec3 ambient=vec3(.56,.58,.67)+.13*n.y;
    vec3 lit=base*(ambient+vec3(.82,.77,.63)*diffuse*light);
    lit+=base*.14*max(0.,-n.y)*vec3(.1,1.,1.);
    lit+=vec3(.33,.58,.82)*edge*.49;
    lit+=vec3(1.,.99,.92)*(pow(gloss,90.)*1.15+pow(gloss,12.)*.135)*light;
    // Reflections of the sky and two broad studio lights on curved edges.
    float strip=smoothstep(.65,.98,dot(r,normalize(vec3(-.66,.52,-.6))));
    float rim=smoothstep(.8,.99,dot(r,normalize(vec3(.75,.62,.28))));
    lit+=vec3(.8,.94,1.)*(.22*strip+.45*rim)*(.3+.7*light);
    if(enamel){
        float facing=max(0.,dot(surface,v));
        float shade=smoothstep(-.46,.4,tangent.y);
        lit*=mix(.91,1.06,shade);
        lit*=.80+.20*smoothstep(.0,.58,facing);
        // Broad softbox and a smaller specular catch on the sunward corner.
        float spot=length((tangent.xy-vec2(-.36,.39))*vec2(halfWidth*2.,1.));
        lit+=vec3(.14,.15,.17)*exp(-spot*spot*14.)*light*facing;
        lit+=vec3(.66,.76,.87)*exp(-spot*spot*760.)*light*facing;
        lit+=vec3(.065,.078,.10)*smoothstep(.17,.44,tangent.y)*facing*light;
        lit*=1.-.15*smoothstep(.33,.45,-tangent.y);
    }
    if(material==3 || gun){
        float sky=smoothstep(-.18,.65,r.y);
        float band=pow(max(0.,dot(r,normalize(vec3(-.76,.24,-.6)))),14.);
        float hot=pow(max(0.,dot(r,normalize(vec3(.85,.45,-.3)))),22.);
        lit=base*(.4+.65*sky+.34*diffuse+.65*strip+.4*rim);
        lit+=(material==4?vec3(.45,.65,1.):vec3(1.,.87,.5))*
            (.6*band+.38*hot+.23*edge+.14*sky+.1*rim);
        lit+=vec3(1.,.99,.87)*pow(gloss,50.);
        lit*=.63+.37*light;
        if(material==4) lit*=vec3(.71,.78,.92);
        else lit*=vec3(1.,.92,.87);
    }
    color=vec4(lit,1.);
}
