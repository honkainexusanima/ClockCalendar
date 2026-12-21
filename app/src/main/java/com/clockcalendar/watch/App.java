package com.clockcalendar.watch;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;

/** 应用入口：初始化存储、语言、主题字体与通知渠道。 */
public class App extends Application {
    private static App instance;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        Prefs.init(this);
        Lang.init(this);
        Stopwatch.restore();
        Ui.applyMetrics(this);
        Notify.init(this);
        AlarmScheduler.ensureAll(this);
        Task.ensureAll(this);
        if (TimerStore.active()) {
            try {
                android.content.Intent i = new android.content.Intent(this, TimerService.class);
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    startForegroundService(i);
                } else {
                    startService(i);
                }
            } catch (Throwable ignored) {
            }
        }
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override public void onActivityCreated(Activity a, Bundle b) {}
            @Override public void onActivityStarted(Activity a) {}
            @Override public void onActivityResumed(Activity a) {
                FontManager.attach(a);
                ClockWidget.refresh(a);
            }
            @Override public void onActivityPaused(Activity a) {}
            @Override public void onActivityStopped(Activity a) {}
            @Override public void onActivitySaveInstanceState(Activity a, Bundle b) {}
            @Override public void onActivityDestroyed(Activity a) {}
        });
    }

    public static App get() {
        return instance;
    }
}
