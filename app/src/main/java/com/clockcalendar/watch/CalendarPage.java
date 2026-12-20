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
    private TextView segTasks;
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
                        if (mode == 2) addTask(selected);
                        else addEvent(mode == 1 ? TimeU.startOfDay(System.currentTimeMillis()) : selected);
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
        segTasks = Ui.segment(host, Lang.tr("待办"));
        LinearLayout.LayoutParams s1 = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        s1.rightMargin = Ui.dp(host, 3);
        seg.addView(segMonth, s1);
        LinearLayout.LayoutParams s2 = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        s2.rightMargin = Ui.dp(host, 3);
        seg.addView(segAgenda, s2);
        seg.addView(segTasks, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        segMonth.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                setMode(0);
            }
        });
        segAgenda.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                setMode(1);
            }
        });
        segTasks.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                setMode(2);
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
        if (agendaAll != null) agendaAll.setVisibility(m == 1 ? View.VISIBLE : View.GONE);
        if (agendaAllTitle != null) agendaAllTitle.setVisibility(m == 1 ? View.VISIBLE : View.GONE);
        if (agendaList != null && agendaList.getParent() != null) {
            ((View) agendaList.getParent()).setVisibility(m == 0 ? View.VISIBLE : View.GONE);
        }
        if (tasksCard != null) tasksCard.setVisibility(m == 2 ? View.VISIBLE : View.GONE);
        Ui.selectSegment(segMonth, m == 0, host);
        Ui.selectSegment(segAgenda, m == 1, host);
        Ui.selectSegment(segTasks, m == 2, host);
        if (m == 1) refreshAgendaAll();
        else if (m == 2) refreshTasks();
        else refreshAll();
    }

    private void shiftMonth(int dir) {
        grid.setMonth(grid.year(), grid.month() + dir);
        afterMonthChange();
    }

    @Override void onShow() {
        Ui.applyTheme(host);
        setMode(mode);
        if (mode == 2) refreshTasks();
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

        agendaTitle.setText(TimeU.dateWeek(host, selected) + (events.isEmpty() ? ""
                : " · " + Lang.f("%d 个日程", events.size())));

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
                    setMode(2);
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

    /** 跳到指定年月日。 */
    private void jumpDialog() {
        final long[] pick = new long[] {selected};
        LinearLayout box = Ui.col(host);
        box.setPadding(Ui.dp(host, 14), Ui.dp(host, 8), Ui.dp(host, 14), 0);
        final TextView[] labels = new TextView[3];
        String[] titles = {Lang.tr("年"), Lang.tr("月"), Lang.tr("日")};
        final int[] units = {0, 1, 2};
        for (int i = 0; i < 3; i++) {
            LinearLayout row = Ui.row(host);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, Ui.dp(host, 5), 0, Ui.dp(host, 5));
            final int idx = i;
            TextView minus = Ui.chip(host, "−");
            minus.setGravity(Gravity.CENTER);
            minus.setPadding(Ui.dp(host, 10), Ui.dp(host, 4), Ui.dp(host, 10), Ui.dp(host, 4));
            minus.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    pick[0] = shiftPick(pick[0], idx, -1);
                    labels[idx].setText(fieldText(pick[0], idx));
                }
            });
            row.addView(minus);
            TextView value = Ui.bold(host, fieldText(pick[0], i), 13, Ui.TEXT);
            value.setGravity(Gravity.CENTER);
            value.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            labels[i] = value;
            row.addView(value);
            TextView plus = Ui.chip(host, "+");
            plus.setGravity(Gravity.CENTER);
            plus.setPadding(Ui.dp(host, 10), Ui.dp(host, 4), Ui.dp(host, 10), Ui.dp(host, 4));
            plus.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    pick[0] = shiftPick(pick[0], idx, 1);
                    labels[idx].setText(fieldText(pick[0], idx));
                }
            });
            row.addView(plus);
            TextView unit = Ui.text(host, titles[i], 9.5f, Ui.SUB);
            unit.setPadding(Ui.dp(host, 5), 0, 0, 0);
            row.addView(unit);
            box.addView(row);
        }
        new android.app.AlertDialog.Builder(host)
                .setTitle(Lang.tr("跳到日期"))
                .setView(box)
                .setPositiveButton(Lang.tr("确定"), new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        selected = TimeU.startOfDay(pick[0]);
                        grid.setMonth(TimeU.year(selected), TimeU.month1(selected));
                        grid.setSelected(selected);
                        afterMonthChange();
                    }
                })
                .setNegativeButton(Lang.tr("取消"), null)
                .show();
    }

    private long shiftPick(long ms, int field, int delta) {
        int y = TimeU.year(ms), m = TimeU.month1(ms), d = TimeU.day(ms);
        if (field == 0) {
            y += delta;
            int max = TimeU.daysInMonth(y, m);
            if (d > max) d = max;
        } else if (field == 1) {
            m += delta;
            if (m < 1) { m = 12; y--; }
            if (m > 12) { m = 1; y++; }
            int max = TimeU.daysInMonth(y, m);
            if (d > max) d = max;
        } else {
            d += delta;
            int max = TimeU.daysInMonth(y, m);
            if (d < 1) {
                m--;
                if (m < 1) { m = 12; y--; }
                d = TimeU.daysInMonth(y, m);
            } else if (d > max) {
                d = 1;
                m++;
                if (m > 12) { m = 1; y++; }
            }
        }
        return TimeU.at(y, m, d, 0, 0);
    }

    private String fieldText(long ms, int field) {
        if (field == 0) return String.valueOf(TimeU.year(ms));
        if (field == 1) return Lang.month(TimeU.month1(ms));
        return String.valueOf(TimeU.day(ms));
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
