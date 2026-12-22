package com.vishwajit.cannonballtowertumble;

import org.junit.Test;
import static org.junit.Assert.*;
import javax.vecmath.Vector3f;

public class MaterialTest {
    private static Tower.Block find(Tower t,Material kind){
        for(Tower.Block b:t.blocks) if(b.material==kind) return b;
        throw new AssertionError("Missing "+kind);
    }
    private static void hit(Tower t,Tower.Block block,boolean bomb){
        Vector3f p=block.pose.origin;
        float scale=18/(18+p.z);
        assertTrue(t.strike(p.x*scale,5.4f+(p.y-5.4f)*scale,5.4f,bomb));
    }
    @Test public void newMaterialsAppearInStages(){
        for(int level=1;level<=30;level++){
            Tower t=new Tower(level);
            for(Tower.Block b:t.blocks) assertTrue(b.material.debut()<=level);
            if(level%5==0) find(t,Material.values()[level/5]);
        }
    }
    @Test public void iceSlidesAndGoldRefundsOneBall(){
        Tower t=new Tower(30);
        assertTrue(find(t,Material.ICE).body.getFriction()<.1f);
        int before=t.shotLimit;
        hit(t,find(t,Material.GOLD),false);
        assertEquals(before+1,t.shotLimit);
    }
    @Test public void springLaunchesBlocksAbove(){
        Tower t=new Tower(25);
        hit(t,find(t,Material.SPRING),false);
        assertTrue(t.blocks.stream().anyMatch(b->b.body.getLinearVelocity(new Vector3f()).y>8));
    }
    @Test public void glassChainOnlyBreaksConnectedPanes(){
        Tower t=new Tower(5);
        Tower.Block connected=find(t,Material.GLASS);
        t.blocks.get(3).setMaterial(Material.GLASS);
        hit(t,connected,false);
        assertTrue(t.down>=2);
        assertTrue(t.blocks.stream().anyMatch(b->b.material==Material.GLASS && !b.removed));
        assertEquals(t.down,t.effects.size());
        for(Tower.Block b:t.effects){
            assertEquals(Material.GLASS,b.material);
            assertTrue(b.removed);
        }
    }
    @Test public void steelResistsFirstHitThenYields(){
        Tower t=new Tower(10);
        Tower.Block b=find(t,Material.STEEL);
        hit(t,b,false);
        assertTrue(b.dented);
        assertTrue(b.body.getLinearVelocity(new Vector3f()).length()<1);
        hit(t,b,false);
        assertTrue(b.body.getLinearVelocity(new Vector3f()).length()>6);
    }
    @Test public void bombBypassesSteelArmor(){
        Tower t=new Tower(10);
        Tower.Block b=find(t,Material.STEEL);
        hit(t,b,true);
        assertTrue(b.body.getLinearVelocity(new Vector3f()).length()>6);
    }
    @Test public void chargesChainWithoutDoubleCounting(){
        Tower t=new Tower(15);
        Tower.Block b=t.blocks.stream().filter(a->a.material==Material.CHARGE && a.pose.origin.y>2)
                .findFirst().get();
        hit(t,b,false);
        assertTrue(t.effects.stream().filter(a->a.material==Material.CHARGE).count()>=2);
        for(int i=0;i<180;i++) t.step(1f/60);
        assertEquals(t.blocks.stream().filter(a->a.removed).count(),t.down);
    }
}
