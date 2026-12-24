package com.vishwajit.cannonballtowertumble;

import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;

/** Fit all of the illustrated screen, including the exit control, inside the safe area. */
final class VictoryView extends FrameLayout {
    private final ImageView scene;
    private final Button exit;
    private final Rect safe=new Rect();
    private final Bitmap art;
    VictoryView(MainActivity activity){
        super(activity);
        setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xff018bfa,0xff114786,0xff007788}));
        art=BitmapFactory.decodeResource(getResources(),R.drawable.victory);
        scene=new ImageView(activity);
        scene.setImageBitmap(art);
        scene.setScaleType(ImageView.ScaleType.FIT_XY);
        scene.setContentDescription("You beat the game! 1000 of 1000 levels cleared. Level 1001 is outside. The graphics are incredible.");
        addView(scene);
        exit=new Button(activity);
        exit.setContentDescription("Go outside. Exit game");
        exit.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x65ffffff),null,
                new android.graphics.drawable.ColorDrawable(Color.WHITE)));
        exit.setStateListAnimator(null);
        exit.setOnClickListener(v->activity.finishAndRemoveTask());
        addView(exit);
        setOnApplyWindowInsetsListener((v,insets)->{
            DisplayCutout cut=insets.getDisplayCutout();
            if(cut==null) safe.setEmpty();
            else safe.set(cut.getSafeInsetLeft(),cut.getSafeInsetTop(),cut.getSafeInsetRight(),cut.getSafeInsetBottom());
            requestLayout();
            return insets;
        });
    }
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
        int w=r-l-safe.left-safe.right,h=b-t-safe.top-safe.bottom;
        float ratio=art.getWidth()/(float)art.getHeight();
        // Use the peripheral foliage as bleed on tall displays. Keep the
        // headline, plaque and entire button inside the cutout-safe area.
        int width=Math.min(Math.round(w*1.06f),Math.round(h*ratio*1.13f));
        int height=Math.min(h,Math.round(width/ratio*1.24f));
        int x=safe.left+(w-width)/2,y=safe.top+(h-height)/2;
        scene.layout(x,y,x+width,y+height);
        exit.layout(x+Math.round(width*.14f),y+Math.round(height*.825f),
                x+Math.round(width*.86f),y+Math.round(height*.97f));
    }
}
