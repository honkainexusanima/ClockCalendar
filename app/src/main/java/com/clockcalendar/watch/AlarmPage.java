package com.clockcalendar.watch;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/** 闹钟页：闹钟列表、开关、新增与编辑。 */
public class AlarmPage extends MainActivity.Page {
    private LinearLayout list;
    private TextView summary;

    public AlarmPage(MainActivity h) {
        super(h);
    }

    @Override View build() {
        ScrollView scroll = new ScrollView(host);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout root = Ui.col(host);
        root.setPadding(Ui.dp(host, 9), Ui.dp(host, 6), Ui.dp(host, 9), Ui.dp(host, 8));
        scroll.addView(root);

        LinearLayout bar = Ui.row(host);
        root.addView(bar);
        TextView title = Ui.bold(host, "闹钟", 15, Ui.TEXT);
        title.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        bar.addView(title);

        LinearLayout add = Ui.row(host);
        add.addView(new Ic(host, Ic.PLUS, Ui.dp(host, 16), Ui.ACCENT));
        add.addView(Ui.text(host, "添加", 10, Ui.ACCENT));
        add.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                host.startActivity(new Intent(host, AlarmEditActivity.class));
            }
        });
        bar.addView(add);

        summary = Ui.text(host, "", 10, Ui.SUB);
        summary.setPadding(0, Ui.dp(host, 3), 0, Ui.dp(host, 4));
        root.addView(summary);

        list = Ui.col(host);
        root.addView(list);
        return scroll;
    }

    @Override void onShow() {
        Ui.applyTheme(host);
        refresh();
    }

    @Override void tick() {
        long next = AlarmScheduler.nextTrigger();
        if (summary == null) return;
        if (next <= 0) {
            summary.setText("当前没有启用的闹钟");
        } else {
            summary.setText(Lang.tr("下一个闹钟") + " "
                    + TimeU.dayLabel(host, next) + " " + TimeU.hm(host, next)
                    + " · " + Lang.f("还有 %s",
                    TimeU.duration(host, next - System.currentTimeMillis())));
        }
    }

    private void refresh() {
        if (list == null) return;
        list.removeAllViews();
        List<Alarm> alarms = Alarm.all();
        tick();
        if (alarms.isEmpty()) {
            LinearLayout card = Ui.card(host, 10);
            TextView t = Ui.text(host, "还没有闹钟\n点右上角「添加」新建一个", 10, Ui.SUB);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Ui.dp(host, 10), 0, Ui.dp(host, 10));
            card.addView(t);
            list.addView(card);
            return;
        }
        for (final Alarm a : alarms) {
            LinearLayout card = Ui.row(host);
            card.setBackground(Ui.glass(host, 13));
            card.setPadding(Ui.dp(host, 10), Ui.dp(host, 7), Ui.dp(host, 8), Ui.dp(host, 7));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.bottomMargin = Ui.dp(host, 6);
            card.setLayoutParams(clp);

            LinearLayout col = Ui.col(host);
            col.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            TextView time = Ui.bold(host, a.timeText(), 22, a.enabled ? Ui.TEXT : Ui.SUB);
            time.setIncludeFontPadding(false);
            col.addView(time);
            TextView sub = Ui.text(host, a.subText(), 9, a.enabled ? Ui.SUB : Ui.LINE);
            col.addView(sub);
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
            list.addView(card);
        }
    }
}
