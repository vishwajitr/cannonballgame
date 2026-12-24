package com.vishwajit.cannonballtowertumble;

import android.content.*;
import android.os.*;
import android.util.Log;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.Locale;

/** Isolated APK. Only the benchmark build includes this launcher. */
public final class BatteryTrial extends MainActivity {
    private static final String TAG="TowerTrial";
    private static final int[][] TARGETS={{-2,1},{2,3},{-2,4},{1,1},{-3,1},{3,1}};
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Result[] results={new Result(),new Result()};
    private BatteryManager battery;
    private TextView label;
    private PrintWriter csv;
    private int phase,second,seconds;
    private long start,deadline;
    private boolean running,smoke;

    private static String fmt(String s,Object... args){return String.format(Locale.US,s,args);}

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        home.setVisibility(View.GONE);
        game.muted=true;
        game.vibration=false;
        game.prefs.edit().putBoolean("intro.GLASS",true).apply();
        battery=getSystemService(BatteryManager.class);
        smoke=getIntent().getBooleanExtra("smoke",false);
        seconds=smoke?13:300;
        label=new TextView(this);
        label.setGravity(Gravity.CENTER);
        label.setTextColor(0xffffffff);
        label.setBackgroundColor(0xce10295a);
        label.setTextSize(16);
        label.setPadding(18,12,18,12);
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-1,-2,Gravity.TOP);
        lp.topMargin=getResources().getDisplayMetrics().heightPixels/5;
        addContentView(label,lp);
        WindowManager.LayoutParams params=getWindow().getAttributes();
        params.screenBrightness=.4f;
        getWindow().setAttributes(params);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        running=true;
        handler.post(()->{
            try{
                csv=new PrintWriter(openFileOutput("trial.csv",MODE_PRIVATE));
                csv.println("renderer,elapsed_ms,charge_uAh,current_uA,capacity_pct,temp_deciC,frames,shots");
                prepare();
            }catch(IOException e){stop("Could not save samples.");}
        });
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event){
        return running || super.dispatchTouchEvent(event);
    }
    @Override protected void onPause(){
        if(running) stop("Interrupted. Reopen to restart the test.");
        super.onPause();
    }
    private String name(){return phase==0?"Canvas":"OpenGL ES";}
    @Override boolean useGameRenderer(){return phase==1;}
    @Override boolean useAds(){return false;} // Ads would skew the readings.
    private void reset(){
        game.random.setSeed(71);
        game.start(7);
        game.setVisibility(View.VISIBLE);
    }
    private void prepare(){
        label.setText("Preparing "+name());

        reset();
        deadline=SystemClock.elapsedRealtime()+15000;
        handler.postDelayed(this::warm,500);
    }
    private void warm(){
        if(!game.hasWindowFocus() || game.unit==0 || phase==1 && !game.glReady){
            if(SystemClock.elapsedRealtime()>=deadline){stop("Could not start "+name());return;}
            handler.postDelayed(this::warm,150);
            return;
        }
        fire(0);
        handler.postDelayed(()->{
            reset();
            second=0;
            start=SystemClock.elapsedRealtime();
            sample();
        },3000);
    }
    private void fire(int index){
        int[] target=TARGETS[index];
        float x=game.getWidth()/2f+target[0]*game.scene.scale*game.unit;
        float y=(game.scene.base-(target[1]-.5f)*game.scene.scale)*game.unit;
        long now=SystemClock.uptimeMillis();
        for(int action=0;action<=1;action++){
            MotionEvent e=MotionEvent.obtain(now,now,action,x,y,0);
            game.onTouchEvent(e);
            e.recycle();
        }
    }
    private int property(int id){return battery.getIntProperty(id);}
    private void sample(){
        if(!running) return;
        if(!game.hasWindowFocus() || game.paused || (phase==1 && !game.glReady)){
            stop("Test interrupted. Reopen to restart.");return;
        }
        Intent info=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if(info==null || (!smoke && (info.getIntExtra(BatteryManager.EXTRA_PLUGGED,-1)!=0 ||
                info.getIntExtra(BatteryManager.EXTRA_STATUS,-1)==BatteryManager.BATTERY_STATUS_CHARGING))){
            stop("Unplug the phone and reopen to start.");return;
        }
        int charge=property(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER);
        int current=property(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
        int percent=property(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        int temp=info.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Integer.MIN_VALUE);
        long ms=SystemClock.elapsedRealtime()-start;
        long frames=phase==0?game.drawnFrames:game.renderer.renderedFrames;
        Result r=results[phase];
        if(second==0){
            r.charge=charge;r.startFrames=frames;r.temp=temp;r.percent=percent;
        }else if(current!=Integer.MIN_VALUE){
            r.current+=current;
            r.readings++;
        }
        if(charge>0 && charge!=r.lastCharge) r.changes++;
        r.lastCharge=charge;
        csv.println(fmt("%s,%d,%d,%d,%d,%d,%d,%d",name(),ms,charge,current,percent,temp,frames-r.startFrames,r.shots));
        if(second%10==0){
            csv.flush();
            Log.i(TAG,fmt("%s %ds charge=%d current=%d temperature=%d shots=%d",name(),second,charge,current,temp,r.shots));
        }
        if(second==seconds){
            r.finish(ms,frames,temp);
            Log.i(TAG,name()+" "+r.summary());
            if(phase==0){phase=1;prepare();return;}
            stop(report());return;
        }
        int slot=second%30;
        if(slot==0 && second!=0) reset();
        if(slot%5==1){
            int before=game.shots;
            fire(slot/5);
            if(game.shots!=before+1){stop("Shot sequence interrupted.");return;}
            r.shots++;
        }
        label.setText(fmt("%s   •   %d/2   •   %d:%02d remaining",name(),phase+1,(seconds-second)/60,(seconds-second)%60));
        second++;
        handler.postDelayed(this::sample,Math.max(0,start+second*1000L-SystemClock.elapsedRealtime()));
    }
    private static final class Result {
        int charge,lastCharge,temp,percent,changes,readings,shots;
        long current,startFrames;
        double rate,fps,mean;
        String heat;
        void finish(long ms,long frames,int endTemp){
            fps=(frames-startFrames)*1000d/ms;
            rate=charge>lastCharge && lastCharge>0 && changes>=3?(charge-lastCharge)*3600d/ms:Double.NaN;
            mean=readings>0?-current/(1000d*readings):Double.NaN;
            heat=temp==Integer.MIN_VALUE || endTemp==Integer.MIN_VALUE?"Temperature unavailable":
                    fmt("%.1f → %.1f °C",temp*.1,endTemp*.1);
        }
        String summary(){
            String usage=mean>0?fmt("%.0f mA average",mean):"Current unavailable";
            return fmt("%s\n%.1f draws/s • %d shots\n%s",usage,fps,shots,heat);
        }
    }
    private String report(){
        Result a=results[0],b=results[1];
        String delta="No usable discharge current.";
        if(a.mean>0 && b.mean>0){
            delta=fmt("OpenGL ES difference\n%+.0f mA",b.mean-a.mean);
            int capacity=getIntent().getIntExtra("capacity",0);
            if(capacity>0) delta+=fmt("\nAbout %+.1f percentage points/hour\nBased on %d mAh",
                    100*(b.mean-a.mean)/capacity,capacity);
        }
        if(smoke) delta="Smoke test only. Disregard battery data.";
        return "Canvas\n"+a.summary()+"\n\nOpenGL ES\n"+b.summary()+"\n\n"+delta;
    }
    private void stop(String text){
        running=false;
        handler.removeCallbacksAndMessages(null);
        if(csv!=null) csv.close();
        game.pause();
        game.setVisibility(View.GONE);
        useGl(false);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        WindowManager.LayoutParams params=getWindow().getAttributes();
        params.screenBrightness=WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
        getWindow().setAttributes(params);
        label.setLayoutParams(new FrameLayout.LayoutParams(-1,-1));
        label.setText(text+"\n\nTap to close");
        label.setOnClickListener(v->finish());
        Log.i(TAG,text);
        try(PrintWriter out=new PrintWriter(openFileOutput("result.txt",MODE_PRIVATE))){out.println(text);}
        catch(IOException e){Log.w(TAG,"Unable to save result",e);}
    }
}
