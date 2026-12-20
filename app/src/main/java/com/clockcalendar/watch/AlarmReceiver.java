package com.clockcalendar.watch;

import android.app.Notification;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** 闹钟 / 日程 / 计时器 的统一触发入口。 */
public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent == null ? "" : intent.getAction();
        int id = intent == null ? 0 : intent.getIntExtra("id", 0);

        if (AlarmScheduler.ACTION_ALARM.equals(action) || AlarmScheduler.ACTION_SNOOZE.equals(action)) {
            Alarm a = Alarm.byId(id);
            if (a == null) return;
            // 重复闹钟立刻排下一次，避免响铃页面没打开时漏掉后续闹钟。
            if (a.mask != 0) AlarmScheduler.reschedule(context, a);
            startRing(context, RingService.KIND_ALARM, a.id, a.label, a.sound, a.vibrate, a.snooze,
                    a.soundUri, a.timeout, a.fade);
            return;
        }

        if (AlarmScheduler.ACTION_TIMER.equals(action)) {
            TimerStore.T t = TimerStore.byId(id);
            String label = t == null ? "" : t.label;
            TimerStore.finish(id);
            startRing(context, RingService.KIND_TIMER, 0, label, true, true, 0,
                    Prefs.get("timer_sound", ""), Prefs.getInt("timer_timeout", 5), true);
            return;
        }

        if (AlarmScheduler.ACTION_TASK.equals(action)) {
            Task task = Task.byId(id);
            if (task == null || task.done) return;
            showTask(context, task);
            return;
        }

        if (AlarmScheduler.ACTION_EVENT.equals(action)) {
            Event e = Event.byId(id);
            if (e == null) return;
            showEvent(context, e);
            EventScheduler.afterFire(context, e);
        }
    }

    private static void startRing(Context c, String kind, int id, String label,
                                  boolean sound, boolean vibrate, int snooze,
                                  String soundUri, int timeout, boolean fade) {
        Intent i = new Intent(c, RingService.class);
        i.setAction(RingService.ACTION_START);
        i.putExtra("kind", kind);
        i.putExtra("id", id);
        i.putExtra("label", label == null ? "" : label);
        i.putExtra("sound", sound);
        i.putExtra("vibrate", vibrate);
        i.putExtra("snooze", snooze);
        i.putExtra("soundUri", soundUri == null ? "" : soundUri);
        i.putExtra("timeout", timeout);
        i.putExtra("fade", fade);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                c.startForegroundService(i);
            } else {
                c.startService(i);
            }
        } catch (Throwable t) {
            try {
                c.startService(i);
            } catch (Throwable ignored) {
            }
        }
    }

    /** 待办提醒：普通通知（带声音），点开进入待办详情。 */
    private static void showTask(Context c, Task task) {
        String title = task.title == null || task.title.isEmpty() ? Lang.tr("待办提醒") : task.title;
        String text = TimeU.dayLabel(c, task.due) + " " + TimeU.hm(c, task.due);
        Intent open = new Intent(c, TaskEditActivity.class);
        open.putExtra("id", task.id);
        PendingIntent pi = Notify.activity(c, TaskEditActivity.class, 40000 + (task.id % 9000), open,
                PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b = Notify.builder(c, Notify.CH_REMIND)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setWhen(System.currentTimeMillis())
                .setShowWhen(true)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .setPriority(Notification.PRIORITY_HIGH)
                .setDefaults(Notification.DEFAULT_ALL);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            b.setCategory(Notification.CATEGORY_REMINDER);
        }
        Notify.post(c, 40000 + (task.id % 9000), b.build());
    }

    /** 日程提醒：普通通知（带声音），点开进入日程详情。 */
    private static void showEvent(Context c, Event e) {
        String title = e.title == null || e.title.isEmpty() ? Lang.tr("日程提醒") : e.title;
        String text = TimeU.hm(c, e.start) + " · " + TimeU.dateWeek(c, e.start);
        Intent open = new Intent(c, EventEditActivity.class);
        open.putExtra("id", e.id);
        PendingIntent pi = Notify.activity(c, EventEditActivity.class, 30000 + (e.id % 10000), open,
                PendingIntent.FLAG_UPDATE_CURRENT);

        Notification.Builder b = Notify.builder(c, Notify.CH_REMIND)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setWhen(System.currentTimeMillis())
                .setShowWhen(true)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .setPriority(Notification.PRIORITY_HIGH)
                .setDefaults(Notification.DEFAULT_ALL);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            b.setCategory(Notification.CATEGORY_REMINDER);
        }
        Notify.post(c, 20000 + (e.id % 10000), b.build());
    }
}
