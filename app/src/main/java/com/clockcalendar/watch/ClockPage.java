package com.clockcalendar.watch;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/** 时钟页：表盘/数字两种样式、农历节假日、下一个闹钟、今日日程、世界时钟。 */
public class ClockPage extends MainActivity.Page {
    private ClockView clock;
    private LinearLayout dialBox;
    private LinearLayout digitalBox;
    private TextView digital;
    private TextView ampm;
    private TextView dateText;
    private TextView lunarText;
    private TextView holidayText;
    private TextView alarmValue;
    private TextView eventValue;
    private TextView taskValue;
    private TextView weekValue;
    private LinearLayout worldList;
    private TextView worldEmpty;
    private long lastAlarmRefresh;
    private long lastWorldUpdate;
    private long lastEventsRefresh;

    public ClockPage(MainActivity h) {
        super(h);
    }

    @Override View build() {
        ScrollView scroll = new ScrollView(host);
        scroll.setVerticalScrollBarEnabled(false);

        LinearLayout root = Ui.page(host);
        scroll.addView(root, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        root.addView(Ui.header(host, Lang.tr("时钟"), "", 
                Ui.iconAction(host, Ic.MOON, Ui.ACCENT, new Runnable() {
                    @Override public void run() {
                        host.startActivity(new Intent(host, NightActivity.class));
                    }
                }),
                Ui.iconAction(host, Ic.BELL, Ui.GOLD, new Runnable() {
                    @Override public void run() {
                        host.switchTo(2);
                    }
                })));

        // 表盘卡片
        LinearLayout card = Ui.card(host, 10);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.topMargin = Ui.dp(host, 2);
        root.addView(card, clp);

        dialBox = Ui.col(host);
        dialBox.setGravity(Gravity.CENTER_HORIZONTAL);
        clock = new ClockView(host);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(host, 150));
        dialBox.addView(clock, cp);
        card.addView(dialBox);

        digitalBox = Ui.col(host);
        digitalBox.setGravity(Gravity.CENTER_HORIZONTAL);
        digitalBox.setPadding(0, Ui.dp(host, 4), 0, Ui.dp(host, 2));
        digital = Ui.number(host, "00:00", 46, Ui.TEXT);
        digital.setGravity(Gravity.CENTER);
        digitalBox.addView(digital);
        ampm = Ui.text(host, "", 10, Ui.SUB);
        ampm.setGravity(Gravity.CENTER);
        digitalBox.addView(ampm);
        card.addView(digitalBox);

        dateText = Ui.text(host, "", 11, Ui.SUB);
        dateText.setGravity(Gravity.CENTER);
        dateText.setPadding(0, Ui.dp(host, 4), 0, 0);
        card.addView(dateText);

        lunarText = Ui.text(host, "", 9.5f, Ui.SUB);
        lunarText.setGravity(Gravity.CENTER);
        lunarText.setPadding(0, Ui.dp(host, 2), 0, 0);
        card.addView(lunarText);

        holidayText = Ui.text(host, "", 9, Ui.RED);
        holidayText.setGravity(Gravity.CENTER);
        holidayText.setPadding(0, Ui.dp(host, 3), 0, 0);
        holidayText.setVisibility(View.GONE);
        card.addView(holidayText);

        // 表盘卡片长按进入夜间模式
        card.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                host.startActivity(new Intent(host, NightActivity.class));
                return true;
            }
        });

        // 四个信息方块（2×2）
        LinearLayout tilesCol = Ui.col(host);
        LinearLayout.LayoutParams tclp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tclp.topMargin = Ui.dp(host, 8);
        root.addView(tilesCol, tclp);

        LinearLayout tileRow1 = Ui.row(host);
        tilesCol.addView(tileRow1);
        LinearLayout alarmTile = Ui.tile(host, Lang.tr("下一个闹钟"), "", Ui.GOLD);
        alarmValue = (TextView) alarmTile.getChildAt(1);
        LinearLayout.LayoutParams atlp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        atlp.rightMargin = Ui.dp(host, 3);
        alarmTile.setLayoutParams(atlp);
        alarmTile.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                host.switchTo(2);
            }
        });
        tileRow1.addView(alarmTile);

        LinearLayout eventTile = Ui.tile(host, Lang.tr("今日日程"), "", Ui.ACCENT);
        eventValue = (TextView) eventTile.getChildAt(1);
        LinearLayout.LayoutParams etlp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        etlp.leftMargin = Ui.dp(host, 3);
        eventTile.setLayoutParams(etlp);
        eventTile.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                host.openCalendar(0);
            }
        });
        tileRow1.addView(eventTile);

        LinearLayout tileRow2 = Ui.row(host);
        LinearLayout.LayoutParams tr2 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tr2.topMargin = Ui.dp(host, 6);
        tilesCol.addView(tileRow2, tr2);

        LinearLayout taskTile = Ui.tile(host, Lang.tr("待办"), "", Ui.GREEN);
        taskValue = (TextView) taskTile.getChildAt(1);
        LinearLayout.LayoutParams ttlp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        ttlp.rightMargin = Ui.dp(host, 3);
        taskTile.setLayoutParams(ttlp);
        taskTile.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                host.openCalendar(5);
            }
        });
        tileRow2.addView(taskTile);

        LinearLayout weekTile = Ui.tile(host, Lang.tr("本周日程"), "", 0xFF9B86FF);
        weekValue = (TextView) weekTile.getChildAt(1);
        LinearLayout.LayoutParams wtlp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        wtlp.leftMargin = Ui.dp(host, 3);
        weekTile.setLayoutParams(wtlp);
        weekTile.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                host.openCalendar(1);
            }
        });
        tileRow2.addView(weekTile);

        // 世界时钟
        LinearLayout worldCard = Ui.card(host, 10);
        LinearLayout.LayoutParams wcp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        wcp.topMargin = Ui.dp(host, 8);
        root.addView(worldCard, wcp);

        LinearLayout head = Ui.row(host);
        TextView title = Ui.bold(host, Lang.tr("世界时钟"), 11.5f, Ui.TEXT);
        title.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        head.addView(title);
        LinearLayout more = Ui.row(host);
        more.addView(new Ic(host, Ic.PLUS, Ui.dp(host, 12), Ui.ACCENT));
        TextView addLabel = Ui.text(host, Lang.tr("添加"), 9.5f, Ui.ACCENT);
        addLabel.setPadding(Ui.dp(host, 3), 0, 0, 0);
        more.addView(addLabel);
        more.setOnClickListener(i -> host.startActivity(new Intent(host, WorldClockActivity.class)));
        head.addView(more);
        worldCard.addView(head);

        worldList = Ui.col(host);
        addLocalRow();
        worldList.setPadding(0, Ui.dp(host, 2), 0, 0);
        worldCard.addView(worldList);
        worldEmpty = Ui.text(host, Lang.tr("暂无城市，点「添加」选择"), 9.5f, Ui.SUB);
        worldEmpty.setPadding(0, Ui.dp(host, 6), 0, Ui.dp(host, 2));
        worldCard.addView(worldEmpty);

        return scroll;
    }

    @Override void onShow() {
        Ui.applyTheme(host);
        applyStyle();
        refreshWorld();
        refreshAlarm();
        refreshEvents();
        tick();
    }

    /** 依据设置切换表盘 / 数字样式。 */
    private void applyStyle() {
        boolean digital = "digital".equals(Prefs.get("clock_style", "dial"));
        if (dialBox != null) dialBox.setVisibility(digital ? View.GONE : View.VISIBLE);
        if (digitalBox != null) digitalBox.setVisibility(digital ? View.VISIBLE : View.GONE);
    }

    /** 本地时间置顶（不可删除）。 */
    private void addLocalRow() {
        LinearLayout row = Ui.row(host);
        row.setPadding(0, Ui.dp(host, 5), 0, Ui.dp(host, 5));
        Ic mark = new Ic(host, isNight("") ? Ic.MOON : Ic.SUN,
                Ui.dp(host, 11), isNight("") ? 0xFF9B86FF : Ui.GOLD);
        LinearLayout.LayoutParams mkp = new LinearLayout.LayoutParams(
                Ui.dp(host, 11), Ui.dp(host, 11));
        mkp.rightMargin = Ui.dp(host, 5);
        row.addView(mark, mkp);
        TextView name = Ui.bold(host, Lang.tr("本地时间"), 10, Ui.TEXT);
        name.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        row.addView(name);
        TextView time = Ui.number(host, TimeU.hm(host, System.currentTimeMillis()), 11, Ui.ACCENT);
        row.addView(time);
        worldList.addView(row);
    }

    /** 该时区现在是否夜间（19:00–6:00）。 */
    private boolean isNight(String tz) {
        java.util.Calendar c = tz == null || tz.isEmpty()
                ? java.util.Calendar.getInstance()
                : java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone(tz));
        int h = c.get(java.util.Calendar.HOUR_OF_DAY);
        return h < 6 || h >= 19;
    }

    private void refreshWorld() {
        if (worldList == null) return;
        List<WorldClock.Entry> list = WorldClock.list();
        worldList.removeAllViews();
        addLocalRow();
        worldEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        int max = Math.min(list.size(), 4);
        for (int i = 0; i < max; i++) {
            final WorldClock.Entry e = list.get(i);
            LinearLayout row = Ui.row(host);
            row.setPadding(0, Ui.dp(host, 5), 0, Ui.dp(host, 5));
            if (i > 0) {
                View line = Ui.divider(host);
                worldList.addView(line);
            }
            Ic mark = new Ic(host, isNight(e.tz) ? Ic.MOON : Ic.SUN,
                    Ui.dp(host, 11), isNight(e.tz) ? 0xFF9B86FF : Ui.GOLD);
            LinearLayout.LayoutParams mkp = new LinearLayout.LayoutParams(
                    Ui.dp(host, 11), Ui.dp(host, 11));
            mkp.rightMargin = Ui.dp(host, 5);
            row.addView(mark, mkp);
            TextView name = Ui.text(host, Lang.tr(e.label), 10, Ui.TEXT);
            name.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            row.addView(name);
            TextView diff = Ui.text(host, e.offsetText(), 8.5f, Ui.SUB);
            diff.setPadding(0, 0, Ui.dp(host, 6), 0);
            row.addView(diff);
            String tag = e.dayTag();
            TextView time = Ui.number(host, e.timeText() + (tag.isEmpty() ? "" : " " + tag),
                    11, Ui.SUB);
            row.addView(time);
            worldList.addView(row);
        }
    }

    private void refreshAlarm() {
        long next = AlarmScheduler.nextTrigger();
        if (alarmValue == null) return;
        if (next <= 0) {
            alarmValue.setText(Lang.tr("没有闹钟"));
        } else {
            alarmValue.setText(TimeU.dayLabel(host, next) + " " + TimeU.hm(host, next));
        }
        lastAlarmRefresh = System.currentTimeMillis();
    }

    private void refreshEvents() {
        if (eventValue == null) return;
        long today = TimeU.startOfDay(System.currentTimeMillis());
        int n = Event.onDay(today).size();
        eventValue.setText(n == 0 ? Lang.tr("无日程") : Lang.f("%d 个日程", n));
        if (taskValue != null) {
            int p = Task.pendingCount();
            int late = Task.overdueCount();
            taskValue.setText(p == 0 ? Lang.tr("全部完成")
                    : (late > 0 ? Lang.f("%d 项 · %d 逾期", p, late) : Lang.f("%d 项", p)));
        }
        if (weekValue != null) {
            long end = today + 7 * 86400000L;
            int w = 0;
            for (long d = today; d < end; d += 86400000L) w += Event.onDay(d).size();
            weekValue.setText(Lang.f("%d 个日程", w));
        }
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
        if (dateText != null) dateText.setText(TimeU.dateWeekFull(host, now));
        if (lunarText != null) {
            Lunar.Date ld = Lunar.solar2lunar(TimeU.year(now), TimeU.month1(now), TimeU.day(now));
            String gz = Lunar.ganzhi(ld.year).replace(" ", "");
            String term = Lunar.term(TimeU.year(now), TimeU.month1(now), TimeU.day(now));
            if (!term.isEmpty()) gz = Lang.tr(term) + " · " + gz;
            if ("en".equals(Lang.code())) {
                lunarText.setText("Lunar " + Lunar.label(ld));
            } else {
                lunarText.setText(Lang.tr("农历") + Lunar.label(ld) + " · " + gz + "年");
            }
        }
        if (holidayText != null) {
            String hol = Holidays.offDay(now);
            String work = Holidays.workDay(now);
            if (!hol.isEmpty()) {
                holidayText.setText(Lang.tr(hol) + " · " + Lang.tr("放假"));
                holidayText.setVisibility(View.VISIBLE);
            } else if (!work.isEmpty()) {
                holidayText.setText(Lang.tr(work) + " · " + Lang.tr("调休上班"));
                holidayText.setVisibility(View.VISIBLE);
            } else {
                holidayText.setVisibility(View.GONE);
            }
        }
        if (worldList != null && worldList.getChildCount() > 0
                && now - lastWorldUpdate > 20000) {
            lastWorldUpdate = now;
            refreshWorld();
        }
        if (now - lastAlarmRefresh > 30000) refreshAlarm();
        if (now - lastEventsRefresh > 60000) {
            lastEventsRefresh = now;
            refreshEvents();
        }
    }

}
