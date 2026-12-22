package com.vishwajit.cannonballtowertumble;

import android.graphics.*;

/** The carriage stays on the deck as the barrel turns and recoils on its axle. */
final class Cannon {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final RectF oval=new RectF();
    private static final float[] STOPS={0,.035f,.15f,.28f,.36f,.5f,.71f,.89f,.96f,1};
    private static final int[] GOLD={0xff792600,0xffff9c00,0xffffd33e,0xfffffaac,0xffffffff,
            0xffffdc39,0xffffa500,0xffb33c00,0xffffa80e,0xffffe482};
    private static final int[] STEEL={0xff080f25,0xff35477b,0xff182848,0xff435e92,0xff6888bd,
            0xff243962,0xff0e1936,0xff080c22,0xff243358,0xff47618e};
    private final Shader brass=metal(GOLD),steel=metal(STEEL);
    private final Shader breech=new RadialGradient(-18,-23,76,new int[]{
            0xff92b5ed,0xff425f99,0xff15244c,0xff080c22,0xff263764,0xff7999cc},
            new float[]{0,.19f,.45f,.76f,.94f,1},Shader.TileMode.CLAMP);
    private final Shader button=new RadialGradient(-4,-5,18,new int[]{
            Color.WHITE,0xffffed76,0xffffb600,0xffba4300,0xffffbe23},
            new float[]{0,.18f,.53f,.88f,1},Shader.TileMode.CLAMP);
    private Shader metal(int[] colors){
        return new LinearGradient(-50,0,50,0,colors,STOPS,Shader.TileMode.CLAMP);
    }
    private void stud(Canvas c,float x,float y,float scale){
        c.save();
        c.translate(x,y);
        c.scale(scale,scale);
        p.setColor(0xff080a1e);
        c.drawCircle(0,1,13,p);
        p.setShader(button);
        c.drawCircle(0,0,11,p);
        p.setShader(null);
        p.setColor(Color.WHITE);
        c.drawOval(-6,-7,-2,-4,p);
        c.restore();
    }

    // Join the projected elliptical ends of a cylindrical section.
    private void tube(Canvas c,float y,float bottom,float radius,float curve,boolean gold){
        c.save();
        c.scale(radius/50,1);
        path.rewind();
        oval.set(-50,y-curve,50,y+curve);
        path.arcTo(oval,180,180,true);
        oval.offset(0,bottom-y);
        path.arcTo(oval,0,180);
        path.close();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2);
        p.setColor(gold?0xff813001:0xff080e25);
        c.drawPath(path,p);
        p.setStyle(Paint.Style.FILL);
        p.setShader(gold?brass:steel);
        c.drawPath(path,p);
        p.setShader(null);
        if(gold){
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.6f);
            p.setColor(0xffffde57);
            c.drawArc(oval,0,180,false,p);
            oval.offset(0,y-bottom+1);
            p.setColor(0xfffff6bd);
            c.drawArc(oval,180,180,false,p);
            p.setStyle(Paint.Style.FILL);
        }
        c.restore();
    }

    void draw(Canvas c,float height,float yaw,float pitch,float length){
        c.save();
        c.translate(200,height-29);
        tube(c,2,22,80,14,true);
        tube(c,-9,1,74,13,false);
        tube(c,-12,-7,74,12,true);
        c.save();
        c.rotate(yaw);
        float curve=15-10*pitch;
        float rim=-length+curve;
        tube(c,rim,rim+14,43+pitch*2,curve,true);
        tube(c,rim+17,0,36,curve*.87f,false);
        if(length>105){
            float band=rim+length*.4f;
            tube(c,band,band+6,39,curve,true);
            tube(c,band+8,0,36,curve*.92f,false);
        }
        tube(c,-30,-22,47,19,true);
        c.restore();
        p.setShader(breech);
        c.drawCircle(0,0,46,p);
        p.setShader(null);
        stud(c,-yaw*.28f,-7+11*pitch,1.12f);
        for(int side=-1;side<=1;side+=2){
            c.save();
            c.translate(side*52,0);
            c.scale(.36f,1);
            p.setShader(brass);
            c.drawRoundRect(-50,-42,50,13,49,17,p);
            p.setShader(steel);
            c.drawRoundRect(-37,-37,37,11,36,14,p);
            p.setShader(null);
            c.restore();
            stud(c,side*52,-21,.69f);
        }
        c.restore();
    }
}
