package com.vishwajit.cannonballtowertumble;

import android.content.*;
import android.graphics.*;
import android.media.*;
import android.view.*;
import java.util.*;

final class GameView extends View {
    GameRenderer renderer;
    boolean glReady;
    float waveTime;
    final MainActivity activity;
    final Scene scene=new Scene();
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Bitmap sea;
    final Typeface font;
    final SharedPreferences prefs;
    final SoundPool sound=new SoundPool.Builder().setMaxStreams(6)
            .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build()).build();
    final int fire,hit,win,splash,glass,steel;
    boolean guide;
    private final EnumSet<Material> discoveries=EnumSet.noneOf(Material.class);
    private boolean intro,newRotation;
    private float bonusTime;
    final Random random=new Random();
    private final Confetti confetti=new Confetti();
    final ArrayList<Spark> sparks=new ArrayList<>();
    Tower tower;
    float unit,h,aimX,aimY,flight,shake,finish,angle,pitch;
    long last;
    long drawnFrames;
    int level,shots,mode,game;
    final int[] readyGame=new int[3];
    /** Boosters won from ads, used once the regular one is spent. Index 1 bomb, 2 triple. */
    private final int[] stock=new int[3];
    private static final String[] STOCK={"","bombStock","tripleStock"};
    private boolean offers; // Fixed when the win card opens, so its buttons never move under a finger.
    private final boolean[] claimed=new boolean[3];
    boolean waterActive,paused,aiming,muted;

    final Runnable home;
    boolean vibration;
    GameView(MainActivity context,Runnable home){
        super(context);
        activity=context;
        this.home=home;
        sea=BitmapFactory.decodeResource(getResources(),R.drawable.lagoon);
        p.setTextAlign(Paint.Align.CENTER);
        font=new Typeface.Builder(context.getAssets(),"fredoka.ttf").setFontVariationSettings("'wght' 700").build();
        p.setTypeface(font);
        prefs=context.getSharedPreferences("game",0);
        vibration=prefs.getBoolean("vibration",true);
        muted=prefs.getBoolean("muted",false);
        glass=sound.load(context,R.raw.glass,1);
        steel=sound.load(context,R.raw.steel,1);
        fire=sound.load(context,R.raw.fire,1);
        hit=sound.load(context,R.raw.hit,1);
        splash=sound.load(context,R.raw.splash,1);
        win=sound.load(context,R.raw.win,1);
        int savedLevel=prefs.getInt("level",1);
        // Start the independent game counter at the old level to preserve remaining waits.
        if(!prefs.contains("gameNumber")){
            prefs.edit().putInt("gameNumber",savedLevel)
                    .putInt("bombGame",prefs.getInt("bombLevel",1))
                    .putInt("tripleGame",prefs.getInt("tripleLevel",1))
                    .remove("bombLevel").remove("tripleLevel").apply();
        }
        readyGame[1]=prefs.getInt("bombGame",1);
        readyGame[2]=prefs.getInt("tripleGame",1);
        for(int id=1;id<3;id++) stock[id]=prefs.getInt(STOCK[id],0);
        level=LevelPlan.clamp(savedLevel);
        if(level!=savedLevel) prefs.edit().putInt("level",level).apply();
    }
    void start(int next){
        level=next;
        activity.useGl(activity.useGameRenderer());
        tower=new Tower(level);
        tower.shotLimit+=prefs.getInt("bonusShots",0); // Kept through retries, until the level is won.
        guide=false;
        discoveries.clear();
        for(Tower.Block block:tower.blocks){
            Material m=block.material;
            if(m!=Material.NORMAL && !prefs.getBoolean("intro."+m.name(),false)) discoveries.add(m);
        }
        newRotation=tower.rotating && !prefs.getBoolean("intro.rotation",false);
        intro=newRotation || !discoveries.isEmpty();
        bonusTime=0;
        scene.resize(h,level);
        mode=shots=0;
        failed=false;
        Cloud.levelStart(level);
        last=0;
        game=prefs.getInt("gameNumber",1);
        misses.clear();
        waterActive=paused=aiming=false;
        sparks.clear();
        flight=shake=finish=angle=pitch=0;
        invalidate();
    }
    void pause(){
        if(finish==0) paused=true;
        aiming=false;
        sound.autoPause();
        invalidate();
    }
    void play(int id,float volume,float speed){
        if(!muted) sound.play(id,volume,volume,1,0,speed);
    }
    @Override protected void onSizeChanged(int w,int height,int oldW,int oldH){
        unit=Math.min(w/400f,height/710f);
        h=height/unit;
        scene.resize(h,level);
    }
    @Override public boolean onTouchEvent(MotionEvent event){
        float x=(event.getX()-getWidth()/2f)/unit+200,y=event.getY()/unit;
        int action=event.getActionMasked();
        if(action==MotionEvent.ACTION_CANCEL){ aiming=false;invalidate();return true; }
        if(action==MotionEvent.ACTION_DOWN){
            if(!tower.active) last=0;
            invalidate();
            if(finish>0){
                if(level==LevelPlan.LAST) return true;
                if(finish>1.4f && Math.abs(x-200)<114){
                    if(Math.abs(y-winY(20))<26) {
                        int next=level+1;
                        activity.afterAd(()->start(next));
                    }
                    else if(Math.abs(y-winY(82))<26) activity.afterAd(home);
                }
                if(finish>1.4f && offers && adReady() && Math.abs(y-offerY())<40){
                    for(int i=0;i<3;i++) if(!claimed[i] && Math.abs(x-offerX(i))<42) claim(i);
                }
                return true;
            }
            if(intro || guide){
                if(Math.abs(x-200)<112 && Math.abs(y-guideButtonY())<29){
                    if(intro){
                        SharedPreferences.Editor editor=prefs.edit();
                        for(Material m:discoveries) editor.putBoolean("intro."+m.name(),true);
                        if(newRotation) editor.putBoolean("intro.rotation",true);
                        editor.apply();
                        intro=false;
                    }
                    guide=paused=false;
                    last=0;
                }
                return true;
            }
            if(paused){
                if(Math.abs(x-200)<112){
                    if(Math.abs(y-h/2+55)<26){paused=false;last=0;}
                    else if(Math.abs(y-h/2-7)<26) start(level);
                    else if(Math.abs(y-h/2-69)<26){
                        muted=!muted;
                        prefs.edit().putBoolean("muted",muted).apply();
                    }else if(Math.abs(y-h/2-131)<26) home.run();
                }
                return true;
            }
            if(retryVisible() && Math.abs(x-200)<111){
                String[] rows=retryRows();
                for(int i=0;i<rows.length;i++){
                    if(Math.abs(y-retryY(rows,i))>=27) continue;
                    switch(rows[i]){
                        case MORE_SHOTS:
                            int extra=extraShots();
                            watch(()->tower.shotLimit+=extra);
                            break;
                        case SKIP: watch(()->{
                            prefs.edit().putInt("level",LevelPlan.afterWin(prefs.getInt("level",1),level)).apply();
                            start(level+1);
                        });break;
                        case RETRY: start(level);break;
                        case HOME: home.run();break;
                    }
                    return true;
                }
            }
            if(level>=5 && Math.abs(x-330)<23 && Math.abs(y-100)<22){
                pause();
                guide=true;
                return true;
            }
            if(x<84 && y<100){ pause();return true; }
            if(shots>=tower.shotLimit || flight>0 || y<110) return true;
            if(y>h-145){
                int id=x<112?1:x>288?2:0;
                if(id!=0 && has(id)) mode=mode==id?0:id;
                else if(id!=0 && adReady()) watch(()->{
                    readyGame[id]=game;
                    prefs.edit().putInt(id==1?"bombGame":"tripleGame",game).apply();
                    mode=id;
                });
                return true;
            }
            aiming=true;
        }
        if(aiming){
            aimX=x;aimY=y;
            pitch=Math.max(-1,Math.min(1,(h*.45f-y)/(h*.16f)));
            angle=(float)Math.toDegrees(Math.atan2(x-200,Math.max(80,h-y)));
            if(action==MotionEvent.ACTION_UP){
                aiming=false;
                if(y>=110 && y<h-145){
                    shots++;
                    flight=ShotPath.FLIGHT;
                    launch();
                    if(mode!=0){
                        if(game>=readyGame[mode]){
                            readyGame[mode]=game+3;
                            prefs.edit().putInt(mode==1?"bombGame":"tripleGame",readyGame[mode]).apply();
                        }else prefs.edit().putInt(STOCK[mode],--stock[mode]).apply();
                    }
                    play(fire,.82f,mode==1?.75f:1);
                    if(vibration) performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                }
            }
            invalidate();
        }
        return true;
    }
    static class Spark {
        float x,y,vx,vy,life;
        int color;
    }
    void burst(float x,float y,int count){
        for(int i=0;i<count;i++){
            Spark s=new Spark();
            s.x=x;s.y=y;
            s.vx=(random.nextFloat()-.5f)*360;
            s.vy=random.nextFloat()*340-255;
            s.life=.28f+random.nextFloat()*.32f;
            s.color=i%2==0?0xffffdd43:Color.WHITE;
            sparks.add(s);
        }
    }
    final ArrayList<Miss> misses=new ArrayList<>();
    private static final String MORE_SHOTS="Watch ad: +%d shots",SKIP="Watch ad: skip level",RETRY="Try again",HOME="Home";
    private boolean adReady(){return activity.ads!=null && activity.ads.rewardedReady();}
    private static int extraShots(){return (int)Math.min(10,Cloud.number("rewarded_extra_balls",3,1));}
    private boolean has(int id){return game>=readyGame[id] || stock[id]>0;}
    private float winY(float offset){return h/2+offset+(offers?48:0);}
    private float offerY(){return h/2-13;}
    private static float offerX(int i){return 200+(i-1)*92;}
    /** Rewards on the win card: a bomb, a triple shot, or extra shots in the next level. Each once per win. */
    private void claim(int i){
        watch(()->{
            claimed[i]=true;
            if(i<2) prefs.edit().putInt(STOCK[i+1],++stock[i+1]).apply();
            else prefs.edit().putInt("bonusShots",extraShots()).apply();
        });
    }
    private String[] retryRows(){
        if(!adReady()) return new String[]{RETRY,HOME};
        if(level==LevelPlan.LAST) return new String[]{MORE_SHOTS,RETRY,HOME};
        return new String[]{MORE_SHOTS,RETRY,SKIP,HOME};
    }
    private float retryY(String[] rows,int i){return h/2+(i-(rows.length-2)*.5f)*62;}
    /** Play a rewarded ad and grant only if it was earned. Opening the ad pauses the game, so resume after it. */
    private void watch(Runnable grant){
        activity.ads.reward(earned->{
            if(getVisibility()!=VISIBLE) return;
            paused=false;
            last=0;
            if(earned) grant.run();
            invalidate();
        });
    }
    boolean retryVisible(){
        return finish==0 && tower.canRetry(shots,flight);
    }
    class Miss {
        final ShotPath path;
        final float duration;
        float age;
        Miss(ShotPath path){
            this.path=path;
            duration=(path.landing-1)*ShotPath.FLIGHT;
            age=-flight; // Carry the fractional time past impact into the same arc.
        }
        void draw(Canvas c){
            if(age<duration){
                float t=1+age/ShotPath.FLIGHT;
                ball(c,path.x(t),path.y(t),path.radius(t));
            }else{
                float endX=path.x(path.landing),endY=path.y(path.landing);
                float ripple=(age-duration)/.38f;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2);
                p.setColor(Color.argb(Math.max(0,(int)(220*(1-ripple))),255,255,255));
                c.drawOval(endX-23*ripple,endY-5*ripple,endX+23*ripple,endY+5*ripple,p);
                p.setStyle(Paint.Style.FILL);
                for(int i=-3;i<=3;i++){
                    dot(c,endX+i*6*ripple,endY-(90-16*Math.abs(i))*ripple*(1-ripple),
                            2*(1-ripple),WHITE);
                }
            }
        }
    }
    final Tower.Shot[] rays=new Tower.Shot[3];
    final ShotPath[] paths=new ShotPath[3];
    void launch(){
        int spread=mode==2?1:0;
        for(int i=-spread;i<=spread;i++){
            float x=aimX+i*scene.scale*1.65f;
            Tower.Shot ray=new Tower.Shot((x-200)/scene.scale,(scene.base-aimY)/scene.scale,scene.eye,tower.rotation,
                    ShotPath.impactRadius(mode==1,scene.scale));
            rays[i+1]=ray;
            var point=tower.landing(ray);
            paths[i+1]=point==null?pathTo(x,aimY):
                    pathTo(scene.screenX(point.x,point.z),scene.screenY(point.y,point.z));
        }
    }
    ShotPath pathTo(float x,float y){
        double yaw=Math.toRadians(angle);
        float startX=200+barrelLength()*(float)Math.sin(yaw);
        float startY=h-29-barrelLength()*(float)Math.cos(yaw);
        return new ShotPath(startX,startY,x,y,ShotPath.launchRadius(mode==1),h);
    }
    void impact(){
        boolean contact=false;
        int spread=mode==2?1:0;
        for(int i=-spread;i<=spread;i++){
            ShotPath path=paths[i+1];
            if(tower.strike(rays[i+1],mode==1)){
                contact=true;
                burst(path.x(1),path.y(1),mode==1?50:20);
            }else{
                misses.add(new Miss(path));
            }
        }
        boolean shattered=false,detonated=false,dented=false;
        for(Tower.Block block:tower.effects){
            var pos=block.view.origin;
            float x=scene.screenX(pos.x,pos.z), y=scene.screenY(pos.y,pos.z);
            int start=sparks.size();
            boolean blast=block.material==Material.CHARGE;
            boolean pane=block.material==Material.GLASS;
            if(block.material==Material.GOLD) bonusTime=1;
            burst(x,y,blast?32:9);
            for(int i=start;i<sparks.size();i++){
                Spark s=sparks.get(i);
                if(pane) s.color=i%2==0?0xff66eaff:WHITE;
                if(blast){
                    s.color=i%2==0?0xffff5013:GOLD;
                    s.vx*=1.6f;
                }
            }
            shattered|=pane;
            detonated|=blast;
            dented|=block.material==Material.STEEL;
        }
        tower.effects.clear();
        if(shattered) play(glass,.78f,1);
        if(dented) play(steel,.76f,1);
        if(contact){
            play(hit,shattered || dented?.48f:1,mode==1 || detonated?.65f:1);
            shake=mode==1 || detonated?10:5;
        }
        mode=0;
    }
    void update(float dt){

        bonusTime=Math.max(0,bonusTime-dt);
        if(turning()) tower.turn(dt);
        if(!aiming && flight<=0){
            angle*=Math.max(0,1-6*dt);
            pitch*=Math.max(0,1-6*dt);
        }
        boolean splashed=false;
        for(int i=misses.size()-1;i>=0;i--){
            Miss m=misses.get(i);
            m.age+=dt;
            if(m.age>=m.duration && m.age-dt<m.duration) splashed=true;
            if(m.age>=m.duration+.38f) misses.remove(i);
        }
        if(flight>0 && (flight-=dt)<=0){
            impact();
            // A late win writes the same next game number, so the last shot counts only once.
            if(shots==tower.shotLimit) prefs.edit().putInt("gameNumber",game+1).apply();
        }
        if(splashed) play(splash,.36f,1);
        shake=Math.max(0,shake-dt*23);

        if(tower.active){
            tower.step(dt,shots==tower.shotLimit && flight<=0);
        }
        waterActive=scene.updateWater(tower,dt);
        if(finish>0) finish+=dt;
        else if(tower.down>=tower.goal && flight<=0){
            finish=.001f;
            aiming=false;
            SharedPreferences.Editor progress=prefs.edit()
                    .putInt("level",LevelPlan.afterWin(prefs.getInt("level",1),level))
                    .putInt("gameNumber",game+1)
                    .remove("bonusShots");
            if(level==LevelPlan.LAST) progress.putBoolean("completed",true);
            progress.apply();
            Cloud.levelEnd(level,true,shots);
            if(activity.ads!=null) activity.ads.wins++;
            play(win,.8f,1);
            confetti.launch(h);
            if(level>=10 && level<LevelPlan.LAST) postDelayed(activity::askForReview,1500);
        }
        for(int i=sparks.size()-1;i>=0;i--){
            Spark s=sparks.get(i);
            s.x+=s.vx*dt;s.y+=s.vy*dt;s.vy+=620*dt;
            if((s.life-=dt)<=0) sparks.remove(i);
        }
    }

    private boolean turning(){
        return tower.rotating && !aiming && finish==0 && !retryVisible();
    }
    private boolean cardWas,failed;
    /** The pause or win card is up: its buttons are mid-screen and nothing at the bottom can be tapped. */
    boolean cardShown(){
        return getVisibility()==VISIBLE && !intro && !guide && (paused || finish>1.4f && level!=LevelPlan.LAST);
    }
    @Override protected void onDraw(Canvas c){
        drawnFrames++;
        long now=System.nanoTime();
        float dt=last==0?0:Math.min(.055f,(now-last)*1e-9f);
        last=now;
        if(!paused && !intro) update(dt);
        if(!failed && retryVisible()){
            failed=true;
            Cloud.levelEnd(level,false,shots);
        }
        if(cardShown()!=cardWas){
            cardWas=!cardWas;
            if(cardWas && finish>0){
                offers=adReady();
                Arrays.fill(claimed,false);
            }
            if(activity.ads!=null) post(activity.ads::place);
        }
        p.setFilterBitmap(true);
        float sx=shake>0?(random.nextFloat()-.5f)*shake:0;
        float sy=shake>0?(random.nextFloat()-.5f)*shake:0;
        if(renderer!=null){
            if(!paused && !intro) waveTime+=dt;
            renderer.submit(this,sx,sy,waveTime);
            activity.requestFrame();
        }
        if(!glReady) c.drawBitmap(sea,null,new Rect(0,0,getWidth(),getHeight()),p);
        c.translate(getWidth()/2f-200*unit,0);
        c.scale(unit,unit);
        c.save();
        c.translate(sx,sy);
        for(Miss m:misses) m.draw(c);
        if(!glReady) scene.draw(c,tower);
        else for(Tower.Block b:tower.blocks){
            if(b.removed && b.sinking>=0 && b.sinking<.52f) scene.splash(c,b);
        }
        c.restore();
        hud(c);
        if(!glReady) cannon(c);
        if(aiming || flight>0) trajectory(c);
        for(Spark s:sparks){
            p.setColor(s.color);
            c.save();c.rotate(600*s.life,s.x,s.y);
            c.drawRect(s.x-2,s.y-4,s.x+2,s.y+4,p);
            c.restore();
        }
        if(retryVisible() && !paused && !guide){
            String[] rows=retryRows();
            for(int i=0;i<rows.length;i++) button(c,String.format(rows[i],extraShots()),retryY(rows,i),i==0?GOLD:WHITE);
        }
        if(finish>0 && finish<=1.4f) confetti.draw(c,finish);
        if(intro || guide) guide(c);
        else if(level==LevelPlan.LAST && finish>1.4f){
            post(activity::showVictory);
            return;
        }else if(paused || finish>1.4f) menu(c);
        if(!paused && !intro && finish<Confetti.DURATION && (bonusTime>0 || turning() || flight>0 || waterActive || !misses.isEmpty() || Math.abs(pitch)>.001f || tower.active || finish>0 || Math.abs(angle)>.1f)) postInvalidateOnAnimation();
        else if(glReady && !paused && !intro && finish==0 && !aiming && !retryVisible())
            postInvalidateDelayed(50);
    }
    static final int NAVY=0xff10295a,WHITE=Color.WHITE,GOLD=0xffffcb35;
    void box(Canvas c,float x,float y,float w,float height,float radius,int color){
        p.setColor(color);
        c.drawRoundRect(x-w/2,y-height/2,x+w/2,y+height/2,radius,radius,p);
    }
    void dot(Canvas c,float x,float y,float r,int color){
        p.setColor(color);c.drawCircle(x,y,r,p);
    }
    void text(Canvas c,String value,float x,float y,float size,int color){
        p.setColor(color);p.setTextSize(size);
        c.drawText(value,x,y-(p.ascent()+p.descent())/2,p);
    }
    /** Lettering like the logo: a dark outline with a small drop below it. */
    void title(Canvas c,String value,float x,float y,float size,int color){
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth(size*.24f);
        text(c,value,x,y+size*.09f,size,NAVY);
        text(c,value,x,y,size,NAVY);
        p.setStyle(Paint.Style.FILL);
        text(c,value,x,y,size,color);
    }
    void ball(Canvas c,float x,float y,float r){
        dot(c,x,y,r+1,0xff09183a);
        p.setShader(new RadialGradient(x-r*.35f,y-r*.45f,r*1.45f,
                new int[]{0xff9dc2ed,0xff43577b,0xff101936,0xff374873},new float[]{0,.32f,.82f,1},Shader.TileMode.CLAMP));
        c.drawCircle(x,y,r,p);
        p.setShader(null);
        dot(c,x-r*.4f,y-r*.48f,r*.15f,0xcaffffff);
    }
    void power(Canvas c,int id,float x){
        int remaining=readyGame[id]-game;
        boolean available=has(id);
        int count=stock[id]+(remaining<=0?1:0);
        float y=h-87;
        if(!available && mode!=id) c.saveLayerAlpha(x-50,y-50,x+50,y+65,120);
        dot(c,x,y+4,35,NAVY);
        dot(c,x,y,35,mode==id?GOLD:WHITE);
        dot(c,x,y,32,mode==id?0xffff8223:0xff2465d2);
        dot(c,x,y+2,29,mode==id?0xffffab20:0xff408efa);
        booster(c,id,x,y);
        if(!available && mode!=id) c.restore();
        if(count>1){
            dot(c,x+27,y-27,13,WHITE);
            dot(c,x+27,y-27,11,0xffe0263c);
            text(c,""+count,x+27,y-27,15,WHITE);
        }
        String label=id==1?"BOMB":"TRIPLE";
        if(!available && adReady()) label="WATCH AD";
        else if(!available) label=remaining==1?"NEXT GAME":"IN "+remaining+" GAMES";
        title(c,label,x,y+52,15,WHITE);
    }
    private void booster(Canvas c,int id,float x,float y){
        if(id==1){
            box(c,x,y-14,9,15,2,0xff632b37);
            for(int i=0;i<4;i++){
                c.save();c.rotate(i*45,x,y-20);box(c,x,y-20,3,17,2,GOLD);c.restore();
            }
            ball(c,x,y+5,16);
        }else{
            ball(c,x-11,y+9,10);ball(c,x+11,y+9,10);ball(c,x,y-10,10);
        }
    }
    private void offer(Canvas c,int i){
        float x=offerX(i),y=offerY();
        boolean open=!claimed[i] && adReady();
        if(!open && !claimed[i]) c.saveLayerAlpha(x-45,y-45,x+45,y+48,120); // The next ad is still loading.
        box(c,x,y+3,84,80,16,NAVY);
        box(c,x,y,84,80,16,claimed[i]?0xff13bd91:WHITE);
        box(c,x,y,78,74,13,claimed[i]?0xff0f8f70:0xff408efa);
        if(i<2){
            c.save();c.scale(.72f,.72f,x,y-17);booster(c,i+1,x,y-14);c.restore();
        }else{
            ball(c,x-15,y-14,12);
            text(c,"+"+extraShots(),x+15,y-14,23,WHITE);
        }
        text(c,i==0?"Bomb":i==1?"Triple":"Shots",x,y+11,15,WHITE);
        text(c,claimed[i]?"Added":"Watch ad",x,y+27,14,claimed[i]?WHITE:GOLD);
        if(!open && !claimed[i]) c.restore();
    }
    void hud(Canvas c){
        dot(c,43,60,24,0x55122467);
        dot(c,43,57,24,WHITE);
        dot(c,43,57,21,0xff2355aa);
        for(int x:new int[]{37,49}) box(c,x,57,6,18,2,WHITE);
        title(c,"LEVEL "+level,200,54,33,WHITE);
        if(tower.hard){
            box(c,200,130,108,26,13,0xffa12637);
            text(c,"★  HARD",200,130,16,GOLD);
        }
        if(bonusTime>0) title(c,"+1",364,96,21,GOLD);
        box(c,200,95,206,26,14,0xff164082);
        float amount=Math.min(1,(float)tower.down/tower.goal);
        if(amount>0) box(c,101+99*amount,95,198*amount,18,10,0xff13bd91);
        text(c,Math.min(tower.down,tower.goal)+" / "+tower.goal,200,95,17,WHITE);
        box(c,344,57,76,36,19,0xaa123879);
        ball(c,326,57,11);
        text(c,""+(tower.shotLimit-shots),359,57,21,shots+1>=tower.shotLimit?GOLD:WHITE);
        power(c,1,61);power(c,2,339);
        if(level>=5){
            dot(c,330,100,16,0xff164082);
            text(c,"?",330,100,23,WHITE);
        }
        if(tower.rotating && shots==0 && !intro && !aiming && mode==0){
            box(c,200,h-197,260,38,19,0xe4123766);
            text(c,"Hold to stop the turn and aim",200,h-197,17,WHITE);
        }
        if(mode!=0 && !aiming && flight<=0){
            String hint=mode==1?"Bomb ready":"Triple shot ready";
            box(c,200,h-172,194,35,18,0xc0123766);
            text(c,hint,200,h-172,19,WHITE);
        }
    }
    private final Cannon cannon=new Cannon();
    // Project a fixed-length barrel as it pivots toward or away from the viewer.
    float barrelLength(){
        return 162*(float)Math.sin(Math.toRadians(50+pitch*27));
    }
    void cannon(Canvas c){
        float recoil=Math.max(0,flight-.26f)*70;
        cannon.draw(c,h,angle,pitch,barrelLength()-recoil);
    }
    void trajectory(Canvas c){
        int spread=mode==2?1:0;
        for(int j=-spread;j<=spread;j++){
            float dest=aimX+j*scene.scale*1.65f;
            ShotPath path=aiming?pathTo(dest,aimY):paths[j+1];
            if(aiming){
                for(int i=1;i<13;i++){
                    float t=i/13f;
                    dot(c,path.x(t),path.y(t),3,0xeeffffff);
                }
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);
                dot(c,dest,aimY,16,WHITE);
                p.setStyle(Paint.Style.FILL);
                dot(c,dest,aimY,3,WHITE);
            }else{
                float t=1-flight/ShotPath.FLIGHT;
                ball(c,path.x(t),path.y(t),path.radius(t));
            }
        }
    }
    void button(Canvas c,String label,float y,int color){
        // Same candy look as the home screen: gold for the main action, blue for the rest.
        boolean gold=color==GOLD;
        box(c,200,y+5,226,52,26,NAVY);
        box(c,200,y,226,52,26,gold?0xfffff08a:WHITE);
        p.setShader(new LinearGradient(0,y-24,0,y+24,gold?
                new int[]{0xffffe83a,0xffffc814,0xffffa30c}:new int[]{0xff3fb4ff,0xff0a72ee,0xff0246bd},
                null,Shader.TileMode.CLAMP));
        box(c,200,y,220,46,23,NAVY); // The shader supplies the colour.
        p.setShader(null);
        box(c,200,y-18,176,3,1.5f,0xa0ffffff);
        if(gold) text(c,label,200,y,23,NAVY);
        else title(c,label,200,y,22,WHITE);
    }
    private int guideRows(){
        return intro?discoveries.size()+(newRotation?1:0):Math.min(level/5,Material.values().length-1)+(tower.rotating?1:0);
    }
    private float guideButtonY(){return h/2+guideRows()*32+34;}
    private void guide(Canvas c){
        c.drawColor(0x85082048);
        float y=h/2,height=guideRows()*64+156;
        box(c,200,y,352,height,29,WHITE);
        box(c,200,y,344,height-8,25,0xff1b51ac);
        String title=!intro?"BLOCK GUIDE":newRotation?"NEW THIS LEVEL":guideRows()==1?"NEW BLOCK":"NEW BLOCKS";
        title(c,title,200,y-height/2+40,29,GOLD);
        float row=y-height/2+101;
        for(Material m:Material.values()){
            if(m==Material.NORMAL || (intro?!discoveries.contains(m):level<m.debut())) continue;
            scene.finish.icon(c,m,67,row,45);
            p.setTextAlign(Paint.Align.LEFT);
            text(c,m.title,101,row-12,21,GOLD);
            text(c,m.tip,101,row+11,16,WHITE);
            p.setTextAlign(Paint.Align.CENTER);
            row+=64;
        }
        if(intro?newRotation:tower.rotating){
            dot(c,67,row,23,NAVY);
            text(c,"↻",67,row,30,GOLD);
            p.setTextAlign(Paint.Align.LEFT);
            text(c,"360° turn",101,row-12,21,GOLD);
            text(c,"Hold to aim at either side.",101,row+11,16,WHITE);
            p.setTextAlign(Paint.Align.CENTER);
        }
        button(c,intro?"Got it":"Resume",guideButtonY(),GOLD);
    }
    void menu(Canvas c){
        c.drawColor(0x85082048);
        if(!paused) confetti.draw(c,finish);
        float y=h/2;
        boolean tall=!paused && offers;
        box(c,200,y,300,paused?366:tall?380:284,29,WHITE);
        box(c,200,y,292,paused?358:tall?372:276,25,0xff1b51ac);
        if(paused){
            title(c,"PAUSED",200,y-125,36,WHITE);
            button(c,"Resume",y-55,GOLD);
            button(c,"Restart level",y+7,WHITE);
            button(c,muted?"Sound off":"Sound on",y+69,WHITE);
            button(c,"Home",y+131,WHITE);
        }else{
            float top=tall?y-48:y;
            title(c,"ALL CLEAR!",200,top-92,38,GOLD);
            int opened=LevelPlan.stageEnd(level+1)-level;
            if(LevelPlan.stageEnd(level)==level) title(c,opened+" NEW LEVELS!",200,top-45,24,WHITE);
            else text(c,"Level "+level+"   •   "+shots+(shots==1?" shot":" shots"),200,top-45,21,WHITE);
            if(tall){
                text(c,"Get a boost for the next level",200,y-67,17,GOLD);
                for(int i=0;i<3;i++) offer(c,i);
            }
            button(c,"Next level",winY(20),GOLD);
            button(c,"Home",winY(82),WHITE);
        }
    }
}
