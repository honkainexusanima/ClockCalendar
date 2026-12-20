package com.clockcalendar.watch;

import android.app.Activity;
import android.content.Intent;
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

/** 夜间大字时钟：纯黑底、常亮、点击退出，适合床头使用。 */
public class NightActivity extends Activity {
    private TextView time;
    private TextView sec;
    private TextView date;
    private TextView lunar;
    private TextView alarm;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            render();
            handler.postDelayed(this, 1000);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_FULLSCREEN);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            w.setStatusBarColor(0xFF000000);
            w.setNavigationBarColor(0xFF000000);
        }
        build();
        handler.post(tick);
    }

    private void build() {
        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(0xFF000000);
        root.setGravity(Gravity.CENTER);
        root.setPadding(Ui.dp(this, 10), Ui.dp(this, 20), Ui.dp(this, 10), Ui.dp(this, 20));
        setContentView(root);

        time = Ui.number(this, "00:00", 64, 0xFFB9CBE0);
        time.setGravity(Gravity.CENTER);
        root.addView(time);

        LinearLayout under = Ui.row(this);
        under.setGravity(Gravity.CENTER);
        under.setPadding(0, Ui.dp(this, 2), 0, 0);
        sec = Ui.number(this, ":00", 16, 0xFF5C7285);
        under.addView(sec);
        root.addView(under);

        date = Ui.text(this, "", 12, 0xFF6E8497);
        date.setGravity(Gravity.CENTER);
        date.setPadding(0, Ui.dp(this, 8), 0, 0);
        root.addView(date);

        lunar = Ui.text(this, "", 10, 0xFF51697C);
        lunar.setGravity(Gravity.CENTER);
        lunar.setPadding(0, Ui.dp(this, 3), 0, 0);
        root.addView(lunar);

        alarm = Ui.text(this, "", 9.5f, 0xFF42596B);
        alarm.setGravity(Gravity.CENTER);
        alarm.setPadding(0, Ui.dp(this, 12), 0, 0);
        root.addView(alarm);

        root.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                finish();
            }
        });
    }

    private void render() {
        long now = System.currentTimeMillis();
        time.setText(TimeU.hm(this, now));
        sec.setText(String.format(java.util.Locale.US, ":%02d",
                TimeU.newCal().get(java.util.Calendar.SECOND)));
        date.setText(TimeU.dateWeekFull(this, now));
        Lunar.Date ld = Lunar.solar2lunar(TimeU.year(now), TimeU.month1(now), TimeU.day(now));
        lunar.setText(Lunar.label(ld) + " · " + Lunar.ganzhi(ld.year));
        long next = AlarmScheduler.nextTrigger();
        if (next <= 0) {
            alarm.setText(Lang.tr("没有闹钟"));
        } else {
            alarm.setText(Lang.tr("下一个闹钟") + " " + TimeU.dayLabel(this, next) + " "
                    + TimeU.hm(this, next));
        }
    }

    @Override protected void onResume() {
        super.onResume();
        handler.removeCallbacks(tick);
        handler.post(tick);
    }

    @Override protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }
}
