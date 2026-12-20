package com.clockcalendar.watch;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** 日程搜索：按标题与备注关键字过滤，含系统日历中已读取的日程。 */
public class EventSearchActivity extends BaseActivity {
    private EditText input;
    private LinearLayout results;
    private TextView hint;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        build();
    }

    private void build() {
        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.BG);
        setContentView(root);
        root.addView(Ui.topBar(this, Lang.tr("搜索日程"), new View.OnClickListener() {
            @Override public void onClick(View v) {
                finish();
            }
        }));

        LinearLayout box = Ui.row(this);
        box.setBackground(Ui.stroke(Ui.CARD, Ui.LINE, 12, this));
        int p = dp(9);
        box.setPadding(p, dp(2), p, dp(2));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.leftMargin = dp(10);
        blp.rightMargin = dp(10);
        root.addView(box, blp);

        box.addView(new Ic(this, Ic.SEARCH, dp(15), Ui.SUB),
                new LinearLayout.LayoutParams(dp(15), dp(15)));

        input = new EditText(this);
        input.setHint(Lang.tr("标题或备注"));
        input.setHintTextColor(Ui.SUB);
        input.setTextColor(Ui.TEXT);
        input.setTextSize(12 * Ui.getFontScale(this));
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setBackgroundColor(0x00000000);
        input.setPadding(dp(7), dp(6), 0, dp(6));
        input.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        box.addView(input);

        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                search(s.toString());
            }
        });

        hint = Ui.text(this, "", 9, Ui.SUB);
        hint.setPadding(dp(12), dp(8), 0, dp(2));
        root.addView(hint);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        results = Ui.col(this);
        results.setPadding(dp(10), 0, dp(10), dp(10));
        scroll.addView(results);

        search("");
    }

    private void search(String q) {
        if (results == null) return;
        results.removeAllViews();
        String key = q == null ? "" : q.trim().toLowerCase();
        List<Event> all = new ArrayList<>();
        for (Event e : Event.all()) {
            String title = e.title == null ? "" : e.title;
            String note = e.note == null ? "" : e.note;
            String loc = e.location == null ? "" : e.location;
            if (key.isEmpty() || title.toLowerCase().contains(key) || note.toLowerCase().contains(key)
                    || loc.toLowerCase().contains(key)) {
                all.add(e);
            }
        }
        // 最近的排在前面
        java.util.Collections.sort(all, new java.util.Comparator<Event>() {
            @Override public int compare(Event a, Event b) {
                long now = System.currentTimeMillis();
                long da = Math.abs(a.start - now), db = Math.abs(b.start - now);
                return Long.compare(da, db);
            }
        });
        hint.setText(key.isEmpty() ? Lang.f("共 %d 个日程", all.size())
                : Lang.f("找到 %d 个日程", all.size()));
        if (all.isEmpty()) {
            TextView empty = Ui.text(this, Lang.tr("没有匹配的日程"), 10, Ui.SUB);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(16), 0, 0);
            results.addView(empty);
            return;
        }
        int max = Math.min(all.size(), 60);
        for (int i = 0; i < max; i++) {
            final Event e = all.get(i);
            LinearLayout row = Ui.row(this);
            row.setBackground(Ui.glass(this, 13));
            row.setPadding(dp(9), dp(7), dp(9), dp(7));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = dp(5);
            row.setLayoutParams(rlp);

            View bar = new View(this);
            bar.setBackground(Ui.round(e.colorValue(), 2, this));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(3),
                    LinearLayout.LayoutParams.MATCH_PARENT);
            blp.rightMargin = dp(8);
            row.addView(bar, blp);

            LinearLayout texts = Ui.col(this);
            texts.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            texts.addView(Ui.bold(this, e.title.isEmpty() ? Lang.tr("日程") : e.title, 11, Ui.TEXT));
            texts.addView(Ui.text(this, TimeU.date(this, e.start) + " " + e.timeText(),
                    9, Ui.SUB));
            row.addView(texts);

            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent i = new Intent(EventSearchActivity.this, EventEditActivity.class);
                    i.putExtra("id", e.id);
                    startActivity(i);
                }
            });
            results.addView(row);
        }
    }
}
