package com.clockcalendar.watch;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.Vibrator;

/** 响铃服务：循环播放闹铃 + 振动 + 全屏响铃页，支持锁屏弹出。 */
public class RingService extends Service {
    public static final String ACTION_START = "com.clockcalendar.ring.START";
    public static final String ACTION_STOP = "com.clockcalendar.ring.STOP";
    public static final String KIND_ALARM = "alarm";
    public static final String KIND_TIMER = "timer";

    private static final int NOTIF_ID = 1001;
    private static MediaPlayer player;
    private static Vibrator vibrator;
    private static PowerManager.WakeLock wakeLock;
    private static boolean ringing;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable timeout = new Runnable() {
        @Override public void run() {
            stopAll();
        }
    };

    public static boolean isRinging() {
        return ringing;
    }

    @Override public IBinder onBind(Intent intent) {
        return null;
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopAll();
            return START_NOT_STICKY;
        }
        String kind = intent == null ? KIND_ALARM : intent.getStringExtra("kind");
        if (kind == null) kind = KIND_ALARM;
        int id = intent == null ? 0 : intent.getIntExtra("id", 0);
        String label = intent == null ? "" : intent.getStringExtra("label");
        boolean sound = intent == null || intent.getBooleanExtra("sound", true);
        boolean vibrate = intent == null || intent.getBooleanExtra("vibrate", true);
        int snooze = intent == null ? 5 : intent.getIntExtra("snooze", 5);
        String soundUri = intent == null ? "" : intent.getStringExtra("soundUri");
        int timeoutMin = intent == null ? 10 : intent.getIntExtra("timeout", 10);
        boolean fade = intent == null || intent.getBooleanExtra("fade", true);

        startForeground(NOTIF_ID, buildNotification(kind, id, label, snooze, timeoutMin));
        acquireWake();
        ringing = true;
        if (sound) play(soundUri, fade);
        if (vibrate) startVibrate();
        openRingActivity(kind, id, label, snooze, timeoutMin);
        handler.removeCallbacks(timeout);
        long limit = timeoutMin <= 0 ? 60L * 60000L : timeoutMin * 60000L;
        handler.postDelayed(timeout, limit);
        return START_STICKY;
    }

    @Override public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        stopAll();
        super.onDestroy();
    }

    private Notification buildNotification(String kind, int id, String label, int snooze, int timeout) {
        Intent ring = new Intent(this, RingActivity.class);
        ring.putExtra("kind", kind);
        ring.putExtra("id", id);
        ring.putExtra("label", label);
        ring.putExtra("snooze", snooze);
        ring.putExtra("timeout", timeout);
        ring.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent full = Notify.activity(this, RingActivity.class, 40000 + (id % 1000), ring,
                PendingIntent.FLAG_UPDATE_CURRENT);

        String title = KIND_TIMER.equals(kind) ? Lang.tr("计时结束") : Lang.tr("闹钟");
        String text = label == null || label.isEmpty()
                ? (KIND_TIMER.equals(kind) ? Lang.tr("计时结束") : TimeU.hm(this, System.currentTimeMillis()))
                : label;
        Notification.Builder b = Notify.builder(this, Notify.CH_ALARM)
                .setContentTitle(title)
                .setContentText(text)
                .setOngoing(true)
                .setAutoCancel(false)
                .setContentIntent(full)
                .setFullScreenIntent(full, true)
                .setPriority(Notification.PRIORITY_MAX)
                .setVisibility(Notification.VISIBILITY_PUBLIC);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            b.setCategory(Notification.CATEGORY_ALARM);
        }
        return b.build();
    }

    private void openRingActivity(String kind, int id, String label, int snooze, int timeout) {
        try {
            Intent i = new Intent(this, RingActivity.class);
            i.putExtra("kind", kind);
            i.putExtra("id", id);
            i.putExtra("label", label);
            i.putExtra("snooze", snooze);
            i.putExtra("timeout", timeout);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                    | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
            startActivity(i);
        } catch (Throwable ignored) {
        }
    }

    private void acquireWake() {
        try {
            if (wakeLock != null && wakeLock.isHeld()) return;
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            if (pm == null) return;
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "clockcalendar:ring");
            wakeLock.acquire(10 * 60 * 1000L);
        } catch (Throwable ignored) {
        }
    }

    private void play(String customUri, final boolean fade) {
        try {
            if (player != null) {
                if (player.isPlaying()) return;
                player.release();
            }
            Uri uri = null;
            if (customUri != null && !customUri.isEmpty()) {
                try {
                    uri = Uri.parse(customUri);
                } catch (Throwable ignored) {
                    uri = null;
                }
            }
            if (uri == null) uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (uri == null) uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
            if (uri == null) uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            if (uri == null) return;
            player = new MediaPlayer();
            player.setAudioStreamType(AudioManager.STREAM_ALARM);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                player.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build());
            }
            player.setDataSource(this, uri);
            player.setLooping(true);
            player.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override public void onPrepared(MediaPlayer mp) {
                    try {
                        if (fade) mp.setVolume(0.12f, 0.12f);
                        mp.start();
                        if (fade) rampVolume(mp, 0.12f);
                    } catch (Throwable ignored) {
                    }
                }
            });
            player.prepareAsync();
        } catch (Throwable ignored) {
        }
    }

    /** 20 秒内把音量从 12% 渐增到 100%。 */
    private void rampVolume(final MediaPlayer mp, final float from) {
        final int steps = 20;
        for (int i = 1; i <= steps; i++) {
            final float v = from + (1f - from) * i / steps;
            handler.postDelayed(new Runnable() {
                @Override public void run() {
                    try {
                        if (player == mp && mp.isPlaying()) mp.setVolume(v, v);
                    } catch (Throwable ignored) {
                    }
                }
            }, i * 1000L);
        }
    }

    @SuppressWarnings("deprecation")
    private void startVibrate() {
        try {
            if (vibrator == null) vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vibrator == null || !vibrator.hasVibrator()) return;
            long[] pattern = {0, 700, 500, 700, 500};
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(android.os.VibrationEffect.createWaveform(pattern, 0));
            } else {
                vibrator.vibrate(pattern, 0);
            }
        } catch (Throwable ignored) {
        }
    }

    private void stopAll() {
        ringing = false;
        handler.removeCallbacksAndMessages(null);
        try {
            if (player != null) {
                if (player.isPlaying()) player.stop();
                player.release();
            }
        } catch (Throwable ignored) {
        }
        player = null;
        try {
            if (vibrator != null) vibrator.cancel();
        } catch (Throwable ignored) {
        }
        try {
            if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        } catch (Throwable ignored) {
        }
        wakeLock = null;
        stopForeground(true);
        stopSelf();
    }
}
