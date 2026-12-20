package com.clockcalendar.watch;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 日历页：月视图（可左右滑动切月）与议程视图，含农历、节假日、系统日历。 */
public class CalendarPage extends MainActivity.Page {
    private MonthView grid;
    private TextView monthTitle;
    private TextView agendaTitle;
    private LinearLayout agendaList;
    private LinearLayout monthCard;
    private LinearLayout agendaAll;
    private TextView agendaAllTitle;
    private TextView segMonth;
    private TextView segAgenda;
    private long selected;
    private final List<Event> sysMonth = new ArrayList<>();
    private int loadedYear = -1;
    private int loadedMonth = -1;
    private boolean agendaMode;

    public CalendarPage(MainActivity h) {
        super(h);
    }

    @Override View build() {
        ScrollView scroll = new ScrollView(host);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout root = Ui.page(host);
        scroll.addView(root);

        final long now = System.currentTimeMillis();
        root.addView(Ui.header(host, Lang.tr("日历"), TimeU.dateWeekFull(host, now),
                Ui.iconAction(host, Ic.SEARCH, Ui.ACCENT, new Runnable() {
                    @Override public void run() {
                        host.startActivity(new Intent(host, EventSearchActivity.class));
                    }
                }),
                Ui.iconAction(host, Ic.CHECK, Ui.GREEN, new Runnable() {
                    @Override public void run() {
                        today();
                    }
                }),
                Ui.iconAction(host, Ic.PLUS, Ui.GOLD, new Runnable() {
                    @Override public void run() {
                        addEvent(agendaMode ? TimeU.startOfDay(System.currentTimeMillis()) : selected);
                    }
                })));

        // 视图切换
        LinearLayout seg = Ui.row(host);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.bottomMargin = Ui.dp(host, 7);
        root.addView(seg, slp);
        segMonth = Ui.segment(host, Lang.tr("月视图"));
        segAgenda = Ui.segment(host, Lang.tr("议程"));
        LinearLayout.LayoutParams s1 = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        s1.rightMargin = Ui.dp(host, 4);
        seg.addView(segMonth, s1);
        seg.addView(segAgenda, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        segMonth.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                setMode(false);
            }
        });
        segAgenda.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                setMode(true);
            }
        });

        // ---------------- 月视图 ----------------
        monthCard = Ui.card(host, 8);
        root.addView(monthCard, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout bar = Ui.row(host);
        monthCard.addView(bar);

        View left = iconArrow(Ic.LEFT, new Runnable() {
            @Override public void run() {
                shiftMonth(-1);
            }
        });
        bar.addView(left);

        monthTitle = Ui.bold(host, "", 12.5f, Ui.TEXT);
        monthTitle.setGravity(Gravity.CENTER);
        monthTitle.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        bar.addView(monthTitle);
        monthTitle.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                today();
            }
        });

        bar.addView(iconArrow(Ic.RIGHT, new Runnable() {
            @Override public void run() {
                shiftMonth(1);
            }
        }));

        LinearLayout week = Ui.row(host);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        wlp.topMargin = Ui.dp(host, 3);
        monthCard.addView(week, wlp);
        int start = TimeU.weekStart() == java.util.Calendar.SUNDAY ? 0 : 1;
        for (int i = 0; i < 7; i++) {
            int dow = (start + i) % 7;
            TextView t = Ui.text(host, Lang.week(dow), 8.5f,
                    dow == 0 || dow == 6 ? Ui.RED : Ui.SUB);
            t.setGravity(Gravity.CENTER);
            week.addView(t, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        }

        selected = TimeU.startOfDay(System.currentTimeMillis());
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

            @Override public void onSwipe(int dir) {
                shiftMonth(dir);
            }
        });
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(host, 27) * 6);
        glp.topMargin = Ui.dp(host, 2);
        monthCard.addView(grid, glp);

        // ---------------- 当天日程 ----------------
        LinearLayout agendaCard = Ui.card(host, 9);
        LinearLayout.LayoutParams acp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        acp.topMargin = Ui.dp(host, 7);
        root.addView(agendaCard, acp);

        agendaTitle = Ui.bold(host, "", 10, Ui.SUB);
        agendaTitle.setPadding(0, 0, 0, Ui.dp(host, 2));
        agendaCard.addView(agendaTitle);

        agendaList = Ui.col(host);
        agendaCard.addView(agendaList);

        // ---------------- 议程视图 ----------------
        agendaAllTitle = Ui.bold(host, Lang.tr("未来 30 天"), 10, Ui.SUB);
        agendaAllTitle.setPadding(Ui.dp(host, 2), Ui.dp(host, 2), 0, Ui.dp(host, 5));
        agendaAllTitle.setVisibility(View.GONE);
        root.addView(agendaAllTitle);

        agendaAll = Ui.col(host);
        agendaAll.setVisibility(View.GONE);
        root.addView(agendaAll);

        return scroll;
    }

    private View iconArrow(int type, final Runnable click) {
        android.widget.FrameLayout box = new android.widget.FrameLayout(host);
        box.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(host, 28), Ui.dp(host, 24)));
        Ic ic = new Ic(host, type, Ui.dp(host, 14), Ui.SUB);
        android.widget.FrameLayout.LayoutParams ilp =
                new android.widget.FrameLayout.LayoutParams(Ui.dp(host, 14), Ui.dp(host, 14));
        ilp.gravity = Gravity.CENTER;
        box.addView(ic, ilp);
        box.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                click.run();
            }
        });
        return box;
    }

    private void setMode(boolean agenda) {
        agendaMode = agenda;
        if (monthCard != null) monthCard.setVisibility(agenda ? View.GONE : View.VISIBLE);
        if (agendaAll != null) agendaAll.setVisibility(agenda ? View.VISIBLE : View.GONE);
        if (agendaAllTitle != null) agendaAllTitle.setVisibility(agenda ? View.VISIBLE : View.GONE);
        if (agendaList != null && agendaList.getParent() != null) {
            ((View) agendaList.getParent()).setVisibility(agenda ? View.GONE : View.VISIBLE);
        }
        Ui.selectSegment(segMonth, !agenda, host);
        Ui.selectSegment(segAgenda, agenda, host);
        if (agenda) refreshAgendaAll();
        else refreshAll();
    }

    private void shiftMonth(int dir) {
        grid.setMonth(grid.year(), grid.month() + dir);
        afterMonthChange();
    }

    @Override void onShow() {
        Ui.applyTheme(host);
        setMode(agendaMode);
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
        Map<Integer, Integer> colors = new HashMap<>();
        int days = TimeU.daysInMonth(grid.year(), grid.month());
        for (int d = 1; d <= days; d++) {
            long ms = TimeU.at(grid.year(), grid.month(), d, 0, 0);
            List<Event> list = Event.onDay(ms);
            if (!list.isEmpty()) {
                ev.add(d);
                int color = 0;
                for (Event e : list) if (e.color != 0) { color = e.colorValue(); break; }
                if (color != 0) colors.put(d, color);
            }
        }
        for (Event e : sysMonth) {
            if (TimeU.year(e.start) == grid.year() && TimeU.month1(e.start) == grid.month()) {
                sys.add(TimeU.day(e.start));
            }
        }
        grid.setMarked(ev, sys, colors);
    }

    private void refreshAgenda() {
        if (agendaList == null) return;
        agendaList.removeAllViews();
        List<Event> events = new ArrayList<>(Event.onDay(selected));
        final long dayStart = TimeU.startOfDay(selected);
        List<Event> sys = SystemCalendar.readOnlyPermission(host)
                ? SystemCalendar.range(host, dayStart, dayStart + 86400000L) : new ArrayList<Event>();
        events.addAll(sys);

        agendaTitle.setText(TimeU.dateWeek(host, selected) + (events.isEmpty() ? ""
                : " · " + Lang.f("%d 个日程", events.size())));

        if (events.isEmpty()) {
            TextView empty = Ui.text(host, Lang.tr("这天没有日程，点右上角 + 新建"), 9.5f, Ui.SUB);
            empty.setPadding(0, Ui.dp(host, 6), 0, Ui.dp(host, 2));
            agendaList.addView(empty);
            return;
        }

        for (final Event e : events) {
            agendaList.addView(eventRow(e));
        }
    }

    /** 时间轴样式的一条日程。 */
    private LinearLayout eventRow(final Event e) {
        LinearLayout row = Ui.row(host);
        row.setPadding(0, Ui.dp(host, 5), 0, Ui.dp(host, 5));

        LinearLayout timeCol = Ui.col(host);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(Ui.dp(host, 42),
                LinearLayout.LayoutParams.WRAP_CONTENT);
        timeCol.setLayoutParams(tlp);
        TextView time = Ui.text(host, e.allDay ? Lang.tr("全天") : TimeU.hm(host, e.start),
                9.5f, e.colorValue());
        time.setSingleLine(true);
        timeCol.addView(time);
        if (!e.allDay && e.end > e.start) {
            timeCol.addView(Ui.text(host, TimeU.hm(host, e.end), 8, Ui.SUB));
        }
        row.addView(timeCol);

        View bar = new View(host);
        bar.setBackground(Ui.round(e.colorValue(), 2, host));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(Ui.dp(host, 2.5f),
                LinearLayout.LayoutParams.MATCH_PARENT);
        blp.rightMargin = Ui.dp(host, 8);
        row.addView(bar, blp);

        LinearLayout texts = Ui.col(host);
        texts.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        texts.addView(Ui.bold(host, e.title == null || e.title.isEmpty()
                ? Lang.tr("日程") : e.title, 10.5f, Ui.TEXT));
        String sub = e.subText();
        if (e.note != null && !e.note.isEmpty()) sub = sub + " · " + e.note;
        TextView subText = Ui.text(host, sub, 8.5f, Ui.SUB);
        subText.setMaxLines(1);
        texts.addView(subText);
        row.addView(texts);

        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                open(e);
            }
        });
        return row;
    }

    /** 议程视图：未来 30 天，按天分组。 */
    private void refreshAgendaAll() {
        if (agendaAll == null) return;
        agendaAll.removeAllViews();
        long today = TimeU.startOfDay(System.currentTimeMillis());
        long end = today + 30 * 86400000L;
        List<Event> local = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            long d = today + i * 86400000L;
            local.addAll(Event.onDay(d));
        }
        List<Event> sysList = SystemCalendar.readOnlyPermission(host)
                ? SystemCalendar.range(host, today, end) : new ArrayList<Event>();

        List<Event> all = new ArrayList<>(local);
        all.addAll(sysList);
        if (all.isEmpty()) {
            TextView empty = Ui.text(host, Lang.tr("未来 30 天没有日程"), 10, Ui.SUB);
            empty.setPadding(0, Ui.dp(host, 10), 0, 0);
            agendaAll.addView(empty);
            return;
        }
        java.util.Collections.sort(all, new java.util.Comparator<Event>() {
            @Override public int compare(Event a, Event b) {
                if (a.allDay != b.allDay) return a.allDay ? -1 : 1;
                return Long.compare(a.start, b.start);
            }
        });

        long lastDay = -1;
        int count = 0;
        for (final Event e : all) {
            long day = TimeU.startOfDay(e.start);
            if (day != lastDay) {
                lastDay = day;
                LinearLayout head = Ui.row(host);
                head.setPadding(0, Ui.dp(host, 8), 0, Ui.dp(host, 3));
                TextView d = Ui.bold(host, TimeU.dayLabel(host, day), 10.5f, Ui.ACCENT);
                d.setLayoutParams(new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1));
                head.addView(d);
                head.addView(Ui.text(host, TimeU.dateWeek(host, day), 8.5f, Ui.SUB));
                agendaAll.addView(head);
                count++;
            }
            agendaAll.addView(eventRow(e));
        }
        agendaAllTitle.setText(Lang.f("未来 30 天 · %d 天有日程", count));
    }

    private void open(final Event e) {
        if (e.system) {
            String msg = (e.title.isEmpty() ? Lang.tr("日程") : e.title) + "\n"
                    + TimeU.dateWeek(host, e.start) + " " + e.timeText()
                    + "\n\n" + Lang.tr("该日程来自系统日历，请在系统日历中修改");
            Lang.builder(host).setTitle(Lang.tr("系统日程")).setMessage(msg)
                    .setPositiveButton(Lang.tr("知道了"), null).show();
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
