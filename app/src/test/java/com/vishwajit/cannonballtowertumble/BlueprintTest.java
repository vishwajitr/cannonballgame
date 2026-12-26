package com.vishwajit.cannonballtowertumble;

import org.junit.Test;
import javax.vecmath.Vector3f;
import java.util.*;
import static org.junit.Assert.*;

public class BlueprintTest {
    @Test public void twentyDistinctStructures(){
        Set<String> shapes=new HashSet<>();
        for(int level=1;level<=21;level++){
            Tower tower=new Tower(level);
            List<String> parts=new ArrayList<>();
            for(Tower.Block block:tower.blocks){
                parts.add(block.pose.origin.toString()+block.width);
            }
            Collections.sort(parts);
            shapes.add(parts.toString());
        }
        assertTrue(shapes.size()>=20);
    }

    @Test public void laterLevelsKeepChanging(){
        Map<String,Integer> seen=new HashMap<>();
        for(int level=LevelPlan.HAND_MADE+1;level<=LevelPlan.LAST;level++){
            LevelPlan plan=new LevelPlan(level);
            if(plan.animal!=null) continue;
            Integer before=seen.put(String.join("/",plan.rows),level);
            assertTrue(before+" returns at "+level,before==null || level-before>100);
        }
        assertTrue("Only "+seen.size()+" shapes",seen.size()>=790);
    }
    @Test public void returningAnimalsWearANewCoat(){
        for(int level=10;level<=100;level+=10){
            Set<String> coats=new HashSet<>();
            for(int l=level;l<=600;l+=100){
                StringBuilder tiles=new StringBuilder();
                for(Tower.Block b:new Tower(l).blocks){
                    tiles.append(b.tile);
                    if(b.tile!=0) Portrait.color(b.tile);
                }
                coats.add(tiles.toString());
            }
            assertEquals("level "+level,6,coats.size());
        }
    }

    @Test public void strikeRotatedSupport(){
        for(float time:new float[]{1.1f,8.9f}){
            Tower t=new Tower(5);
            t.turn(time);
            assertTrue(Math.abs(t.rotation.m02)>.5f);
            Tower.Block nearest=t.blocks.stream().filter(b->b.material==Material.GLASS)
                    .min(Comparator.comparingDouble(b->{
                        Vector3f p=new Vector3f(b.pose.origin);
                        t.rotation.transform(p);
                        return p.z;
                    })).get();
            Vector3f target=new Vector3f(nearest.pose.origin);
            t.rotation.transform(target);
            float scale=18/(18+target.z);
            assertTrue(t.strike(target.x*scale,5.4f+(target.y-5.4f)*scale,5.4f,false));
            assertTrue(nearest.removed);
        }
    }
    @Test public void rearShotHitsBackRowAndFullTurnReturnsToStart(){
        Tower t=new Tower(5);
        t.turn(Tower.TURN_SECONDS/2);
        assertEquals(-1,t.rotation.m00,.001);
        Tower.Block rear=t.blocks.stream().filter(b->b.pose.origin.x==0 && b.pose.origin.z>0 &&
                b.pose.origin.y==.5f).findFirst().get();
        assertTrue(t.strike(0,.4f,5.4f,false));
        assertTrue(rear.body.getLinearVelocity(new Vector3f()).z < -5);
        t.turn(Tower.TURN_SECONDS/2);
        assertEquals(1,t.rotation.m00,.001);
    }
    @Test public void releaseKeepsAimWhileDeckTurnsDuringFlight(){
        Tower t=new Tower(5);
        t.turn(1.1f);
        Tower.Block support=t.blocks.stream().filter(b->b.material==Material.GLASS)
                .min(Comparator.comparingDouble(b->{
                    Vector3f p=new Vector3f(b.pose.origin);
                    t.rotation.transform(p);
                    return p.z;
                })).get();
        Vector3f p=new Vector3f(support.pose.origin);
        t.rotation.transform(p);
        float scale=18/(18+p.z);
        Tower.Shot shot=new Tower.Shot(p.x*scale,5.4f+(p.y-5.4f)*scale,5.4f,t.rotation);
        Vector3f predicted=t.landing(shot);
        assertNotNull(predicted);
        t.turn(ShotPath.FLIGHT);
        t.rotation.transform(support.pose.origin,p);
        p.sub(predicted);
        assertTrue(p.length()<.87f);
        assertTrue(t.strike(shot,false));
        assertTrue(support.removed);
    }
    @Test public void stationaryDeckIsLevelAndSquareToCamera(){
        Tower tower=new Tower(1);
        tower.turn(2);
        assertEquals(0,tower.rotation.m02,0);
        assertEquals(1,tower.rotation.m11,0);
    }
}
