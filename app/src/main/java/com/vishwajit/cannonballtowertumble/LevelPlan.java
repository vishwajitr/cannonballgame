package com.vishwajit.cannonballtowertumble;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;
import javax.vecmath.Vector3f;

/** Shuffle without replacement within each 20-level set. The seed keeps retries fair. */
final class LevelPlan {
    static final int LAST=1000;
    /** Clearing 100 opens the next 500 levels; clearing 600 opens the rest. */
    static int stageEnd(int saved){return saved<=100?100:saved<=600?600:LAST;}
    static int clamp(int level){return Math.max(1,Math.min(level,LAST));}
    static boolean canPlay(int saved,int requested){return requested>=1 && requested<=clamp(saved);}
    static int afterWin(int saved,int won){return clamp(Math.max(saved,won+1));}
    final Animal animal;
    final int layout,level;
    final boolean hard,rotating,mirror;
    final Random random;
    /** Generated structure, or null for the hand-made layouts and the animals. */
    final String[] rows;

    LevelPlan(int level){
        if(level!=clamp(level)) throw new IllegalArgumentException("Invalid level "+level);
        this.level=level;
        animal=Animal.at(level);
        hard=level%5==0;
        rotating=level%10==5;
        int set=(level-1)/20;
        int slot=(level-1)%20;
        int[] standard={0,3,5,6,8,9,10,11,12,13,14,15,16,17,18,19};
        int[] challenge={4,1,2,7};
        // Keep the first tower and first four challenges hand-picked.
        int[] pool=hard?challenge:standard;
        Random order=new Random(71431L+set*7919L);
        int first=set==0?(hard?challenge.length:1):0;
        for(int i=pool.length-1;i>first;i--){
            int j=first+order.nextInt(i-first+1);
            int tmp=pool[i];pool[i]=pool[j];pool[j]=tmp;
        }
        layout=pool[hard?slot/5:slot-slot/5];
        random=new Random(321757L*level);
        mirror=random.nextBoolean();
        rows=level>HAND_MADE && animal==null?Blueprint.design(random):null;
    }
    static final int HAND_MADE=100;

    /** Row stripes on hand-made towers; generated ones take turns with other patterns. */
    int tint(int x,int y,int width){
        if(rows==null) return level;
        int plain=level+60-y;
        switch(level%7){
            case 0: return level+Math.abs(x);
            case 1: return level+x+3;
            case 2: return plain+(x+y&1)*3;
            case 3: return plain+x+3;
            case 4: return plain+(width>1?2:0);
            case 5: return plain+y/2;
            default: return level;
        }
    }

    int allowance(){
        if(animal!=null) return animal.shots;
        if(rows!=null) return 11;
        // Wider bases need more cleanup shots even at the same intended difficulty.
        int[] standard={9,13,13,11,12,9,12,12,13,12,12,10,9,10,9,9,11,9,10,11};
        return standard[layout]-(hard?2:0);
    }

    void decorate(ArrayList<Tower.Block> blocks){
        if(level<5) return;
        ArrayList<Tower.Block> candidates=new ArrayList<>();
        for(Tower.Block b:blocks) if(b.width==1 && b.pose.origin.z<=0) candidates.add(b);
        Collections.shuffle(candidates,random);
        int unlocked=Math.min(Material.values().length-1,level/5);
        // Use a subset of the unlocked materials so later towers do not all feel alike.
        ArrayList<Material> mix=new ArrayList<>();
        if(!hard && unlocked>=4){
            for(int i=1;i<=unlocked;i++) mix.add(Material.values()[i]);
            Collections.shuffle(mix,random);
        }
        // Introduce the newest material first, then mix in earlier ones.
        for(int i=unlocked;i>0;i--){
            Material kind=Material.values()[i];
            if(!mix.isEmpty() && mix.indexOf(kind)>=3) continue;
            if(mix.isEmpty() && kind.debut()!=level && random.nextInt(4)==0 && !(hard && kind==Material.STEEL)) continue;
            int count=kind==Material.STEEL?(hard?3:1):kind==Material.CHARGE?2:1;
            Tower.Block previous=null;
            while(count-->0){
                Tower.Block best=null;
                float score=Float.NEGATIVE_INFINITY;
                for(Tower.Block b:candidates){
                    if(b.material!=Material.NORMAL) continue;
                    Vector3f p=b.pose.origin;
                    float weight=random.nextFloat();
                    if(kind==Material.GLASS || kind==Material.ICE || kind==Material.SPRING)
                        weight-=p.y;
                    if(kind==Material.SPRING && !supportsBlock(b,blocks)) continue;
                    if(kind==Material.CHARGE){
                        weight-=Math.abs(p.y-(hard?4.5f:2.5f));
                        if(previous!=null){
                            Vector3f delta=new Vector3f();
                            delta.sub(previous.pose.origin,p);
                            if(delta.lengthSquared()<5.9f) weight+=10;
                        }
                    }
                    if(kind==Material.STEEL) weight-=Math.abs(p.y-2.5f);
                    if(weight>score){best=b;score=weight;}
                }
                if(best==null) break;
                previous=best;
                best.setMaterial(kind);
                if(kind==Material.GLASS){
                    for(Tower.Block b:blocks){
                        if(b.width!=1 || b.material!=Material.NORMAL) continue;
                        Vector3f p=b.pose.origin, q=best.pose.origin;
                        if(p.y==q.y && Math.abs(p.x-q.x)<=1) b.setMaterial(kind);
                    }
                }
            }
        }
    }
    private boolean supportsBlock(Tower.Block block,ArrayList<Tower.Block> blocks){
        for(Tower.Block b:blocks){
            Vector3f p=b.pose.origin,q=block.pose.origin;
            if(p.z==q.z && p.y==q.y+1 && Math.abs(p.x-q.x)<b.width/2) return true;
        }
        return false;
    }
}
