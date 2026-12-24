package com.vishwajit.cannonballtowertumble;

import android.os.Bundle;
import android.view.*;
import android.widget.FrameLayout;
import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;

public class MainActivity extends ComponentActivity {
    GameView game;
    private FrameLayout root;
    private android.opengl.GLSurfaceView surface;
    private boolean glFailed;
    boolean useGameRenderer(){return true;}
    boolean useAds(){return true;}
    Ads ads;

    /** Leave the win card, with an interstitial first when one is ready. */
    void afterAd(Runnable next){
        if(ads==null) next.run();
        else ads.between(()->{
            if(game.getVisibility()==View.VISIBLE) next.run();
        });
    }

    /** Ask for a Play review once per install, after a win. Play may choose to show nothing. */
    void askForReview(){
        if(!useAds() || game.prefs.getBoolean("reviewAsked",false)) return;
        game.prefs.edit().putBoolean("reviewAsked",true).apply();
        var manager=com.google.android.play.core.review.ReviewManagerFactory.create(this);
        manager.requestReviewFlow().addOnCompleteListener(this,request->{
            // Drop a late answer: never cover a level in play.
            if(request.isSuccessful() && game.finish>0 && game.isShown())
                manager.launchReviewFlow(this,request.getResult());
        });
    }

    void useGl(boolean enabled){
        if(!enabled || glFailed){
            if(surface!=null){
                game.renderer=null;
                game.glReady=false;
                root.removeView(surface);
                surface=null;
            }
            return;
        }
        if(surface!=null) return;
        android.app.ActivityManager manager=getSystemService(android.app.ActivityManager.class);
        if(manager.getDeviceConfigurationInfo().reqGlEsVersion<0x30000){
            glFailed=true;
            return;
        }
        android.opengl.GLSurfaceView gl=new android.opengl.GLSurfaceView(this);
        gl.setEGLContextClientVersion(3);
        gl.setEGLConfigChooser(8,8,8,8,0,0);
        game.renderer=new GameRenderer(game,
                ()->game.post(()->{
                    if(surface==gl){game.glReady=true;game.invalidate();}
                }),
                ()->game.post(()->{
                    if(surface==gl){glFailed=true;useGl(false);game.invalidate();}
                }));
        gl.setRenderer(game.renderer);
        gl.setRenderMode(android.opengl.GLSurfaceView.RENDERMODE_WHEN_DIRTY);
        surface=gl;
        root.addView(gl,0);
    }

    void requestFrame(){
        if(surface!=null) surface.requestRender();
    }
    @Override protected void onStart(){
        super.onStart();
        if(ads!=null) ads.started();
    }
    @Override protected void onStop(){
        super.onStop();
        if(ads!=null) ads.stopped();
    }
    @Override protected void onResume(){
        super.onResume();
        if(surface!=null) surface.onResume();
        if(ads!=null) ads.place();
    }

    HomeView home;
    private VictoryView victory;

    void showVictory(){
        if(victory!=null || game.getVisibility()!=View.VISIBLE ||
                game.level!=LevelPlan.LAST || game.finish<=0) return;
        victory=new VictoryView(this);
        root.addView(victory);
        game.setVisibility(View.GONE);
        useGl(false);
    }
    private static boolean warmupStarted;
    private Thread warmup;

    private void warmPhysics(){
        if(warmupStarted || isDestroyed() || !home.isShown()) return;
        warmupStarted=true;
        warmup=new Thread(()->{
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
            // Exercise contact generation and the constraint solver in a disposable world.
            // No game state, sounds, or preferences are involved.
            Tower sample=new Tower(1);
            sample.strike(0,.5f,5.4f,false);
            for(int i=0;i<60 && !Thread.currentThread().isInterrupted();i++){
                sample.step(1f/60);
            }
        },"Tower physics warm-up");
        warmup.start();
    }
    private void stopWarmup(){
        if(warmup!=null){
            warmup.interrupt();
            warmup=null;
        }
    }

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        root=new FrameLayout(this);
        game=new GameView(this,this::showHome);
        game.setVisibility(View.GONE);
        home=new HomeView(this,game,level->{
            stopWarmup();
            game.start(level);
            home.setVisibility(View.GONE);
            game.setVisibility(View.VISIBLE);
            if(ads!=null) ads.place();
        });
        root.addView(game);
        root.addView(home);
        setContentView(root);
        if(useAds()) ads=new Ads(this,root);
        home.postOnAnimation(()->home.post(this::warmPhysics));
        getOnBackPressedDispatcher().addCallback(this,new OnBackPressedCallback(true){
            @Override public void handleOnBackPressed(){
                if(victory!=null){finishAndRemoveTask();return;}
                if(game.getVisibility()==View.VISIBLE){
                    if(game.level==LevelPlan.LAST && game.finish>0) showVictory();
                    else if(game.paused || game.finish>0) showHome();
                    else game.pause();
                }else if(!home.closePanel()) finish();
            }
        });
    }
    void showHome(){
        useGl(false);
        game.pause();
        game.setVisibility(View.GONE);
        home.refresh();
        home.setVisibility(View.VISIBLE);
        if(ads!=null) ads.place();
    }
    @Override public void onWindowFocusChanged(boolean focus){
        super.onWindowFocusChanged(focus);
        if(focus) getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }
    @Override protected void onPause(){
        super.onPause();
        if(surface!=null) surface.onPause();
        if(ads!=null) ads.pause();
        if(game.getVisibility()==View.VISIBLE) game.pause();
    }
    @Override protected void onDestroy(){
        stopWarmup();
        game.sound.release();
        if(ads!=null) ads.destroy();
        super.onDestroy();
    }
}
