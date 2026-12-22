package com.vishwajit.cannonballtowertumble;

import java.util.Comparator;
import org.junit.Test;
import static org.junit.Assert.*;

public class AnimalPlayTest {
    @Test public void matchingRearSupportsWithoutExtraPowerBlocks(){
        for(int level=10;level<=LevelPlan.LAST;level+=10){
            Tower t=new Tower(level);
            assertEquals(Tower.deckHalfDepth(2),t.halfDepth,0);
            assertEquals(0,t.goal%2);
            for(int i=0;i<t.goal/2;i++){
                Tower.Block front=t.blocks.get(i),rear=t.blocks.get(i+t.goal/2);
                assertTrue(front.pose.origin.z<0 && rear.pose.origin.z>0);
                assertEquals(front.pose.origin.x,rear.pose.origin.x,0);
                assertEquals(front.pose.origin.y,rear.pose.origin.y,0);
                assertEquals(front.width,rear.width,0);
                assertEquals(Material.NORMAL,rear.material);
            }
        }
    }

    // Reproduce one winning route per portrait with standard balls only.
    // GiraffeCheckTest covers level 10. A direct gold hit earns a shot in play.
    @Test public void reachableWithinShotBudget(){
        for(int level=20;level<=LevelPlan.LAST;level+=10){
            Tower tower=new Tower(level);
            boolean frog=Animal.at(level)==Animal.FROG;
            for(int i=0;i<tower.shotLimit && tower.down<tower.goal;i++){
                Tower.Block target=tower.blocks.stream().filter(b->!b.removed)
                        .max(Comparator.comparingDouble(b->priority(b,tower,frog))).get();
                var p=target.pose.origin;
                float scale=18/(18+p.z);
                float x=p.x*scale,y=5.4f+(p.y-5.4f)*scale;
                if(i==0){
                    switch(level){
                        case 20: case 30: case 80: case 100: x=-2;y=.45f;break;
                        case 50: x=0;y=1.4f;break;
                        case 90: x=1;y=.45f;break;
                    }
                }
                tower.strike(x,y,5.4f,false);
                for(int frame=0;frame<420 && tower.active;frame++) tower.step(1f/60);
            }
            assertEquals("level "+level,tower.goal,tower.down);
        }
    }

    private double priority(Tower.Block b,Tower tower,boolean frog){
        var p=b.pose.origin;
        double score=-p.y-Math.abs(p.x)*.15-p.z*.6;
        if(b.material==Material.CHARGE) score+=20;
        if(frog){
            // On the frog, aim for the spring and groups of adjacent supports.
            if(b.material==Material.SPRING) score+=20;
            for(Tower.Block other:tower.blocks){
                if(other==b || other.removed) continue;
                var q=other.pose.origin;
                if(Math.abs(q.y-p.y)<.7 && Math.abs(q.x-p.x)<1.3 && q.z>=p.z-.6) score+=1.2;
            }
        }
        return score;
    }
}
