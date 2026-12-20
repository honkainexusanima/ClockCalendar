package com.clockcalendar.watch;

import android.app.Notification;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

/** 计时器前台服务：通知栏显示剩余时间，到点由 AlarmManager 精确触发响铃。 */
public class TimerService extends Service {
    private static final int NOTIF_ID = 1002;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            long rem = TimerStore.remaining();
            if (!TimerStore.running()) {
                stopSelf();
                return;
            }
            update(rem);
            handler.postDelayed(this, 1000);
        }
    };

    @Override public IBinder onBind(Intent intent) {
        return null;
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        long rem = TimerStore.remaining();
        if (rem <= 0) {
            stopSelf();
            return START_NOT_STICKY;
        }
        startForeground(NOTIF_ID, notification(rem));
        handler.removeCallbacks(tick);
        handler.post(tick);
        return START_STICKY;
    }

    private void update(long rem) {
        try {
            Notify.manager(this).notify(NOTIF_ID, notification(rem));
        } catch (Throwable ignored) {
        }
    }

    private Notification notification(long rem) {
        String title = TimerStore.label().isEmpty() ? Lang.tr("计时器") : TimerStore.label();
        Notification.Builder b = Notify.builder(this, Notify.CH_TIMER)
                .setContentTitle(title)
                .setContentText(Lang.tr("剩余") + " " + TimeU.clock(rem))
                .setOngoing(true)
                .setShowWhen(false)
                .setOnlyAlertOnce(true)
                .setPriority(Notification.PRIORITY_LOW);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            b.setSubText(Lang.tr("计时中"));
        }
        b.setWhen(System.currentTimeMillis() + rem);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
            b.setShowWhen(true);
        }
        return b.build();
    }

    @Override public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
