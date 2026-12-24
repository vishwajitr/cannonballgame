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
        // The ten portraits come round again every hundred levels.
        for(int i=10;i<order.size();i++) assertEquals(order.get(i-10),order.get(i));
        assertEquals(LevelPlan.LAST/10,order.size());
        assertEquals(Arrays.asList(Animal.GIRAFFE,Animal.CAT,Animal.PENGUIN,Animal.RABBIT,
                Animal.FROG,Animal.PANDA,Animal.OWL,Animal.ELEPHANT,Animal.TIGER,Animal.LION),order.subList(0,10));
    }
    @Test public void onlyClearingCurrentLevelUnlocksAnother(){
        int saved=1;
        for(int current=1;current<=LevelPlan.LAST;current++){
            for(int level=1;level<=LevelPlan.LAST;level++)
                assertEquals(level<=current,LevelPlan.canPlay(saved,level));
            if(current>1) assertEquals(saved,LevelPlan.afterWin(saved,current-1));
            saved=LevelPlan.afterWin(saved,current);
        }
        assertFalse(LevelPlan.canPlay(saved,LevelPlan.LAST+1));
    }
    @Test public void campaignEndsAt1000(){
        assertEquals(1000,LevelPlan.LAST);
        assertEquals(1000,LevelPlan.afterWin(999,999));
        assertEquals(1000,LevelPlan.afterWin(1000,1000));
        assertEquals(1000,LevelPlan.afterWin(1000,10));
        assertEquals(1000,LevelPlan.clamp(1280));
        assertThrows(IllegalArgumentException.class,()->new Tower(1001));
    }
    @Test public void pickerGrowsInStages(){
        assertEquals(100,LevelPlan.stageEnd(1));
        assertEquals(100,LevelPlan.stageEnd(100));
        assertEquals(600,LevelPlan.stageEnd(LevelPlan.afterWin(100,100)));
        assertEquals(600,LevelPlan.stageEnd(600));
        assertEquals(1000,LevelPlan.stageEnd(LevelPlan.afterWin(600,600)));
        assertEquals(1000,LevelPlan.stageEnd(1000));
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
