package com.clockcalendar.watch;

import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** 闹钟编辑：时间、重复、标签、铃声/震动/稍后提醒。 */
public class AlarmEditActivity extends BaseActivity {
    private Alarm alarm;
    private boolean isNew;
    private TextView timeText;
    private final TextView[] dayChips = new TextView[7];
    private final List<TextView> snoozeChips = new ArrayList<>();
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

        TextView title = Ui.bold(this, isNew ? "新建闹钟" : "编辑闹钟", 13, Ui.TEXT);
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

        timeText = Ui.bold(this, "", 42, Ui.TEXT);
        timeText.setGravity(Gravity.CENTER);
        timeText.setIncludeFontPadding(false);
        content.addView(timeText);

        LinearLayout steppers = Ui.row(this);
        steppers.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(6);
        content.addView(steppers, slp);

        steppers.addView(unitControl("时",
                new Runnable() { @Override public void run() { alarm.hour = (alarm.hour + 23) % 24; updateTime(); } },
                new Runnable() { @Override public void run() { alarm.hour = (alarm.hour + 1) % 24; updateTime(); } }));
        View gap = new View(this);
        steppers.addView(gap, new LinearLayout.LayoutParams(dp(12), dp(1)));
        steppers.addView(unitControl("分",
                new Runnable() { @Override public void run() { alarm.minute = (alarm.minute + 59) % 60; updateTime(); } },
                new Runnable() { @Override public void run() { alarm.minute = (alarm.minute + 1) % 60; updateTime(); } }));

        content.addView(sectionTitle("重复"));
        LinearLayout days = Ui.row(this);
        days.setGravity(Gravity.CENTER);
        content.addView(days);
        String[] names = {"日", "一", "二", "三", "四", "五", "六"};
        for (int i = 0; i < 7; i++) {
            final int idx = i;
            TextView chip = Ui.chip(this, names[i]);
            chip.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(26), 1);
            lp.rightMargin = dp(2);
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
        quick.addView(quickChip("仅一次", 0));
        quick.addView(quickChip("每天", 0x7F));
        quick.addView(quickChip("工作日", 0x3E));

        content.addView(sectionTitle("标签"));
        labelEdit = new EditText(this);
        labelEdit.setText(alarm.label == null ? "" : alarm.label);
        labelEdit.setHint(Lang.tr("闹钟"));
        labelEdit.setHintTextColor(Ui.SUB);
        labelEdit.setTextColor(Ui.TEXT);
        labelEdit.setTextSize(12 * Ui.getFontScale(this));
        labelEdit.setSingleLine(true);
        labelEdit.setInputType(InputType.TYPE_CLASS_TEXT);
        labelEdit.setBackground(Ui.stroke(Ui.CARD, Ui.LINE, 9, this));
        labelEdit.setPadding(dp(8), dp(6), dp(8), dp(6));
        content.addView(labelEdit, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        content.addView(sectionTitle("响铃方式"));
        LinearLayout ringRow = Ui.card(this, 8);
        ringRow.setOrientation(LinearLayout.HORIZONTAL);
        ringRow.setGravity(Gravity.CENTER_VERTICAL);
        content.addView(ringRow);
        TextView ringLabel = Ui.text(this, "铃声", 11, Ui.TEXT);
        ringLabel.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        ringRow.addView(ringLabel);
        SwitchView soundSw = new SwitchView(this, alarm.sound);
        soundSw.setOnChange(new SwitchView.OnChange() {
            @Override public void onChange(boolean checked) {
                alarm.sound = checked;
            }
        });
        ringRow.addView(soundSw);

        LinearLayout vibRow = Ui.card(this, 8);
        vibRow.setOrientation(LinearLayout.HORIZONTAL);
        vibRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        vlp.topMargin = dp(5);
        content.addView(vibRow, vlp);
        TextView vibLabel = Ui.text(this, "震动", 11, Ui.TEXT);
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

        content.addView(sectionTitle("稍后提醒"));
        LinearLayout snoozeRow = Ui.row(this);
        content.addView(snoozeRow);
        for (final int min : new int[]{5, 10, 15}) {
            TextView chip = Ui.chip(this, Lang.f("%d 分钟", min));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(26), 1);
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
        refreshSnooze();

        if (!isNew) {
            TextView del = Ui.bold(this, "删除闹钟", 12, Ui.RED);
            del.setGravity(Gravity.CENTER);
            del.setPadding(0, dp(10), 0, dp(10));
            del.setBackground(Ui.stroke(Ui.CARD, Ui.LINE, 10, this));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            dlp.topMargin = dp(12);
            content.addView(del, dlp);
            del.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Lang.builder(AlarmEditActivity.this).setTitle("删除闹钟")
                            .setMessage("确定删除这个闹钟？")
                            .setPositiveButton("删除", new android.content.DialogInterface.OnClickListener() {
                                @Override public void onClick(android.content.DialogInterface d, int w) {
                                    alarm.delete();
                                    finish();
                                }
                            })
                            .setNegativeButton("取消", null)
                            .show();
                }
            });
        }

        updateTime();
        refreshDays();
    }

    private void refreshSnooze() {
        int[] values = {5, 10, 15};
        for (int i = 0; i < snoozeChips.size() && i < values.length; i++) {
            Ui.selectChip(snoozeChips.get(i), alarm.snooze == values[i], this);
        }
    }

    private TextView sectionTitle(String s) {
        TextView t = Ui.text(this, s, 9, Ui.SUB);
        t.setPadding(0, dp(11), 0, dp(4));
        return t;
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
        TextView t = Ui.bold(this, label, 20, Ui.ACCENT);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.stroke(Ui.CARD, Ui.LINE, 10, this));
        t.setLayoutParams(new LinearLayout.LayoutParams(dp(32), dp(34)));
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
            Ui.toast(this, "精确闹钟权限未开启，响铃可能不准时");
        }
        long next = TimeU.nextAlarm(alarm.hour, alarm.minute, alarm.mask, System.currentTimeMillis());
        if (next > 0) {
            Ui.toast(this, Lang.tr("闹钟已设置：") + TimeU.dayLabel(this, next) + " "
                    + TimeU.hm(this, next));
        }
        finish();
    }
}
