package com.vishwajit.cannonballtowertumble;

import com.bulletphysics.collision.broadphase.DbvtBroadphase;
import com.bulletphysics.collision.dispatch.*;
import com.bulletphysics.collision.shapes.*;
import com.bulletphysics.dynamics.*;
import com.bulletphysics.dynamics.constraintsolver.SequentialImpulseConstraintSolver;
import com.bulletphysics.linearmath.Transform;
import javax.vecmath.Vector3f;
import javax.vecmath.Matrix3f;
import java.util.ArrayList;

final class Tower {
    static final float HALF_WIDTH=3.72f;
    final boolean rotating,hard;
    static final float TURN_SECONDS=10f;
    final Matrix3f rotation=new Matrix3f();
    private float phase;
    void turn(float dt){
        if(!rotating) return;
        phase=(phase+dt)%TURN_SECONDS;
        rotation.rotY((float)(2*Math.PI*phase/TURN_SECONDS));
    }
    static float deckHalfDepth(int rows){return rows*.51f+.2f;}
    final float halfDepth;
    int shotLimit;
    final DiscreteDynamicsWorld world;
    final ArrayList<Block> blocks=new ArrayList<>();
    final ArrayList<Block> effects=new ArrayList<>();
    int down,goal;
    static class Block {
        final RigidBody body;
        final Transform pose=new Transform(),view=new Transform();
        final float width;
        final int color;
        char tile;
        Material material=Material.NORMAL;
        void setMaterial(Material kind){
            material=kind;
            if(kind==Material.STEEL){
                Vector3f inertia=new Vector3f();
                body.getCollisionShape().calculateLocalInertia(1.8f,inertia);
                body.setMassProps(1.8f,inertia);
                body.updateInertiaTensor();
            }else if(kind==Material.ICE){
                body.setFriction(.025f);
                body.setDamping(.01f,.04f);
            }
        }
        boolean dented;
        boolean removed;
        // Continue drawing the block after it leaves the collision world.
        final Vector3f drift=new Vector3f();
        float sinking=-1;
        void updateView(Matrix3f rotation){
            // Detached pieces are already in world space and must not orbit the deck.
            if(removed){
                view.set(pose);
            }else{
                rotation.transform(pose.origin,view.origin);
                view.basis.mul(rotation,pose.basis);
            }
        }
        Block(RigidBody body,float width,int color){
            this.body=body;
            this.width=width;
            this.color=color;
            body.getWorldTransform(pose);
        }
    }

    Tower(int level){
        DefaultCollisionConfiguration cfg=new DefaultCollisionConfiguration();
        world=new DiscreteDynamicsWorld(new CollisionDispatcher(cfg),new DbvtBroadphase(),
                new SequentialImpulseConstraintSolver(),cfg);
        world.setGravity(new Vector3f(0,-18,0));
        rotation.setIdentity();
        LevelPlan plan=new LevelPlan(level);
        rotating=plan.rotating;
        hard=plan.hard;
        int pattern=plan.layout;
        int extra=hard?1:0;
        int[][] heights={{5,4,6,7,6,4,5},{7,6,0,0,0,6,7},{2,4,6,8,6,4,2},
                {6,0,5,0,5,0,6},{4,4,0,7,0,4,4},{7,0,0,0,0,0,7},
                {3,6,0,0,0,6,3},{6,0,6,0,6,0,6}};
        int depth=plan.animal!=null?Animal.DEPTH:(plan.rows==null && pattern==0?1:2);
        halfDepth=deckHalfDepth(depth);
        body(new BoxShape(new Vector3f(HALF_WIDTH,.38f,halfDepth)),0,0,-.38f,0);
        if(plan.animal!=null){
            plan.animal.build(this,level);
        }else{
            if(plan.rows!=null || pattern>=8) Blueprint.build(this,plan,depth);
            else classic(level,pattern,extra,heights,depth);
            plan.decorate(blocks);
        }
        goal=blocks.size();
        shotLimit=plan.allowance();
    }

    private void classic(int level,int pattern,int extra,int[][] heights,int depth){
        for(int row=0;row<depth;row++){
            float z=(row-(depth-1)*.5f)*1.02f;
            for(int i=0;i<7;i++){
                int h=heights[pattern][i];
                if(h>0) column(i-3,z,0,h+extra,level);
            }
            if(pattern==1||pattern==6){
                int y=6+extra;
                block(0,y,z,5,level);
                for(int x=-1;x<=1;x++) column(x,z,y+1,1,level);
            }
            if(pattern==3||pattern==7){
                int y=(pattern==3?5:6)+extra;
                block(0,y,z,pattern==3?3:7,level);
                column(0,z,y+1,2,level);
            }
            if(pattern==5){
                block(0,7+extra,z,7,level);
                for(int x=-2;x<=2;x+=2) column(x,z,8+extra,1,level);
            }
        }
    }
    private RigidBody body(CollisionShape shape,float mass,float x,float y,float z){
        Vector3f inertia=new Vector3f();
        if(mass>0) shape.calculateLocalInertia(mass,inertia);
        RigidBody b=new RigidBody(mass,null,shape,inertia);
        Transform t=new Transform();
        t.setIdentity();
        t.origin.set(x,y,z);
        b.setCenterOfMassTransform(t);
        b.setFriction(.64f);
        b.setRestitution(.14f);
        b.setDamping(.09f,.18f);
        world.addRigidBody(b);
        return b;
    }
    private void column(int x,float z,int bottom,int height,int level){
        for(int j=0;j<height;j++) block(x,bottom+j,z,1,level);
    }
    Block block(int x,int y,float z,int width,int tint){
        float mass=(float)Math.sqrt(width);
        RigidBody b=body(new BoxShape(new Vector3f(width*.5f-.008f,.5f,.5f)),
                mass,x,y+.5f,z);
        Block block=new Block(b,width,(y+tint-1)%6);
        b.setUserPointer(block);
        blocks.add(block);
        return block;
    }
    private final Vector3f velocity=new Vector3f();
    private float quietTime,simulationTime;
    boolean active;
    private boolean moving(){
        for(Block b:blocks){
            if(!b.removed && (b.body.getLinearVelocity(velocity).lengthSquared()>.0225f ||
                    b.body.getAngularVelocity(velocity).lengthSquared()>.0225f)) return true;
        }
        return false;
    }
    boolean canRetry(int shots,float flight){
        return shots>=shotLimit && flight<=0 && !active && down<goal;
    }
    void step(float dt){
        step(dt,false);
    }
    void step(float dt,boolean finalShot){
        world.stepSimulation(dt,4,1f/60);
        for(Block b:blocks){
            if(b.removed) continue;
            b.body.getWorldTransform(b.pose);
            Vector3f p=b.pose.origin;
            // Count only pieces that have fallen beneath the deck or flown out of play.
            if(p.y < -1.2f || p.z < -10 || p.z > 10 || Math.abs(p.x)>10){
                down++;
                b.body.getLinearVelocity(b.drift);
                // Detached pieces continue through the water independently of the deck.
                rotation.transform(b.pose.origin);
                b.pose.basis.mul(rotation,b.pose.basis);
                rotation.transform(b.drift);
                world.removeRigidBody(b.body);
                b.removed=true;
            }
        }
        if(active){
            simulationTime+=dt;
            quietTime=moving()?0:quietTime+dt;
            // Resting stacks can jitter indefinitely in the contact solver.
            // After the last shot, only wait for a short period of stillness.
            active=quietTime<(finalShot?.2f:.7f) && simulationTime<7;
        }
    }
    // Cast from the camera through the reticle to the first visible surface.
    // Keep the ray in deck coordinates from release through impact. Recheck it
    // at impact because a block can still fall out of the way during flight.
    static final class Shot {
        final Vector3f eye,end;
        final float forwardX,forwardZ,radius;
        Shot(float x,float y,float cameraY,Matrix3f rotation){
            this(x,y,cameraY,rotation,ShotPath.impactRadius(false,36));
        }
        Shot(float x,float y,float cameraY,Matrix3f rotation,float radius){
            this.radius=radius;
            eye=new Vector3f(0,cameraY,-18);
            end=new Vector3f(x*2,2*y-cameraY,18);
            Matrix3f inverse=new Matrix3f();
            inverse.transpose(rotation);
            inverse.transform(eye);
            inverse.transform(end);
            forwardX=rotation.m20;
            forwardZ=rotation.m22;
        }
    }
    private CollisionWorld.ClosestRayResultCallback trace(Shot shot){
        CollisionWorld.ClosestRayResultCallback hit=new CollisionWorld.ClosestRayResultCallback(shot.eye,shot.end);
        world.rayTest(shot.eye,shot.end,hit);
        // Preserve precise targeting through openings. If the center misses the
        // blocks, check whether the visible ball clips an edge before the deck.
        if(hit.hasHit() && hit.collisionObject.getUserPointer()!=null) return hit;
        Transform from=new Transform(),to=new Transform();
        from.setIdentity();
        to.setIdentity();
        from.origin.set(shot.eye);
        to.origin.set(shot.end);
        var sweep=new CollisionWorld.ClosestConvexResultCallback(shot.eye,shot.end);
        sweep.collisionFilterMask=com.bulletphysics.collision.broadphase.CollisionFilterGroups.DEFAULT_FILTER;
        world.convexSweepTest(new SphereShape(shot.radius),from,to,sweep);
        if(sweep.hasHit() && sweep.closestHitFraction<hit.closestHitFraction){
            hit.collisionObject=sweep.hitCollisionObject;
            hit.hitPointWorld.set(sweep.hitPointWorld);
            hit.closestHitFraction=sweep.closestHitFraction;
        }
        return hit;
    }
    Vector3f landing(Shot shot){
        if(!rotating) return null;
        var hit=trace(shot);
        if(!hit.hasHit()) return null;
        Matrix3f future=new Matrix3f();
        future.rotY((float)(2*Math.PI*(phase+ShotPath.FLIGHT)/TURN_SECONDS));
        future.transform(hit.hitPointWorld);
        return hit.hitPointWorld;
    }
    boolean strike(float x,float y,float cameraY,boolean bomb){
        return strike(new Shot(x,y,cameraY,rotation,ShotPath.impactRadius(bomb,36)),bomb);
    }
    boolean strike(Shot shot,boolean bomb){
        var hit=trace(shot);
        if(!hit.hasHit()) return false;
        active=true;
        quietTime=simulationTime=0;
        Block target=(Block)hit.collisionObject.getUserPointer();
        if(target!=null && target.material==Material.STEEL && !target.dented && !bomb){
            target.dented=true;
            effects.add(target);
            target.body.activate();
            target.body.applyCentralImpulse(new Vector3f(shot.forwardX*1.15f,.1f,shot.forwardZ*1.15f));
            return true;
        }
        if(target!=null && target.material==Material.GOLD) shotLimit++;
        if(target!=null && (target.material==Material.GLASS || target.material==Material.CHARGE ||
                target.material==Material.SPRING || target.material==Material.GOLD))
            breakBlock(target,shot);
        if(target==null || target.material!=Material.CHARGE || bomb)
            blast(hit.hitPointWorld,target,bomb,shot);
        return true;
    }

    private void breakBlock(Block block,Shot shot){
        // Remove before propagating so overlapping blasts never score the same block twice.
        block.removed=true;
        block.sinking=1;
        down++;
        world.removeRigidBody(block.body);
        effects.add(block);
        if(block.material==Material.CHARGE){
            blast(block.pose.origin,null,true,shot);
        }else if(block.material==Material.SPRING){
            for(Block other:blocks){
                if(other.removed) continue;
                Vector3f p=other.pose.origin,q=block.pose.origin;
                if(p.y<=q.y || Math.abs(p.x-q.x)>other.width*.5f+.4f || Math.abs(p.z-q.z)>1.1f) continue;
                other.body.activate();
                other.body.applyCentralImpulse(new Vector3f(p.x-q.x,10f,5f));
            }
        }else if(block.material==Material.GLASS){
            // A shattering support nudges the column above toward the nearest edge.
            for(Block other:blocks){
                if(other.removed) continue;
                Vector3f delta=new Vector3f();
                delta.sub(other.pose.origin,block.pose.origin);
                if(delta.y>.5f && delta.y<1.4f && Math.abs(delta.x)<.65f && Math.abs(delta.z)<.65f){
                    other.body.activate();
                    other.body.applyCentralImpulse(new Vector3f(.6f,1.4f,5.5f));
                }
            }
            for(Block other:blocks){
                if(other.removed || other.material!=Material.GLASS) continue;
                Vector3f gap=new Vector3f();
                gap.sub(other.pose.origin,block.pose.origin);
                if(gap.lengthSquared()<1.15f) breakBlock(other,shot);
            }
        }
    }

    private void blast(Vector3f center,Block target,boolean bomb,Shot shot){
        float radius=bomb?3.15f:1.65f;
        for(Block b:blocks){
            if(b.removed) continue;
            Vector3f d=new Vector3f();
            d.sub(b.pose.origin,center);
            float dist=d.length();
            boolean direct=b==target;
            if(bomb && dist<2.45f && (b.material==Material.CHARGE || b.material==Material.GLASS)){
                breakBlock(b,shot);
                continue;
            }
            if(!direct && dist>=radius) continue;
            float power=direct?16:(bomb?22:8)*(1-dist/radius);
            if(b.material==Material.STEEL && (direct || bomb)) power*=1.6f;
            d.scale(1/Math.max(.45f,dist));
            d.y=Math.max(.24f,d.y*.72f);
            d.x+=.48f*shot.forwardX;
            d.z+=.48f*shot.forwardZ;
            d.scale(power);
            b.body.activate();
            b.body.applyCentralImpulse(d);
            b.body.applyTorqueImpulse(new Vector3f(power*.09f,-power*.05f,d.x*.12f));
        }
    }
}
