package com.vishwajit.cannonballtowertumble;

import java.util.List;
import javax.vecmath.Vector3f;

/** Back-to-front drawing for the projected boxes on a Canvas. */
final class BlockOrder {
    private static final class Box {
        Tower.Block block;
        final Vector3f[] axes={new Vector3f(),new Vector3f(),new Vector3f()};
        float left,right,top,bottom;
        int state;

        void project(Tower.Block b,float eye){
            block=b;
            state=0;
            for(int i=0;i<3;i++) b.view.basis.getColumn(i,axes[i]);
            left=top=Float.POSITIVE_INFINITY;
            right=bottom=Float.NEGATIVE_INFINITY;
            Vector3f p=b.view.origin,u=axes[0],v=axes[1],w=axes[2];
            for(int i=0;i<8;i++){
                float x=((i&1)-.5f)*b.width,y=(i>>1&1)-.5f,z=(i>>2)-.5f;
                float depth=18+p.z+x*u.z+y*v.z+z*w.z;
                float sx=(p.x+x*u.x+y*v.x+z*w.x)/depth;
                float sy=(p.y-eye+x*u.y+y*v.y+z*w.y)/depth;
                left=Math.min(left,sx);
                right=Math.max(right,sx);
                top=Math.min(top,sy);
                bottom=Math.max(bottom,sy);
            }
        }

        // A face separates the boxes if the other box lies entirely on
        // its outside. The camera's side of that plane determines visibility.
        int compareFaces(Box other,float eye){
            Vector3f p=block.view.origin,q=other.block.view.origin;
            Vector3f[] v=other.axes;
            for(int i=0;i<3;i++){
                Vector3f n=axes[i];
                float half=i==0?block.width*.5f:.5f;
                float offset=n.dot(q)-n.dot(p);
                if(Math.abs(offset)<half+.45f) continue;
                float extent=.5f*(other.block.width*Math.abs(n.dot(v[0]))+
                        Math.abs(n.dot(v[1]))+Math.abs(n.dot(v[2])));
                // Allow the small contact penetration of resting rigid bodies.
                if(Math.abs(offset)<half+extent-.035f) continue;
                float camera=eye*n.y-18*n.z-n.dot(p);
                return camera*Math.signum(offset)>half ? 1 : -1;
            }
            return 0;
        }
    }

    private Box[] boxes=new Box[0];
    private boolean[][] behind;
    private int count,next;

    void sort(List<Tower.Block> blocks,float eye){
        count=blocks.size();
        if(count>boxes.length){
            boxes=new Box[count];
            behind=new boolean[count][count];
            for(int i=0;i<count;i++) boxes[i]=new Box();
        }
        for(int i=0;i<count;i++){
            Box a=boxes[i];
            a.project(blocks.get(i),eye);
            for(int j=0;j<i;j++){
                Box b=boxes[j];
                behind[i][j]=behind[j][i]=false;
                if(a.left>=b.right || b.left>=a.right || a.top>=b.bottom || b.top>=a.bottom) continue;
                int side=a.compareFaces(b,eye);
                if(side==0) side=-b.compareFaces(a,eye);
                if(side==0) side=Float.compare(a.block.view.origin.z,b.block.view.origin.z);
                behind[i][j]=side>0;
                behind[j][i]=side<0;
            }
        }
        next=0;
        for(int i=0;i<count;i++) emit(i,blocks);
    }

    // Overlap is a partial order, so visit dependencies instead of using
    // a pairwise comparator. Mark before descending to break cyclic overlaps.
    private void emit(int i,List<Tower.Block> blocks){
        if(boxes[i].state!=0) return;
        boxes[i].state=1;
        for(int j=0;j<count;j++) if(behind[j][i]) emit(j,blocks);
        blocks.set(next++,boxes[i].block);
    }
}
