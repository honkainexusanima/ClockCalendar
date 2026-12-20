package com.clockcalendar.watch;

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
        Task.ensureAll(c);
        // 恢复未结束的计时器：重新排闹钟并拉起前台服务
        for (TimerStore.T t : TimerStore.list()) {
            if (t.end > 0) AlarmScheduler.scheduleTimer(c, t.id, t.end);
        }
        if (TimerStore.active()) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    c.startForegroundService(new Intent(c, TimerService.class));
                } else {
                    c.startService(new Intent(c, TimerService.class));
                }
            } catch (Throwable ignored) {
            }
        }
        Prefs.setLong("last_boot_sync", System.currentTimeMillis());
    }
}
