package com.vishwajit.cannonballtowertumble;

import android.app.Activity;
import android.os.Bundle;
import com.google.firebase.FirebaseApp;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.google.firebase.analytics.FirebaseAnalytics.*;
import com.google.firebase.remoteconfig.*;
import java.util.Map;

/**
 * Firebase Analytics and Remote Config. Crashlytics starts itself.
 * A build without app/google-services.json has no Firebase: nothing is logged and every setting keeps its default.
 */
final class Cloud {
    private static FirebaseAnalytics analytics;
    private static FirebaseRemoteConfig config;

    /** Values fetched last time apply at once; updated runs when newer ones arrive. */
    static void start(Activity activity,Runnable updated){
        if(FirebaseApp.getApps(activity).isEmpty()) return;
        analytics=FirebaseAnalytics.getInstance(activity);
        config=FirebaseRemoteConfig.getInstance();
        if(BuildConfig.DEBUG) config.setConfigSettingsAsync(
                new FirebaseRemoteConfigSettings.Builder().setMinimumFetchIntervalInSeconds(0).build());
        config.fetchAndActivate().addOnCompleteListener(activity,task->{
            if(task.isSuccessful()) updated.run();
            else android.util.Log.w("Cloud","Remote Config: "+task.getException());
        });
    }
    /**
     * Consent is settled, so Analytics may start. The manifest denies every consent type by default.
     * Where consent law applies, only the player's answer in Google's form (UMP) can lift that.
     * US states only give a right to opt out of ad uses, so players there are counted but nothing more.
     */
    static void consentSettled(boolean formRequired,boolean canOptOut){
        if(analytics==null) return;
        ConsentStatus ads=canOptOut?ConsentStatus.DENIED:ConsentStatus.GRANTED;
        if(!formRequired) analytics.setConsent(Map.of(
                ConsentType.ANALYTICS_STORAGE,ConsentStatus.GRANTED,
                ConsentType.AD_STORAGE,ads,
                ConsentType.AD_USER_DATA,ads,
                ConsentType.AD_PERSONALIZATION,ads));
        analytics.setAnalyticsCollectionEnabled(true);
    }
    static void levelStart(int level){
        if(analytics==null) return;
        Bundle data=new Bundle();
        data.putLong(Param.LEVEL,level);
        analytics.logEvent(Event.LEVEL_START,data);
    }
    static void levelEnd(int level,boolean won,int shots){
        if(analytics==null) return;
        Bundle data=new Bundle();
        data.putLong(Param.LEVEL,level);
        data.putLong(Param.SUCCESS,won?1:0);
        data.putLong("shots",shots);
        analytics.logEvent(Event.LEVEL_END,data);
    }

    static boolean on(String key){return parse(raw(key),true);}
    static long number(String key,long fallback,long min){return parse(raw(key),fallback,min);}
    private static String raw(String key){
        if(config==null) return null;
        FirebaseRemoteConfigValue value=config.getValue(key);
        return value.getSource()==FirebaseRemoteConfig.VALUE_SOURCE_REMOTE?value.asString():null;
    }
    /** A typo in the console must not switch ads off or flood players with them. */
    static boolean parse(String raw,boolean fallback){
        if(raw==null) return fallback;
        raw=raw.trim();
        return raw.equalsIgnoreCase("true") || !raw.equalsIgnoreCase("false") && fallback;
    }
    static long parse(String raw,long fallback,long min){
        try{return raw==null?fallback:Math.max(min,Long.parseLong(raw.trim()));}
        catch(NumberFormatException e){return fallback;}
    }
}
