package com.clockcalendar.watch;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 全屏响铃页：锁屏也能弹出，可停止或稍后再响。 */
public class RingActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView clock;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (clock != null) clock.setText(TimeU.hm(RingActivity.this, System.currentTimeMillis()));
            handler.postDelayed(this, 1000);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
                | WindowManager.LayoutParams.FLAG_FULLSCREEN);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        }
        try {
            KeyguardManager km = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
            if (km != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                km.requestDismissKeyguard(this, null);
            }
        } catch (Throwable ignored) {
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            w.setStatusBarColor(0xFF000000);
            w.setNavigationBarColor(0xFF000000);
        }
        build();
        handler.post(tick);
    }

    private void build() {
        String kind = getIntent().getStringExtra("kind");
        final int id = getIntent().getIntExtra("id", 0);
        final String label = getIntent().getStringExtra("label");
        final int snooze = getIntent().getIntExtra("snooze", 5);
        final int timeout = getIntent().getIntExtra("timeout", 10);
        final boolean timer = RingService.KIND_TIMER.equals(kind);
        final Alarm alarm = timer ? null : Alarm.byId(id);

        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(isLightBg() ? 0xFF0B1220 : 0xFF05080C);
        setContentView(root);

        LinearLayout info = Ui.col(this);
        info.setGravity(Gravity.CENTER);
        info.setPadding(Ui.dp(this, 12), Ui.dp(this, 26), Ui.dp(this, 12), 0);
        info.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        TextView tag = Ui.text(this, timer ? Lang.tr("计时结束") : Lang.tr("闹钟"), 12, 0xFF9FB3C8);
        info.addView(tag);

        clock = Ui.bold(this, TimeU.hm(this, System.currentTimeMillis()), 46, Color.WHITE);
        clock.setGravity(Gravity.CENTER);
        info.addView(clock);

        String dl = label == null ? "" : label.trim();
        if (dl.isEmpty() && alarm != null) dl = TimeU.daysLabel(alarm.mask);
        if (!dl.isEmpty()) {
            TextView l = Ui.text(this, dl, 13, 0xFFB9C8D8);
            l.setGravity(Gravity.CENTER);
            info.addView(l);
        }

        if (alarm != null) {
            TextView when = Ui.text(this, TimeU.hm(this, alarm.hour, alarm.minute)
                    + " · " + TimeU.daysLabel(alarm.mask), 11, 0xFF6F8398);
            when.setGravity(Gravity.CENTER);
            info.addView(when);
            if (!alarm.soundName.isEmpty()) {
                TextView rn = Ui.text(this, alarm.soundName, 9, 0xFF54697C);
                rn.setGravity(Gravity.CENTER);
                info.addView(rn);
            }
        }
        TextView auto = Ui.text(this, timeout <= 0 ? Lang.tr("会一直响，需要手动停止")
                : Lang.f("%d 分钟后自动停止", timeout), 9, 0xFF54697C);
        auto.setGravity(Gravity.CENTER);
        auto.setPadding(0, Ui.dp(this, 10), 0, 0);
        info.addView(auto);
        root.addView(info);

        LinearLayout btns = Ui.row(this);
        btns.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 16));
        btns.setGravity(Gravity.CENTER);

        if (!timer) {
            TextView later = actionButton(Lang.f("稍后 %d 分钟", snooze), 0xFF243244, Color.WHITE);
            later.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (alarm != null) AlarmScheduler.snooze(RingActivity.this, alarm, snooze);
                    close();
                }
            });
            btns.addView(later, weightParams(1));
        }

        TextView stop = actionButton(Lang.tr("停止"), 0xFFE0533F, Color.WHITE);
        stop.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (alarm != null) {
                    if (alarm.mask == 0) {
                        alarm.enabled = false;
                        alarm.save();
                    } else {
                        AlarmScheduler.reschedule(RingActivity.this, alarm);
                    }
                    AlarmScheduler.cancelSnooze(RingActivity.this, alarm);
                }
                close();
            }
        });
        btns.addView(stop, weightParams(1));
        root.addView(btns);
    }

    private boolean isLightBg() {
        return false;
    }

    private LinearLayout.LayoutParams weightParams(int weight) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, weight);
        int m = Ui.dp(this, 4);
        p.setMargins(m, 0, m, 0);
        return p;
    }

    private TextView actionButton(String text, int bg, int fg) {
        TextView t = Ui.bold(this, text, 14, fg);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        t.setBackground(Ui.round(bg, 14, this));
        return t;
    }

    private void close() {
        try {
            stopService(new Intent(this, RingService.class));
        } catch (Throwable ignored) {
        }
        finish();
    }

    @Override public void onBackPressed() {
        close();
    }

    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
