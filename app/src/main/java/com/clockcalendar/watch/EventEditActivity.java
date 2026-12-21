package com.clockcalendar.watch;

import android.Manifest;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** 日程编辑：标题、时间、全天、提醒（含自定义）、重复、颜色、写入系统日历、备注。 */
public class EventEditActivity extends BaseActivity {
    private Event event;
    private boolean isNew;

    private TextView dateText;
    private TextView timeText;
    private TextView repeatHint;
    private TextView systemHint;
    private TextView calendarValue;
    private TextView customReminderValue;
    private EditText titleEdit;
    private EditText noteEdit;
    private EditText locationEdit;
    private SwitchView allDaySw;
    private SwitchView systemSw;
    private LinearLayout customReminderRow;

    private final List<TextView> reminderChips = new ArrayList<>();
    private final List<TextView> repeatChips = new ArrayList<>();
    private final List<android.widget.FrameLayout> colorDots = new ArrayList<>();
    private static final int[] REMINDERS = {-1, 0, 5, 10, 30, 60, 1440};
    private static final int[] REPEATS = {0, 1, 2, 3, 4};

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        int id = getIntent().getIntExtra("id", 0);
        event = id == 0 ? null : Event.byId(id);
        isNew = event == null;
        if (event == null) {
            long day = getIntent().getLongExtra("date", System.currentTimeMillis());
            long base = TimeU.startOfDay(day);
            long now = System.currentTimeMillis();
            int hour = TimeU.hour(now) + 1;
            if (hour > 23) hour = 23;
            int minute = TimeU.sameDay(day, now) ? (TimeU.minute(now) / 15) * 15 : 0;
            event = Event.create(TimeU.at(TimeU.year(base), TimeU.month1(base), TimeU.day(base),
                    hour, minute));
            event.reminder = 10;
        }
        buildUi();
    }

    private void buildUi() {
        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.BG);
        setContentView(root);

        LinearLayout bar = Ui.row(this);
        bar.setPadding(dp(10), dp(8), dp(10), dp(4));
        root.addView(bar);

        TextView cancel = Ui.text(this, Lang.tr("取消"), 12, Ui.SUB);
        cancel.setPadding(dp(4), dp(4), dp(4), dp(4));
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                finish();
            }
        });
        bar.addView(cancel);

        TextView title = Ui.bold(this, isNew ? Lang.tr("新建日程") : Lang.tr("编辑日程"), 13, Ui.TEXT);
        title.setGravity(Gravity.CENTER);
        title.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        bar.addView(title);

        TextView save = Ui.bold(this, Lang.tr("保存"), 12, Ui.ACCENT);
        save.setPadding(dp(6), dp(4), dp(4), dp(4));
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                saveAndExit();
            }
        });
        bar.addView(save);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout content = Ui.page(this);
        scroll.addView(content);

        // ---------- 标题 ----------
        LinearLayout titleCard = Ui.card(this, 10);
        content.addView(titleCard);
        titleEdit = new EditText(this);
        titleEdit.setText(event.title);
        titleEdit.setHint(Lang.tr("添加标题"));
        titleEdit.setHintTextColor(Ui.SUB);
        titleEdit.setTextColor(Ui.TEXT);
        titleEdit.setTextSize(14 * Ui.getFontScale(this));
        titleEdit.setSingleLine(true);
        titleEdit.setInputType(InputType.TYPE_CLASS_TEXT);
        titleEdit.setBackgroundColor(0x00000000);
        titleEdit.setPadding(0, dp(2), 0, dp(2));
        titleCard.addView(titleEdit);
        titleCard.addView(Ui.text(this, Lang.tr("标题"), 8, Ui.SUB));

        // ---------- 地点 ----------
        LinearLayout locCard = Ui.card(this, 8);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        llp.topMargin = dp(7);
        content.addView(locCard, llp);
        LinearLayout locRow = Ui.row(this);
        locRow.setGravity(Gravity.CENTER_VERTICAL);
        locCard.addView(locRow);
        locationEdit = new EditText(this);
        locationEdit.setText(event.location);
        locationEdit.setHint(Lang.tr("添加地点"));
        locationEdit.setHintTextColor(Ui.SUB);
        locationEdit.setTextColor(Ui.TEXT);
        locationEdit.setTextSize(11 * Ui.getFontScale(this));
        locationEdit.setSingleLine(true);
        locationEdit.setInputType(InputType.TYPE_CLASS_TEXT);
        locationEdit.setBackgroundColor(0x00000000);
        locationEdit.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        locRow.addView(locationEdit);

        // ---------- 时间 ----------
        content.addView(Ui.section(this, Lang.tr("时间")));
        LinearLayout timeCard = Ui.card(this, 0);
        content.addView(timeCard);

        LinearLayout dateRow = Ui.row(this);
        dateRow.setPadding(dp(6), dp(6), dp(6), dp(6));
        timeCard.addView(dateRow);
        dateRow.addView(navButton("‹", new Runnable() {
            @Override public void run() { shiftDate(-1); }
        }, -1));
        dateText = Ui.text(this, "", 11.5f, Ui.TEXT);
        dateText.setGravity(Gravity.CENTER);
        dateText.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        dateRow.addView(dateText);
        dateRow.addView(navButton("›", new Runnable() {
            @Override public void run() { shiftDate(1); }
        }, 1));

        timeCard.addView(Ui.divider(this));

        LinearLayout timeRow = Ui.row(this);
        timeRow.setPadding(dp(6), dp(6), dp(6), dp(6));
        timeCard.addView(timeRow);
        timeRow.addView(navButton("−", new Runnable() {
            @Override public void run() { shiftTime(-15); }
        }, -2));
        timeText = Ui.text(this, "", 12, Ui.TEXT);
        timeText.setGravity(Gravity.CENTER);
        timeText.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        timeRow.addView(timeText);
        timeRow.addView(navButton("+", new Runnable() {
            @Override public void run() { shiftTime(15); }
        }, 1));

        timeCard.addView(Ui.divider(this));

        LinearLayout allDayRow = Ui.row(this);
        allDayRow.setPadding(dp(11), dp(7), dp(9), dp(7));
        timeCard.addView(allDayRow);
        TextView allDayLabel = Ui.text(this, Lang.tr("全天"), 11, Ui.TEXT);
        allDayLabel.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        allDayRow.addView(allDayLabel);
        allDaySw = new SwitchView(this, event.allDay);
        allDaySw.setOnChange(new SwitchView.OnChange() {
            @Override public void onChange(boolean checked) {
                event.allDay = checked;
                if (checked) {
                    event.start = TimeU.startOfDay(event.start);
                    event.end = event.start + 86400000L;
                } else {
                    event.end = event.start + 30 * 60000L;
                }
                refreshTexts();
            }
        });
        allDayRow.addView(allDaySw);

        // ---------- 提醒 ----------
        content.addView(Ui.section(this, Lang.tr("提醒")));
        LinearLayout remRow = Ui.row(this);
        remRow.setGravity(Gravity.CENTER);
        content.addView(remRow);
        for (int i = 0; i < REMINDERS.length; i++) {
            final int value = REMINDERS[i];
            String label = value < 0 ? Lang.tr("不提醒") : (value == 0 ? Lang.tr("准时")
                    : (value < 60 ? Lang.f("%d 分", value)
                    : (value < 1440 ? Lang.f("%d 小时", value / 60) : Lang.tr("1 天"))));
            TextView chip = Ui.chip(this, label);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(26), 1);
            lp.rightMargin = dp(2);
            chip.setTextSize(8.5f * Ui.getFontScale(this));
            remRow.addView(chip, lp);
            reminderChips.add(chip);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    event.reminder = value;
                    refreshChips();
                }
            });
        }

        customReminderRow = Ui.row(this);
        customReminderRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams crlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        crlp.topMargin = dp(5);
        content.addView(customReminderRow, crlp);
        customReminderRow.addView(Ui.text(this, Lang.tr("自定义"), 9, Ui.SUB));
        customReminderRow.addView(stepChip("−5", new Runnable() {
            @Override public void run() {
                event.reminder = Math.max(0, (event.reminder < 0 ? 0 : event.reminder) - 5);
                refreshChips();
            }
        }));
        customReminderValue = Ui.bold(this, "", 10, Ui.ACCENT);
        customReminderValue.setGravity(Gravity.CENTER);
        customReminderValue.setLayoutParams(new LinearLayout.LayoutParams(dp(58), dp(26)));
        customReminderRow.addView(customReminderValue);
        customReminderRow.addView(stepChip("+5", new Runnable() {
            @Override public void run() {
                event.reminder = (event.reminder < 0 ? 0 : event.reminder) + 5;
                refreshChips();
            }
        }));

        // ---------- 重复 ----------
        content.addView(Ui.section(this, Lang.tr("重复")));
        LinearLayout repRow = Ui.row(this);
        repRow.setGravity(Gravity.CENTER);
        content.addView(repRow);
        for (final int rep : REPEATS) {
            TextView chip = Ui.chip(this, TimeU.repeatLabel(rep));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(26), 1);
            lp.rightMargin = dp(2);
            chip.setTextSize(9f * Ui.getFontScale(this));
            repRow.addView(chip, lp);
            repeatChips.add(chip);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    event.repeat = rep;
                    refreshChips();
                }
            });
        }
        repeatHint = Ui.text(this, "", 8.5f, Ui.SUB);
        repeatHint.setPadding(dp(2), dp(4), 0, 0);
        content.addView(repeatHint);

        // ---------- 颜色 ----------
        content.addView(Ui.section(this, Lang.tr("颜色")));
        LinearLayout colors = Ui.row(this);
        content.addView(colors);
        int[] palette = {0xFFF3C56B, 0xFF4EA1FF, 0xFF3ECF8E, 0xFFF3A44B, 0xFFFF6B6B, 0xFF9B86FF};
        for (int i = 0; i < palette.length; i++) {
            final int idx = i;
            android.widget.FrameLayout dot = new android.widget.FrameLayout(this);
            dot.setBackground(Ui.stroke(palette[i], 0x33FFFFFF, 11, this));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(0, dp(26), 1);
            dlp.rightMargin = dp(4);
            colors.addView(dot, dlp);
            android.widget.FrameLayout.LayoutParams clp =
                    new android.widget.FrameLayout.LayoutParams(dp(12), dp(12));
            clp.gravity = Gravity.CENTER;
            dot.addView(new Ic(this, Ic.CHECK, dp(12), 0xFFFFFFFF), clp);
            dot.getChildAt(0).setVisibility(View.GONE);
            colorDots.add(dot);
            dot.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    event.color = idx;
                    refreshColors();
                }
            });
        }

        // ---------- 系统日历 ----------
        content.addView(Ui.section(this, Lang.tr("系统日历")));
        LinearLayout sysCard = Ui.card(this, 0);
        content.addView(sysCard);

        LinearLayout sysRow = Ui.row(this);
        sysRow.setPadding(dp(11), dp(8), dp(9), dp(8));
        sysCard.addView(sysRow);
        LinearLayout sysCol = Ui.col(this);
        sysCol.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        sysCol.addView(Ui.text(this, Lang.tr("同时写入系统日历"), 11, Ui.TEXT));
        systemHint = Ui.text(this, "", 8, Ui.SUB);
        sysCol.addView(systemHint);
        sysRow.addView(sysCol);
        systemSw = new SwitchView(this, event.writeSystem);
        systemSw.setOnChange(new SwitchView.OnChange() {
            @Override public void onChange(boolean checked) {
                if (checked && !SystemCalendar.hasPermission(EventEditActivity.this)) {
                    ask(new String[]{Manifest.permission.READ_CALENDAR,
                            Manifest.permission.WRITE_CALENDAR}, 31);
                    systemSw.setChecked(false);
                    event.writeSystem = false;
                    systemHint.setText(Lang.tr("需要日历权限"));
                    return;
                }
                event.writeSystem = checked;
                refreshTexts();
            }
        });
        sysRow.addView(systemSw);

        sysCard.addView(Ui.divider(this));
        LinearLayout calRow = Ui.row(this);
        calRow.setPadding(dp(11), dp(9), dp(8), dp(9));
        sysCard.addView(calRow);
        TextView calLabel = Ui.text(this, Lang.tr("写入日历"), 11, Ui.TEXT);
        calLabel.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        calRow.addView(calLabel);
        calendarValue = Ui.text(this, "", 9.5f, Ui.SUB);
        calRow.addView(calendarValue);
        TextView arrow = Ui.text(this, "›", 15, Ui.LINE);
        arrow.setPadding(dp(5), 0, 0, 0);
        calRow.addView(arrow);
        calRow.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                chooseCalendar();
            }
        });

        // ---------- 备注 ----------
        content.addView(Ui.section(this, Lang.tr("备注")));
        noteEdit = new EditText(this);
        noteEdit.setText(event.note);
        noteEdit.setHint(Lang.tr("备注"));
        noteEdit.setHintTextColor(Ui.SUB);
        noteEdit.setTextColor(Ui.TEXT);
        noteEdit.setTextSize(11 * Ui.getFontScale(this));
        noteEdit.setMinLines(2);
        noteEdit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        noteEdit.setBackground(Ui.stroke(Ui.CARD, Ui.LINE, 12, this));
        noteEdit.setPadding(dp(10), dp(7), dp(10), dp(7));
        content.addView(noteEdit, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        if (!isNew && !event.system) {
            TextView del = Ui.bold(this, Lang.tr("删除日程"), 12, Ui.RED);
            del.setGravity(Gravity.CENTER);
            del.setPadding(0, dp(10), 0, dp(10));
            del.setBackground(Ui.stroke(Ui.CARD, Ui.LINE, 12, this));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            dlp.topMargin = dp(16);
            content.addView(del, dlp);
            del.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Lang.builder(EventEditActivity.this).setTitle(Lang.tr("删除日程"))
                            .setMessage(Lang.tr("确定删除这个日程？"))
                            .setPositiveButton(Lang.tr("删除"), new android.content.DialogInterface.OnClickListener() {
                                @Override public void onClick(android.content.DialogInterface d, int w) {
                                    event.delete();
                                    finish();
                                }
                            })
                            .setNegativeButton(Lang.tr("取消"), null)
                            .show();
                }
            });
        }

        refreshTexts();
        refreshChips();
        refreshColors();
        refreshCalendarValue();
    }

    private View navButton(String label, final Runnable click, int dir) {
        LinearLayout box = Ui.row(this);
        box.setGravity(Gravity.CENTER);
        box.setLayoutParams(new LinearLayout.LayoutParams(dp(30), dp(30)));
        TextView t = Ui.bold(this, label, dir <= -2 ? 18 : 20, Ui.ACCENT);
        t.setGravity(Gravity.CENTER);
        box.addView(t, new LinearLayout.LayoutParams(dp(30), dp(30)));
        box.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                click.run();
            }
        });
        return box;
    }

    private TextView stepChip(String label, final Runnable click) {
        TextView t = Ui.chip(this, label);
        t.setGravity(Gravity.CENTER);
        t.setLayoutParams(new LinearLayout.LayoutParams(dp(42), dp(26)));
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                click.run();
            }
        });
        return t;
    }

    private void refreshCalendarValue() {
        if (calendarValue == null) return;
        if (!SystemCalendar.readOnlyPermission(this)) {
            calendarValue.setText(Lang.tr("需要日历权限"));
            return;
        }
        if (event.calendarId <= 0) {
            calendarValue.setText(Lang.tr("默认日历"));
            return;
        }
        for (SystemCalendar.Cal cal : SystemCalendar.calendars(this)) {
            if (cal.id == event.calendarId) {
                calendarValue.setText(cal.name);
                return;
            }
        }
        calendarValue.setText(Lang.tr("默认日历"));
    }

    private void chooseCalendar() {
        if (!SystemCalendar.readOnlyPermission(this)) {
            ask(new String[]{Manifest.permission.READ_CALENDAR,
                    Manifest.permission.WRITE_CALENDAR}, 31);
            return;
        }
        final List<SystemCalendar.Cal> cals = SystemCalendar.calendars(this);
        if (cals.isEmpty()) {
            Ui.toast(this, Lang.tr("系统里没有可写日历"));
            return;
        }
        String[] names = new String[cals.size() + 1];
        names[0] = Lang.tr("默认日历");
        for (int i = 0; i < cals.size(); i++) names[i + 1] = cals.get(i).name;
        int checked = 0;
        for (int i = 0; i < cals.size(); i++) if (cals.get(i).id == event.calendarId) checked = i + 1;
        Lang.builder(this).setTitle(Lang.tr("写入日历"))
                .setSingleChoiceItems(names, checked, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        event.calendarId = which == 0 ? 0 : cals.get(which - 1).id;
                        d.dismiss();
                        refreshCalendarValue();
                    }
                })
                .setNegativeButton(Lang.tr("取消"), null)
                .show();
    }

    private void refreshChips() {
        int[] reminders = {-1, 0, 5, 10, 30, 60, 1440};
        boolean preset = false;
        for (int i = 0; i < reminderChips.size() && i < reminders.length; i++) {
            boolean sel = event.reminder == reminders[i];
            if (sel) preset = true;
            Ui.selectChip(reminderChips.get(i), sel, this);
        }
        if (customReminderValue != null) {
            if (event.reminder < 0) customReminderValue.setText(Lang.tr("不提醒"));
            else if (event.reminder == 0) customReminderValue.setText(Lang.tr("准时"));
            else customReminderValue.setText(Lang.f("%d 分", event.reminder));
        }
        for (int i = 0; i < repeatChips.size() && i < REPEATS.length; i++) {
            Ui.selectChip(repeatChips.get(i), event.repeat == REPEATS[i], this);
        }
        if (repeatHint != null && event.repeat == 0) {
            repeatHint.setText(Lang.tr("只发生一次"));
        } else if (repeatHint != null) {
            repeatHint.setText(TimeU.repeatLabel(event.repeat) + " " + TimeU.hm(this, event.start));
        }
    }

    private void refreshColors() {
        for (int i = 0; i < colorDots.size(); i++) {
            android.widget.FrameLayout dot = colorDots.get(i);
            dot.setAlpha(event.color == i ? 1f : 0.55f);
            dot.getChildAt(0).setVisibility(event.color == i ? View.VISIBLE : View.GONE);
        }
    }

    private void refreshTexts() {
        if (dateText != null) dateText.setText(TimeU.dateWeek(this, event.start));
        if (timeText != null) {
            timeText.setText(event.allDay ? Lang.tr("全天") : TimeU.hm(this, event.start)
                    + (event.end > event.start ? " – " + TimeU.hm(this, event.end) : ""));
        }
        if (allDaySw != null && allDaySw.isChecked() != event.allDay) allDaySw.setChecked(event.allDay);
        if (systemHint != null) {
            if (!SystemCalendar.readOnlyPermission(this)) {
                systemHint.setText(Lang.tr("需要日历权限"));
            } else if (!SystemCalendar.writable(this)) {
                systemHint.setText(Lang.tr("系统里没有可写日历"));
            } else if (event.sysId > 0) {
                systemHint.setText(Lang.tr("已写入系统日历"));
            } else {
                systemHint.setText(Lang.tr("写入后由系统提醒"));
            }
        }
    }

    private void shiftDate(int days) {
        event.start = TimeU.plusDays(event.start, days);
        long duration = Math.max(0, event.end - event.start);
        event.end = event.start + (duration > 0 ? duration : 1800000L);
        refreshTexts();
        refreshChips();
    }

    private void shiftTime(int minutes) {
        boolean wasAllDay = event.allDay;
        if (wasAllDay) {
            event.allDay = false;
            allDaySw.setChecked(false);
        }
        event.start += minutes * 60000L;
        if (wasAllDay) {
            event.end = event.start + 1800000L;
        } else {
            long duration = Math.max(0, event.end - event.start);
            event.end = event.start + (duration > 0 ? duration : 1800000L);
        }
        refreshTexts();
        refreshChips();
    }

    private void saveAndExit() {
        String t = titleEdit.getText().toString().trim();
        event.title = t.isEmpty() ? Lang.tr("日程") : t;
        event.note = noteEdit.getText().toString().trim();
        if (locationEdit != null) event.location = locationEdit.getText().toString().trim();
        if (event.end <= event.start) event.end = event.start + 1800000L;
        final java.util.List<Event> clash = clashes();
        if (!clash.isEmpty()) {
            Event other = clash.get(0);
            Lang.builder(this)
                    .setTitle(Lang.tr("时间冲突"))
                    .setMessage(Lang.f("与「%s」（%s）时间重叠，仍要保存吗？",
                            other.title, other.timeText()))
                    .setPositiveButton(Lang.tr("仍然保存"), new android.content.DialogInterface.OnClickListener() {
                        @Override public void onClick(android.content.DialogInterface d, int w) {
                            commit();
                        }
                    })
                    .setNegativeButton(Lang.tr("返回修改"), null)
                    .show();
            return;
        }
        commit();
    }

    /** 同一天内与其它日程（非全天）时间重叠的项。 */
    private java.util.List<Event> clashes() {
        java.util.List<Event> out = new java.util.ArrayList<>();
        if (event.allDay) return out;
        long day = TimeU.startOfDay(event.start);
        for (Event e : Event.onDay(day)) {
            if (e.id == event.id || e.allDay || e.system) continue;
            if (e.start < event.end && e.end > event.start) out.add(e);
        }
        return out;
    }

    private void commit() {
        event.save();
        if (event.writeSystem && event.sysId <= 0) {
            Ui.toast(this, Lang.tr("已保存，但系统日历写入失败（请检查日历权限）"));
        }
        finish();
    }

    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] grant) {
        super.onRequestPermissionsResult(code, perms, grant);
        if (code == 31) {
            boolean ok = SystemCalendar.hasPermission(this);
            if (ok && systemSw != null) {
                event.writeSystem = true;
                systemSw.setChecked(true);
            }
            refreshTexts();
            refreshCalendarValue();
        }
    }
}
