package com.vishwajit.cannonballtowertumble;

import org.junit.Test;
import static org.junit.Assert.*;

public class TowerTest {
    private Tower lionGap(float separation){
        Tower tower=new Tower(100);
        for(Tower.Block block:tower.blocks) tower.world.removeRigidBody(block.body);
        tower.blocks.clear();
        for(int side:new int[]{-1,1}){
            Tower.Block b=tower.block(0,1,0,1,100);
            b.pose.origin.x=-1.5f+side*separation/2;
            b.body.setCenterOfMassTransform(b.pose);
            tower.world.updateSingleAabb(b.body);
            b.setMaterial(Material.STEEL);
        }
        return tower;
    }
    @Test public void ballClipsLionLegWhenCenterPassesThroughGap(){
        Tower tower=lionGap(1.3f);
        Tower.Shot shot=new Tower.Shot(-1.5f,1.5f,5.4f,tower.rotation);
        var center=new com.bulletphysics.collision.dispatch.CollisionWorld.ClosestRayResultCallback(shot.eye,shot.end);
        tower.world.rayTest(shot.eye,shot.end,center);
        assertFalse(center.hasHit());
        assertTrue(tower.strike(-1.5f,1.5f,5.4f,false));
        assertEquals(1,tower.effects.size());
        assertTrue(tower.effects.get(0).dented);
    }
    @Test public void largerBombClipsGapThatFitsStandardBall(){
        Tower tower=lionGap(1.8f);
        assertFalse(tower.strike(-1.5f,1.5f,5.4f,false));
        assertTrue(tower.strike(-1.5f,1.5f,5.4f,true));
    }
    @Test public void wideGapStillLetsBallThrough(){
        assertFalse(lionGap(2.2f).strike(-1.5f,1.5f,5.4f,false));
    }
    @Test public void difficultyAndRotationFollowProgression(){
        for(int level=1;level<=LevelPlan.LAST;level++){
            LevelPlan plan=new LevelPlan(level);
            assertEquals(level%5==0,plan.hard);
            assertEquals(level%10==5,plan.rotating);
            assertTrue(plan.allowance()>=9 && plan.allowance()<=13);
            if(plan.hard) assertTrue(plan.layout<8);
        }
    }
    @Test public void replayHasSameStructureAndMaterials(){
        for(int level:new int[]{5,12,30,44,89}){
            Tower a=new Tower(level),b=new Tower(level);
            assertEquals(a.blocks.size(),b.blocks.size());
            for(int i=0;i<a.blocks.size();i++){
                assertEquals(a.blocks.get(i).pose.origin,b.blocks.get(i).pose.origin);
                assertEquals(a.blocks.get(i).material,b.blocks.get(i).material);
            }
        }
    }
    private float collisionStrength(Tower tower){
        float strongest=0;
        for(int i=0;i<tower.world.getDispatcher().getNumManifolds();i++){
            var manifold=tower.world.getDispatcher().getManifoldByIndexInternal(i);
            for(int j=0;j<manifold.getNumContacts();j++){
                var contact=manifold.getContactPoint(j);
                if(contact.lifeTime<=2) strongest=Math.max(strongest,contact.appliedImpulse);
            }
        }
        return strongest;
    }
    @Test public void tumbleProducesSecondaryImpacts(){
        Tower tower=new Tower(1);
        tower.strike(0,.5f,5.4f,false);
        float strongest=0;
        for(int i=0;i<120;i++){
            tower.step(1f/60);
            if(i>8) strongest=Math.max(strongest,collisionStrength(tower));
        }
        assertTrue(strongest>.65f);
    }
    @Test public void layoutsStandUntilHit(){
        for(int level=1;level<=40;level++){
            Tower tower=new Tower(level);
            for(int i=0;i<150;i++) tower.step(1f/60);
            assertEquals("Unstable level "+level,0,tower.down);
        }
    }
    @Test public void lowShotTriggersCollapse(){
        Tower tower=new Tower(1);
        assertFalse(tower.strike(0,12,5.4f,false));
        assertTrue(tower.strike(0,.5f,5.4f,false));
        for(int i=0;i<180;i++) tower.step(1f/60);
        assertTrue(tower.down>1);
        assertTrue(tower.down<tower.goal);
    }
    @Test public void tippedPieceStillOnDeckDoesNotCount(){
        Tower tower=new Tower(1);
        Tower.Block top=tower.blocks.get(4);
        top.pose.origin.set(0,.5f,0);
        top.pose.basis.rotX(1.57f);
        top.body.setCenterOfMassTransform(top.pose);
        tower.step(0);
        assertEquals(0,tower.down);
        top.pose.origin.set(0,-2,3);
        top.body.setCenterOfMassTransform(top.pose);
        tower.step(0);
        tower.step(0);
        assertEquals(1,tower.down);
        assertEquals(tower.blocks.size(),tower.goal);
    }

    @Test public void lastShotClearNeverOffersRetry(){
        Tower tower=new Tower(1);
        // Leave just the center support and shoot it on the last ball.
        for(Tower.Block block:tower.blocks){
            if(block.pose.origin.lengthSquared()<.26f) continue;
            tower.world.removeRigidBody(block.body);
            block.removed=true;
            tower.down++;
        }
        assertEquals(tower.goal-1,tower.down);
        assertFalse(tower.canRetry(tower.shotLimit,.1f));
        assertTrue(tower.strike(0,.5f,5.4f,false));
        for(int frame=0;frame<120;frame++){
            assertFalse(tower.canRetry(tower.shotLimit,0));
            tower.step(1f/60,true);
        }
        assertEquals(tower.goal,tower.down);
        assertFalse(tower.canRetry(tower.shotLimit,0));
    }

    @Test public void finalMissOnStillTowerAllowsImmediateRetry(){
        Tower tower=new Tower(1);
        assertFalse(tower.strike(0,12,5.4f,false));
        assertFalse(tower.canRetry(tower.shotLimit-1,0));
        assertTrue(tower.canRetry(tower.shotLimit,0));
    }
}
