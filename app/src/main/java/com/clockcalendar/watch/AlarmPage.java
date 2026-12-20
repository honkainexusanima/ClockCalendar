package com.clockcalendar.watch;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/** 闹钟页：卡片式列表（时间、重复、倒计时、开关），长按删除。 */
public class AlarmPage extends MainActivity.Page {
    private LinearLayout list;
    private TextView summary;

    public AlarmPage(MainActivity h) {
        super(h);
    }

    @Override View build() {
        ScrollView scroll = new ScrollView(host);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout root = Ui.page(host);
        scroll.addView(root);

        root.addView(Ui.header(host, Lang.tr("闹钟"), "",
                Ui.iconAction(host, Ic.PLUS, Ui.ACCENT, new Runnable() {
                    @Override public void run() {
                        add();
                    }
                })));

        summary = Ui.text(host, "", 9.5f, Ui.SUB);
        summary.setPadding(Ui.dp(host, 2), 0, 0, Ui.dp(host, 7));
        root.addView(summary);

        list = Ui.col(host);
        root.addView(list);
        return scroll;
    }

    private void add() {
        host.startActivity(new Intent(host, AlarmEditActivity.class));
    }

    @Override void onShow() {
        Ui.applyTheme(host);
        refresh();
    }

    @Override void tick() {
        long next = AlarmScheduler.nextTrigger();
        if (summary == null) return;
        if (next <= 0) {
            summary.setText(Lang.tr("当前没有启用的闹钟"));
        } else {
            summary.setText(Lang.tr("下一个闹钟") + " "
                    + TimeU.dayLabel(host, next) + " " + TimeU.hm(host, next)
                    + " · " + Lang.f("还有 %s",
                    TimeU.duration(host, next - System.currentTimeMillis())));
        }
        // 每秒只刷新第一条卡片上的倒计时文案，避免整页重建
        if (list != null && list.getChildCount() > 0 && list.getChildAt(0).getTag() instanceof TextView) {
            List<Alarm> alarms = Alarm.all();
            if (!alarms.isEmpty() && alarms.get(0).enabled) {
                Alarm a = alarms.get(0);
                ((TextView) list.getChildAt(0).getTag()).setText(a.untilText());
            }
        }
    }

    private void refresh() {
        if (list == null) return;
        list.removeAllViews();
        List<Alarm> alarms = Alarm.all();
        tick();
        if (alarms.isEmpty()) {
            LinearLayout card = Ui.card(host, 12);
            LinearLayout box = Ui.col(host);
            box.setGravity(Gravity.CENTER);
            box.setPadding(0, Ui.dp(host, 8), 0, Ui.dp(host, 8));
            Ic ic = new Ic(host, Ic.BELL, Ui.dp(host, 30), Ui.SUB);
            box.addView(ic, new LinearLayout.LayoutParams(Ui.dp(host, 30), Ui.dp(host, 30)));
            TextView t = Ui.text(host, Lang.tr("还没有闹钟"), 11, Ui.TEXT);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Ui.dp(host, 6), 0, 0);
            box.addView(t);
            TextView s = Ui.text(host, Lang.tr("点右上角 + 新建一个闹钟"), 9, Ui.SUB);
            s.setGravity(Gravity.CENTER);
            box.addView(s);
            TextView btn = Ui.primaryButton(host, Lang.tr("新建闹钟"));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            blp.topMargin = Ui.dp(host, 9);
            blp.gravity = Gravity.CENTER_HORIZONTAL;
            btn.setLayoutParams(blp);
            btn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    add();
                }
            });
            box.addView(btn);
            card.addView(box);
            list.addView(card);
            return;
        }
        for (int i = 0; i < alarms.size(); i++) {
            final Alarm a = alarms.get(i);
            list.addView(alarmCard(a, i == 0));
        }
    }

    private LinearLayout alarmCard(final Alarm a, boolean first) {
        LinearLayout card = Ui.row(host);
        card.setBackground(Ui.glass(host, 15));
        card.setPadding(Ui.dp(host, 10), Ui.dp(host, 8), Ui.dp(host, 8), Ui.dp(host, 8));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = Ui.dp(host, 6);
        card.setLayoutParams(clp);
        if (!a.enabled) card.setAlpha(0.55f);

        LinearLayout col = Ui.col(host);
        col.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        LinearLayout timeRow = Ui.row(host);
        TextView time = Ui.number(host, a.timeText(), 24, a.enabled ? Ui.TEXT : Ui.SUB);
        timeRow.addView(time);
        if (a.hasRepeat()) {
            TextView repeat = Ui.text(host, TimeU.daysLabel(a.mask), 8.5f, Ui.ACCENT);
            repeat.setPadding(Ui.dp(host, 6), Ui.dp(host, 6), 0, 0);
            repeat.setMaxLines(1);
            timeRow.addView(repeat);
        }
        col.addView(timeRow);

        StringBuilder sub = new StringBuilder();
        if (a.label != null && !a.label.isEmpty()) sub.append(a.label);
        if (!a.sound) sub.append(sub.length() > 0 ? " · " : "").append(Lang.tr("静音"));
        TextView subText = Ui.text(host, sub.toString(), 8.5f, Ui.SUB);
        if (sub.length() > 0) col.addView(subText);

        TextView until = Ui.text(host, a.untilText(), 8.5f, a.enabled ? Ui.GOLD : Ui.SUB);
        until.setPadding(0, Ui.dp(host, 2), 0, 0);
        col.addView(until);
        if (first) card.setTag(until);

        card.addView(col);

        SwitchView sw = new SwitchView(host, a.enabled);
        sw.setOnChange(new SwitchView.OnChange() {
            @Override public void onChange(boolean checked) {
                a.enabled = checked;
                a.save();
                if (checked) {
                    long t = AlarmScheduler.nextTrigger();
                    if (t > 0) {
                        Ui.toast(host, Lang.tr("已开启，") + TimeU.dayLabel(host, t) + " "
                                + TimeU.hm(host, t));
                    }
                }
                refresh();
            }
        });
        card.addView(sw);

        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent i = new Intent(host, AlarmEditActivity.class);
                i.putExtra("id", a.id);
                host.startActivity(i);
            }
        });
        card.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                showMenu(a);
                return true;
            }
        });
        return card;
    }

    /** 长按菜单：跳过下一次 / 删除。 */
    private void showMenu(final Alarm a) {
        final String[] items = {Lang.tr("跳过下一次"), Lang.tr("删除闹钟")};
        new android.app.AlertDialog.Builder(host)
                .setTitle(TimeU.hm(host, a.hour, a.minute) + " " + TimeU.daysLabel(a.mask))
                .setItems(items, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        if (which == 0) {
                            long t = a.nextTrigger(System.currentTimeMillis());
                            if (t <= 0) return;
                            a.skipAt = t;
                            a.save();
                            AlarmScheduler.reschedule(host, a);
                            Ui.toast(host, Lang.tr("已跳过下一次"));
                            refresh();
                        } else {
                            confirmDelete(a);
                        }
                    }
                })
                .show();
    }

    private void confirmDelete(final Alarm a) {
        Lang.builder(host).setTitle(Lang.tr("删除闹钟"))
                .setMessage(TimeU.hm(host, a.hour, a.minute) + " " + TimeU.daysLabel(a.mask)
                        + "\n" + Lang.tr("确定删除这个闹钟？"))
                .setPositiveButton(Lang.tr("删除"), new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        a.delete();
                        refresh();
                    }
                })
                .setNegativeButton(Lang.tr("取消"), null)
                .show();
    }
}
