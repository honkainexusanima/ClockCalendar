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

/** 日程编辑：标题、日期时间、全天、重复、提醒与写入系统日历。 */
public class EventEditActivity extends BaseActivity {
    private Event event;
    private boolean isNew;
    private TextView dateText;
    private TextView timeText;
    private TextView repeatHint;
    private TextView systemHint;
    private EditText titleEdit;
    private EditText noteEdit;
    private SwitchView allDaySw;
    private SwitchView systemSw;

    private final List<TextView> reminderChips = new ArrayList<>();
    private final List<TextView> repeatChips = new ArrayList<>();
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
            int minute = TimeU.sameDay(day, now) ? 0 : 0;
            event = Event.create(TimeU.at(TimeU.year(base), TimeU.month1(base), TimeU.day(base), hour, minute));
            event.reminder = 10;
        }
        buildUi();
    }

    private void buildUi() {
        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.BG);
        setContentView(root);

        LinearLayout bar = Ui.row(this);
        bar.setPadding(dp(8), dp(6), dp(8), dp(2));
        root.addView(bar);

        TextView cancel = Ui.text(this, "取消", 12, Ui.SUB);
        cancel.setPadding(dp(4), dp(4), dp(4), dp(4));
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                finish();
            }
        });
        bar.addView(cancel);

        TextView title = Ui.bold(this, isNew ? "新建日程" : "编辑日程", 13, Ui.TEXT);
        title.setGravity(Gravity.CENTER);
        title.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        bar.addView(title);

        TextView save = Ui.bold(this, "保存", 12, Ui.ACCENT);
        save.setPadding(dp(4), dp(4), dp(4), dp(4));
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

        LinearLayout content = Ui.col(this);
        content.setPadding(dp(10), dp(2), dp(10), dp(10));
        scroll.addView(content);

        titleEdit = new EditText(this);
        titleEdit.setText(event.title);
        titleEdit.setHint(Lang.tr("标题"));
        titleEdit.setHintTextColor(Ui.SUB);
        titleEdit.setTextColor(Ui.TEXT);
        titleEdit.setTextSize(14 * Ui.getFontScale(this));
        titleEdit.setSingleLine(true);
        titleEdit.setInputType(InputType.TYPE_CLASS_TEXT);
        titleEdit.setBackgroundColor(0x00000000);
        titleEdit.setPadding(0, dp(6), 0, dp(6));
        content.addView(titleEdit, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        View line = Ui.divider(this);
        content.addView(line, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(0.6f)));

        // 日期
        LinearLayout dateRow = Ui.row(this);
        content.addView(dateRow);
        TextView prev = Ui.bold(this, "‹", 20, Ui.ACCENT);
        prev.setGravity(Gravity.CENTER);
        prev.setLayoutParams(new LinearLayout.LayoutParams(dp(26), dp(30)));
        prev.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                shiftDate(-1);
            }
        });
        dateRow.addView(prev);

        dateText = Ui.text(this, "", 12, Ui.TEXT);
        dateText.setGravity(Gravity.CENTER);
        dateText.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        dateRow.addView(dateText);

        TextView next = Ui.bold(this, "›", 20, Ui.ACCENT);
        next.setGravity(Gravity.CENTER);
        next.setLayoutParams(new LinearLayout.LayoutParams(dp(26), dp(30)));
        next.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                shiftDate(1);
            }
        });
        dateRow.addView(next);

        // 时间
        LinearLayout timeRow = Ui.row(this);
        content.addView(timeRow);
        TextView prevT = Ui.bold(this, "−", 18, Ui.ACCENT);
        prevT.setGravity(Gravity.CENTER);
        prevT.setLayoutParams(new LinearLayout.LayoutParams(dp(26), dp(30)));
        prevT.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                shiftTime(-15);
            }
        });
        timeRow.addView(prevT);

        timeText = Ui.text(this, "", 13, Ui.TEXT);
        timeText.setGravity(Gravity.CENTER);
        timeText.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        timeRow.addView(timeText);

        TextView nextT = Ui.bold(this, "+", 18, Ui.ACCENT);
        nextT.setGravity(Gravity.CENTER);
        nextT.setLayoutParams(new LinearLayout.LayoutParams(dp(26), dp(30)));
        nextT.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                shiftTime(15);
            }
        });
        timeRow.addView(nextT);

        // 全天
        LinearLayout allDayRow = Ui.card(this, 8);
        allDayRow.setOrientation(LinearLayout.HORIZONTAL);
        allDayRow.setGravity(Gravity.CENTER_VERTICAL);
        content.addView(allDayRow);
        TextView allDayLabel = Ui.text(this, "全天", 11, Ui.TEXT);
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

        // 提醒
        content.addView(sectionTitle("提醒"));
        LinearLayout remRow = Ui.row(this);
        remRow.setGravity(Gravity.CENTER);
        content.addView(remRow);
        for (int i = 0; i < REMINDERS.length; i++) {
            final int value = REMINDERS[i];
            String label = value < 0 ? Lang.tr("不提醒") : (value == 0 ? Lang.tr("准时")
                    : (value < 60 ? Lang.f("%d 分钟前", value)
                    : (value < 1440 ? Lang.f("%d 小时前", value / 60) : Lang.f("%d 天前", value / 1440))));
            TextView chip = Ui.chip(this, label);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(24), 1);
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

        // 重复
        content.addView(sectionTitle("重复"));
        LinearLayout repRow = Ui.row(this);
        repRow.setGravity(Gravity.CENTER);
        content.addView(repRow);
        for (final int rep : REPEATS) {
            TextView chip = Ui.chip(this, TimeU.repeatLabel(rep));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(24), 1);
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
        repeatHint = Ui.text(this, "", 9, Ui.SUB);
        repeatHint.setPadding(0, dp(3), 0, 0);
        content.addView(repeatHint);

        // 系统日历
        content.addView(sectionTitle("系统日历"));
        LinearLayout sysRow = Ui.card(this, 8);
        sysRow.setOrientation(LinearLayout.HORIZONTAL);
        sysRow.setGravity(Gravity.CENTER_VERTICAL);
        content.addView(sysRow);
        LinearLayout sysCol = Ui.col(this);
        sysCol.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        sysCol.addView(Ui.text(this, "同时写入系统日历", 10, Ui.TEXT));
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
                    systemHint.setText("需要日历权限");
                    return;
                }
                event.writeSystem = checked;
                refreshTexts();
            }
        });
        sysRow.addView(systemSw);

        // 备注
        content.addView(sectionTitle("备注"));
        noteEdit = new EditText(this);
        noteEdit.setText(event.note);
        noteEdit.setHint(Lang.tr("备注"));
        noteEdit.setHintTextColor(Ui.SUB);
        noteEdit.setTextColor(Ui.TEXT);
        noteEdit.setTextSize(11 * Ui.getFontScale(this));
        noteEdit.setMinLines(2);
        noteEdit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        noteEdit.setBackground(Ui.stroke(Ui.CARD, Ui.LINE, 9, this));
        noteEdit.setPadding(dp(8), dp(6), dp(8), dp(6));
        content.addView(noteEdit, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        if (!isNew && !event.system) {
            TextView del = Ui.bold(this, "删除日程", 12, Ui.RED);
            del.setGravity(Gravity.CENTER);
            del.setPadding(0, dp(10), 0, dp(10));
            del.setBackground(Ui.stroke(Ui.CARD, Ui.LINE, 10, this));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            dlp.topMargin = dp(12);
            content.addView(del, dlp);
            del.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Lang.builder(EventEditActivity.this).setTitle("删除日程")
                            .setMessage("确定删除这个日程？")
                            .setPositiveButton("删除", new android.content.DialogInterface.OnClickListener() {
                                @Override public void onClick(android.content.DialogInterface d, int w) {
                                    event.delete();
                                    finish();
                                }
                            })
                            .setNegativeButton("取消", null)
                            .show();
                }
            });
        }

        refreshTexts();
        refreshChips();
    }

    private TextView sectionTitle(String s) {
        TextView t = Ui.text(this, s, 9, Ui.SUB);
        t.setPadding(0, dp(10), 0, dp(3));
        return t;
    }

    private void refreshChips() {
        int[] reminders = {-1, 0, 5, 10, 30, 60, 1440};
        for (int i = 0; i < reminderChips.size() && i < reminders.length; i++) {
            Ui.selectChip(reminderChips.get(i), event.reminder == reminders[i], this);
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

    private void refreshTexts() {
        dateText.setText(TimeU.dateWeek(this, event.start));
        timeText.setText(event.allDay ? Lang.tr("全天") : TimeU.hm(this, event.start)
                + (event.end > event.start ? " – " + TimeU.hm(this, event.end) : ""));
        if (allDaySw.isChecked() != event.allDay) allDaySw.setChecked(event.allDay);
        if (systemHint != null) {
            if (!SystemCalendar.readOnlyPermission(this)) {
                systemHint.setText("需要日历权限");
            } else if (!SystemCalendar.writable(this)) {
                systemHint.setText("系统里没有可写日历");
            } else if (event.sysId > 0) {
                systemHint.setText("已写入系统日历");
            } else {
                systemHint.setText("写入后由系统提醒");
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
        if (event.end <= event.start) event.end = event.start + 1800000L;
        event.save();
        if (event.writeSystem && event.sysId <= 0) {
            Ui.toast(this, "已保存，但系统日历写入失败（请检查日历权限）");
        }
        finish();
    }

    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] grant) {
        super.onRequestPermissionsResult(code, perms, grant);
        if (code == 31) {
            boolean ok = SystemCalendar.hasPermission(this);
            if (ok) {
                event.writeSystem = true;
                systemSw.setChecked(true);
            }
            refreshTexts();
        }
    }
}
