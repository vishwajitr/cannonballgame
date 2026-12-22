package com.vishwajit.cannonballtowertumble;

import java.util.ArrayList;
import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.*;

public class BlockOrderTest {
    @Test public void levelSevenSupportsStayBehindBeamsAfterImpact(){
        Tower tower=new Tower(7);
        BlockOrder order=new BlockOrder();
        ArrayList<Tower.Block> blocks=new ArrayList<>(tower.blocks);
        for(float jitter:new float[]{-.01f,0,.01f}){
            Collections.reverse(blocks);
            for(Tower.Block b:blocks){
                b.view.set(b.pose);
                if(b.width==1) b.view.origin.z+=jitter;
            }
            order.sort(blocks,5.4f);
            int checks=0;
            for(Tower.Block beam:blocks){
                if(beam.width==1) continue;
                for(Tower.Block cube:blocks){
                    if(cube.width!=1 || cube.pose.origin.z!=beam.pose.origin.z ||
                            Math.abs(cube.pose.origin.x-beam.pose.origin.x)>1.1f ||
                            Math.abs(cube.pose.origin.y-beam.pose.origin.y)!=1) continue;
                    boolean cubeCloser=Math.abs(cube.pose.origin.y-5.4f)<Math.abs(beam.pose.origin.y-5.4f);
                    assertEquals(cubeCloser,blocks.indexOf(cube)>blocks.indexOf(beam));
                    checks++;
                }
            }
            assertTrue(checks>10);
        }
    }
}
