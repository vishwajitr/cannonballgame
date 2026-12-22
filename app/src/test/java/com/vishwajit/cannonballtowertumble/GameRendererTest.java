package com.vishwajit.cannonballtowertumble;

import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class GameRendererTest {
    @Test public void allLayoutsAndMaterialsReachGl(){
        GameRenderer.Frame frame=new GameRenderer.Frame();
        Set<Integer> designs=new HashSet<>(),widths=new HashSet<>(),materials=new HashSet<>();
        for(int level=1;level<=40;level++){
            Tower tower=new Tower(level);
            designs.add(new LevelPlan(level).layout);
            frame.captureTower(tower,null);
            assertEquals(tower.halfDepth,frame.halfDepth,0);
            assertEquals(tower.blocks.size(),frame.size);
            for(int i=0;i<frame.size;i++){
                Tower.Block block=tower.blocks.get(i);
                assertEquals(block.width,frame.widths[i],0);
                widths.add((int)frame.widths[i]);
                materials.add(frame.materials[i]);
                assertEquals(block.material.ordinal(),frame.materials[i]);
            }
        }
        assertEquals(20,designs.size());
        assertEquals(new HashSet<>(Arrays.asList(1,3,5,7)),widths);
        assertEquals(Material.values().length,materials.size());
    }
    @Test public void rotatingFrameKeepsDeckAndTowerTogether(){
        Tower tower=new Tower(5);
        GameRenderer.Frame a=new GameRenderer.Frame(),b=new GameRenderer.Frame();
        a.captureTower(tower,null);
        b.captureTower(tower,null);
        assertTrue(a.sameScene(b));
        tower.turn(Tower.TURN_SECONDS/4);
        b.captureTower(tower,null);
        assertFalse(a.sameScene(b));
        assertEquals(1,b.deck[8],.0001);
        assertEquals(-1,b.deck[2],.0001);
        for(int i=0;i<b.size;i++){
            assertEquals(a.poses[i][14],b.poses[i][12],.0001);
            assertEquals(-a.poses[i][12],b.poses[i][14],.0001);
        }
    }
    @Test public void dentInvalidatesCachedImageEvenWithoutMovement(){
        Tower tower=new Tower(10);
        GameRenderer.Frame a=new GameRenderer.Frame(),b=new GameRenderer.Frame();
        a.captureTower(tower,null);
        tower.blocks.stream().filter(block->block.material==Material.STEEL).findFirst().get().dented=true;
        b.captureTower(tower,null);
        assertFalse(a.sameScene(b));
    }
}
