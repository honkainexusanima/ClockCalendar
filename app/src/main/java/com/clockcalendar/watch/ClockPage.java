package com.clockcalendar.watch;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/** 时钟页：模拟表盘、数字时间、农历节日、下一个闹钟、世界时钟。 */
public class ClockPage extends MainActivity.Page {
    private ClockView clock;
    private TextView digital;
    private TextView ampm;
    private TextView dateText;
    private TextView lunarText;
    private TextView alarmText;
    private LinearLayout worldList;
    private TextView worldEmpty;
    private long lastAlarmRefresh;

    public ClockPage(MainActivity h) {
        super(h);
    }

    @Override View build() {
        ScrollView scroll = new ScrollView(host);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);

        LinearLayout root = Ui.col(host);
        int p = Ui.dp(host, 9);
        root.setPadding(p, Ui.dp(host, 6), p, Ui.dp(host, 8));
        scroll.addView(root, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        clock = new ClockView(host);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(host, 148));
        cp.gravity = Gravity.CENTER_HORIZONTAL;
        root.addView(clock, cp);

        digital = Ui.bold(host, "00:00", 33, Ui.TEXT);
        digital.setGravity(Gravity.CENTER);
        digital.setIncludeFontPadding(false);
        root.addView(digital, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        ampm = Ui.text(host, "", 10, Ui.SUB);
        ampm.setGravity(Gravity.CENTER);
        root.addView(ampm);

        dateText = Ui.text(host, "", 11, Ui.SUB);
        dateText.setGravity(Gravity.CENTER);
        root.addView(dateText);

        lunarText = Ui.text(host, "", 10, Ui.SUB);
        lunarText.setGravity(Gravity.CENTER);
        root.addView(lunarText);

        LinearLayout alarmCard = Ui.card(host, 9);
        alarmCard.setOrientation(LinearLayout.HORIZONTAL);
        alarmCard.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams acp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        acp.topMargin = Ui.dp(host, 10);
        root.addView(alarmCard, acp);

        alarmCard.addView(new Ic(host, Ic.BELL, Ui.dp(host, 16), Ui.GOLD),
                new LinearLayout.LayoutParams(Ui.dp(host, 16), Ui.dp(host, 16)));
        alarmText = Ui.text(host, "", 10, Ui.SUB);
        alarmText.setPadding(Ui.dp(host, 7), 0, 0, 0);
        alarmText.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        alarmCard.addView(alarmText);
        alarmCard.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                host.switchTo(2);
            }
        });

        LinearLayout worldCard = Ui.card(host, 9);
        LinearLayout.LayoutParams wcp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        wcp.topMargin = Ui.dp(host, 8);
        root.addView(worldCard, wcp);

        LinearLayout head = Ui.row(host);
        TextView title = Ui.bold(host, "世界时钟", 11, Ui.TEXT);
        title.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        head.addView(title);
        LinearLayout more = Ui.row(host);
        more.addView(new Ic(host, Ic.PLUS, Ui.dp(host, 13), Ui.ACCENT));
        more.addView(Ui.text(host, "添加", 10, Ui.ACCENT));
        more.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                host.startActivity(new Intent(host, WorldClockActivity.class));
            }
        });
        head.addView(more);
        worldCard.addView(head);

        worldList = Ui.col(host);
        worldCard.addView(worldList);
        worldEmpty = Ui.text(host, "暂无城市", 10, Ui.SUB);
        worldEmpty.setPadding(0, Ui.dp(host, 4), 0, 0);
        worldCard.addView(worldEmpty);

        return scroll;
    }

    @Override void onShow() {
        Ui.applyTheme(host);
        refreshWorld();
        refreshAlarm();
        tick();
    }

    private void refreshWorld() {
        if (worldList == null) return;
        List<WorldClock.Entry> list = WorldClock.list();
        worldList.removeAllViews();
        worldEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        int max = Math.min(list.size(), 4);
        for (int i = 0; i < max; i++) {
            final WorldClock.Entry e = list.get(i);
            LinearLayout row = Ui.row(host);
            int tp = Ui.dp(host, 4);
            row.setPadding(0, tp, 0, tp);
            TextView name = Ui.text(host, Lang.tr(e.label), 10, Ui.TEXT);
            name.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            row.addView(name);
            String tag = e.dayTag();
            TextView time = Ui.text(host, e.timeText() + (tag.isEmpty() ? "" : " " + tag),
                    11, Ui.SUB);
            row.addView(time);
            worldList.addView(row);
        }
    }

    private void refreshAlarm() {
        long next = AlarmScheduler.nextTrigger();
        if (alarmText == null) return;
        if (next <= 0) {
            alarmText.setText("没有闹钟");
        } else {
            String when = TimeU.dayLabel(host, next) + " " + TimeU.hm(host, next);
            alarmText.setText(Lang.tr("下一个闹钟") + " " + when);
        }
        lastAlarmRefresh = System.currentTimeMillis();
    }

    @Override void tick() {
        long now = System.currentTimeMillis();
        if (clock != null) clock.tick();
        if (digital != null) {
            int h = TimeU.hour(now), m = TimeU.minute(now);
            digital.setText(TimeU.hm(host, h, m));
            if (TimeU.is24()) {
                ampm.setText("");
            } else {
                ampm.setText(h < 12 ? Lang.tr("上午") : Lang.tr("下午"));
            }
        }
        if (dateText != null) {
            dateText.setText(TimeU.dateWeekFull(host, now));
        }
        if (lunarText != null) {
            Lunar.Date ld = Lunar.solar2lunar(TimeU.year(now), TimeU.month1(now), TimeU.day(now));
            String hol = Holidays.offDay(now);
            String work = Holidays.workDay(now);
            StringBuilder sb = new StringBuilder();
            sb.append("农历").append(Lunar.label(ld)).append(" · ").append(Lunar.ganzhi(ld.year));
            if (!hol.isEmpty()) sb.append(" · ").append(Lang.tr(hol));
            if (!work.isEmpty()) sb.append(" · ").append(Lang.tr(work)).append(Lang.tr("调休"));
            lunarText.setText(sb.toString());
        }
        if (worldList != null && worldList.getChildCount() > 0
                && now - lastWorldUpdate > 20000) {
            lastWorldUpdate = now;
            refreshWorldTimes();
        }
        if (now - lastAlarmRefresh > 30000) refreshAlarm();
    }

    private long lastWorldUpdate;

    private void refreshWorldTimes() {
        List<WorldClock.Entry> list = WorldClock.list();
        if (list.size() < worldList.getChildCount()) {
            refreshWorld();
            return;
        }
        for (int i = 0; i < worldList.getChildCount() && i < list.size(); i++) {
            LinearLayout row = (LinearLayout) worldList.getChildAt(i);
            if (row.getChildCount() < 2) continue;
            WorldClock.Entry e = list.get(i);
            String tag = e.dayTag();
            ((TextView) row.getChildAt(1)).setText(e.timeText() + (tag.isEmpty() ? "" : " " + tag));
        }
    }
}
