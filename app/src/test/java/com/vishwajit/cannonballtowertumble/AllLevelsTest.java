package com.vishwajit.cannonballtowertumble;

import java.util.*;
import java.util.stream.IntStream;
import javax.vecmath.Vector3f;
import org.junit.Test;
import static org.junit.Assert.*;

/** Every level is generated, so check them all. Each tower has its own physics world and can run in parallel. */
public class AllLevelsTest {
    @Test public void everyTowerStandsUntilHit(){
        int[] unstable=IntStream.rangeClosed(1,LevelPlan.LAST).parallel().filter(level->{
            Tower tower=new Tower(level);
            for(int i=0;i<150;i++) tower.step(1f/60);
            return tower.down>0;
        }).toArray();
        assertEquals("[]",Arrays.toString(unstable));
    }

    // A simple player: one bomb, then plain balls at the lowest reachable block. On a turning deck
    // it may wait between shots, as a person would. A level passes once any of its tries clears it.
    // AnimalPlayTest and GiraffeCheckTest cover the animals, which repeat unchanged.
    @Test public void everyOrdinaryLevelCanBeCleared(){
        int[] stuck=IntStream.rangeClosed(1,LevelPlan.LAST).filter(level->level%10!=0).parallel()
                .filter(level->IntStream.range(0,8).noneMatch(wait->clears(level,wait))).toArray();
        assertEquals("[]",Arrays.toString(stuck));
    }
    private static boolean clears(int level,int wait){
        Tower tower=new Tower(level);
        for(int shot=0;shot<tower.shotLimit && tower.down<tower.goal;shot++){
            Vector3f p=null;
            double best=Double.NEGATIVE_INFINITY;
            for(Tower.Block b:tower.blocks){
                if(b.removed) continue;
                Vector3f q=new Vector3f(b.pose.origin);
                tower.rotation.transform(q);
                double score=(b.material==Material.CHARGE?20:0)-q.y-Math.abs(q.x)*.15-q.z*.6;
                if(score>best){best=score;p=q;}
            }
            float scale=18/(18+p.z);
            tower.strike(p.x*scale,5.4f+(p.y-5.4f)*scale,5.4f,shot==0);
            for(int i=0;i<420 && tower.active;i++) tower.step(1f/60);
            tower.turn(wait*.9f);
        }
        return tower.down==tower.goal;
    }
}
