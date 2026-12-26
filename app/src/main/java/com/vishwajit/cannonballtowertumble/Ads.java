package com.vishwajit.cannonballtowertumble;

import android.os.SystemClock;
import android.view.*;
import android.widget.FrameLayout;
import com.google.android.gms.ads.*;
import com.google.android.gms.ads.appopen.AppOpenAd;
import com.google.android.gms.ads.interstitial.*;
import com.google.android.gms.ads.rewarded.*;
import com.google.android.ump.*;

/**
 * AdMob behind Google's consent form (UMP). Nothing is requested until consent allows it.
 * Banner: on the menus, the pause card and the win card. Never in play, where the whole screen is
 * for aiming and the boosters sit at the bottom, so a banner would collect accidental taps.
 * Interstitial: leaving the win card, from level 3, after every second win and at least a minute after any full-screen ad.
 * Rewarded: only when the player picks a button that says "Watch ad".
 * App open: on coming back to the game after a break. Never while a level is in play.
 * Remote Config can switch each format off and change the limits; the defaults are the values here.
 */
final class Ads {
    private final MainActivity activity;
    private final ConsentInformation consent;
    private static long winsPerAd(){return Cloud.number("interstitial_every_n_levels",2,1);}
    private static long firstLevel(){return Cloud.number("interstitial_first_level",3,1);}
    private static long gapMs(){return Cloud.number("interstitial_min_gap_sec",60,30)*1000;}
    private static long awayMs(){return Cloud.number("app_open_away_sec",30,10)*1000;}
    private static final long APP_OPEN_LIFE_MS=4*60*60_000;
    private boolean initialising,initialised,showing,loading,rewardedLoading,appOpenLoading;
    private RewardedAd rewarded;
    private AppOpenAd appOpen;
    private final FrameLayout root;
    private AdView banner;
    private boolean bannerLoaded;
    private long appOpenAt,leftAt,lastClosed;
    int wins; // Since the last interstitial.
    private InterstitialAd interstitial;

    Ads(MainActivity activity,FrameLayout root){
        this.activity=activity;
        this.root=root;
        consent=UserMessagingPlatform.getConsentInformation(activity);
        consent.requestConsentInfoUpdate(activity,new ConsentRequestParameters.Builder().build(),
                ()->UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity,error->refresh()),
                error->{
                    android.util.Log.w("Ads","Consent: "+error.getErrorCode()+" "+error.getMessage());
                    refresh();
                });
        Cloud.start(activity,()->{place();loadAll();});
        refresh(); // Consent from an earlier session may already allow ads.
    }
    boolean privacyOptionsRequired(){
        return consent.getPrivacyOptionsRequirementStatus()==ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED;
    }
    void showPrivacyOptions(){
        UserMessagingPlatform.showPrivacyOptionsForm(activity,error->refresh());
    }
    private void refresh(){
        if(!consent.canRequestAds()) return;
        Cloud.consentSettled(consent.getConsentStatus()!=ConsentInformation.ConsentStatus.NOT_REQUIRED,
                consent.getPrivacyOptionsRequirementStatus()!=
                        ConsentInformation.PrivacyOptionsRequirementStatus.NOT_REQUIRED);
        if(initialising) return;
        initialising=true;
        MobileAds.setRequestConfiguration(new RequestConfiguration.Builder()
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_PG).build());
        // The SDK asks for a background thread.
        new Thread(()->MobileAds.initialize(activity,status->activity.runOnUiThread(()->{
            if(activity.isDestroyed()) return;
            initialised=true;
            loadAll();
        })),"Ads init").start();
    }

    private void loadBanner(){
        if(!initialised || banner!=null || !Cloud.on("banner_menu_enabled") || activity.isDestroyed()) return;
        var metrics=activity.getResources().getDisplayMetrics();
        // Deprecated, but still the standard-height anchored banner; its replacement is much taller.
        @SuppressWarnings("deprecation")
        AdSize size=AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(activity,
                Math.round(metrics.widthPixels/metrics.density));
        banner=new AdView(activity);
        banner.setAdSize(size);
        banner.setAdUnitId(BuildConfig.ADMOB_BANNER_ID);
        // INVISIBLE rather than GONE: the view still gets a size, which the first load needs.
        banner.setVisibility(View.INVISIBLE);
        root.addView(banner,new FrameLayout.LayoutParams(-1,size.getHeightInPixels(activity),Gravity.BOTTOM));
        banner.setAdListener(new AdListener(){
            @Override public void onAdLoaded(){
                bannerLoaded=true;
                place();
            }
            @Override public void onAdFailedToLoad(LoadAdError error){
                android.util.Log.w("Ads","Banner: "+error.getMessage());
            }
        });
        banner.loadAd(new AdRequest.Builder().build());
    }
    /** Match the banner to the current screen. The home screen gives up that strip so nothing is covered. */
    void place(){
        if(!bannerLoaded) return;
        boolean allowed=Cloud.on("banner_menu_enabled");
        boolean visible=allowed && (activity.home.getVisibility()==View.VISIBLE || activity.game.cardShown());
        banner.setVisibility(visible?View.VISIBLE:View.INVISIBLE);
        if(visible) banner.resume();
        else banner.pause();
        var lp=(FrameLayout.LayoutParams)activity.home.getLayoutParams();
        int margin=allowed?banner.getLayoutParams().height:0;
        if(lp.bottomMargin!=margin){
            lp.bottomMargin=margin;
            activity.home.setLayoutParams(lp);
        }
    }
    void pause(){if(banner!=null) banner.pause();}
    void destroy(){if(banner!=null) banner.destroy();}

    /** Fetch whatever is missing. Cheap to call often; it also recovers from loads that failed offline. */
    private void loadAll(){
        loadBanner();
        loadInterstitial();
        loadRewarded();
        loadAppOpen();
    }
    private void loadInterstitial(){
        if(!initialised || !Cloud.on("interstitial_enabled") || loading || interstitial!=null || activity.isDestroyed()) return;
        loading=true;
        InterstitialAd.load(activity,BuildConfig.ADMOB_INTERSTITIAL_ID,new AdRequest.Builder().build(),
                new InterstitialAdLoadCallback(){
            @Override public void onAdLoaded(InterstitialAd ad){
                interstitial=ad;
                loading=false;
            }
            @Override public void onAdFailedToLoad(LoadAdError error){
                loading=false;
                android.util.Log.w("Ads","Interstitial: "+error.getMessage());
            }
        });
    }
    /** Run next, after an interstitial if one is due and ready. */
    void between(Runnable next){
        if(showing) return; // A second tap while the ad opens must not run next twice.
        InterstitialAd ad=interstitial;
        if(ad==null || !Cloud.on("interstitial_enabled") || wins<winsPerAd() || activity.game.level<firstLevel() ||
                lastClosed>0 && SystemClock.elapsedRealtime()-lastClosed<gapMs()){
            loadAll();
            next.run();
            return;
        }
        interstitial=null;
        showing=true;
        wins=0;
        ad.setFullScreenContentCallback(whenClosed(next));
        ad.show(activity);
    }
    private FullScreenContentCallback whenClosed(Runnable next){
        return new FullScreenContentCallback(){
            @Override public void onAdDismissedFullScreenContent(){done();}
            @Override public void onAdFailedToShowFullScreenContent(AdError error){done();}
            private void done(){
                showing=false;
                lastClosed=SystemClock.elapsedRealtime();
                leftAt=0; // The ad's own trip away is not a break.
                if(activity.isDestroyed()) return;
                loadAll();
                next.run();
            }
        };
    }

    private void loadRewarded(){
        if(!initialised || !Cloud.on("rewarded_enabled") || rewardedLoading || rewarded!=null || activity.isDestroyed()) return;
        rewardedLoading=true;
        RewardedAd.load(activity,BuildConfig.ADMOB_REWARDED_ID,new AdRequest.Builder().build(),new RewardedAdLoadCallback(){
            @Override public void onAdLoaded(RewardedAd ad){
                rewarded=ad;
                rewardedLoading=false;
                activity.game.invalidate(); // Offers appear only once an ad is ready.
            }
            @Override public void onAdFailedToLoad(LoadAdError error){
                rewardedLoading=false;
                android.util.Log.w("Ads","Rewarded: "+error.getMessage());
            }
        });
    }
    boolean rewardedReady(){return rewarded!=null && !showing && Cloud.on("rewarded_enabled");}
    /** Run done when the ad closes, with true only if the player watched enough to earn the reward. */
    void reward(java.util.function.Consumer<Boolean> done){
        if(!rewardedReady()) return;
        RewardedAd ad=rewarded;
        rewarded=null;
        showing=true;
        boolean[] earned={false};
        ad.setFullScreenContentCallback(whenClosed(()->done.accept(earned[0])));
        ad.show(activity,item->earned[0]=true);
    }

    private void loadAppOpen(){
        boolean fresh=appOpen!=null && SystemClock.elapsedRealtime()-appOpenAt<APP_OPEN_LIFE_MS;
        if(BuildConfig.ADMOB_APP_OPEN_ID.isEmpty() || !Cloud.on("app_open_enabled")) return; // No unit set for this release.
        if(!initialised || appOpenLoading || fresh || activity.isDestroyed()) return;
        appOpenLoading=true;
        AppOpenAd.load(activity,BuildConfig.ADMOB_APP_OPEN_ID,new AdRequest.Builder().build(),new AppOpenAd.AppOpenAdLoadCallback(){
            @Override public void onAdLoaded(AppOpenAd ad){
                appOpen=ad;
                appOpenAt=SystemClock.elapsedRealtime();
                appOpenLoading=false;
            }
            @Override public void onAdFailedToLoad(LoadAdError error){
                appOpenLoading=false;
                android.util.Log.w("Ads","App open: "+error.getMessage());
            }
        });
    }
    void stopped(){if(!showing) leftAt=SystemClock.elapsedRealtime();}
    /** Back on screen. The game is paused by now, so an ad here interrupts nothing. */
    void started(){
        long now=SystemClock.elapsedRealtime();
        boolean back=leftAt>0 && now-leftAt>=awayMs();
        leftAt=0;
        if(!back || showing || !Cloud.on("app_open_enabled")) return;
        if(appOpen==null || now-appOpenAt>=APP_OPEN_LIFE_MS){loadAll();return;}
        AppOpenAd ad=appOpen;
        appOpen=null;
        showing=true;
        ad.setFullScreenContentCallback(whenClosed(()->{}));
        ad.show(activity);
    }
}
