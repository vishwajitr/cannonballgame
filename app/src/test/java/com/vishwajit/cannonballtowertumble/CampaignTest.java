package com.vishwajit.cannonballtowertumble;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.*;

public class CampaignTest {
    @Test public void milestoneOrder(){
        List<Animal> order=new ArrayList<>();
        for(int i=1;i<=LevelPlan.LAST;i++){
            LevelPlan plan=new LevelPlan(i);
            if(i%10!=0) assertNull(plan.animal);
            else order.add(plan.animal);
        }
        assertEquals(Arrays.asList(Animal.GIRAFFE,Animal.CAT,Animal.PENGUIN,Animal.RABBIT,
                Animal.FROG,Animal.PANDA,Animal.OWL,Animal.ELEPHANT,Animal.TIGER,Animal.LION),order);
    }
    @Test public void onlyClearingCurrentLevelUnlocksAnother(){
        int saved=1;
        for(int current=1;current<=100;current++){
            for(int level=1;level<=100;level++)
                assertEquals(level<=current,LevelPlan.canPlay(saved,level));
            if(current>1) assertEquals(saved,LevelPlan.afterWin(saved,current-1));
            saved=LevelPlan.afterWin(saved,current);
        }
        assertFalse(LevelPlan.canPlay(saved,101));
    }
    @Test public void noLevel101(){
        assertEquals(100,LevelPlan.LAST);
        assertEquals(100,LevelPlan.afterWin(99,99));
        assertEquals(100,LevelPlan.afterWin(100,100));
        assertEquals(100,LevelPlan.afterWin(100,10));
        assertEquals(100,LevelPlan.clamp(128));
        assertThrows(IllegalArgumentException.class,()->new Tower(101));
    }
    @Test public void noFloatingOrUnstableAnimalPieces(){
        GameRenderer.Frame frame=new GameRenderer.Frame();
        List<String> drifting=new ArrayList<>();
        for(int i=10;i<=100;i+=10){
            Tower t=new Tower(i);
            for(String row:Animal.at(i).rows) assertEquals(row,7,row.length());
            frame.captureTower(t,null);
            for(int n=0;n<180;n++) t.step(1f/60);
            assertEquals("level "+i,0,t.down);
            for(int n=0;n<t.blocks.size();n++){
                Tower.Block block=t.blocks.get(n);
                String label=i+" piece "+n+" "+block.tile;
                if(Math.abs(frame.poses[n][12]-block.pose.origin.x)>.15 ||
                        Math.abs(frame.poses[n][13]-block.pose.origin.y)>.15 ||
                        Math.abs(frame.poses[n][14]-block.pose.origin.z)>.15){
                    drifting.add(label+" at "+block.pose.origin);
                    break;
                }
            }
        }
        assertTrue(drifting.toString(),drifting.isEmpty());
    }
    @Test public void giraffeHasArmouredNeckAndIndependentLegs(){
        Tower t=new Tower(10);
        assertEquals(Tower.deckHalfDepth(2),t.halfDepth,0);
        assertTrue(t.strike(-1,5.5f,5.4f,false));
        assertTrue(t.blocks.stream().anyMatch(b->b.dented && b.pose.origin.y==5.5f));
        for(int n=0;n<420 && t.active;n++) t.step(1f/60);
        assertEquals(0,t.down);

        Tower low=new Tower(10);
        assertTrue(low.strike(-1,.5f,5.4f,false));
        for(int n=0;n<420 && low.active;n++) low.step(1f/60);
        assertTrue(low.down>0 && low.down<low.goal/2);
    }
}
