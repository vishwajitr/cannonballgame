package com.vishwajit.cannonballtowertumble;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import java.util.function.IntConsumer;

/** Main menu. The artwork is static, with separate accessible controls. */
final class HomeView extends FrameLayout {
    private final GameView game;
    private final IntConsumer launch;
    private final Bitmap art;
    private final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF bounds=new RectF();
    private final MenuButton play,levels,settings;
    private View panel;

    HomeView(Context context, GameView game, IntConsumer launch){
        super(context);
        this.game=game;
        this.launch=launch;
        art=BitmapFactory.decodeResource(getResources(),R.drawable.home);
        setWillNotDraw(false);
        play=new MenuButton(context,game.font,0);
        levels=new MenuButton(context,game.font,1);
        settings=new MenuButton(context,game.font,2);
        addView(play);
        addView(levels);
        addView(settings);
        play.setOnClickListener(v->launch.accept(current()));
        levels.setOnClickListener(v->open(true));
        settings.setOnClickListener(v->open(false));
        refresh();
    }
    private int current(){return LevelPlan.clamp(game.prefs.getInt("level",1));}
    void refresh(){
        closePanel();
        play.level=current();
        play.setContentDescription("Play level "+play.level);
        play.invalidate();
    }
    @Override protected void onDraw(Canvas c){
        float width=getWidth(),height=getHeight();
        c.drawBitmap(game.sea,null,new Rect(0,0,getWidth(),getHeight()),paint);
        if(panel!=null) return;
        float w=Math.min(width,height*.56f);
        bounds.set((width-w)/2,0,(width+w)/2,height);
        c.drawBitmap(art,null,bounds,paint);
        // Publisher credit in the clear sky just under the logo.
        c.save();
        c.translate(width/2,height*.192f);
        c.scale(w/400f,w/400f);
        game.title(c,getResources().getString(R.string.brand_credit),0,0,21,Color.WHITE);
        c.restore();
    }
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
        int w=r-l,h=b-t;
        float scale=Math.min(w/400f,h/820f);
        place(play,w,h,.699f,312*scale,Math.min(102*scale,h*.115f));
        place(levels,w,h,.814f,282*scale,Math.min(79*scale,h*.089f));
        place(settings,w,h,.913f,282*scale,Math.min(79*scale,h*.089f));
        if(panel!=null) panel.layout(0,0,w,h);
    }
    private void place(View v,int w,int h,float center,float width,float height){
        int x=Math.round((w-width)/2),y=Math.round(h*center-height/2);
        v.layout(x,y,x+Math.round(width),y+Math.round(height));
    }
    boolean closePanel(){
        if(panel==null) return false;
        removeView(panel);
        panel=null;
        for(View v:new View[]{play,levels,settings}) v.setVisibility(VISIBLE);
        return true;
    }
    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private void style(TextView v,boolean gold,int radius){
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                gold?new int[]{0xffffed62,0xffffc410,0xffffa10a}
                        :new int[]{0xff219aff,0xff0863e4,0xff003eb2});
        bg.setCornerRadius(dp(radius));
        bg.setStroke(dp(2),gold?0xffffee85:Color.WHITE);
        v.setBackgroundTintList(null);
        v.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x66ffffff),bg,null));
        v.setTextColor(gold?GameView.NAVY:Color.WHITE);
        v.setShadowLayer(1,0,gold?0:dp(2),gold?0:0xff013378);
    }
    private TextView label(boolean button){
        TextView v=button?new Button(getContext()):new TextView(getContext());
        v.setTypeface(game.font);
        v.setGravity(Gravity.CENTER);
        v.setTextColor(Color.WHITE);
        v.setTextSize(button?22:38);
        v.setAllCaps(false);
        if(button){
            style(v,false,32);
            v.setMinWidth(0);
            v.setPadding(0,0,0,0);
        }
        return v;
    }
    private void open(boolean grid){
        for(View v:new View[]{play,levels,settings}) v.setVisibility(INVISIBLE);
        LinearLayout column=new LinearLayout(getContext());
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER_HORIZONTAL);
        column.setBackgroundColor(0x73032762);
        column.setPadding(dp(24),dp(48),dp(24),dp(32));
        TextView title=label(false);
        title.setShadowLayer(2,0,dp(3),GameView.NAVY);
        title.setText(grid?"LEVELS":"SETTINGS");
        column.addView(title,-1,dp(76));
        if(grid){
            int unlocked=current();
            GridView list=new GridView(getContext());
            list.setNumColumns(4);
            list.setHorizontalSpacing(dp(6));
            list.setVerticalSpacing(dp(5));
            list.setAdapter(new BaseAdapter(){
                public int getCount(){return LevelPlan.stageEnd(unlocked);}
                @Override public boolean areAllItemsEnabled(){return unlocked==LevelPlan.LAST;} // Cells past the unlocked one stay disabled.
                @Override public boolean isEnabled(int i){return LevelPlan.canPlay(unlocked,i+1);}
                public Object getItem(int i){return i+1;}
                public long getItemId(int i){return i+1;}
                public View getView(int i,View reusable,ViewGroup parent){
                    TextView cell=reusable==null?label(true):(TextView)reusable;
                    cell.setLayoutParams(new AbsListView.LayoutParams(-1,dp(62)));
                    boolean hard=(i+1)%5==0;
                    cell.setText((hard?"★ ":"")+(i+1));
                    boolean locked=!isEnabled(i);
                    cell.setContentDescription((locked?"Level "+(i+1)+", locked":"Play level "+(i+1))+(hard?", hard":""));
                    cell.setEnabled(!locked);
                    cell.setCompoundDrawablesWithIntrinsicBounds(0,locked?R.drawable.level_lock:0,0,0);
                    cell.setTextSize(locked?16:21);
                    cell.setPadding(0,locked?dp(9):0,0,locked?dp(6):0);
                    if(locked){
                        GradientDrawable disabled=new GradientDrawable();
                        disabled.setColor(0xe3355176);
                        disabled.setCornerRadius(dp(17));
                        disabled.setStroke(dp(1),0x8895bbd8);
                        cell.setBackground(disabled);
                        cell.setTextColor(0xffd4e8fb);
                        cell.setShadowLayer(0,0,0,0);
                        cell.setOnClickListener(null);
                        return cell;
                    }
                    boolean latest=i+1==unlocked;
                    style(cell,latest,17);
                    cell.setOnClickListener(v->launch.accept(i+1));
                    return cell;
                }
            });
            list.setSelection(Math.max(0,unlocked-9));
            column.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        }else{
            column.addView(new Space(getContext()),new LinearLayout.LayoutParams(-1,0,1));
            for(String name:new String[]{"Sound","Vibration"}){
                boolean audio=name.equals("Sound");
                TextView toggle=label(true);
                toggle.setText(name+((audio?!game.muted:game.vibration)?"  ·  On":"  ·  Off"));
                toggle.setOnClickListener(v->{
                    if(audio) game.muted=!game.muted;
                    else game.vibration=!game.vibration;
                    game.prefs.edit().putBoolean("muted",game.muted)
                            .putBoolean("vibration",game.vibration).apply();
                    toggle.setText(name+((audio?!game.muted:game.vibration)?"  ·  On":"  ·  Off"));
                });
                column.addView(toggle,-1,dp(58));
                column.addView(new Space(getContext()),-1,dp(14));
            }
            Ads ads=((MainActivity)getContext()).ads;
            if(ads!=null && ads.privacyOptionsRequired()){
                TextView privacy=label(true);
                privacy.setText("Ad privacy");
                privacy.setOnClickListener(v->ads.showPrivacyOptions());
                column.addView(privacy,-1,dp(58));
            }
            column.addView(new Space(getContext()),new LinearLayout.LayoutParams(-1,0,1));
        }
        if(!grid){
            TextView about=label(false);
            about.setTextSize(18);
            about.setText(getResources().getString(R.string.brand)+"  ·  v"+BuildConfig.VERSION_NAME);
            column.addView(about,-1,dp(32));
        }
        TextView back=label(true);
        back.setText("Back");
        style(back,true,32);
        column.addView(new Space(getContext()),-1,dp(12));
        back.setOnClickListener(v->closePanel());
        column.addView(back,-1,dp(62));
        panel=column;
        addView(panel,-1,-1);
    }

    private static final class MenuButton extends View {
        final int kind;
        int level;
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path triangle=new Path();
        final LinearGradient fill;
        @Override public CharSequence getAccessibilityClassName(){return Button.class.getName();}
        final String[] names={"PLAY","LEVELS","SETTINGS"};
        MenuButton(Context context,Typeface font,int kind){
            super(context);
            this.kind=kind;
            setFocusable(true);
            boolean gold=kind==0;
            float h=gold?86:66;
            fill=new LinearGradient(0,3,0,h-3,gold?
                    new int[]{0xfffff688,0xffffde00,0xffffc100,0xffffa300}:
                    new int[]{0xff56d7ff,0xff0088ff,0xff0259df,0xff0035aa},
                    new float[]{0,.16f,.72f,1},Shader.TileMode.CLAMP);
            setContentDescription(names[kind]);
            p.setTypeface(font);
            p.setTextAlign(Paint.Align.CENTER);
            triangle.moveTo(56,24);triangle.lineTo(56,60);triangle.quadTo(56,68,64,64);
            triangle.lineTo(97,46);triangle.quadTo(103,42,97,38);
            triangle.lineTo(64,20);triangle.quadTo(56,16,56,24);
        }
        private void capsule(Canvas c,float width,float height,float top,int color){
            p.setColor(color);
            c.drawRoundRect(0,top,width,top+height,height/2,height/2,p);
        }
        private void word(Canvas c,String s,float x,float y,float size,int color){
            p.setColor(color);p.setTextSize(size);
            c.drawText(s,x,y-(p.ascent()+p.descent())/2,p);
        }
        @Override protected void onDraw(Canvas c){
            boolean gold=kind==0;
            float w=gold?312:282,h=gold?86:66;
            c.save();
            c.scale(getWidth()/w,getHeight()/(h+14));
            capsule(c,w,h,14,0xff00245b);
            if(isPressed()) c.translate(0,5);
            capsule(c,w,h,8,gold?0xffcf5300:0xff003095);
            capsule(c,w,h,0,gold?0xfffff884:Color.WHITE);
            p.setShader(fill);
            c.drawRoundRect(3,3,w-3,h-3,h/2,h/2,p);
            p.setShader(null);
            p.setColor(0xbfffffff);
            c.drawRoundRect(h/2,4,w-h/2,6,1,1,p);
            if(gold){
                p.setColor(0xff04245d);
                c.drawPath(triangle,p);
                word(c,"PLAY",187,31,49,0xff05245d);
                word(c,"LEVEL "+level,187,66,25,0xff05245d);
            }else{
                word(c,names[kind],165,36,kind==1?38:34,0xff003285);
                word(c,names[kind],165,33,kind==1?38:34,Color.WHITE);
                p.setColor(Color.WHITE);
                if(kind==1){
                    for(int x=49;x<=68;x+=19) for(int y=16;y<=35;y+=19)
                        c.drawRoundRect(x,y,x+15,y+15,3,3,p);
                }else{
                    for(int i=0;i<4;i++){
                        c.drawRoundRect(52,14,62,52,2,2,p);
                        c.rotate(45,57,33);
                    }
                    c.drawCircle(57,33,15,p);
                    p.setColor(0xff0169e9);c.drawCircle(57,33,7,p);
                }
            }
            c.restore();
        }
    }
}
