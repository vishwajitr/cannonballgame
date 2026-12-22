package com.vishwajit.cannonballtowertumble;

import java.util.Comparator;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class GiraffeCheckTest {
    @Test public void canClearWithStandardShots(){
        Tower tower=new Tower(10);
        // Pick off the neck and body, then the feet and any loose pieces.
        float[][] targets={{-2,5.5f},{0,2.5f},{-1,.5f},{1,.5f},{-2,.5f},{2,.5f}};
        for(int n=0;n<tower.shotLimit && tower.down<tower.goal;n++){
            if(n<targets.length){
                tower.strike(targets[n][0],targets[n][1],5.4f,false);
            }else{
                Tower.Block nearest=tower.blocks.stream().filter(b->!b.removed)
                        .min(Comparator.comparingDouble(b->b.pose.origin.z)).get();
                var p=nearest.pose.origin;
                float scale=18/(18+p.z);
                tower.strike(p.x*scale,5.4f+(p.y-5.4f)*scale,5.4f,false);
            }
            for(int i=0;i<420 && tower.active;i++) tower.step(1f/60);
        }
        assertEquals(tower.goal,tower.down);
    }
}
