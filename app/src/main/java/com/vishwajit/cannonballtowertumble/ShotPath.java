package com.vishwajit.cannonballtowertumble;

/** One ballistic arc projected through a perspective camera. t=1 is the tower plane. */
final class ShotPath {
    static final float FLIGHT=.42f;
    private static final float DEPTH=1.27f;
    static float launchRadius(boolean bomb){return bomb?34.8f:24f;}
    static float impactRadius(boolean bomb,float scale){
        return launchRadius(bomb)/((1+DEPTH)*scale);
    }
    private final float x0,y0,dx,dy,gravity,radius;
    final float landing;

    ShotPath(float x,float y,float targetX,float targetY,float radius,float height){
        x0=x;
        y0=y;
        dx=targetX-x;
        dy=targetY-y;
        this.radius=radius;
        gravity=Math.max(145,height*.22f-dy*.87f);
        // Intersect the descending branch with the lagoon beyond the tower.
        float horizon=height*.56f;
        float water=Math.max(targetY+12,height*.67f);
        float b=dy*(1+DEPTH)-gravity+(y0-horizon)*DEPTH;
        float c=y0-horizon-(water-horizon)*(1+DEPTH);
        landing=(-b+(float)Math.sqrt(b*b-4*gravity*c))/(2*gravity);
    }
    float x(float t){return x0+dx*(1+DEPTH)*t/(1+DEPTH*t);}
    float y(float t){return y0+(dy*(1+DEPTH)+gravity*(t-1))*t/(1+DEPTH*t);}
    float radius(float t){return radius/(1+DEPTH*t);}
}
