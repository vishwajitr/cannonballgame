package com.vishwajit.cannonballtowertumble;

import android.graphics.*;

/** Reusable rounded enamel faces. Long beams keep the same bevel width as unit cubes. */
final class BlockFinish {
    private static final int SIZE=112;
    private final Bitmap[][] faces=new Bitmap[Scene.COLORS.length][4];
    private final Bitmap[] special=new Bitmap[Material.values().length];
    private final Bitmap dent=steel(true);
    private final LightingColorFilter[] light=new LightingColorFilter[32];
    private final Matrix transform=new Matrix();
    private final float[] source=new float[8];
    private final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

    BlockFinish(){
        special[Material.GLASS.ordinal()]=glass();
        special[Material.STEEL.ordinal()]=steel(false);
        special[Material.CHARGE.ordinal()]=charge();
        special[Material.ICE.ordinal()]=ice();
        special[Material.SPRING.ordinal()]=spring();
        special[Material.GOLD.ordinal()]=gold();
        for(int i=0;i<light.length;i++){
            int f=Math.min(255,112+i*6);
            int glow=Math.max(0,i-24)*7;
            light[i]=new LightingColorFilter(Color.rgb(f,f,Math.min(255,f+6)),
                    Color.rgb(glow,glow,glow));
        }
        // Build every block-face bitmap before gameplay so the first rendered
        // tower doesn't create textures in the middle of a frame.
        for(int color=0;color<faces.length;color++){
            for(int index=0;index<faces[color].length;index++){
                int width=index*2+1;
                faces[color][index]=make(Scene.COLORS[color],SIZE*width);
            }
        }
    }
    Bitmap specialFace(Material material,boolean dented){
        return dented?dent:special[material.ordinal()];
    }
    void icon(Canvas c,Material material,float x,float y,float size){
        c.drawBitmap(special[material.ordinal()],null,new RectF(x-size/2,y-size/2,x+size/2,y+size/2),null);
    }
    private final android.util.SparseArray<Bitmap> animalFaces=new android.util.SparseArray<>();
    private Bitmap animalFace(char tile,int width,boolean front){
        int key=tile*16+width*2+(front?1:0);
        Bitmap bitmap=animalFaces.get(key);
        if(bitmap==null){
            bitmap=make(Portrait.color(tile),width*SIZE);
            if(front && Portrait.PRINTS.indexOf(tile)>=0)
                new Canvas(bitmap).drawBitmap(Portrait.print(tile),null,new Rect(6,6,width*SIZE-6,104),null);
            animalFaces.put(key,bitmap);
        }
        return bitmap;
    }
    int edgeColor(Tower.Block block){
        if(block.tile!=0) return Scene.shade(Portrait.color(block.tile),.53f);
        switch(block.material){
            case GLASS: return 0xff177eb0;
            case STEEL: return 0xff27314a;
            case CHARGE: return 0xff972512;
            case ICE: return 0xff104284;
            case SPRING: return 0xff086339;
            case GOLD: return 0xffa76300;
            default: return Scene.shade(Scene.COLORS[block.color],.53f);
        }
    }
    void draw(Canvas c,Tower.Block block,int width,float intensity,float[] quad,boolean front){
        Bitmap face=block.tile!=0?animalFace(block.tile,width,front):block.material==Material.NORMAL?faces[block.color][width/2]:
                block.dented?dent:special[block.material.ordinal()];
        source[2]=source[4]=face.getWidth();
        source[5]=source[7]=SIZE;
        if(!transform.setPolyToPoly(source,0,quad,0,4)) return;
        brush.setColorFilter(light[Math.max(0,Math.min(31,Math.round((intensity*255-112)/6)))]);
        c.drawBitmap(face,transform,brush);
    }
    private Bitmap ice(){
        Bitmap tile=make(0xff1976d9,SIZE);
        Canvas c=new Canvas(tile);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xffe4fcff);
        p.setStrokeWidth(8);
        p.setStrokeCap(Paint.Cap.ROUND);
        for(int i=0;i<6;i++){
            c.drawLine(56,54,56,15,p);
            c.drawLine(56,33,44,23,p);
            c.drawLine(56,33,68,23,p);
            c.rotate(60,56,54);
        }
        return tile;
    }
    private Bitmap spring(){
        Bitmap tile=make(0xff0ba85a,SIZE);
        Canvas c=new Canvas(tile);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xfff0ff91);
        p.setStrokeWidth(13);
        p.setStrokeCap(Paint.Cap.ROUND);
        for(int y:new int[]{23,54}){
            c.drawLine(24,y+23,56,y,p);
            c.drawLine(56,y,88,y+23,p);
        }
        return tile;
    }
    private Bitmap gold(){
        Bitmap tile=make(0xffffb000,SIZE);
        Canvas c=new Canvas(tile);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xfffff4a0);
        c.drawCircle(56,54,44,p);
        p.setColor(0xff9f4200);
        c.drawCircle(56,54,38,p);
        p.setColor(0xffffee77);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(52);
        p.setTextAlign(Paint.Align.CENTER);
        c.drawText("+1",56,72,p);
        return tile;
    }
    private Bitmap glass(){
        Bitmap bitmap=make(0xff49cfff,SIZE);
        Canvas c=new Canvas(bitmap);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(10,12,97,97,new int[]{0xfff0ffff,0xff7bdbff,0xff22aff8,0xffc3ffff},
                null,Shader.TileMode.CLAMP));
        c.drawRoundRect(7,7,105,104,9,9,p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4);
        p.setColor(0xffedffff);
        c.drawRoundRect(7,7,105,104,9,9,p);
        p.setColor(0xcaffffff);
        p.setStrokeWidth(13);
        c.drawLine(15,77,69,13,p);
        p.setStrokeWidth(5);
        c.drawLine(21,95,88,15,p);
        c.drawLine(79,74,79,94,p);
        c.drawLine(69,84,89,84,p);
        return bitmap;
    }
    private Bitmap steel(boolean damaged){
        Bitmap bitmap=make(0xff4a5877,SIZE);
        Canvas c=new Canvas(bitmap);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(8,0,91,112,new int[]{0xffd6e2ed,0xff687b92,0xffecfaff,
                0xff798ba3,0xff495870,0xff8194a6},null,Shader.TileMode.CLAMP));
        c.drawRoundRect(6,6,106,104,9,9,p);
        p.setShader(null);
        for(int x:new int[]{20,92}) for(int y:new int[]{19,90}){
            p.setColor(0xff303c54);c.drawCircle(x,y,8,p);
            p.setColor(0xffdfecf8);c.drawCircle(x,y-2,5,p);
        }
        if(damaged){
            p.setColor(0xeefeffff); c.drawCircle(56,57,27,p);
            p.setColor(0xff192644); c.drawCircle(56,53,26,p);
            p.setStrokeWidth(6);
            c.drawLine(54,54,32,18,p);c.drawLine(54,54,92,69,p);c.drawLine(54,54,38,98,p);
        }
        return bitmap;
    }
    private Bitmap charge(){
        Bitmap bitmap=make(0xfffd3917,SIZE);
        Canvas c=new Canvas(bitmap);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xffffb615);c.drawCircle(56,54,42,p);
        p.setColor(0xff56102c);c.drawCircle(56,54,37,p);
        Path bolt=new Path();
        bolt.moveTo(60,21);bolt.lineTo(32,60);bolt.lineTo(52,60);
        bolt.lineTo(46,89);bolt.lineTo(81,47);bolt.lineTo(59,47);bolt.lineTo(70,21);bolt.close();
        p.setColor(0xffffe627);c.drawPath(bolt,p);
        return bitmap;
    }
    private Bitmap make(int color,int width){
        Bitmap tile=Bitmap.createBitmap(width,SIZE,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(tile);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        // A rolled rim, a softly lit face and a short specular reflection.
        // Keep the reflection the same size on beams and single cubes.
        p.setShader(new LinearGradient(0,0,0,SIZE,new int[]{
                Scene.shade(color,.88f),color,Scene.shade(color,.63f),Scene.shade(color,.41f)},
                new float[]{0,.15f,.86f,1},Shader.TileMode.CLAMP));
        canvas.drawRoundRect(0,0,width,SIZE,13,13,p);
        p.setShader(new LinearGradient(0,1,0,106,new int[]{
                0xdfffffff,0x44ffffff,0x00ffffff,0x17080039,0x52080039},
                new float[]{0,.065f,.21f,.9f,1},Shader.TileMode.CLAMP));
        canvas.drawRoundRect(1,1,width-1,108,12,12,p);
        p.setShader(new LinearGradient(0,0,width,0,new int[]{0x86ffffff,0x00ffffff,0x00100044,0x690b0025},
                new float[]{0,9f/width,1-10f/width,1},Shader.TileMode.CLAMP));
        canvas.drawRoundRect(1,3,width-1,107,12,12,p);
        p.setShader(new LinearGradient(0,6,0,104,new int[]{Scene.shade(color,1.13f),
                color,Scene.shade(color,.89f),Scene.shade(color,.77f)},
                new float[]{0,.42f,.91f,1},Shader.TileMode.CLAMP));
        canvas.drawRoundRect(6,6,width-7,103,10,10,p);
        p.setShader(new RadialGradient(18,11,74,0x69ffffff,0x00ffffff,Shader.TileMode.CLAMP));
        canvas.drawRoundRect(4,4,width-5,102,11,11,p);
        p.setShader(new LinearGradient(10,0,82,0,0xfaffffff,0x00ffffff,Shader.TileMode.CLAMP));
        canvas.drawRoundRect(13,4,83,8,2,2,p);
        p.setShader(null);
        p.setColor(0xf4ffffff);
        canvas.drawOval(8,7,16,13,p);
        p.setColor(0x88ffffff);
        canvas.drawRoundRect(4,15,7,38,2,2,p);
        return tile;
    }
}
