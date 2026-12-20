package com.clockcalendar.watch;

import android.app.AlarmManager;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** 开机 / 改时间 / 升级后重建全部提醒。 */
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent intent) {
        Prefs.init(c);
        Lang.init(c);
        Notify.init(c);
        AlarmScheduler.ensureAll(c);
        EventScheduler.ensureAll(c);
        if (TimerStore.running()) {
            AlarmScheduler.scheduleTimer(c, TimerStore.endAt());
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    c.startForegroundService(new Intent(c, TimerService.class));
                } else {
                    c.startService(new Intent(c, TimerService.class));
                }
            } catch (Throwable ignored) {
            }
        }
        // 记录最近一次对齐时间，便于排查“闹钟不准”
        Prefs.setLong("last_boot_sync", System.currentTimeMillis());
    }
}
