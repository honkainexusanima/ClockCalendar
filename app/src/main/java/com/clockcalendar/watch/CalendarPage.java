package com.clockcalendar.watch;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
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
    private LinearLayout agendaCard;
    private LinearLayout agendaAll;
    private TextView agendaAllTitle;
    private TextView segMonth;
    private TextView segWeek;
    private TextView segDay;
    private TextView segYear;
    private TextView segAgenda;
    private TextView segTasks;
    private LinearLayout weekCard;
    private LinearLayout yearCard;
    private LinearLayout yearRows;
    private TextView yearTitle;
    private int yearAnchor;
    private LinearLayout dayNav;
    private LinearLayout weekRows;
    private TextView weekTitle;
    private long weekAnchor;
    private LinearLayout tasksCard;
    private LinearLayout tasksList;
    private TextView tasksTitle;
    private android.widget.EditText taskInput;
    private long selected;
    private final List<Event> sysMonth = new ArrayList<>();
    private int loadedYear = -1;
    private int loadedMonth = -1;
    /** 0 月视图 / 1 议程 / 2 待办。 */
    private int mode;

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
                        if (mode == 5) addTask(selected);
                        else addEvent(mode == 4 ? TimeU.startOfDay(System.currentTimeMillis()) : selected);
                    }
                })));

        // 视图切换
        LinearLayout seg = Ui.row(host);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.bottomMargin = Ui.dp(host, 7);
        root.addView(seg, slp);
        segMonth = Ui.segment(host, Lang.tr("月"));
        segWeek = Ui.segment(host, Lang.tr("周"));
        segDay = Ui.segment(host, Lang.tr("日"));
        segYear = Ui.segment(host, Lang.tr("年"));
        segAgenda = Ui.segment(host, Lang.tr("议程"));
        segTasks = Ui.segment(host, Lang.tr("待办"));
        TextView[] segs = {segMonth, segWeek, segDay, segYear, segAgenda, segTasks};
        for (int i = 0; i < segs.length; i++) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            if (i < segs.length - 1) lp.rightMargin = Ui.dp(host, 3);
            seg.addView(segs[i], lp);
        }
        segMonth.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                setMode(0);
            }
        });
        segWeek.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                setMode(1);
            }
        });
        segDay.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                setMode(2);
            }
        });
        segYear.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                setMode(3);
            }
        });
        segAgenda.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                setMode(4);
            }
        });
        segTasks.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                setMode(5);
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
                jumpDialog();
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

        // ---------------- 周视图 ----------------
        weekCard = Ui.card(host, 8);
        LinearLayout.LayoutParams wcp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        weekCard.setVisibility(View.GONE);
        root.addView(weekCard, wcp);

        LinearLayout weekBar = Ui.row(host);
        weekCard.addView(weekBar);
        weekBar.addView(iconArrow(Ic.LEFT, new Runnable() {
            @Override public void run() {
                shiftWeek(-1);
            }
        }));
        weekTitle = Ui.bold(host, "", 11.5f, Ui.TEXT);
        weekTitle.setGravity(Gravity.CENTER);
        weekTitle.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        weekBar.addView(weekTitle);
        weekBar.addView(iconArrow(Ic.RIGHT, new Runnable() {
            @Override public void run() {
                shiftWeek(1);
            }
        }));

        weekRows = Ui.col(host);
        LinearLayout.LayoutParams wrlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        wrlp.topMargin = Ui.dp(host, 3);
        weekCard.addView(weekRows, wrlp);

        // ---------------- 日视图导航 ----------------
        dayNav = Ui.row(host);
        dayNav.setGravity(Gravity.CENTER_VERTICAL);
        dayNav.setVisibility(View.GONE);
        LinearLayout.LayoutParams dnp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        dnp.topMargin = Ui.dp(host, 2);
        root.addView(dayNav, dnp);
        dayNav.addView(iconArrow(Ic.LEFT, new Runnable() {
            @Override public void run() {
                shiftDay(-1);
            }
        }));

        // ---------------- 年视图 ----------------
        yearCard = Ui.card(host, 8);
        LinearLayout.LayoutParams ycp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ycp.topMargin = Ui.dp(host, 2);
        yearCard.setVisibility(View.GONE);
        root.addView(yearCard, ycp);
        LinearLayout yearBar = Ui.row(host);
        yearCard.addView(yearBar);
        yearBar.addView(iconArrow(Ic.LEFT, new Runnable() {
            @Override public void run() {
                shiftYear(-1);
            }
        }));
        yearTitle = Ui.bold(host, "", 13, Ui.TEXT);
        yearTitle.setGravity(Gravity.CENTER);
        yearTitle.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        yearBar.addView(yearTitle);
        yearBar.addView(iconArrow(Ic.RIGHT, new Runnable() {
            @Override public void run() {
                shiftYear(1);
            }
        }));
        yearRows = Ui.col(host);
        LinearLayout.LayoutParams yrlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        yrlp.topMargin = Ui.dp(host, 4);
        yearCard.addView(yearRows, yrlp);

        // ---------------- 当天日程 ----------------
        agendaCard = Ui.card(host, 9);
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

        // ---------------- 待办 ----------------
        tasksCard = Ui.col(host);
        tasksCard.setVisibility(View.GONE);
        root.addView(tasksCard);

        LinearLayout addCard = Ui.card(host, 6);
        tasksCard.addView(addCard);
        LinearLayout addRow = Ui.row(host);
        addRow.setGravity(Gravity.CENTER_VERTICAL);
        taskInput = new android.widget.EditText(host);
        taskInput.setHint(Lang.tr("添加待办"));
        taskInput.setHintTextColor(Ui.SUB);
        taskInput.setTextColor(Ui.TEXT);
        taskInput.setTextSize(11 * Ui.getFontScale(host));
        taskInput.setSingleLine(true);
        taskInput.setBackgroundColor(0x00000000);
        taskInput.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        taskInput.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        taskInput.setOnEditorActionListener(new android.widget.TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(android.widget.TextView v, int actionId,
                                                    android.view.KeyEvent event) {
                quickAddTask();
                return true;
            }
        });
        addRow.addView(taskInput);
        TextView addBtn = Ui.chip(host, Lang.tr("添加"));
        addBtn.setPadding(Ui.dp(host, 8), Ui.dp(host, 5), Ui.dp(host, 8), Ui.dp(host, 5));
        addBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                quickAddTask();
            }
        });
        addRow.addView(addBtn);
        addCard.addView(addRow);

        tasksTitle = Ui.bold(host, "", 10, Ui.SUB);
        tasksTitle.setPadding(Ui.dp(host, 2), Ui.dp(host, 9), 0, Ui.dp(host, 4));
        tasksCard.addView(tasksTitle);

        tasksList = Ui.col(host);
        tasksCard.addView(tasksList);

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

    /** 供外部（时钟页方块）切换视图。 */
    void showMode(int m) {
        setMode(m);
    }

    private void setMode(int m) {
        mode = m;
        if (monthCard != null) monthCard.setVisibility(m == 0 ? View.VISIBLE : View.GONE);
        if (weekCard != null) weekCard.setVisibility(m == 1 ? View.VISIBLE : View.GONE);
        if (yearCard != null) yearCard.setVisibility(m == 3 ? View.VISIBLE : View.GONE);
        if (dayNav != null) dayNav.setVisibility(m == 2 ? View.VISIBLE : View.GONE);
        if (agendaAll != null) agendaAll.setVisibility(m == 4 ? View.VISIBLE : View.GONE);
        if (agendaAllTitle != null) agendaAllTitle.setVisibility(m == 4 ? View.VISIBLE : View.GONE);
        if (agendaCard != null) agendaCard.setVisibility(
                m == 0 || m == 1 || m == 2 ? View.VISIBLE : View.GONE);
        if (tasksCard != null) tasksCard.setVisibility(m == 5 ? View.VISIBLE : View.GONE);
        Ui.selectSegment(segMonth, m == 0, host);
        Ui.selectSegment(segWeek, m == 1, host);
        Ui.selectSegment(segDay, m == 2, host);
        Ui.selectSegment(segYear, m == 3, host);
        Ui.selectSegment(segAgenda, m == 4, host);
        Ui.selectSegment(segTasks, m == 5, host);
        if (m == 0) refreshAll();
        else if (m == 1) { refreshWeek(); refreshAgenda(); }
        else if (m == 2) refreshAgenda();
        else if (m == 3) refreshYear();
        else if (m == 4) refreshAgendaAll();
        else refreshTasks();
    }

    /** 日视图：前一天 / 后一天。 */
    private void shiftDay(int dir) {
        selected += dir * 86400000L;
        refreshAgenda();
        if (mode == 1) refreshWeek();
    }

    private void shiftYear(int dir) {
        yearAnchor += dir;
        refreshYear();
    }

    /** 年视图：12 个月及每月日程数量。 */
    private void refreshYear() {
        if (yearRows == null) return;
        if (yearAnchor == 0) yearAnchor = TimeU.year(selected);
        yearRows.removeAllViews();
        yearTitle.setText(Lang.f("%d 年", yearAnchor));
        // 一次性读出全部日程，避免逐日重复读文件
        java.util.List<Event> allEv = Event.all();
        int[] dayCount = new int[13];
        for (int m = 1; m <= 12; m++) {
            int days = TimeU.daysInMonth(yearAnchor, m);
            for (int d = 1; d <= days; d++) {
                long at = TimeU.at(yearAnchor, m, d, 0, 0);
                for (int i = 0; i < allEv.size(); i++) {
                    if (Event.occursOn(allEv.get(i), at)) {
                        dayCount[m]++;
                        break;
                    }
                }
            }
        }
        for (int rowIdx = 0; rowIdx < 4; rowIdx++) {
            LinearLayout row = Ui.row(host);
            for (int col = 0; col < 3; col++) {
                final int m = rowIdx * 3 + col + 1;
                LinearLayout tile = Ui.col(host);
                tile.setBackground(Ui.stroke(0, Ui.LINE, 11, host));
                tile.setPadding(Ui.dp(host, 4), Ui.dp(host, 6), Ui.dp(host, 4), Ui.dp(host, 6));
                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1);
                tlp.rightMargin = col < 2 ? Ui.dp(host, 4) : 0;
                tlp.bottomMargin = Ui.dp(host, 4);
                tile.setLayoutParams(tlp);

                TextView name = Ui.bold(host, Lang.month(m), 10.5f, Ui.TEXT);
                name.setGravity(Gravity.CENTER);
                tile.addView(name);
                int n = dayCount[m];
                TextView cnt = Ui.text(host, n == 0 ? Lang.tr("无日程") : Lang.f("%d 天有日程", n),
                        8, n == 0 ? Ui.SUB : Ui.GOLD);
                cnt.setGravity(Gravity.CENTER);
                tile.addView(cnt);

                tile.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        selected = TimeU.at(yearAnchor, m, 1, 0, 0);
                        grid.setMonth(yearAnchor, m);
                        grid.setSelected(selected);
                        weekAnchor = 0;
                        setMode(0);
                    }
                });
                row.addView(tile);
            }
            yearRows.addView(row);
        }
    }

    /** 选中日所在周的周一 / 周日。 */
    private long startOfWeek(long ms) {
        long day = TimeU.startOfDay(ms);
        int dow = TimeU.dow(day);
        int offset = TimeU.weekStart() == java.util.Calendar.SUNDAY ? dow : (dow + 6) % 7;
        return day - offset * 86400000L;
    }

    private void shiftWeek(int dir) {
        if (weekAnchor == 0) weekAnchor = startOfWeek(selected);
        weekAnchor += dir * 7 * 86400000L;
        selected = weekAnchor;
        refreshWeek();
        refreshAgenda();
    }

    /** 周视图：一周 7 天，显示星期、农历、节假日与日程/待办数量。 */
    private void refreshWeek() {
        if (weekRows == null) return;
        long today = TimeU.startOfDay(System.currentTimeMillis());
        if (weekAnchor == 0) weekAnchor = startOfWeek(selected == 0 ? today : selected);
        weekRows.removeAllViews();
        weekTitle.setText(TimeU.dateShort(host, weekAnchor) + " – "
                + TimeU.dateShort(host, weekAnchor + 6 * 86400000L)
                + " · " + Lang.f("第 %d 周", TimeU.weekOfYear(weekAnchor)));

        for (int i = 0; i < 7; i++) {
            final long day = weekAnchor + i * 86400000L;
            boolean isSel = TimeU.sameDay(day, selected);
            boolean isToday = TimeU.sameDay(day, today);
            LinearLayout row = Ui.row(host);
            row.setPadding(Ui.dp(host, 7), Ui.dp(host, 5), Ui.dp(host, 7), Ui.dp(host, 5));
            row.setGravity(Gravity.CENTER_VERTICAL);
            if (isSel) row.setBackground(Ui.round(Ui.ACCENT_SOFT, 11, host));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = Ui.dp(host, 1);
            row.setLayoutParams(rlp);

            LinearLayout left = Ui.col(host);
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                    Ui.dp(host, 34), LinearLayout.LayoutParams.WRAP_CONTENT);
            left.setLayoutParams(llp);
            TextView wd = Ui.text(host, Lang.week(TimeU.dow(day)), 8, Ui.SUB);
            left.addView(wd);
            TextView dn = Ui.bold(host, String.valueOf(TimeU.day(day)), 15,
                    isToday ? Ui.ACCENT : Ui.TEXT);
            left.addView(dn);
            row.addView(left);

            LinearLayout mid = Ui.col(host);
            mid.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            Lunar.Date ld = Lunar.solar2lunar(TimeU.year(day), TimeU.month1(day), TimeU.day(day));
            String hol = Holidays.offDay(day);
            String work = Holidays.workDay(day);
            String term = Lunar.term(TimeU.year(day), TimeU.month1(day), TimeU.day(day));
            String sub = term.isEmpty() ? Lang.tr(Lunar.shortLabel(ld)) : Lang.tr(term);
            if (!hol.isEmpty()) sub = Lang.tr(hol) + " · " + Lang.tr("放假");
            else if (!work.isEmpty()) sub = Lang.tr(work) + " · " + Lang.tr("调休上班");
            TextView lunar = Ui.text(host, sub, 8.5f, hol.isEmpty() ? Ui.SUB : Ui.RED);
            lunar.setMaxLines(1);
            mid.addView(lunar);
            LinearLayout evRow = Ui.row(host);
            int evN = Event.onDay(day).size();
            int tkN = Task.pendingOn(day);
            if (evN > 0) {
                TextView ev = Ui.text(host, Lang.f("%d 个日程", evN), 8, Ui.GOLD);
                evRow.addView(ev);
            }
            if (tkN > 0) {
                TextView tk = Ui.text(host, (evN > 0 ? " · " : "") + Lang.f("%d 项待办", tkN), 8, Ui.GREEN);
                evRow.addView(tk);
            }
            if (evN == 0 && tkN == 0) {
                evRow.addView(Ui.text(host, Lang.tr("无日程"), 8, Ui.SUB));
            }
            mid.addView(evRow);
            row.addView(mid);

            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    selected = day;
                    refreshWeek();
                    refreshAgenda();
                }
            });
            row.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View v) {
                    selected = day;
                    addEvent(day);
                    return true;
                }
            });
            weekRows.addView(row);
            if (i < 6) weekRows.addView(Ui.divider(host));
        }
    }

    private void shiftMonth(int dir) {
        grid.setMonth(grid.year(), grid.month() + dir);
        afterMonthChange();
    }

    @Override void onShow() {
        Ui.applyTheme(host);
        setMode(mode);
    }

    @Override void tick() {
        if (grid != null) grid.invalidate();
    }

    private void today() {
        long now = System.currentTimeMillis();
        selected = TimeU.startOfDay(now);
        grid.setMonth(TimeU.year(now), TimeU.month1(now));
        grid.setSelected(selected);
        weekAnchor = 0;
        afterMonthChange();
        if (mode == 1) refreshWeek();
    }

    private void afterMonthChange() {
        sysMonth.clear();
        loadedYear = -1;
        refreshAll();
    }

    private void refreshAll() {
        if (grid == null) return;
        monthTitle.setText(TimeU.monthTitle(grid.year(), grid.month()) + "  ·  "
                + Lang.f("第 %d 周", TimeU.weekOfYear(TimeU.at(grid.year(), grid.month(), 1, 0, 0))));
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

        String term = Lunar.term(TimeU.year(selected), TimeU.month1(selected), TimeU.day(selected));
        agendaTitle.setText(TimeU.dateWeek(host, selected)
                + (term.isEmpty() ? "" : " · " + Lang.tr(term))
                + (events.isEmpty() ? "" : " · " + Lang.f("%d 个日程", events.size())));

        if (events.isEmpty()) {
            TextView empty = Ui.text(host, Lang.tr("这天没有日程，点右上角 + 新建"), 9.5f, Ui.SUB);
            empty.setPadding(0, Ui.dp(host, 6), 0, Ui.dp(host, 2));
            agendaList.addView(empty);
        } else {
            for (final Event e : events) {
                agendaList.addView(eventRow(e));
            }
        }

        // 当天的待办入口
        final int taskN = Task.pendingOn(selected);
        if (taskN > 0) {
            LinearLayout row = Ui.row(host);
            row.setPadding(0, Ui.dp(host, 7), 0, Ui.dp(host, 2));
            Ic mark = new Ic(host, Ic.CHECK, Ui.dp(host, 12), Ui.GREEN);
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                    Ui.dp(host, 12), Ui.dp(host, 12));
            mlp.rightMargin = Ui.dp(host, 6);
            row.addView(mark, mlp);
            TextView label = Ui.text(host, Lang.f("这天还有 %d 项待办", taskN), 9.5f, Ui.GREEN);
            label.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            row.addView(label);
            row.addView(Ui.text(host, ">", 10, Ui.SUB));
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    setMode(5);
                }
            });
            agendaList.addView(row);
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


    // ---------------------- 待办 ----------------------

    private void quickAddTask() {
        if (taskInput == null) return;
        String text = taskInput.getText().toString().trim();
        if (text.isEmpty()) {
            Ui.toast(host, Lang.tr("请输入待办内容"));
            return;
        }
        Task t = Task.create(selected);
        t.title = text;
        long now = System.currentTimeMillis();
        if (TimeU.sameDay(selected, now)) {
            t.due = now + 60 * 60000L;
        } else {
            t.due = TimeU.at(TimeU.year(selected), TimeU.month1(selected), TimeU.day(selected), 9, 0);
        }
        t.save();
        taskInput.setText("");
        Ui.toast(host, Lang.tr("已添加待办"));
        refreshTasks();
    }

    private void addTask(long dayMs) {
        Intent i = new Intent(host, TaskEditActivity.class);
        i.putExtra("date", dayMs);
        host.startActivity(i);
    }

    /** 待办列表：逾期 / 今天 / 明天 / 之后 / 已完成。 */
    private void refreshTasks() {
        if (tasksList == null) return;
        tasksList.removeAllViews();
        List<Task> all = Task.all();
        int pending = 0;
        int overdue = 0;
        long today = TimeU.startOfDay(System.currentTimeMillis());
        long now = System.currentTimeMillis();
        for (Task t : all) {
            if (!t.done) {
                pending++;
                if (t.due < now) overdue++;
            }
        }
        String title = Lang.f("%d 项未完成", pending);
        if (overdue > 0) title = title + " · " + Lang.f("%d 项已逾期", overdue);
        tasksTitle.setText(title);

        long lastDay = Long.MIN_VALUE;
        boolean overdueHead = false;
        int doneShown = 0;
        for (final Task t : all) {
            if (t.done) continue;
            boolean late = t.due < now;
            if (late && !overdueHead) {
                overdueHead = true;
                tasksList.addView(dayHead(Lang.tr("已逾期"), Ui.RED));
                lastDay = Long.MIN_VALUE;
            }
            long day = TimeU.startOfDay(t.due);
            if (day != lastDay) {
                lastDay = day;
                String label;
                if (day == today) label = Lang.tr("今天");
                else if (day == today + 86400000L) label = Lang.tr("明天");
                else label = TimeU.dateWeek(host, day);
                tasksList.addView(dayHead(label, Ui.SUB));
            }
            tasksList.addView(taskRow(t));
        }

        // 已完成单独一段，只显示最近 8 条
        for (final Task t : all) {
            if (!t.done) continue;
            if (doneShown == 0) tasksList.addView(dayHead(Lang.tr("已完成"), Ui.SUB));
            if (doneShown >= 8) break;
            doneShown++;
            tasksList.addView(taskRow(t));
        }

        if (all.isEmpty()) {
            LinearLayout card = Ui.card(host, 12);
            LinearLayout box = Ui.col(host);
            box.setGravity(Gravity.CENTER_HORIZONTAL);
            box.addView(new Ic(host, Ic.CHECK, Ui.dp(host, 24), Ui.ACCENT));
            TextView empty = Ui.text(host, Lang.tr("还没有待办，在上方输入框添加"), 10, Ui.SUB);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Ui.dp(host, 6), 0, Ui.dp(host, 2));
            box.addView(empty);
            card.addView(box);
            tasksList.addView(card);
        }
    }

    private TextView dayHead(String label, int color) {
        TextView t = Ui.bold(host, label, 9.5f, color);
        t.setPadding(Ui.dp(host, 2), Ui.dp(host, 8), 0, Ui.dp(host, 3));
        return t;
    }

    private LinearLayout taskRow(final Task t) {
        LinearLayout card = Ui.card(host, 0);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = Ui.dp(host, 4);
        card.setLayoutParams(clp);

        LinearLayout row = Ui.row(host);
        row.setPadding(Ui.dp(host, 9), Ui.dp(host, 8), Ui.dp(host, 9), Ui.dp(host, 8));
        row.setGravity(Gravity.CENTER_VERTICAL);

        final android.widget.FrameLayout box = new android.widget.FrameLayout(host);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                Ui.dp(host, 17), Ui.dp(host, 17));
        blp.rightMargin = Ui.dp(host, 8);
        box.setLayoutParams(blp);
        box.setBackground(Ui.stroke(t.done ? Ui.GREEN : Ui.SUB, t.done ? Ui.GREEN : Ui.LINE, 9, host));
        if (t.done) {
            Ic ic = new Ic(host, Ic.CHECK, Ui.dp(host, 11), 0xFFFFFFFF);
            android.widget.FrameLayout.LayoutParams ilp = new android.widget.FrameLayout.LayoutParams(
                    Ui.dp(host, 11), Ui.dp(host, 11));
            ilp.gravity = Gravity.CENTER;
            box.addView(ic, ilp);
        }
        box.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                t.setDone(!t.done);
                refreshTasks();
            }
        });
        row.addView(box);

        LinearLayout texts = Ui.col(host);
        texts.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        TextView name = Ui.text(host, t.title == null || t.title.isEmpty() ? Lang.tr("待办") : t.title,
                11, t.done ? Ui.SUB : Ui.TEXT);
        if (t.done) name.setPaintFlags(name.getPaintFlags() | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
        name.setMaxLines(2);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        texts.addView(name);
        String sub = t.dueText();
        if (t.reminder >= 0 && !t.dueText().isEmpty()) {
            sub = sub + " · " + Lang.tr("提醒");
        }
        TextView subText = Ui.text(host, sub, 8.5f,
                t.due < System.currentTimeMillis() && !t.done ? Ui.RED : Ui.SUB);
        subText.setMaxLines(1);
        texts.addView(subText);
        row.addView(texts);

        card.addView(row);
        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent i = new Intent(host, TaskEditActivity.class);
                i.putExtra("id", t.id);
                host.startActivity(i);
            }
        });
        card.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                Lang.builder(host).setTitle(Lang.tr("删除待办"))
                        .setMessage(t.title)
                        .setPositiveButton(Lang.tr("删除"), new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int w) {
                                t.delete();
                                refreshTasks();
                            }
                        })
                        .setNegativeButton(Lang.tr("取消"), null)
                        .show();
                return true;
            }
        });
        return card;
    }

    /** 跳到指定年月日：可直接输入，年份不设上下限（1–9999）。 */
    private void jumpDialog() {
        final EditText[] eds = new EditText[3];
        LinearLayout box = Ui.col(host);
        box.setPadding(Ui.dp(host, 12), Ui.dp(host, 4), Ui.dp(host, 12), 0);
        String[] units = {Lang.tr("年"), Lang.tr("月"), Lang.tr("日")};
        int[] init = {TimeU.year(selected), TimeU.month1(selected), TimeU.day(selected)};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            LinearLayout row = Ui.row(host);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, Ui.dp(host, 3), 0, Ui.dp(host, 3));

            TextView minus = Ui.chip(host, "−");
            minus.setGravity(Gravity.CENTER);
            minus.setPadding(Ui.dp(host, 9), Ui.dp(host, 4), Ui.dp(host, 9), Ui.dp(host, 4));
            minus.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { bumpYmd(eds, idx, -1); }
            });
            row.addView(minus);

            EditText ed = new EditText(host);
            ed.setText(String.valueOf(init[i]));
            ed.setTextColor(Ui.TEXT);
            ed.setTextSize(13 * Ui.getFontScale(host));
            ed.setGravity(Gravity.CENTER);
            ed.setSingleLine(true);
            ed.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
            ed.setBackgroundColor(0x00000000);
            ed.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            eds[i] = ed;
            row.addView(ed);

            TextView plus = Ui.chip(host, "+");
            plus.setGravity(Gravity.CENTER);
            plus.setPadding(Ui.dp(host, 9), Ui.dp(host, 4), Ui.dp(host, 9), Ui.dp(host, 4));
            plus.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { bumpYmd(eds, idx, 1); }
            });
            row.addView(plus);

            TextView unit = Ui.text(host, units[i], 9.5f, Ui.SUB);
            unit.setPadding(Ui.dp(host, 5), 0, 0, 0);
            row.addView(unit);
            box.addView(row);
        }
        TextView hint = Ui.text(host, Lang.tr("可直接输入年份，如 2030 / 1980"), 8.5f, Ui.SUB);
        hint.setPadding(Ui.dp(host, 2), Ui.dp(host, 4), 0, 0);
        box.addView(hint);

        new android.app.AlertDialog.Builder(host)
                .setTitle(Lang.tr("跳到日期"))
                .setView(box)
                .setPositiveButton(Lang.tr("确定"), new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        int y = clampInt(readInt(eds[0], TimeU.year(selected)), 1, 9999);
                        int m = clampInt(readInt(eds[1], TimeU.month1(selected)), 1, 12);
                        int day = clampInt(readInt(eds[2], TimeU.day(selected)), 1, 31);
                        long target = TimeU.at(y, m, day, 0, 0);
                        selected = TimeU.startOfDay(target);
                        grid.setMonth(TimeU.year(selected), TimeU.month1(selected));
                        grid.setSelected(selected);
                        weekAnchor = 0;
                        afterMonthChange();
                        if (mode == 1) refreshWeek();
                        refreshAgenda();
                    }
                })
                .setNegativeButton(Lang.tr("取消"), null)
                .show();
    }

    private int readInt(EditText e, int def) {
        try {
            String s = e.getText().toString().trim();
            return s.isEmpty() ? def : Integer.parseInt(s);
        } catch (Throwable x) {
            return def;
        }
    }

    private int clampInt(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    /** 年 / 月 / 日步进，跨月跨年自动进位，年份范围 1–9999。 */
    private void bumpYmd(EditText[] eds, int field, int delta) {
        int y = clampInt(readInt(eds[0], 2026), 1, 9999);
        int m = clampInt(readInt(eds[1], 1), 1, 12);
        int d = clampInt(readInt(eds[2], 1), 1, 31);
        if (field == 0) {
            y = clampInt(y + delta, 1, 9999);
        } else if (field == 1) {
            m += delta;
            if (m < 1) { m = 12; y = clampInt(y - 1, 1, 9999); }
            if (m > 12) { m = 1; y = clampInt(y + 1, 1, 9999); }
        } else {
            int max = TimeU.daysInMonth(y, m);
            d += delta;
            if (d < 1) {
                m--;
                if (m < 1) { m = 12; y = clampInt(y - 1, 1, 9999); }
                d = TimeU.daysInMonth(y, m);
            } else if (d > max) {
                d = 1;
                m++;
                if (m > 12) { m = 1; y = clampInt(y + 1, 1, 9999); }
            }
        }
        eds[0].setText(String.valueOf(y));
        eds[1].setText(String.valueOf(m));
        eds[2].setText(String.valueOf(d));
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
