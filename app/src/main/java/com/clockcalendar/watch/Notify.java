package com.clockcalendar.watch;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** 通知渠道与通用通知构造。 */
public final class Notify {
    public static final String CH_ALARM = "alarm";
    public static final String CH_REMIND = "reminder";
    public static final String CH_TIMER = "timer";
    public static final String CH_OTHER = "other";

    private Notify() {}

    public static void init(Context c) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotificationChannel alarm = new NotificationChannel(CH_ALARM, Lang.tr("闹钟"), NotificationManager.IMPORTANCE_HIGH);
        alarm.setDescription(Lang.tr("闹钟响铃提醒"));
        alarm.enableVibration(false);
        alarm.setSound(null, null);
        alarm.setShowBadge(false);
        nm.createNotificationChannel(alarm);

        NotificationChannel remind = new NotificationChannel(CH_REMIND, Lang.tr("日程提醒"), NotificationManager.IMPORTANCE_HIGH);
        remind.setDescription(Lang.tr("日历日程与提醒"));
        remind.enableVibration(true);
        nm.createNotificationChannel(remind);

        NotificationChannel timer = new NotificationChannel(CH_TIMER, Lang.tr("计时器"), NotificationManager.IMPORTANCE_LOW);
        timer.setShowBadge(false);
        nm.createNotificationChannel(timer);

        NotificationChannel other = new NotificationChannel(CH_OTHER, Lang.tr("其他"), NotificationManager.IMPORTANCE_LOW);
        other.setShowBadge(false);
        nm.createNotificationChannel(other);
    }

    public static NotificationManager manager(Context c) {
        return (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
    }

    public static boolean enabled(Context c) {
        NotificationManager nm = manager(c);
        if (nm == null) return false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && !nm.areNotificationsEnabled()) return false;
        return true;
    }

    @SuppressWarnings("deprecation")
    public static Notification.Builder builder(Context c, String channel) {
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            b = new Notification.Builder(c, channel);
        } else {
            b = new Notification.Builder(c);
        }
        b.setSmallIcon(R.drawable.ic_stat_clock);
        b.setColor(Ui.ACCENT);
        return b;
    }

    public static PendingIntent activity(Context c, Class<?> cls, int code, Intent i, int flags) {
        i.setClass(c, cls);
        int f = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) f |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getActivity(c, code, i, f);
    }

    public static void post(Context c, int id, Notification n) {
        NotificationManager nm = manager(c);
        if (nm != null) {
            try {
                nm.notify(id, n);
            } catch (Throwable ignored) {
            }
        }
    }

    public static void cancel(Context c, int id) {
        NotificationManager nm = manager(c);
        if (nm != null) nm.cancel(id);
    }
}
