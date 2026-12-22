package com.vishwajit.cannonballtowertumble;

import java.nio.*;
import static android.opengl.GLES30.*;

/** Object-space vertices and smooth normals. Built once per GL context. */
final class GameMesh {
    private final int vao,count;
    private GameMesh(Builder data){
        int[] ids=new int[2];
        glGenVertexArrays(1,ids,0);
        vao=ids[0];
        glBindVertexArray(vao);
        glGenBuffers(2,ids,0);
        glBindBuffer(GL_ARRAY_BUFFER,ids[0]);
        glBufferData(GL_ARRAY_BUFFER,data.vertices.position()*4,data.vertices.flip(),GL_STATIC_DRAW);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER,ids[1]);
        count=data.indices.position();
        glBufferData(GL_ELEMENT_ARRAY_BUFFER,count*2,data.indices.flip(),GL_STATIC_DRAW);
        for(int i=0;i<2;i++){
            glEnableVertexAttribArray(i);
            glVertexAttribPointer(i,3,GL_FLOAT,false,24,i*12);
        }
        glBindVertexArray(0);
    }
    void draw(){
        glBindVertexArray(vao);
        glDrawElements(GL_TRIANGLES,count,GL_UNSIGNED_SHORT,0);
    }
    private static final class Builder {
        final FloatBuffer vertices;
        final ShortBuffer indices;
        Builder(int rows,int columns,int patches){
            vertices=ByteBuffer.allocateDirect(rows*columns*patches*24).order(ByteOrder.nativeOrder()).asFloatBuffer();
            indices=ByteBuffer.allocateDirect((rows-1)*(columns-1)*patches*12).order(ByteOrder.nativeOrder()).asShortBuffer();
        }
        void quad(int stride){
            short d=(short)(vertices.position()/6-1),a=(short)(d-stride-1);
            indices.put(a).put((short)(a+1)).put(d).put(a).put(d).put((short)(d-1));
        }
    }

    static GameMesh box(float w,float h,float d,float radius){
        float[] half={w/2,h/2,d/2},p=new float[3],n=new float[3];
        int steps=8;
        Builder data=new Builder(steps,steps,6);
        // Round a box by projecting the perimeter grid onto a smaller box
        // and offsetting it along the normal. The six patches share seams.
        for(int face=0;face<6;face++){
            int a=face/2,b=(a+1)%3,c=(a+2)%3;
            p[a]=(face%2==0?1:-1)*half[a];
            for(int i=0;i<steps;i++) for(int j=0;j<steps;j++){
                p[b]=grid(i,half[b],radius);
                p[c]=grid(j,half[c],radius);
                float length=0;
                for(int k=0;k<3;k++){
                    float inner=half[k]-radius;
                    n[k]=p[k]-Math.max(-inner,Math.min(inner,p[k]));
                    length+=n[k]*n[k];
                }
                float f=1/(float)Math.sqrt(length);
                for(int k=0;k<3;k++) data.vertices.put(p[k]+n[k]*(radius*f-1));
                for(float v:n) data.vertices.put(v*f);
                if(i>0 && j>0) data.quad(steps);
            }
        }
        return new GameMesh(data);
    }
    private static float grid(int i,float half,float r){
        return i<4?-half+i*r/3:half-(7-i)*r/3;
    }

    // Sweep a radius/height profile about the local Y axis.
    static GameMesh lathe(float... pairs){
        int rows=pairs.length/2,steps=48;
        Builder data=new Builder(rows,steps+1,1);
        for(int i=0;i<rows;i++){
            int a=2*Math.max(0,i-1),b=2*Math.min(rows-1,i+1);
            float nr=pairs[b+1]-pairs[a+1],ny=pairs[a]-pairs[b];
            float f=1/(float)Math.hypot(nr,ny);
            for(int j=0;j<=steps;j++){
                double angle=j*Math.PI*2/steps;
                float x=(float)Math.cos(angle),z=(float)Math.sin(angle);
                data.vertices.put(x*pairs[2*i]).put(pairs[2*i+1]).put(z*pairs[2*i]);
                data.vertices.put(x*nr*f).put(ny*f).put(z*nr*f);
                if(i>0 && j>0) data.quad(steps+1);
            }
        }
        return new GameMesh(data);
    }
    static GameMesh sphere(float radius){
        float[] profile=new float[34];
        for(int i=0;i<=16;i++){
            double angle=(i-8)*Math.PI/16;
            profile[2*i]=radius*(float)Math.cos(angle);
            profile[2*i+1]=radius*(float)Math.sin(angle);
        }
        return lathe(profile);
    }
}
