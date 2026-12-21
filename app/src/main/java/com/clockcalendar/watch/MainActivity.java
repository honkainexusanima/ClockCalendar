package com.clockcalendar.watch;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** 主界面：时钟 / 日历 / 闹钟 / 计时 四个页签，可左右滑动切换。 */
public class MainActivity extends BaseActivity {
    private FrameLayout content;
    private LinearLayout nav;
    private final List<Page> pages = new ArrayList<>();
    private final List<LinearLayout> navItems = new ArrayList<>();
    private int index;
    private String builtSig = "";

    private float downX;
    private float downY;
    private long downAt;

    /** 每个页签的实现。 */
    public abstract static class Page {
        protected final MainActivity host;
        protected View view;

        Page(MainActivity h) {
            host = h;
        }

        final View view() {
            if (view == null) view = build();
            return view;
        }

        abstract View build();

        void onShow() {}

        void tick() {}
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.applyMetrics(this);

        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.BG);
        setContentView(root);

        content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        View topLine = new View(this);
        topLine.setBackgroundColor(Ui.LINE);
        root.addView(topLine, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.5f))));

        nav = Ui.row(this);
        nav.setBackground(Ui.isLight() ? Ui.round(0xFFF7FAFD, 0, this) : Ui.round(0xFF0D141C, 0, this));
        root.addView(nav, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(56)));

        pages.add(new ClockPage(this));
        pages.add(new CalendarPage(this));
        pages.add(new AlarmPage(this));
        pages.add(new TimerPage(this));

        String[] labels = {Lang.tr("时钟"), Lang.tr("日历"), Lang.tr("闹钟"), Lang.tr("计时")};
        int[] icons = {Ic.CLOCK, Ic.CALENDAR, Ic.BELL, Ic.TIMER};
        for (int i = 0; i < pages.size(); i++) {
            content.addView(pages.get(i).view(), new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            final int pos = i;
            LinearLayout item = Ui.col(this);
            item.setGravity(Gravity.CENTER);
            item.setPadding(0, dp(3), 0, dp(2));
            Ic ic = new Ic(this, icons[i], dp(20), Ui.SUB);
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(dp(20), dp(20));
            ip.gravity = Gravity.CENTER_HORIZONTAL;
            item.addView(ic, ip);
            TextView label = Ui.text(this, labels[i], 9, Ui.SUB);
            label.setGravity(Gravity.CENTER);
            item.addView(label);
            item.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    switchTo(pos);
                }
            });
            nav.addView(item, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.MATCH_PARENT, 1));
            navItems.add(item);
        }

        // 第五个入口：设置
        {
            LinearLayout item = Ui.col(this);
            item.setGravity(Gravity.CENTER);
            item.setPadding(0, dp(3), 0, dp(2));
            Ic ic = new Ic(this, Ic.GEAR, dp(20), Ui.SUB);
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(dp(20), dp(20));
            ip.gravity = Gravity.CENTER_HORIZONTAL;
            item.addView(ic, ip);
            TextView label = Ui.text(this, Lang.tr("设置"), 9, Ui.SUB);
            label.setGravity(Gravity.CENTER);
            item.addView(label);
            item.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    startActivity(new Intent(MainActivity.this, SettingsActivity.class));
                }
            });
            nav.addView(item, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.MATCH_PARENT, 1));
        }

        builtSig = uiSignature();
        int start = getIntent().getIntExtra("page", 0);
        switchTo(Math.max(0, Math.min(pages.size() - 1, start)));
        int calMode = getIntent().getIntExtra("calendar_mode", -1);
        if (calMode >= 0 && pages.size() > 1 && pages.get(1) instanceof CalendarPage) {
            ((CalendarPage) pages.get(1)).showMode(calMode);
            switchTo(1);
        }

        if (android.os.Build.VERSION.SDK_INT >= 33 && !notificationsOk()) {
            ask(new String[]{"android.permission.POST_NOTIFICATIONS"}, 11);
        }
        maybeAskExactAlarm();
    }

    /** 12/13 需要用户允许精确定时，否则闹钟可能延后。 */
    private void maybeAskExactAlarm() {
        if (android.os.Build.VERSION.SDK_INT < 31) return;
        if (AlarmScheduler.canExact(this)) return;
        if (Prefs.getBool("asked_exact", false)) return;
        Prefs.setBool("asked_exact", true);
        Lang.builder(this).setTitle(Lang.tr("精确闹钟"))
                .setMessage(Lang.tr("为了闹钟和日程准时提醒，需要允许「闹钟和提醒」权限。"))
                .setPositiveButton(Lang.tr("去设置"), new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        try {
                            android.content.Intent i = new android.content.Intent(
                                    android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                            i.setData(android.net.Uri.parse("package:" + getPackageName()));
                            startActivity(i);
                        } catch (Throwable ignored) {
                        }
                    }
                })
                .setNegativeButton(Lang.tr("以后"), null)
                .show();
    }

    /** 跳到日历页并切到指定视图（0 月 / 1 周 / 2 日 / 3 年 / 4 议程 / 5 待办）。 */
    public void openCalendar(int mode) {
        switchTo(1);
        try {
            if (pages.size() > 1 && pages.get(1) instanceof CalendarPage) {
                ((CalendarPage) pages.get(1)).showMode(mode);
            }
        } catch (Throwable ignored) {
        }
    }

    public void switchTo(int i) {
        if (i < 0 || i >= pages.size()) return;
        index = i;
        for (int k = 0; k < pages.size(); k++) {
            pages.get(k).view().setVisibility(k == i ? View.VISIBLE : View.GONE);
            LinearLayout item = navItems.get(k);
            Ic ic = (Ic) item.getChildAt(0);
            TextView label = (TextView) item.getChildAt(1);
            boolean sel = k == i;
            ic.setColor(sel ? Ui.ACCENT : Ui.SUB);
            label.setTextColor(sel ? Ui.ACCENT : Ui.SUB);
            item.setBackground(sel ? Ui.round(Ui.ACCENT_SOFT, 13, this) : null);
            LinearLayout.LayoutParams il = (LinearLayout.LayoutParams) item.getLayoutParams();
            il.topMargin = dp(sel ? 5 : 5);
            il.bottomMargin = dp(5);
            item.setLayoutParams(il);
        }
        pages.get(i).onShow();
    }

    /** 语言/字体/主题/时间格式等发生变化时，重建整个界面。 */
    private String uiSignature() {
        return Lang.code() + "|" + Prefs.get("theme", "dark") + "|" + Prefs.get("font_scale", "")
                + "|" + Prefs.get("font_family", "system") + "|" + Prefs.get("font_path", "")
                + "|" + Prefs.getBool("time24", true) + "|" + Prefs.getInt("week_start", 0)
                + "|" + Prefs.getBool("show_seconds", true)
                + "|" + Prefs.get("clock_style", "dial")
                + "|" + Prefs.get("night_mode", "off") + "|" + Ui.nightActive();
    }

    @Override protected void onResume() {
        super.onResume();
        Ui.resetMetrics();
        Ui.applyMetrics(this);
        if (!uiSignature().equals(builtSig)) {
            recreate();
            return;
        }
        if (!pages.isEmpty()) pages.get(index).onShow();
        Ui.MAIN.removeCallbacks(ticker);
        Ui.MAIN.post(ticker);
    }

    @Override protected void onPause() {
        super.onPause();
        Ui.MAIN.removeCallbacks(ticker);
    }

    private int sigTicks;

    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (!pages.isEmpty()) pages.get(index).tick();
            // 每 30 秒检查一次：夜间模式定时切换、语言/主题变化时自动重建界面
            if (++sigTicks % 30 == 0 && !uiSignature().equals(builtSig)) {
                recreate();
                return;
            }
            Ui.MAIN.postDelayed(this, 1000);
        }
    };

    @Override public boolean dispatchTouchEvent(MotionEvent ev) {
        if (ev.getAction() == MotionEvent.ACTION_DOWN) {
            downX = ev.getX();
            downY = ev.getY();
            downAt = System.currentTimeMillis();
        } else if (ev.getAction() == MotionEvent.ACTION_UP) {
            float dx = ev.getX() - downX;
            float dy = ev.getY() - downY;
            if (System.currentTimeMillis() - downAt < 600
                    && Math.abs(dx) > dp(46) && Math.abs(dy) < dp(38)) {
                switchTo(index + (dx < 0 ? 1 : -1));
                return true;
            }
        }
        return super.dispatchTouchEvent(ev);
    }

    /** 供页面回到前台时刷新。 */
    public void refreshAll() {
        for (Page p : pages) {
            if (p.view.getParent() != null) p.onShow();
        }
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent != null && intent.hasExtra("restart_language")) {
            Ui.resetMetrics();
            Ui.applyMetrics(this);
            recreate();
            return;
        }
        if (intent != null && intent.hasExtra("page")) {
            switchTo(intent.getIntExtra("page", 0));
        }
    }
}
