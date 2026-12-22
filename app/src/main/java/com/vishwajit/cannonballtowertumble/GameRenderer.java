package com.vishwajit.cannonballtowertumble;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.opengl.*;
import android.util.Log;
import java.io.*;
import java.nio.charset.StandardCharsets;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;
import static android.opengl.GLES30.*;

/** All GL resources belong to the surface's rendering thread. */
final class GameRenderer implements GLSurfaceView.Renderer {
    private static final int SHADOW=1024;
    private static final int[] COLORS={0xff862aff,0xff1866ff,0xff00d7ab,0xffffd100,0xffff6905,0xffff183f};
    private final AssetManager assets;
    private final Bitmap sea;
    private final BlockFinish finish;
    private static final int DENT=Material.values().length;
    private static final int PRINT=DENT+1;
    private final int[] faces=new int[PRINT+Portrait.PRINTS.length()];
    private final GameMesh[] blocks=new GameMesh[4];
    private final GameMesh[][] platforms=new GameMesh[2][3];
    private final Runnable ready,failed;
    private boolean broken,first,redraw;
    volatile long renderedFrames;
    private int width,height,sceneW,sceneH,lagoon,shadowMap,depthTarget,objects,target,depth;
    private int scene,shadow,water;
    private int modelLoc,tintLoc,materialLoc,waterLoc,widthLoc;
    private final int[] id=new int[1];
    private GameMesh stud,barrel,collar,band,ball,base,bracket,bolt;
    private final float[] model=new float[16],projection=new float[16],sun=new float[16],gun=new float[16];
    private final float[] temp=new float[16],view=new float[16];

    GameRenderer(GameView game,Runnable ready,Runnable failed){
        assets=game.getContext().getAssets();
        sea=game.sea;
        finish=game.scene.finish;
        this.ready=ready;
        this.failed=failed;
    }

    // Swap snapshots, never read Bullet bodies on the GL thread.
    static final class Frame {
        float[][] poses=new float[0][];
        int[] colors,materials,prints;
        float[] widths,clip;
        float scale,base,unit,angle,pitch,recoil,shakeX,shakeY,time;
        int size;
        final float[] deck={1,0,0,0, 0,1,0,0, 0,0,1,0, 0,0,0,1};
        float halfDepth;
        boolean sameScene(Frame b){
            if(halfDepth!=b.halfDepth || !java.util.Arrays.equals(deck,b.deck)) return false;
            if(size!=b.size || scale!=b.scale || base!=b.base || unit!=b.unit ||
                    angle!=b.angle || pitch!=b.pitch || recoil!=b.recoil ||
                    shakeX!=b.shakeX || shakeY!=b.shakeY) return false;
            for(int i=0;i<size;i++){
                if(prints[i]!=b.prints[i] || colors[i]!=b.colors[i] || materials[i]!=b.materials[i] ||
                        widths[i]!=b.widths[i] || clip[i]!=b.clip[i] ||
                        !java.util.Arrays.equals(poses[i],b.poses[i])) return false;
            }
            return true;
        }
        void captureTower(Tower tower,Scene scene){
            int count=tower.blocks.size();
            if(poses.length<count){
                poses=new float[count][16];
                colors=new int[count];materials=new int[count];prints=new int[count];
                widths=new float[count];clip=new float[count];
            }
            halfDepth=tower.halfDepth;
            deck[0]=deck[10]=tower.rotation.m00;
            deck[8]=tower.rotation.m02;
            deck[2]=tower.rotation.m20;
            size=0;
            for(Tower.Block b:tower.blocks){
                if(b.removed && b.sinking>=.52f) continue;
                b.updateView(tower.rotation);
                b.view.getOpenGLMatrix(poses[size]);
                float t=Math.max(0,b.sinking/.52f);
                poses[size][13]-=t*t*b.width;
                clip[size]=b.removed?scene.waterHeight(b.pose.origin.z):-100;
                widths[size]=b.width;
                materials[size]=b.dented?DENT:b.material.ordinal();
                int mark=Portrait.PRINTS.indexOf(b.tile);
                prints[size]=mark<0?0:PRINT+mark;
                colors[size]=b.tile==0?COLORS[b.color]:Portrait.color(b.tile);
                size++;
            }
        }
        void capture(GameView g,float sx,float sy,float seconds){
            captureTower(g.tower,g.scene);
            unit=g.unit;scale=g.scene.scale; base=g.scene.base;
            angle=g.angle; pitch=g.pitch; recoil=Math.max(0,g.flight-.26f)*70;
            shakeX=sx;shakeY=sy;time=seconds;
        }
    }
    private Frame pending=new Frame(),current=new Frame();
    private boolean dirty;
    synchronized void submit(GameView g,float sx,float sy,float seconds){
        pending.capture(g,sx,sy,seconds);
        dirty=true;
    }

    private int shader(int kind,String name){
        StringBuilder source=new StringBuilder();
        try(BufferedReader in=new BufferedReader(new InputStreamReader(assets.open("game/"+name),StandardCharsets.UTF_8))){
            String line;
            while((line=in.readLine())!=null) source.append(line).append('\n');
        }catch(IOException e){throw new IllegalStateException(e);}
        int s=glCreateShader(kind);
        glShaderSource(s,source.toString());
        glCompileShader(s);
        glGetShaderiv(s,GL_COMPILE_STATUS,id,0);
        if(id[0]==0) throw new IllegalStateException(name+" "+glGetShaderInfoLog(s));
        return s;
    }
    private int program(String vertex,String fragment){
        int p=glCreateProgram();
        int v=shader(GL_VERTEX_SHADER,vertex),f=shader(GL_FRAGMENT_SHADER,fragment);
        glAttachShader(p,v);glAttachShader(p,f);
        glLinkProgram(p);
        glDeleteShader(v);glDeleteShader(f);
        glGetProgramiv(p,GL_LINK_STATUS,id,0);
        if(id[0]==0) throw new IllegalStateException(glGetProgramInfoLog(p));
        return p;
    }
    private int texture(){
        glGenTextures(1,id,0);
        glBindTexture(GL_TEXTURE_2D,id[0]);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
        return id[0];
    }
    private int faceTexture(Bitmap face){
        int tex=texture();
        GLUtils.texImage2D(GL_TEXTURE_2D,0,face,0);
        glGenerateMipmap(GL_TEXTURE_2D);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR_MIPMAP_LINEAR);
        return tex;
    }
    private int framebuffer(){
        glGenFramebuffers(1,id,0);
        glBindFramebuffer(GL_FRAMEBUFFER,id[0]);
        return id[0];
    }
    private void validate(){
        if(glCheckFramebufferStatus(GL_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE)
            throw new IllegalStateException("Incomplete game framebuffer");
    }
    private void fail(Exception e){
        broken=true;
        Log.e("TowerRenderer","Using Canvas",e);
        failed.run();
    }
    @Override public void onSurfaceCreated(GL10 gl,EGLConfig config){
        try{
            first=true;
            target=0;
            shadow=program("scene.vert","depth.frag");
            scene=program("scene.vert","scene.frag");
            water=program("water.vert","water.frag");
            lagoon=texture();
            GLUtils.texImage2D(GL_TEXTURE_2D,0,sea,0);
            shadowMap=texture();
            glTexStorage2D(GL_TEXTURE_2D,1,GL_DEPTH_COMPONENT24,SHADOW,SHADOW);
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_COMPARE_MODE,GL_COMPARE_REF_TO_TEXTURE);
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_COMPARE_FUNC,GL_LEQUAL);
            depthTarget=framebuffer();
            glFramebufferTexture2D(GL_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_TEXTURE_2D,shadowMap,0);
            glDrawBuffers(1,new int[]{GL_NONE},0);
            glReadBuffer(GL_NONE);
            validate();
            Matrix.setLookAtM(view,0,-4,12,-5,0,3,0,0,1,0);
            Matrix.orthoM(temp,0,-6,6,-6,6,1,24);
            Matrix.multiplyMM(sun,0,temp,0,view,0);
            for(Material m:Material.values()){
                if(m!=Material.NORMAL) faces[m.ordinal()]=faceTexture(finish.specialFace(m,false));
            }
            java.util.Arrays.fill(faces,PRINT,faces.length,0);
            faces[DENT]=faceTexture(finish.specialFace(Material.STEEL,true));
            for(int i=0;i<blocks.length;i++)
                blocks[i]=GameMesh.box(i*2+.992f,.992f,.992f,.086f);
            for(int i=0;i<platforms.length;i++){
                float depth=2*Tower.deckHalfDepth(i+1);
                platforms[i][0]=GameMesh.box(2*Tower.HALF_WIDTH-.02f,.55f,depth-.03f,.07f);
                platforms[i][1]=GameMesh.box(2*Tower.HALF_WIDTH+.04f,.15f,depth+.04f,.054f);
                platforms[i][2]=GameMesh.box(2*Tower.HALF_WIDTH-.07f,.14f,depth-.06f,.046f);
            }
            stud=GameMesh.sphere(.089f);
            barrel=GameMesh.lathe(39,0,39,30,35,107,36,140,35,143,0,143);
            collar=GameMesh.lathe(34,0,41,0,43,2,44,6,44,15,43,18,40,20,29,20,28,18,28,13);
            band=GameMesh.lathe(34,0,38,0,40,2,40,6,38,8,34,8);
            ball=GameMesh.sphere(47);
            base=GameMesh.lathe(0,-14,77,-14,81,-12,81,3,78,6,0,6);
            bracket=GameMesh.box(32,66,58,14);
            bolt=GameMesh.sphere(11);
        }catch(RuntimeException e){fail(e);}
    }
    @Override public void onSurfaceChanged(GL10 gl,int w,int h){
        if(broken || w<1 || h<1) return;
        try{
            redraw=true;
            width=w;height=h;
            float factor=Math.min(1.3f,Math.min(1170f/w,2600f/h));
            sceneW=Math.round(w*factor);sceneH=Math.round(h*factor);
            if(target!=0){
                glDeleteFramebuffers(1,new int[]{target},0);
                glDeleteRenderbuffers(1,new int[]{depth},0);
                glDeleteTextures(1,new int[]{objects},0);
            }
            objects=texture();
            glTexStorage2D(GL_TEXTURE_2D,1,GL_RGBA8,sceneW,sceneH);
            target=framebuffer();
            glFramebufferTexture2D(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,objects,0);
            glGenRenderbuffers(1,id,0);
            depth=id[0];
            glBindRenderbuffer(GL_RENDERBUFFER,depth);
            glRenderbufferStorage(GL_RENDERBUFFER,GL_DEPTH_COMPONENT24,sceneW,sceneH);
            glFramebufferRenderbuffer(GL_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_RENDERBUFFER,depth);
            validate();
        }catch(RuntimeException e){fail(e);}
    }

    private void begin(int program,float[] camera){
        glUseProgram(program);
        modelLoc=glGetUniformLocation(program,"model");
        materialLoc=glGetUniformLocation(program,"material");
        tintLoc=glGetUniformLocation(program,"tint");
        widthLoc=glGetUniformLocation(program,"halfWidth");
        waterLoc=glGetUniformLocation(program,"water");
        glUniformMatrix4fv(glGetUniformLocation(program,"projection"),1,false,camera,0);
    }
    private void draw(GameMesh mesh,float[] pose,int rgb,int material,float clip){
        glUniformMatrix4fv(modelLoc,1,false,pose,0);
        if(materialLoc>=0){

            glUniform1i(materialLoc,material);
            glUniform3f(tintLoc,((rgb>>16)&255)/255f,((rgb>>8)&255)/255f,(rgb&255)/255f);
            glUniform1f(waterLoc,clip);
        }
        mesh.draw();
    }
    private void place(GameMesh mesh,float x,float y,float z,int rgb,int material){
        Matrix.setIdentityM(model,0);
        Matrix.translateM(model,0,x,y,z);
        draw(mesh,model,rgb,material,-100);
    }
    private void onDeck(Frame f,GameMesh mesh,float x,float y,float z,int rgb,int material){
        Matrix.translateM(model,0,f.deck,0,x,y,z);
        draw(mesh,model,rgb,material,-100);
    }
    private void tower(Frame f){
        if(materialLoc>=0){
            glActiveTexture(GL_TEXTURE2);
            glUniform1i(glGetUniformLocation(scene,"face"),2);
            glBindTexture(GL_TEXTURE_2D,faces[Material.GLASS.ordinal()]);
        }
        for(int i=0;i<f.size;i++){
            int special=f.prints[i]!=0?f.prints[i]:f.materials[i];
            if(materialLoc>=0){
                glUniform1f(widthLoc,f.widths[i]*.5f);
                if(special>=PRINT && faces[special]==0)
                    faces[special]=faceTexture(Portrait.print(Portrait.PRINTS.charAt(special-PRINT)));
                if(special!=0) glBindTexture(GL_TEXTURE_2D,faces[special]);
            }
            draw(blocks[(int)f.widths[i]/2],f.poses[i],f.colors[i],special>=PRINT?6:special==0?0:1,f.clip[i]);
        }
        GameMesh[] parts=platforms[f.halfDepth<1?0:1];
        onDeck(f,parts[0],0,-.39f,0,0xffb65013,2);
        onDeck(f,parts[1],0,-.075f,0,0xffffad24,2);
        onDeck(f,parts[2],0,-.686f,0,0xff743018,2);
        // Rivets follow the long edge facing the player, including the rear at 180°.
        if(Math.abs(f.deck[0])*18>f.halfDepth){
            float edge=Math.copySign(f.halfDepth-.02f,-f.deck[0]);
            for(int i=-3;i<=3;i++) onDeck(f,stud,i,-.39f,edge,0xffff9c05,3);
        }
    }
    private void cannon(Frame f){
        float w=width/f.unit,h=height/f.unit;
        Matrix.orthoM(temp,0,-w/2,w/2,-29,h-29,-300,300);
        temp[10]*=-1;
        begin(scene,temp);
        int blue=0xff102451,gold=0xffffa308;
        place(base,0,-11,0,gold,5);
        for(int side=-1;side<=1;side+=2){
            place(bracket,side*52,4,0,gold,5);
            place(bolt,side*52,14,-29,blue,4);
        }
        Matrix.setRotateM(gun,0,-f.angle,0,0,1);
        Matrix.rotateM(gun,0,40-f.pitch*27,1,0,0);
        Matrix.translateM(gun,0,0,-f.recoil,0);
        draw(barrel,gun,blue,4,-100);
        Matrix.translateM(gun,0,0,76,0);
        draw(band,gun,gold,5,-100);
        Matrix.translateM(gun,0,0,66,0);
        draw(collar,gun,gold,5,-100);
        place(ball,0,0,0,blue,4);
        place(bolt,-f.angle*.24f,9-f.pitch*10,-46,gold,5);
    }

    @Override public void onDrawFrame(GL10 gl){
        if(broken || target==0) return;
        synchronized(this){
            if(dirty){
                redraw|=!pending.sameScene(current);
                Frame old=current;current=pending;pending=old;
                dirty=false;
            }
        }
        Frame f=current;
        if(f.unit==0) return;
        float x=2*f.unit/width,y=2*f.unit/height;
        if(redraw){
            drawScene(f,x,y);
            redraw=false;
        }
        composite(f,x,y);
        renderedFrames++;
        if(first){
            int error=glGetError();
            if(error!=GL_NO_ERROR){fail(new IllegalStateException("GL error "+error));return;}
            first=false;
            Log.i("TowerRenderer","OpenGL ES ready on "+glGetString(GL_RENDERER));
            ready.run();
        }
    }

    private void drawScene(Frame f,float x,float y){
        glEnable(GL_DEPTH_TEST);
        glBindFramebuffer(GL_FRAMEBUFFER,depthTarget);
        glViewport(0,0,SHADOW,SHADOW);
        glClear(GL_DEPTH_BUFFER_BIT);
        begin(shadow,sun);
        tower(f);

        // Match Scene.screenX/Y exactly so Bullet's existing rays still hit.
        float centerX=f.shakeX*x,centerY=1-(f.base+f.shakeY-5.4f*f.scale)*y;
        projection[0]=18*f.scale*x;projection[5]=18*f.scale*y;
        projection[8]=centerX;projection[9]=centerY;
        projection[10]=1.04f;projection[11]=1;
        projection[12]=18*centerX;projection[13]=18*centerY-5.4f*projection[5];
        projection[14]=18*1.04f-2.04f;projection[15]=18;
        glBindFramebuffer(GL_FRAMEBUFFER,target);
        glViewport(0,0,sceneW,sceneH);
        glClearColor(0,0,0,0);
        glClear(GL_COLOR_BUFFER_BIT|GL_DEPTH_BUFFER_BIT);
        begin(scene,projection);
        glUniformMatrix4fv(glGetUniformLocation(scene,"sun"),1,false,sun,0);
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D,shadowMap);
        glUniform1i(glGetUniformLocation(scene,"shadows"),0);
        tower(f);
        glClear(GL_DEPTH_BUFFER_BIT);
        cannon(f);

    }

    // When only the ripples move, sample the cached color attachment.
    private void composite(Frame f,float x,float y){
        glActiveTexture(GL_TEXTURE0);
        glBindFramebuffer(GL_FRAMEBUFFER,0);
        glViewport(0,0,width,height);
        glDisable(GL_DEPTH_TEST);
        glUseProgram(water);
        glBindTexture(GL_TEXTURE_2D,lagoon);
        glUniform1i(glGetUniformLocation(water,"sea"),0);
        glActiveTexture(GL_TEXTURE1);
        glBindTexture(GL_TEXTURE_2D,objects);
        glUniform1i(glGetUniformLocation(water,"objects"),1);
        glUniform1f(glGetUniformLocation(water,"time"),f.time);
        glUniform4f(glGetUniformLocation(water,"deck"),f.deck[0],f.deck[8],Tower.HALF_WIDTH,f.halfDepth);
        glUniform4f(glGetUniformLocation(water,"camera"),.5f+f.shakeX*x*.5f,
                1-(f.base+f.shakeY-5.4f*f.scale)*y*.5f,f.scale*x*.5f,f.scale*y*.5f);
        glBindVertexArray(0);
        glDrawArrays(GL_TRIANGLES,0,3);
    }
}
