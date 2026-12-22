package com.vishwajit.cannonballtowertumble;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import java.util.Random;

/** One central burst followed by two fans of tumbling foil, ribbons and stars. */
final class Confetti {
    static final float DURATION=3f;
    private static final int[] COLORS={0xffffca14,0xffff425d,0xff22efcb,0xff58caff,
            0xfffc73c9,0xffb783ff,0xffff912c,0xfffff2ad};
    private static final class Piece {
        float delay,x,y,vx,vy,gravity,angle,spin,size,phase;
        int color;
    }
    private final Random random=new Random();
    private final Piece[] pieces=new Piece[174];
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path star=new Path(),curl=new Path();
    Confetti(){
        for(int i=0;i<pieces.length;i++) pieces[i]=new Piece();
        for(int i=0;i<10;i++){
            double angle=i*Math.PI/5-Math.PI/2;
            float r=i%2==0?6:2.8f;
            float x=r*(float)Math.cos(angle),y=r*(float)Math.sin(angle);
            if(i==0) star.moveTo(x,y); else star.lineTo(x,y);
        }
        star.close();
        curl.moveTo(-2,-10);
        curl.cubicTo(9,-5,-9,4,2,10);
        curl.lineTo(5,9);
        curl.cubicTo(-5,3,12,-6,1,-11);
        curl.close();
    }
    void launch(float height){
        for(int i=0;i<pieces.length;i++){
            Piece p=pieces[i];
            boolean center=i<54;
            int side=i%2==0?1:-1;
            p.delay=center?random.nextFloat()*.09f:.19f+random.nextFloat()*.36f;
            p.x=center?200:200-side*198;
            p.y=height*(center?.59f:.83f);
            p.vx=center?(random.nextFloat()-.5f)*510:side*(50+random.nextFloat()*345);
            // Pick the apex first to keep the spray in frame on tall phones.
            float rise=height*((center?.23f:.46f)+random.nextFloat()*.29f);
            float peak=.62f+random.nextFloat()*.56f;
            p.gravity=2*rise/(peak*peak);
            p.vy=-p.gravity*peak;
            p.size=.58f+random.nextFloat()*.87f;
            p.phase=random.nextFloat()*6.28f;
            p.angle=random.nextFloat()*360;
            p.spin=side*(100+random.nextFloat()*390);
            p.color=i%8==0?0xffffcf20:COLORS[random.nextInt(COLORS.length)];
        }
    }
    void draw(Canvas c,float elapsed){
        if(elapsed<=0 || elapsed>=DURATION) return;
        float fade=Math.min(1,(DURATION-elapsed)/.5f);
        for(int i=0;i<pieces.length;i++){
            Piece p=pieces[i];
            float t=elapsed-p.delay;
            if(t<0) continue;
            float y=p.y+t*(p.vy+.5f*p.gravity*t);
            float x=p.x+p.vx*t/(1+.55f*t)+10*t*(float)Math.sin(p.phase+t*5);
            float flip=(float)Math.cos(p.phase+t*9);
            boolean gold=i%8==0, ribbon=i%7==0 && !gold;
            c.save();
            c.translate(x,y);
            c.rotate(p.angle+t*p.spin);
            c.scale(p.size*(gold?1:.16f+.84f*Math.abs(flip)),p.size);
            paint.setColor(p.color);
            paint.setAlpha((int)(255*fade));
            if(gold) c.drawPath(star,paint);
            else if(ribbon) c.drawPath(curl,paint);
            else c.drawRoundRect(-3,-5,3,5,.7f,.7f,paint);
            paint.setColor(0xffffffff);
            paint.setAlpha((int)((90+80*flip)*fade));
            if(gold) c.drawCircle(-1,-1,1.7f,paint);
            else if(!ribbon) c.drawRect(-3,-5,3,-2,paint);
            c.restore();
        }
    }
}
