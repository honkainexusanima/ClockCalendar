package com.clockcalendar.watch;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 日历页：月历网格 + 当天日程列表，支持农历、节假日与系统日历。 */
public class CalendarPage extends MainActivity.Page {
    private MonthView grid;
    private TextView monthTitle;
    private TextView agendaTitle;
    private LinearLayout agendaList;
    private long selected;
    private final List<Event> sysMonth = new ArrayList<>();
    private int loadedYear = -1;
    private int loadedMonth = -1;

    public CalendarPage(MainActivity h) {
        super(h);
    }

    @Override View build() {
        ScrollView scroll = new ScrollView(host);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout root = Ui.col(host);
        root.setPadding(Ui.dp(host, 8), Ui.dp(host, 4), Ui.dp(host, 8), Ui.dp(host, 8));
        scroll.addView(root);

        LinearLayout bar = Ui.row(host);
        root.addView(bar);

        Ic left = new Ic(host, Ic.LEFT, Ui.dp(host, 16), Ui.SUB);
        left.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                grid.setMonth(grid.year(), grid.month() - 1);
                afterMonthChange();
            }
        });
        bar.addView(left);

        monthTitle = Ui.bold(host, "", 13, Ui.TEXT);
        monthTitle.setGravity(Gravity.CENTER);
        monthTitle.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        bar.addView(monthTitle);
        monthTitle.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                today();
            }
        });

        Ic right = new Ic(host, Ic.RIGHT, Ui.dp(host, 16), Ui.SUB);
        right.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                grid.setMonth(grid.year(), grid.month() + 1);
                afterMonthChange();
            }
        });
        bar.addView(right);

        TextView todayChip = Ui.chip(host, "今天");
        LinearLayout.LayoutParams tcp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tcp.leftMargin = Ui.dp(host, 5);
        bar.addView(todayChip, tcp);
        todayChip.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                today();
            }
        });

        Ic plus = new Ic(host, Ic.PLUS, Ui.dp(host, 16), Ui.ACCENT);
        LinearLayout.LayoutParams pcp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pcp.leftMargin = Ui.dp(host, 8);
        bar.addView(plus, pcp);
        plus.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                addEvent(selected);
            }
        });

        // 星期表头
        LinearLayout week = Ui.row(host);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        wlp.topMargin = Ui.dp(host, 2);
        root.addView(week, wlp);
        int start = TimeU.weekStart() == java.util.Calendar.SUNDAY ? 0 : 1;
        for (int i = 0; i < 7; i++) {
            int dow = (start + i) % 7;
            TextView t = Ui.text(host, Lang.week(dow), 9, Ui.SUB);
            t.setGravity(Gravity.CENTER);
            week.addView(t, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        }

        long now = System.currentTimeMillis();
        selected = TimeU.startOfDay(now);
        grid = new MonthView(host);
        grid.setSelected(selected);
        grid.setListener(new MonthView.Listener() {
            @Override public void onSelect(long dayMs) {
                selected = dayMs;
                refreshAgenda();
            }

            @Override public void onLongPress(long dayMs) {
                selected = dayMs;
                grid.setSelected(dayMs);
                refreshAgenda();
                addEvent(dayMs);
            }
        });
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(host, 27) * 6);
        glp.topMargin = Ui.dp(host, 1);
        root.addView(grid, glp);

        View div = Ui.divider(host);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(host, 0.6f));
        dlp.topMargin = Ui.dp(host, 4);
        root.addView(div, dlp);

        agendaTitle = Ui.text(host, "", 10, Ui.SUB);
        agendaTitle.setPadding(0, Ui.dp(host, 5), 0, Ui.dp(host, 2));
        root.addView(agendaTitle);

        agendaList = Ui.col(host);
        root.addView(agendaList);
        return scroll;
    }

    @Override void onShow() {
        Ui.applyTheme(host);
        long now = System.currentTimeMillis();
        if (grid.year() != TimeU.year(now) || grid.month() != TimeU.month1(now)) {
            // 保持用户浏览的月份，不强制跳回本月
        }
        refreshAll();
    }

    @Override void tick() {
        if (grid != null) grid.invalidate();
    }

    private void today() {
        long now = System.currentTimeMillis();
        selected = TimeU.startOfDay(now);
        grid.setMonth(TimeU.year(now), TimeU.month1(now));
        grid.setSelected(selected);
        afterMonthChange();
    }

    private void afterMonthChange() {
        sysMonth.clear();
        loadedYear = -1;
        refreshAll();
    }

    private void refreshAll() {
        if (grid == null) return;
        monthTitle.setText(TimeU.monthTitle(grid.year(), grid.month()));
        refreshMarks();
        refreshAgenda();
        loadSystemMonth();
    }

    private void refreshMarks() {
        Set<Integer> ev = new HashSet<>();
        Set<Integer> sys = new HashSet<>();
        int days = TimeU.daysInMonth(grid.year(), grid.month());
        for (int d = 1; d <= days; d++) {
            long ms = TimeU.at(grid.year(), grid.month(), d, 0, 0);
            if (!Event.onDay(ms).isEmpty()) ev.add(d);
        }
        for (Event e : sysMonth) {
            if (TimeU.year(e.start) == grid.year() && TimeU.month1(e.start) == grid.month()) {
                sys.add(TimeU.day(e.start));
            }
        }
        grid.setMarked(ev, sys);
    }

    private void refreshAgenda() {
        if (agendaList == null) return;
        agendaList.removeAllViews();
        List<Event> events = new ArrayList<>(Event.onDay(selected));
        final long dayStart = TimeU.startOfDay(selected);
        List<Event> sys = SystemCalendar.readOnlyPermission(host)
                ? SystemCalendar.range(host, dayStart, dayStart + 86400000L) : new ArrayList<Event>();
        events.addAll(sys);

        String head = TimeU.dateWeek(host, selected);
        agendaTitle.setText(head + (events.isEmpty() ? "" : " · "
                + Lang.f("%d 个日程", events.size())));

        if (events.isEmpty()) {
            TextView empty = Ui.text(host, "今天没有日程，点右上角 + 添加", 10, Ui.SUB);
            empty.setPadding(0, Ui.dp(host, 6), 0, Ui.dp(host, 6));
            agendaList.addView(empty);
            return;
        }

        for (final Event e : events) {
            LinearLayout row = Ui.row(host);
            row.setBackground(Ui.glass(host, 11));
            row.setPadding(Ui.dp(host, 8), Ui.dp(host, 6), Ui.dp(host, 8), Ui.dp(host, 6));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = Ui.dp(host, 5);
            row.setLayoutParams(rlp);

            View bar = new View(host);
            bar.setBackground(Ui.round(e.system ? Ui.ACCENT : Ui.GOLD, 2, host));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(Ui.dp(host, 3),
                    LinearLayout.LayoutParams.MATCH_PARENT);
            blp.rightMargin = Ui.dp(host, 7);
            row.addView(bar, blp);

            LinearLayout texts = Ui.col(host);
            texts.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            TextView title = Ui.bold(host, e.title == null || e.title.isEmpty()
                    ? Lang.tr("日程") : e.title, 11, Ui.TEXT);
            title.setMaxLines(2);
            texts.addView(title);
            TextView sub = Ui.text(host, e.subText(), 9, Ui.SUB);
            texts.addView(sub);
            row.addView(texts);

            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    open(e);
                }
            });
            agendaList.addView(row);
        }
    }

    private void open(final Event e) {
        if (e.system) {
            String msg = (e.title.isEmpty() ? Lang.tr("日程") : e.title) + "\n"
                    + TimeU.dateWeek(host, e.start) + " " + e.timeText()
                    + "\n\n" + Lang.tr("该日程来自系统日历，请在系统日历中修改");
            Lang.builder(host).setTitle("系统日程").setMessage(msg)
                    .setPositiveButton("知道了", null).show();
            return;
        }
        Intent i = new Intent(host, EventEditActivity.class);
        i.putExtra("id", e.id);
        host.startActivity(i);
    }

    private void addEvent(long dayMs) {
        Intent i = new Intent(host, EventEditActivity.class);
        i.putExtra("date", dayMs);
        host.startActivity(i);
    }

    private void loadSystemMonth() {
        if (!SystemCalendar.readOnlyPermission(host)) {
            sysMonth.clear();
            return;
        }
        final int y = grid.year();
        final int m = grid.month();
        if (loadedYear == y && loadedMonth == m) return;
        loadedYear = y;
        loadedMonth = m;
        Ui.bg(new Runnable() {
            @Override public void run() {
                long start = TimeU.at(y, m, 1, 0, 0);
                long end = TimeU.at(y, m, TimeU.daysInMonth(y, m), 23, 59) + 60000L;
                final List<Event> got = SystemCalendar.range(host, start, end);
                Ui.ui(new Runnable() {
                    @Override public void run() {
                        sysMonth.clear();
                        sysMonth.addAll(got);
                        refreshMarks();
                    }
                });
            }
        });
    }
}
