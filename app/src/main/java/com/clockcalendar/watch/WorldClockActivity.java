package com.clockcalendar.watch;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/** 世界时钟：城市列表与增删。 */
public class WorldClockActivity extends BaseActivity {
    private LinearLayout list;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            refresh();
            handler.postDelayed(this, 10000);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.BG);
        setContentView(root);
        root.addView(Ui.topBar(this, "世界时钟", new View.OnClickListener() {
            @Override public void onClick(View v) {
                finish();
            }
        }));

        LinearLayout addRow = Ui.row(this);
        addRow.setBackground(Ui.glass(this, 11));
        addRow.setPadding(dp(10), dp(7), dp(10), dp(7));
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        alp.leftMargin = dp(9);
        alp.rightMargin = dp(9);
        root.addView(addRow, alp);
        addRow.addView(new Ic(this, Ic.PLUS, dp(15), Ui.ACCENT));
        TextView addLabel = Ui.text(this, "添加城市", 11, Ui.TEXT);
        addLabel.setPadding(dp(7), 0, 0, 0);
        addRow.addView(addLabel);
        addRow.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                addCity();
            }
        });

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        list = Ui.col(this);
        list.setPadding(dp(9), dp(6), dp(9), dp(9));
        scroll.addView(list);
    }

    @Override protected void onResume() {
        super.onResume();
        handler.removeCallbacks(tick);
        handler.post(tick);
    }

    @Override protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }

    private void refresh() {
        if (list == null) return;
        list.removeAllViews();
        List<WorldClock.Entry> entries = WorldClock.list();
        if (entries.isEmpty()) {
            TextView empty = Ui.text(this, "还没有城市，点上面添加", 10, Ui.SUB);
            empty.setPadding(0, dp(8), 0, 0);
            list.addView(empty);
            return;
        }
        for (int i = 0; i < entries.size(); i++) {
            final WorldClock.Entry e = entries.get(i);
            LinearLayout card = Ui.row(this);
            card.setBackground(Ui.glass(this, 12));
            card.setPadding(dp(10), dp(9), dp(10), dp(9));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(6);
            card.setLayoutParams(lp);

            LinearLayout left = Ui.col(this);
            left.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            left.addView(Ui.bold(this, Lang.tr(e.label), 12, Ui.TEXT));
            left.addView(Ui.text(this, e.offsetText(), 8.5f, Ui.SUB));
            card.addView(left);

            LinearLayout right = Ui.col(this);
            right.setGravity(Gravity.END);
            TextView time = Ui.bold(this, e.timeText(), 18, Ui.TEXT);
            time.setGravity(Gravity.END);
            right.addView(time);
            String tag = e.dayTag();
            if (!tag.isEmpty()) {
                TextView tg = Ui.text(this, tag, 8.5f, Ui.GOLD);
                tg.setGravity(Gravity.END);
                right.addView(tg);
            }
            card.addView(right);

            card.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View v) {
                    confirmDelete(e);
                    return true;
                }
            });
            list.addView(card);
        }
        TextView hint = Ui.text(this, "长按城市可删除", 8.5f, Ui.SUB);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, dp(4), 0, 0);
        list.addView(hint);
    }

    private void confirmDelete(final WorldClock.Entry e) {
        Lang.builder(this).setTitle("删除城市")
                .setMessage(Lang.tr(e.label) + " — " + Lang.tr("确定删除？"))
                .setPositiveButton("删除", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        List<WorldClock.Entry> entries = WorldClock.list();
                        for (int i = 0; i < entries.size(); i++) {
                            if (entries.get(i).tz.equals(e.tz)) {
                                WorldClock.remove(i);
                                break;
                            }
                        }
                        refresh();
                    }
                })
                .setNegativeButton("取消", null).show();
    }

    private void addCity() {
        final List<String[]> available = new java.util.ArrayList<>();
        for (String[] city : WorldClock.CATALOG) {
            if (!WorldClock.has(city[1])) available.add(city);
        }
        if (available.isEmpty()) {
            Ui.toast(this, "所有城市都已添加");
            return;
        }
        String[] names = new String[available.size()];
        for (int i = 0; i < available.size(); i++) names[i] = Lang.tr(available.get(i)[0]);
        Lang.builder(this).setTitle("添加城市")
                .setItems(names, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        String[] city = available.get(which);
                        WorldClock.add(new WorldClock.Entry(city[0], city[1]));
                        refresh();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }
}
