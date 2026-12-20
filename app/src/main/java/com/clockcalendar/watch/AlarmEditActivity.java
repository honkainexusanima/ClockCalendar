package com.clockcalendar.watch;

import android.content.Intent;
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

/** 闹钟编辑：时间、重复、标签、铃声、响铃时长、渐强、震动、稍后提醒。 */
public class AlarmEditActivity extends BaseActivity {
    private static final int REQ_SOUND = 41;

    private Alarm alarm;
    private boolean isNew;
    private TextView timeText;
    private TextView soundValue;
    private TextView timeoutHint;
    private final TextView[] dayChips = new TextView[7];
    private final List<TextView> snoozeChips = new ArrayList<>();
    private final List<TextView> timeoutChips = new ArrayList<>();
    private EditText labelEdit;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        int id = getIntent().getIntExtra("id", 0);
        alarm = id == 0 ? null : Alarm.byId(id);
        isNew = alarm == null;
        if (alarm == null) {
            alarm = Alarm.create();
            long now = System.currentTimeMillis();
            alarm.hour = (TimeU.hour(now) + 1) % 24;
            alarm.minute = 0;
            alarm.mask = 0;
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

        TextView title = Ui.bold(this, isNew ? Lang.tr("新建闹钟") : Lang.tr("编辑闹钟"), 13, Ui.TEXT);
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

        // ---------- 时间 ----------
        LinearLayout timeCard = Ui.card(this, 10);
        content.addView(timeCard);
        timeText = Ui.number(this, "", 44, Ui.TEXT);
        timeText.setGravity(Gravity.CENTER);
        timeCard.addView(timeText);

        LinearLayout steppers = Ui.row(this);
        steppers.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(4);
        timeCard.addView(steppers, slp);

        steppers.addView(unitControl(Lang.tr("时"),
                new Runnable() { @Override public void run() { alarm.hour = (alarm.hour + 23) % 24; updateTime(); } },
                new Runnable() { @Override public void run() { alarm.hour = (alarm.hour + 1) % 24; updateTime(); } }));
        steppers.addView(Ui.hgap(this, 10));
        steppers.addView(unitControl(Lang.tr("分"),
                new Runnable() { @Override public void run() { alarm.minute = (alarm.minute + 59) % 60; updateTime(); } },
                new Runnable() { @Override public void run() { alarm.minute = (alarm.minute + 1) % 60; updateTime(); } }));

        // ---------- 重复 ----------
        content.addView(Ui.section(this, Lang.tr("重复")));
        LinearLayout days = Ui.row(this);
        days.setGravity(Gravity.CENTER);
        content.addView(days);
        String[] names = new String[7];
        for (int i = 0; i < 7; i++) names[i] = Lang.week(i);
        for (int i = 0; i < 7; i++) {
            final int idx = i;
            TextView chip = Ui.chip(this, names[i]);
            chip.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(28), 1);
            lp.rightMargin = dp(3);
            days.addView(chip, lp);
            dayChips[i] = chip;
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    alarm.mask ^= (1 << idx);
                    refreshDays();
                }
            });
        }

        LinearLayout quick = Ui.row(this);
        quick.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        qlp.topMargin = dp(5);
        content.addView(quick, qlp);
        quick.addView(quickChip(Lang.tr("仅一次"), 0));
        quick.addView(quickChip(Lang.tr("每天"), 0x7F));
        quick.addView(quickChip(Lang.tr("工作日"), 0x3E));
        quick.addView(quickChip(Lang.tr("周末"), 0x41));

        // ---------- 标签 ----------
        content.addView(Ui.section(this, Lang.tr("标签")));
        labelEdit = new EditText(this);
        labelEdit.setText(alarm.label == null ? "" : alarm.label);
        labelEdit.setHint(Lang.tr("闹钟"));
        labelEdit.setHintTextColor(Ui.SUB);
        labelEdit.setTextColor(Ui.TEXT);
        labelEdit.setTextSize(12 * Ui.getFontScale(this));
        labelEdit.setSingleLine(true);
        labelEdit.setInputType(InputType.TYPE_CLASS_TEXT);
        labelEdit.setBackground(Ui.stroke(Ui.CARD, Ui.LINE, 11, this));
        labelEdit.setPadding(dp(10), dp(7), dp(10), dp(7));
        content.addView(labelEdit, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        // ---------- 声音 ----------
        content.addView(Ui.section(this, Lang.tr("声音")));
        LinearLayout soundCard = Ui.card(this, 0);
        content.addView(soundCard);
        soundValue = Ui.text(this, "", 10, Ui.SUB);
        soundCard.addView(soundRow(Lang.tr("铃声"), soundValue, new View.OnClickListener() {
            @Override public void onClick(View v) {
                pickSound();
            }
        }));

        soundCard.addView(Ui.divider(this));
        LinearLayout vibRow = Ui.row(this);
        vibRow.setPadding(dp(10), dp(7), dp(9), dp(7));
        TextView vibLabel = Ui.text(this, Lang.tr("震动"), 11, Ui.TEXT);
        vibLabel.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        vibRow.addView(vibLabel);
        SwitchView vibSw = new SwitchView(this, alarm.vibrate);
        vibSw.setOnChange(new SwitchView.OnChange() {
            @Override public void onChange(boolean checked) {
                alarm.vibrate = checked;
            }
        });
        vibRow.addView(vibSw);
        soundCard.addView(vibRow);

        soundCard.addView(Ui.divider(this));
        LinearLayout fadeRow = Ui.row(this);
        fadeRow.setPadding(dp(10), dp(7), dp(9), dp(7));
        LinearLayout fadeTexts = Ui.col(this);
        fadeTexts.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        fadeTexts.addView(Ui.text(this, Lang.tr("音量渐强"), 11, Ui.TEXT));
        fadeTexts.addView(Ui.text(this, Lang.tr("由轻到响，20 秒升到最大"), 8.5f, Ui.SUB));
        fadeRow.addView(fadeTexts);
        SwitchView fadeSw = new SwitchView(this, alarm.fade);
        fadeSw.setOnChange(new SwitchView.OnChange() {
            @Override public void onChange(boolean checked) {
                alarm.fade = checked;
            }
        });
        fadeRow.addView(fadeSw);
        soundCard.addView(fadeRow);

        // ---------- 响铃时长 ----------
        content.addView(Ui.section(this, Lang.tr("响铃时长")));
        LinearLayout timeoutRow = Ui.row(this);
        content.addView(timeoutRow);
        int[] outs = {0, 5, 10, 15, 30};
        for (final int min : outs) {
            TextView chip = Ui.chip(this, min == 0 ? Lang.tr("一直响")
                    : Lang.f("%d 分钟", min));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(27), 1);
            lp.rightMargin = dp(3);
            timeoutRow.addView(chip, lp);
            timeoutChips.add(chip);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    alarm.timeout = min;
                    refreshTimeout();
                }
            });
        }
        timeoutHint = Ui.text(this, Lang.tr("到时间自动停止响铃，避免吵到别人"), 8.5f, Ui.SUB);
        timeoutHint.setPadding(dp(2), dp(4), 0, 0);
        content.addView(timeoutHint);

        // ---------- 稍后提醒 ----------
        content.addView(Ui.section(this, Lang.tr("稍后提醒")));
        LinearLayout snoozeRow = Ui.row(this);
        content.addView(snoozeRow);
        int[] sns = {5, 10, 15, 30};
        for (final int min : sns) {
            TextView chip = Ui.chip(this, Lang.f("%d 分钟", min));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(27), 1);
            lp.rightMargin = dp(3);
            snoozeRow.addView(chip, lp);
            snoozeChips.add(chip);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    alarm.snooze = min;
                    refreshSnooze();
                }
            });
        }

        if (!isNew) {
            TextView del = Ui.bold(this, Lang.tr("删除闹钟"), 12, Ui.RED);
            del.setGravity(Gravity.CENTER);
            del.setPadding(0, dp(10), 0, dp(10));
            del.setBackground(Ui.stroke(Ui.CARD, Ui.LINE, 12, this));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            dlp.topMargin = dp(16);
            content.addView(del, dlp);
            del.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Lang.builder(AlarmEditActivity.this).setTitle(Lang.tr("删除闹钟"))
                            .setMessage(Lang.tr("确定删除这个闹钟？"))
                            .setPositiveButton(Lang.tr("删除"), new android.content.DialogInterface.OnClickListener() {
                                @Override public void onClick(android.content.DialogInterface d, int w) {
                                    alarm.delete();
                                    finish();
                                }
                            })
                            .setNegativeButton(Lang.tr("取消"), null)
                            .show();
                }
            });
        }

        updateTime();
        refreshDays();
        refreshTimeout();
        refreshSnooze();
        refreshSound();
    }

    private LinearLayout soundRow(String label, TextView value, View.OnClickListener click) {
        LinearLayout row = Ui.row(this);
        row.setPadding(dp(10), dp(8), dp(9), dp(8));
        TextView t = Ui.text(this, label, 11, Ui.TEXT);
        t.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        row.addView(t);
        row.addView(value);
        TextView arrow = Ui.text(this, "›", 15, Ui.LINE);
        arrow.setPadding(dp(5), 0, 0, 0);
        row.addView(arrow);
        row.setOnClickListener(click);
        return row;
    }

    private void pickSound() {
        Intent i = new Intent(this, RingtoneActivity.class);
        startActivityForResult(i, REQ_SOUND);
    }

    @Override protected void onActivityResult(int req, int result, Intent data) {
        super.onActivityResult(req, result, data);
        if (req != REQ_SOUND || result != RESULT_OK || data == null) return;
        String uri = data.getStringExtra(RingtoneActivity.EXTRA_URI);
        String name = data.getStringExtra(RingtoneActivity.EXTRA_NAME);
        alarm.soundUri = uri == null ? "" : uri;
        alarm.soundName = name == null ? "" : name;
        alarm.sound = true;
        refreshSound();
    }

    private void refreshSound() {
        if (soundValue == null) return;
        if (!alarm.sound) soundValue.setText(Lang.tr("静音"));
        else if (alarm.soundName == null || alarm.soundName.isEmpty())
            soundValue.setText(Lang.tr("系统默认"));
        else soundValue.setText(alarm.soundName);
    }

    private void refreshTimeout() {
        int[] outs = {0, 5, 10, 15, 30};
        for (int i = 0; i < timeoutChips.size() && i < outs.length; i++) {
            Ui.selectChip(timeoutChips.get(i), alarm.timeout == outs[i], this);
        }
        if (timeoutHint != null) {
            timeoutHint.setText(alarm.timeout == 0 ? Lang.tr("会一直响，需要手动停止")
                    : Lang.tr("到时间自动停止响铃，避免吵到别人"));
        }
    }

    private void refreshSnooze() {
        int[] values = {5, 10, 15, 30};
        for (int i = 0; i < snoozeChips.size() && i < values.length; i++) {
            Ui.selectChip(snoozeChips.get(i), alarm.snooze == values[i], this);
        }
    }

    /** [−] 单位 [+] 一组加减控件。 */
    private View unitControl(String unit, final Runnable minus, final Runnable plus) {
        LinearLayout row = Ui.row(this);
        TextView m = stepButton("−");
        m.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                minus.run();
            }
        });
        TextView label = Ui.text(this, unit, 10, Ui.SUB);
        label.setGravity(Gravity.CENTER);
        label.setLayoutParams(new LinearLayout.LayoutParams(dp(20), dp(34)));
        TextView p = stepButton("+");
        p.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                plus.run();
            }
        });
        row.addView(m);
        row.addView(label);
        row.addView(p);
        return row;
    }

    private TextView stepButton(String label) {
        TextView t = Ui.bold(this, label, 19, Ui.ACCENT);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.stroke(Ui.CARD, Ui.LINE, 11, this));
        t.setLayoutParams(new LinearLayout.LayoutParams(dp(34), dp(34)));
        return t;
    }

    private View quickChip(String label, final int mask) {
        TextView t = Ui.chip(this, label);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(24));
        lp.rightMargin = dp(4);
        t.setLayoutParams(lp);
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                alarm.mask = mask;
                refreshDays();
            }
        });
        return t;
    }

    private void updateTime() {
        if (timeText != null) timeText.setText(TimeU.hm(this, alarm.hour, alarm.minute));
    }

    private void refreshDays() {
        for (int i = 0; i < 7; i++) {
            Ui.selectChip(dayChips[i], (alarm.mask & (1 << i)) != 0, this);
        }
    }

    private void saveAndExit() {
        String label = labelEdit == null ? "" : labelEdit.getText().toString().trim();
        alarm.label = label;
        alarm.enabled = true;
        alarm.save();
        if (!AlarmScheduler.canExact(this)) {
            Ui.toast(this, Lang.tr("精确闹钟权限未开启，响铃可能不准时"));
        }
        long next = TimeU.nextAlarm(alarm.hour, alarm.minute, alarm.mask, System.currentTimeMillis());
        if (next > 0) {
            Ui.toast(this, Lang.tr("闹钟已设置：") + TimeU.dayLabel(this, next) + " "
                    + TimeU.hm(this, next));
        }
        finish();
    }
}
