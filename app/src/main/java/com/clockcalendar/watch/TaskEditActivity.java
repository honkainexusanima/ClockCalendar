package com.clockcalendar.watch;

import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** 待办编辑：标题、到期日与时间、提醒、备注、完成、删除。 */
public class TaskEditActivity extends BaseActivity {
    private Task task;
    private boolean isNew;

    private TextView dateText;
    private TextView timeText;
    private TextView doneLabel;
    private EditText titleEdit;
    private EditText noteEdit;
    private SwitchView doneSw;

    private final List<TextView> reminderChips = new ArrayList<>();
    private static final int[] REMINDERS = {-1, 0, 10, 30, 60, 1440};

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        int id = getIntent().getIntExtra("id", 0);
        task = id == 0 ? null : Task.byId(id);
        isNew = task == null;
        if (task == null) {
            long day = getIntent().getLongExtra("date", System.currentTimeMillis());
            task = Task.create(day);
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
            @Override public void onClick(View v) { finish(); }
        });
        bar.addView(cancel);

        TextView title = Ui.bold(this, isNew ? Lang.tr("新建待办") : Lang.tr("编辑待办"), 13, Ui.TEXT);
        title.setGravity(Gravity.CENTER);
        title.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        bar.addView(title);

        TextView save = Ui.bold(this, Lang.tr("保存"), 12, Ui.ACCENT);
        save.setPadding(dp(6), dp(4), dp(4), dp(4));
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { saveAndExit(); }
        });
        bar.addView(save);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        LinearLayout content = Ui.page(this);
        scroll.addView(content);

        // 标题
        LinearLayout titleCard = Ui.card(this, 10);
        content.addView(titleCard);
        titleEdit = new EditText(this);
        titleEdit.setText(task.title);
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

        // 完成
        if (!isNew) {
            LinearLayout doneCard = Ui.card(this, 0);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            dlp.topMargin = dp(7);
            content.addView(doneCard, dlp);
            LinearLayout row = Ui.row(this);
            row.setPadding(dp(10), dp(9), dp(9), dp(9));
            doneLabel = Ui.text(this, Lang.tr("已完成"), 11, Ui.TEXT);
            doneLabel.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            row.addView(doneLabel);
            doneSw = new SwitchView(this, task.done);
            doneSw.setOnChange(new SwitchView.OnChange() {
                @Override public void onChange(boolean checked) {
                    task.done = checked;
                    updateDoneLabel();
                }
            });
            row.addView(doneSw);
            doneCard.addView(row);
        }

        // 到期
        content.addView(Ui.section(this, Lang.tr("到期")));
        LinearLayout dueCard = Ui.card(this, 0);
        content.addView(dueCard);

        LinearLayout dateRow = Ui.row(this);
        dateRow.setPadding(dp(4), dp(6), dp(4), dp(6));
        dateRow.setGravity(Gravity.CENTER_VERTICAL);
        dateRow.addView(step("−1", new Runnable() {
            @Override public void run() { shiftDay(-1); }
        }));
        dateText = Ui.bold(this, "", 12, Ui.TEXT);
        dateText.setGravity(Gravity.CENTER);
        dateText.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        dateRow.addView(dateText);
        dateRow.addView(step("+1", new Runnable() {
            @Override public void run() { shiftDay(1); }
        }));
        dueCard.addView(dateRow);
        dueCard.addView(Ui.divider(this));

        LinearLayout timeRow = Ui.row(this);
        timeRow.setPadding(dp(4), dp(6), dp(4), dp(6));
        timeRow.setGravity(Gravity.CENTER_VERTICAL);
        timeRow.addView(step("−15", new Runnable() {
            @Override public void run() { shiftTime(-15); }
        }));
        timeText = Ui.number(this, "", 14, Ui.TEXT);
        timeText.setGravity(Gravity.CENTER);
        timeText.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        timeRow.addView(timeText);
        timeRow.addView(step("+15", new Runnable() {
            @Override public void run() { shiftTime(15); }
        }));
        dueCard.addView(timeRow);

        // 提醒
        content.addView(Ui.section(this, Lang.tr("提醒")));
        LinearLayout remCard = Ui.card(this, 8);
        content.addView(remCard);
        LinearLayout remWrap = Ui.row(this);
        for (int i = 0; i < REMINDERS.length; i++) {
            final int value = REMINDERS[i];
            TextView chip = Ui.chip(this, reminderLabel(value));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            lp.rightMargin = dp(3);
            lp.bottomMargin = dp(3);
            remWrap.addView(chip, lp);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    task.reminder = value;
                    refreshReminders();
                }
            });
            reminderChips.add(chip);
            if (i == 2) {
                remCard.addView(remWrap);
                remWrap = Ui.row(this);
            }
        }
        remCard.addView(remWrap);

        // 备注
        content.addView(Ui.section(this, Lang.tr("备注")));
        LinearLayout noteCard = Ui.card(this, 9);
        content.addView(noteCard);
        noteEdit = new EditText(this);
        noteEdit.setText(task.note);
        noteEdit.setHint(Lang.tr("备注"));
        noteEdit.setHintTextColor(Ui.SUB);
        noteEdit.setTextColor(Ui.TEXT);
        noteEdit.setTextSize(11 * Ui.getFontScale(this));
        noteEdit.setBackgroundColor(0x00000000);
        noteEdit.setMinLines(2);
        noteEdit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        noteCard.addView(noteEdit);

        // 删除
        if (!isNew) {
            Button del = Ui.button(this, Lang.tr("删除待办"));
            del.setTextColor(Ui.RED);
            del.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams delp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            delp.topMargin = dp(10);
            content.addView(del, delp);
            del.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    confirmDelete();
                }
            });
        }

        refreshAll();
    }

    private TextView step(String label, final Runnable run) {
        TextView t = Ui.chip(this, label);
        t.setGravity(Gravity.CENTER);
        t.setMinWidth(dp(38));
        t.setPadding(dp(6), dp(5), dp(6), dp(5));
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { run.run(); }
        });
        return t;
    }

    private String reminderLabel(int value) {
        if (value < 0) return Lang.tr("不提醒");
        if (value == 0) return Lang.tr("准时");
        if (value == 1440) return "1 " + Lang.tr("天");
        if (value >= 60) return (value / 60) + " " + Lang.tr("小时");
        return value + " " + Lang.tr("分钟");
    }

    private void shiftDay(int days) {
        long d = task.due + days * 86400000L;
        task.due = TimeU.at(TimeU.year(d), TimeU.month1(d), TimeU.day(d),
                TimeU.hour(task.due), TimeU.minute(task.due));
        refreshAll();
    }

    private void shiftTime(int minutes) {
        long d = task.due + minutes * 60000L;
        long day = TimeU.startOfDay(d);
        task.due = TimeU.at(TimeU.year(day), TimeU.month1(day), TimeU.day(day),
                TimeU.hour(d), TimeU.minute(d));
        refreshAll();
    }

    private void refreshAll() {
        dateText.setText(TimeU.dateWeek(this, task.due));
        timeText.setText(TimeU.hm(this, task.due));
        refreshReminders();
        updateDoneLabel();
    }

    private void refreshReminders() {
        for (int i = 0; i < reminderChips.size() && i < REMINDERS.length; i++) {
            Ui.selectChip(reminderChips.get(i), task.reminder == REMINDERS[i], this);
        }
    }

    private void updateDoneLabel() {
        if (doneLabel == null) return;
        doneLabel.setText(Lang.tr("已完成"));
        doneLabel.setTextColor(task.done ? Ui.GREEN : Ui.TEXT);
    }

    private void confirmDelete() {
        Lang.builder(this).setTitle(Lang.tr("删除待办"))
                .setMessage(Lang.tr("确定删除这个待办？"))
                .setPositiveButton(Lang.tr("删除"), new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        task.delete();
                        finish();
                    }
                })
                .setNegativeButton(Lang.tr("取消"), null)
                .show();
    }

    private void saveAndExit() {
        String t = titleEdit.getText().toString().trim();
        if (t.isEmpty()) {
            Ui.toast(this, Lang.tr("请输入标题"));
            return;
        }
        task.title = t;
        task.note = noteEdit.getText().toString().trim();
        if (doneSw != null) task.done = doneSw.isChecked();
        task.doneAt = task.done ? System.currentTimeMillis() : 0;
        task.save();
        finish();
    }
}
