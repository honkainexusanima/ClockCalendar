package com.clockcalendar.watch;

import android.app.Notification;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import java.util.ArrayList;
import java.util.List;

/** 计时器前台服务：每个计时器一条通知，到点由 AlarmManager 精确触发响铃。 */
public class TimerService extends Service {
    private static final int BASE_ID = 1002;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int foregroundId = -1;
    private final List<Integer> shown = new ArrayList<>();

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            List<TimerStore.T> list = TimerStore.list();
            if (list.isEmpty()) {
                stopSelf();
                return;
            }
            boolean fgAlive = false;
            for (TimerStore.T t : list) if (BASE_ID + t.id == foregroundId) fgAlive = true;
            if (!fgAlive) {
                foregroundId = BASE_ID + list.get(0).id;
                try {
                    startForeground(foregroundId, notification(list.get(0)));
                } catch (Throwable ignored) {
                }
            }
            for (TimerStore.T t : list) {
                int nid = BASE_ID + t.id;
                if (nid == foregroundId) continue;
                try {
                    Notify.manager(TimerService.this).notify(nid, notification(t));
                    if (!shown.contains(nid)) shown.add(nid);
                } catch (Throwable ignored) {
                }
            }
            // 已经结束/被删除的计时器，撤掉通知
            for (int i = shown.size() - 1; i >= 0; i--) {
                int nid = shown.get(i);
                boolean alive = false;
                for (TimerStore.T t : list) if (BASE_ID + t.id == nid) alive = true;
                if (!alive) {
                    try {
                        Notify.manager(TimerService.this).cancel(nid);
                    } catch (Throwable ignored) {
                    }
                    shown.remove(i);
                }
            }
            handler.postDelayed(this, 1000);
        }
    };

    @Override public IBinder onBind(Intent intent) {
        return null;
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        List<TimerStore.T> list = TimerStore.list();
        if (list.isEmpty()) {
            stopSelf();
            return START_NOT_STICKY;
        }
        foregroundId = BASE_ID + list.get(0).id;
        startForeground(foregroundId, notification(list.get(0)));
        handler.removeCallbacks(tick);
        handler.post(tick);
        return START_STICKY;
    }

    private Notification notification(TimerStore.T t) {
        String title = t.label == null || t.label.isEmpty() ? Lang.tr("计时器") : t.label;
        String text = Lang.tr("剩余") + " " + TimeU.clock(t.remaining());
        if (t.paused()) text = Lang.tr("已暂停") + " · " + TimeU.clock(t.remaining());
        Notification.Builder b = Notify.builder(this, Notify.CH_TIMER)
                .setContentTitle(title)
                .setContentText(text)
                .setOngoing(true)
                .setShowWhen(false)
                .setOnlyAlertOnce(true)
                .setPriority(Notification.PRIORITY_LOW);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            b.setSubText(Lang.tr("计时中"));
        }
        if (!t.paused()) {
            b.setWhen(System.currentTimeMillis() + t.remaining());
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
                b.setShowWhen(true);
            }
        }
        return b.build();
    }

    @Override public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        for (int nid : shown) {
            try {
                Notify.manager(this).cancel(nid);
            } catch (Throwable ignored) {
            }
        }
        shown.clear();
        super.onDestroy();
    }
}
