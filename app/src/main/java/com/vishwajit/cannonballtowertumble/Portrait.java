package com.vishwajit.cannonballtowertumble;

import android.graphics.*;

/** Small printed details on the front of individual enamel blocks. */
final class Portrait {
    static final String PRINTS="aegdo<>umvqfbhpjtwirks";
    static int color(char tile){
        switch(tile){
            case 'r':case 'Y':case 'b':case 'h':case 'e':case 'j':return 0xffffb719;
            case 'O':case 'a':return 0xffff7214;
            case 'P':return 0xffff83ac;
            case 'B':return 0xff91401d;
            case 'w':case 'W':case 'p':case 'm':case 'v':return 0xfffffaf0;
            case 's':case 'C':case '<':case '>':case 'u':return 0xffffdf9a;
            case 'N':case 'd':return 0xff20284a;
            case 'G':case 'g':case 'f':return 0xff7cdb21;
            case 'V':case 'o':case 'q':return 0xff8a32e2;
            case 'L':return 0xffd4acff;
            case 'k':case 'i':case 'A':case 't':return 0xff3bb7ff;
            case 'R':return 0xffee4713;
            default:throw new IllegalArgumentException("Unknown tile "+tile);
        }
    }
    private static final int INK=0xff2e1426,PINK=0xffff5285;
    private static void trunk(Canvas c,Paint p){
        p.setColor(0xff166ac2);
        p.setStyle(Paint.Style.STROKE);
        for(int i=0;i<2;i++) c.drawArc(18,8+41*i,94,46+41*i,22,136,false,p);
    }
    static Bitmap print(char tile){
        int width=tile=='r'?5:tile=='k'?7:1;
        Bitmap image=Bitmap.createBitmap(112*width,112,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(image);
        c.drawColor(color(tile));
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(6);
        p.setColor(INK);
        switch(tile){
            case 'w':case 'i':case 'a':case 'e':case 'g':case 'd':case 'o':
                p.setColor(tile=='o'?0xffffb934:Color.WHITE);
                c.drawOval(9,6,103,106,p);
                p.setColor(INK);
                c.drawOval(16,13,96,102,p);
                p.setColor(0xff693025);
                c.drawOval(28,54,84,95,p);
                p.setColor(0xff170e24);
                c.drawOval(21,16,91,88,p);
                p.setColor(Color.WHITE);
                c.drawCircle(40,36,14,p);
                c.drawCircle(73,66,6,p);
                break;
            case '<':case '>':
                if(tile=='>') c.scale(-1,1,56,56);
                for(int i=-1;i<=1;i++) c.drawLine(15,56+31*i,90,56+10*i,p);
                break;
            case 'r':
                p.setColor(0xffff7090);
                for(int side=0;side<2;side++){
                    c.save();
                    if(side==1)c.scale(-1,1,280,56);
                    Path ear=new Path();
                    ear.moveTo(24,20);ear.quadTo(96,24,112,88);ear.quadTo(28,94,24,20);
                    c.drawPath(ear,p);
                    c.restore();
                }
                p.setColor(0xff9b4818);c.drawRoundRect(240,-14,320,42,16,16,p);
                break;
            case 'k':
                p.setColor(0xfffff5c8);
                for(int side=0;side<2;side++){
                    c.save();
                    if(side==1) c.scale(-1,1,392,56);
                    Path tusk=new Path();
                    tusk.moveTo(315,4);tusk.quadTo(297,105,211,103);
                    tusk.quadTo(250,73,251,4);c.drawPath(tusk,p);
                    c.restore();
                }
                c.translate(336,0);
                trunk(c,p);
                break;
            case 's':
                c.drawOval(22,23,38,48,p);c.drawOval(74,23,90,48,p);
                p.setColor(0xff601c31);c.drawArc(18,18,94,91,0,180,true,p);
                p.setColor(PINK);c.drawOval(36,70,76,90,p);
                break;
            case 'm':case 'u':
                p.setStyle(Paint.Style.STROKE);
                c.drawArc(10,27,56,84,0,163,false,p);
                c.drawArc(56,27,102,84,17,163,false,p);
                c.drawLine(56,45,56,57,p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(tile=='m'?PINK:INK);
                Path nose=new Path();
                nose.moveTo(56,55);nose.cubicTo(1,14,111,14,56,55);
                c.drawPath(nose,p);
                break;
            case 'q':case 'v':case 'j':
                p.setColor(tile=='j'?0xffed1045:0xffff8111);
                Path gem=new Path();
                gem.moveTo(56,10);gem.lineTo(101,47);gem.lineTo(56,104);gem.lineTo(11,47);gem.close();
                c.drawPath(gem,p);
                p.setColor(0x8affffff);
                c.drawLine(30,44,53,24,p);
                break;
            case 'f':
                c.drawArc(8,-9,104,94,0,180,true,p);
                p.setColor(PINK);c.drawOval(30,66,82,92,p);
                break;
            case 'h':
                p.setColor(0xff743315);c.drawRoundRect(0,0,112,67,18,18,p);break;
            case 'b':
                p.setColor(0xff954112);
                c.drawRoundRect(0,10,51,51,13,13,p);c.drawRoundRect(65,63,117,107,16,16,p);break;
            case 'p':
                p.setColor(PINK);
                c.drawOval(24,49,88,95,p);
                for(int i=-1;i<=1;i++) c.drawCircle(56+i*28,26+Math.abs(i)*10,10,p);
                break;
            case 't':
                trunk(c,p);
                break;
            default:throw new IllegalArgumentException("Unknown print "+tile);
        }
        return image;
    }
}
