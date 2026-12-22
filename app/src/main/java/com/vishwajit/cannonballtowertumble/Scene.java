package com.vishwajit.cannonballtowertumble;

import android.graphics.*;
import java.util.*;
import javax.vecmath.*;

final class Scene {
    static final int[] COLORS={0xff923df6,0xff347dfa,0xff05d5b6,0xffffd409,0xffff7b14,0xffff324b};
    static final int[][] SIDES={{0,2,3,1},{4,5,7,6},{0,4,6,2},{1,3,7,5},{2,6,7,3},{0,1,5,4}};
    // Texture coordinates run left to right along the long axis of each beam.
    static final int[][] UV={{2,3,1,0},{7,6,4,5},{6,2,0,4},{3,7,5,1},{6,7,3,2},{0,1,5,4}};
    final BlockFinish finish=new BlockFinish();
    final float[][] quads=new float[6][8];
    final float[] lighting=new float[6];
    final Paint enamel=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path path=new Path();
    final float[] core=new float[16];
    final Vector3f[] points=new Vector3f[8];
    final Vector3f u=new Vector3f(),v=new Vector3f(),normal=new Vector3f();
    final BlockOrder blockOrder=new BlockOrder();
    final ArrayList<Tower.Block> order=new ArrayList<>();
    float base,scale,eye;
    Scene(){
        for(int i=0;i<8;i++) points[i]=new Vector3f();
        enamel.setStyle(Paint.Style.FILL_AND_STROKE);
        enamel.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
    }
    void resize(float height,int level){
        base=height*.595f;
        scale=Math.min(36,height*.405f/(level<9?9:11));
        eye=5.4f;
        if(level>0 && level%10==0){
            Animal animal=Animal.at(level);
            // Account for perspective on the front row so tall horns clear the HUD.
            float depth=.5f+Animal.ROW_Z;
            float projected=eye+(animal.rows.length-eye)*18/(18-depth);
            scale=Math.min(scale,(base-165)/projected);
        }
    }
    float screenX(float x,float z){ return 200+x*scale*18/(18+z); }
    float screenY(float y,float z){ return base-eye*scale+(eye-y)*scale*18/(18+z); }
    static int shade(int color,float f){
        return Color.rgb(Math.min(255,(int)(Color.red(color)*f)),Math.min(255,(int)(Color.green(color)*f)),
                Math.min(255,(int)(Color.blue(color)*f)));
    }
    // Draw the same rotated box used by the collision solver.
    float cos=1,sin;
    void corner(float x,float y,float z,boolean first){
        float depth=z*cos-x*sin;
        float a=screenX(x*cos+z*sin,depth),b=screenY(y,depth);
        if(first) path.moveTo(a,b); else path.lineTo(a,b);
    }
    void slab(Canvas c,float d,float top,float bottom,int front,int side){
        float w=Tower.HALF_WIDTH;
        path.rewind();
        corner(-w,top,-d,true);corner(w,top,-d,false);
        corner(w,bottom,-d,false);corner(-w,bottom,-d,false);
        path.close();paint.setColor(front);c.drawPath(path,paint);
        if(Math.abs(sin)*18<=w) return;
        if(sin<0) w=-w;
        path.rewind();
        corner(w,top,-d,true);corner(w,top,d,false);
        corner(w,bottom,d,false);corner(w,bottom,-d,false);
        path.close();paint.setColor(side);c.drawPath(path,paint);
    }
    static final float WATER=-1.85f;
    boolean updateWater(Tower tower,float dt){
        boolean animating=false;
        for(Tower.Block b:tower.blocks){
            if(!b.removed || b.sinking>=.52f) continue;
            Vector3f pos=b.pose.origin;
            if(pos.z < -9 || Math.abs(pos.x)>10){
                b.sinking=.52f;
                continue;
            }
            animating=true;
            if(b.sinking<0){
                b.drift.y-=18*dt;
                pos.scaleAdd(dt,b.drift,pos);
                // Farther away the painted horizon limits the depth of the water.
                if(pos.y<=waterHeight(pos.z)+.55f) b.sinking=0;
            }else{
                b.sinking+=dt;
                pos.x+=b.drift.x*.08f*dt;
                pos.y-=dt*3.5f;
            }
        }
        return animating;
    }
    float waterHeight(float z){
        return Math.min(WATER,eye-(eye-base*.035f/scale)*(18+z)/18);
    }
    void sinkingBlock(Canvas c,Tower.Block b){
        Vector3f pos=b.view.origin;
        float x=screenX(pos.x,pos.z),y=screenY(waterHeight(pos.z),pos.z);
        float t=Math.max(0,b.sinking/.52f);
        if(t<.85f){
            c.save();
            c.clipRect(-500,-500,900,y);
            c.translate(0,scale*t*t*b.width);
            cube(c,b);
            c.restore();
        }
        splash(c,b);
    }
    void splash(Canvas c,Tower.Block b){
        if(b.sinking<0) return;
        Vector3f pos=b.view.origin;
        float x=screenX(pos.x,pos.z),y=screenY(waterHeight(pos.z),pos.z);
        float t=b.sinking/.52f;
        float radius=scale*18/(18+pos.z)*1.25f*(.35f+t);
        paint.setColor(Color.argb((int)(220*(1-t)),220,255,255));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.8f);
        c.drawOval(x-radius,y-radius*.2f,x+radius,y+radius*.2f,paint);
        paint.setStyle(Paint.Style.FILL);
        for(int i=-2;i<=2;i++){
            float arc=t*(1-t)*(3-Math.abs(i));
            c.drawCircle(x+i*radius*.55f,y-arc*scale*1.25f,3.3f*(1-t),paint);
        }
    }
    void draw(Canvas c,Tower tower){
        cos=tower.rotation.m00;
        sin=tower.rotation.m02;
        // Both long faces of the symmetric deck have the same trim and rivets.
        if(cos<0){cos=-cos;sin=-sin;}
        for(Tower.Block b:tower.blocks){
            if(!b.removed || b.sinking<.52f) b.updateView(tower.rotation);
        }
        for(Tower.Block b:tower.blocks){
            if(b.removed && b.sinking<.52f && b.view.origin.z>0) sinkingBlock(c,b);
        }
        paint.setStyle(Paint.Style.FILL);
        float d=tower.halfDepth,w=Tower.HALF_WIDTH;
        slab(c,d,-.62f,-.76f,0xff803733,0xff57223b);
        slab(c,d,-.15f,-.63f,0xffdf7228,0xffaa4223);
        slab(c,d,0,-.16f,0xffffbd37,0xfff59823);
        for(int i=-3;cos*18>d && i<=3;i++){
            float z=-d*cos-i*sin;
            float x=screenX(i*cos-d*sin,z),y=screenY(-.4f,z);
            paint.setColor(0xff913a24);c.drawCircle(x,y,3,paint);
            paint.setColor(0xffffdf83);c.drawCircle(x,y-1,2,paint);
        }
        path.rewind();
        corner(-w,0,-d,true);corner(w,0,-d,false);corner(w,0,d,false);corner(-w,0,d,false);
        path.close();paint.setColor(0xffffe4a9);c.drawPath(path,paint);
        c.save();
        c.clipPath(path);
        order.clear();
        for(Tower.Block b:tower.blocks){
            if(b.removed) continue;
            order.add(b);
            Vector3f p=b.view.origin;
            if(p.y<1.7 && p.y>0 && p.x*p.x+p.z*p.z<22){
                float x=screenX(p.x,p.z)+4,y=screenY(0,p.z)+2;
                paint.setColor(0x44632531);
                c.drawOval(x-scale*.73f,y-scale*.24f,x+scale*.73f,y+scale*.24f,paint);
            }
        }
        c.restore();
        blockOrder.sort(order,eye);
        for(Tower.Block b:order) cube(c,b);
        for(Tower.Block b:tower.blocks){
            if(b.removed && b.sinking<.52f && b.view.origin.z<=0) sinkingBlock(c,b);
        }
    }
    void cube(Canvas c,Tower.Block b){
        for(int i=0;i<8;i++){
            Vector3f p=points[i];
            float x=(i&1)-.5f,y=(i>>1&1)-.5f,z=(i>>2)-.5f;
            p.set(x*(b.width-.15f),y*.85f,z*.85f);
            b.view.transform(p);
            core[i*2]=screenX(p.x,p.z);
            core[i*2+1]=screenY(p.y,p.z);
            p.set(x*(b.width-.018f),y*.982f,z*.982f);
            b.view.transform(p);
        }
        // A continuous shell behind the rounded face decals closes the seams
        // at oblique angles. Inset its outline to keep the outer corners soft.
        float radius=scale*18/(18+b.view.origin.z)*.069f;
        enamel.setStrokeWidth(2*radius);
        enamel.setColor(finish.edgeColor(b));
        int visible=0;
        for(int side=0;side<SIDES.length;side++){
            int[] face=SIDES[side];
            Vector3f a=points[face[0]];
            u.sub(points[face[1]],a);
            v.sub(points[face[3]],a);
            normal.cross(u,v);
            normal.normalize();
            if(normal.x*a.x+normal.y*(a.y-eye)+normal.z*(a.z+18)>=0) continue;
            visible|=1<<side;
            float[] quad=quads[side];
            lighting[side]=.65f+.48f*normal.y-.31f*normal.z-.21f*normal.x;
            for(int j=0;j<4;j++){
                Vector3f p=points[UV[side][j]];
                quad[j*2]=screenX(p.x,p.z);
                quad[j*2+1]=screenY(p.y,p.z);
            }
            path.rewind();
            for(int j=0;j<4;j++){
                int k=face[j]*2;
                if(j==0) path.moveTo(core[k],core[k+1]); else path.lineTo(core[k],core[k+1]);
            }
            path.close();
            c.drawPath(path,enamel);
        }
        for(int side=0;side<SIDES.length;side++){
            if((visible & (1<<side))==0) continue;
            finish.draw(c,b,side==2 || side==3?1:(int)b.width,lighting[side],quads[side],side==0);
        }
    }
}
