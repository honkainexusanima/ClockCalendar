package com.clockcalendar.watch;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/** 计时页：多计时器并行（各自通知与响铃）与秒表（全部计次、最快最慢）。 */
public class TimerPage extends MainActivity.Page {
    private TextView segTimer;
    private TextView segWatch;
    private LinearLayout timerPanel;
    private LinearLayout watchPanel;

    private LinearLayout timerList;
    private TextView timerEmpty;
    private TextView limitHint;
    private TextView selectedText;
    private LinearLayout presetRow;
    private TextView startBtn;
    private android.widget.EditText timerInput;

    private TextView elapsedText;
    private TextView lapInfo;
    private TextView watchBtn;
    private TextView lapBtn;
    private TextView watchResetBtn;
    private LinearLayout lapList;

    private long selectedMs = 5 * 60000L;

    /** 列表卡片与倒计时文本、计时器 id 的绑定。 */
    private static class Holder {
        TextView remain;
        int id;
    }
    private boolean timerMode = true;

    public TimerPage(MainActivity h) {
        super(h);
    }

    @Override View build() {
        ScrollView scroll = new ScrollView(host);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout root = Ui.page(host);
        scroll.addView(root);

        root.addView(Ui.header(host, Lang.tr("计时"), Lang.tr("计时器与秒表"), (View) null));

        LinearLayout seg = Ui.row(host);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.bottomMargin = Ui.dp(host, 8);
        root.addView(seg, slp);
        segTimer = Ui.segment(host, Lang.tr("计时器"));
        segWatch = Ui.segment(host, Lang.tr("秒表"));
        LinearLayout.LayoutParams sp1 = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        sp1.rightMargin = Ui.dp(host, 4);
        seg.addView(segTimer, sp1);
        seg.addView(segWatch, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        segTimer.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { setMode(true); }
        });
        segWatch.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { setMode(false); }
        });

        FrameLayout panels = new FrameLayout(host);
        root.addView(panels, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        timerPanel = buildTimer();
        watchPanel = buildWatch();
        panels.addView(timerPanel);
        panels.addView(watchPanel);

        setMode(true);
        return scroll;
    }

    private LinearLayout buildTimer() {
        LinearLayout p = Ui.col(host);

        // 运行中的计时器
        LinearLayout listCard = Ui.card(host, 9);
        p.addView(listCard);
        LinearLayout listHead = Ui.row(host);
        TextView listTitle = Ui.bold(host, Lang.tr("计时中"), 10.5f, Ui.SUB);
        listTitle.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        listHead.addView(listTitle);
        listCard.addView(listHead);
        limitHint = Ui.text(host, "", 8.5f, Ui.GOLD);
        listHead.addView(limitHint);

        timerList = Ui.col(host);
        timerList.setPadding(0, Ui.dp(host, 2), 0, 0);
        listCard.addView(timerList);

        timerEmpty = Ui.text(host, Lang.tr("没有正在运行的计时器"), 9.5f, Ui.SUB);
        timerEmpty.setPadding(0, Ui.dp(host, 5), 0, Ui.dp(host, 2));
        listCard.addView(timerEmpty);

        // 新建计时器
        LinearLayout makeCard = Ui.card(host, 11);
        LinearLayout.LayoutParams mkp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mkp.topMargin = Ui.dp(host, 8);
        p.addView(makeCard, mkp);
        makeCard.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView makeTitle = Ui.bold(host, Lang.tr("新建计时器"), 10, Ui.SUB);
        makeTitle.setGravity(Gravity.CENTER);
        makeCard.addView(makeTitle);

        selectedText = Ui.number(host, "05:00", 44, Ui.TEXT);
        selectedText.setGravity(Gravity.CENTER);
        makeCard.addView(selectedText);

        // 手动输入时间
        LinearLayout inputRow = Ui.row(host);
        inputRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams irp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        irp.topMargin = Ui.dp(host, 6);
        makeCard.addView(inputRow, irp);
        timerInput = new android.widget.EditText(host);
        timerInput.setHint(Lang.tr("手输时间，如 1:30 或 90 分"));
        timerInput.setHintTextColor(Ui.SUB);
        timerInput.setTextColor(Ui.TEXT);
        timerInput.setTextSize(10 * Ui.getFontScale(host));
        timerInput.setSingleLine(true);
        timerInput.setInputType(android.text.InputType.TYPE_CLASS_DATETIME);
        timerInput.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        timerInput.setBackground(Ui.stroke(0x00000000, Ui.LINE, 9, host));
        timerInput.setPadding(Ui.dp(host, 8), Ui.dp(host, 5), Ui.dp(host, 8), Ui.dp(host, 5));
        timerInput.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        timerInput.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView v, int actionId,
                                                    android.view.KeyEvent event) {
                applyTypedTime();
                return true;
            }
        });
        inputRow.addView(timerInput);
        TextView inputOk = Ui.chip(host, Lang.tr("确定"));
        inputOk.setPadding(Ui.dp(host, 8), Ui.dp(host, 5), Ui.dp(host, 8), Ui.dp(host, 5));
        LinearLayout.LayoutParams iokp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        iokp.leftMargin = Ui.dp(host, 5);
        inputRow.addView(inputOk, iokp);
        inputOk.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                applyTypedTime();
            }
        });

        presetRow = Ui.col(host);
        LinearLayout.LayoutParams prlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        prlp.topMargin = Ui.dp(host, 8);
        makeCard.addView(presetRow, prlp);
        int[] presets = {1, 3, 5, 10, 15, 30, 45, 60};
        for (int rowIdx = 0; rowIdx < 2; rowIdx++) {
            LinearLayout row = Ui.row(host);
            for (int i = 0; i < 4; i++) {
                final int min = presets[rowIdx * 4 + i];
                final TextView chip = Ui.chip(host, min + Lang.tr("分"));
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, Ui.dp(host, 28), 1);
                clp.rightMargin = Ui.dp(host, 3);
                clp.bottomMargin = Ui.dp(host, 3);
                row.addView(chip, clp);
                chip.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        selectedMs = min * 60000L;
                        refreshSelected();
                        highlightPreset(chip);
                    }
                });
            }
            presetRow.addView(row);
        }

        LinearLayout custom = Ui.row(host);
        custom.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams clp2 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp2.topMargin = Ui.dp(host, 4);
        makeCard.addView(custom, clp2);
        custom.addView(adjustChip("−1 分", -60000L));
        custom.addView(Ui.hgap(host, 4));
        custom.addView(adjustChip("+1 分", 60000L));
        custom.addView(Ui.hgap(host, 4));
        custom.addView(adjustChip("+5 分", 300000L));

        startBtn = Ui.primaryButton(host, Lang.tr("开始"));
        startBtn.setGravity(Gravity.CENTER);
        startBtn.setPadding(0, Ui.dp(host, 9), 0, Ui.dp(host, 9));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(host, 9);
        makeCard.addView(startBtn, slp);
        startBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                int id = TimerStore.start(host, selectedMs, "");
                if (id < 0) {
                    Ui.toast(host, Lang.tr("最多同时运行 4 个计时器"));
                } else {
                    Ui.toast(host, Lang.tr("计时器已开始"));
                }
                refreshTimers();
            }
        });

        return p;
    }

    /** 解析手输时间：30 = 30 分钟，1:30 = 1 分 30 秒，1:30:00 = 1 小时 30 分。 */
    private long parseTime(String raw) {
        if (raw == null) return -1;
        String s = raw.trim().replace('：', ':').replace(" ", "");
        if (s.isEmpty()) return -1;
        String[] parts = s.split(":");
        try {
            if (parts.length == 1) {
                long v = Long.parseLong(parts[0]);
                return v <= 0 ? -1 : v * 60000L;
            }
            long total = 0;
            for (String p : parts) {
                if (p.isEmpty()) return -1;
                long v = Long.parseLong(p);
                if (v < 0) return -1;
                total = total * 60 + v;
            }
            return total <= 0 ? -1 : total * 1000L;
        } catch (Throwable e) {
            return -1;
        }
    }

    private void applyTypedTime() {
        if (timerInput == null) return;
        long ms = parseTime(timerInput.getText().toString());
        if (ms <= 0) {
            Ui.toast(host, Lang.tr("请输入时间，如 1:30 或 90"));
            return;
        }
        selectedMs = ms;
        refreshSelected();
    }

    private TextView adjustChip(String label, final long delta) {
        TextView t = Ui.chip(host, label);
        t.setPadding(Ui.dp(host, 6), Ui.dp(host, 5), Ui.dp(host, 6), Ui.dp(host, 5));
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                selectedMs = Math.max(60000L, selectedMs + delta);
                refreshSelected();
            }
        });
        return t;
    }

    private void highlightPreset(TextView chip) {
        for (int r = 0; r < presetRow.getChildCount(); r++) {
            LinearLayout row = (LinearLayout) presetRow.getChildAt(r);
            for (int c = 0; c < row.getChildCount(); c++) {
                View v = row.getChildAt(c);
                if (v instanceof TextView) Ui.selectChip((TextView) v, v == chip, host);
            }
        }
    }

    private void refreshSelected() {
        if (selectedText == null) return;
        String t = TimeU.clock(selectedMs);
        selectedText.setText(t);
        selectedText.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, t.length() > 5 ? 32 : 44);
    }

    private LinearLayout buildWatch() {
        LinearLayout p = Ui.card(host, 11);
        p.setGravity(Gravity.CENTER_HORIZONTAL);

        elapsedText = Ui.number(host, "00:00.00", 40, Ui.TEXT);
        elapsedText.setGravity(Gravity.CENTER);
        p.addView(elapsedText);

        lapInfo = Ui.text(host, Lang.tr("秒表"), 9.5f, Ui.SUB);
        lapInfo.setGravity(Gravity.CENTER);
        p.addView(lapInfo);

        LinearLayout ctrl = Ui.row(host);
        ctrl.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams cplp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cplp.topMargin = Ui.dp(host, 10);
        p.addView(ctrl, cplp);

        watchBtn = Ui.primaryButton(host, Lang.tr("开始"));
        watchBtn.setGravity(Gravity.CENTER);
        watchBtn.setPadding(0, Ui.dp(host, 9), 0, Ui.dp(host, 9));
        ctrl.addView(watchBtn, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        watchBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (Stopwatch.running()) Stopwatch.stop();
                else Stopwatch.start();
                refreshWatch();
            }
        });

        lapBtn = Ui.button(host, Lang.tr("计次"));
        lapBtn.setGravity(Gravity.CENTER);
        lapBtn.setPadding(0, Ui.dp(host, 9), 0, Ui.dp(host, 9));
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        llp.leftMargin = Ui.dp(host, 5);
        ctrl.addView(lapBtn, llp);
        lapBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (Stopwatch.running()) Stopwatch.lap();
                refreshWatch();
            }
        });

        watchResetBtn = Ui.button(host, Lang.tr("重置"));
        watchResetBtn.setGravity(Gravity.CENTER);
        watchResetBtn.setPadding(0, Ui.dp(host, 9), 0, Ui.dp(host, 9));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        rlp.leftMargin = Ui.dp(host, 5);
        ctrl.addView(watchResetBtn, rlp);
        watchResetBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Stopwatch.reset();
                refreshWatch();
            }
        });

        lapList = Ui.col(host);
        LinearLayout.LayoutParams lslp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lslp.topMargin = Ui.dp(host, 8);
        p.addView(lapList, lslp);
        return p;
    }

    private void setMode(boolean timer) {
        timerMode = timer;
        if (timerPanel != null) timerPanel.setVisibility(timer ? View.VISIBLE : View.GONE);
        if (watchPanel != null) watchPanel.setVisibility(timer ? View.GONE : View.VISIBLE);
        Ui.selectSegment(segTimer, timer, host);
        Ui.selectSegment(segWatch, !timer, host);
        if (timer) refreshTimers();
        else refreshWatch();
    }

    @Override void onShow() {
        Ui.applyTheme(host);
        setMode(timerMode);
    }

    @Override void tick() {
        if (timerMode) {
            for (int i = 0; i < (timerList == null ? 0 : timerList.getChildCount()); i++) {
                View card = timerList.getChildAt(i);
                Object tag = card.getTag();
                if (!(tag instanceof Holder)) continue;
                Holder h = (Holder) tag;
                TimerStore.T t = TimerStore.byId(h.id);
                if (t == null || h.remain == null) continue;
                String s = TimeU.clock(t.remaining());
                TextView v = h.remain;
                v.setText(s);
                v.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, s.length() > 5 ? 16 : 21);
                if (t.paused()) v.setTextColor(Ui.SUB);
                else v.setTextColor(Ui.ACCENT);
            }
        } else {
            String et = TimeU.clockCs(Stopwatch.elapsed());
            elapsedText.setText(et);
            elapsedText.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, et.length() > 8 ? 26 : 40);
            watchBtn.setText(Stopwatch.running() ? Lang.tr("暂停") : Lang.tr("开始"));
            if (Stopwatch.running()) {
                lapBtn.setEnabled(true);
                lapBtn.setAlpha(1f);
            } else {
                lapBtn.setEnabled(false);
                lapBtn.setAlpha(0.5f);
            }
        }
    }

    /** 重建运行中计时器列表。 */
    private void refreshTimers() {
        if (timerList == null) return;
        timerList.removeAllViews();
        refreshSelected();
        List<TimerStore.T> list = TimerStore.list();
        timerEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        limitHint.setText(list.size() >= TimerStore.MAX ? Lang.tr("已满")
                : Lang.f("%d/%d", list.size(), TimerStore.MAX));
        for (final TimerStore.T t : list) {
            LinearLayout card = Ui.card(host, 0);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.bottomMargin = Ui.dp(host, 5);
            card.setLayoutParams(clp);
            LinearLayout box = Ui.col(host);
            box.setPadding(Ui.dp(host, 9), Ui.dp(host, 7), Ui.dp(host, 9), Ui.dp(host, 7));
            card.addView(box);

            LinearLayout line1 = Ui.row(host);
            line1.setGravity(Gravity.CENTER_VERTICAL);
            TextView name = Ui.text(host, t.label == null || t.label.isEmpty()
                    ? Lang.tr("计时器") + " " + t.id : t.label, 9.5f, Ui.SUB);
            name.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            line1.addView(name);
            String s = TimeU.clock(t.remaining());
            final TextView remain = Ui.number(host, s, s.length() > 5 ? 16 : 21,
                    t.paused() ? Ui.SUB : Ui.ACCENT);
            remain.setGravity(Gravity.END);
            line1.addView(remain);
            box.addView(line1);
            Holder h = new Holder();
            h.remain = remain;
            h.id = t.id;
            card.setTag(h);

            LinearLayout line2 = Ui.row(host);
            line2.setGravity(Gravity.END);
            LinearLayout.LayoutParams l2p = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            l2p.topMargin = Ui.dp(host, 6);
            box.addView(line2, l2p);

            TextView total = Ui.text(host, Lang.tr("共") + " " + TimeU.clock(t.total), 8.5f, Ui.SUB);
            total.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            line2.addView(total);

            TextView add = actionChip("+1 " + Lang.tr("分"), Ui.SUB);
            add.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    TimerStore.extend(host, t.id, 60000L);
                    refreshTimers();
                }
            });
            line2.addView(add);

            TextView toggle = actionChip(t.paused() ? Lang.tr("继续") : Lang.tr("暂停"), Ui.ACCENT);
            toggle.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (TimerStore.byId(t.id) == null) return;
                    if (t.paused()) TimerStore.resume(host, t.id);
                    else TimerStore.pause(host, t.id);
                    refreshTimers();
                }
            });
            line2.addView(toggle);

            TextView stop = actionChip(Lang.tr("停止"), Ui.RED);
            stop.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    TimerStore.cancel(host, t.id);
                    refreshTimers();
                }
            });
            line2.addView(stop);

            timerList.addView(card);
        }
    }

    private TextView actionChip(String label, int color) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Ui.dp(host, 4);
        TextView t = Ui.chip(host, label);
        t.setTextColor(color);
        t.setPadding(Ui.dp(host, 7), Ui.dp(host, 4), Ui.dp(host, 7), Ui.dp(host, 4));
        t.setLayoutParams(lp);
        return t;
    }

    private void refreshWatch() {
        if (elapsedText == null) return;
        String et = TimeU.clockCs(Stopwatch.elapsed());
        elapsedText.setText(et);
        elapsedText.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, et.length() > 8 ? 26 : 40);
        watchBtn.setText(Stopwatch.running() ? Lang.tr("暂停") : Lang.tr("开始"));
        List<Long> laps = Stopwatch.laps();
        lapList.removeAllViews();
        if (laps.isEmpty()) {
            lapInfo.setText(Lang.tr("秒表"));
            return;
        }
        int n = laps.size();
        long[] delta = new long[n];
        long fastest = Long.MAX_VALUE, slowest = -1;
        int fastIdx = -1, slowIdx = -1;
        for (int i = 0; i < n; i++) {
            long prev = i == 0 ? 0 : laps.get(i - 1);
            delta[i] = laps.get(i) - prev;
            if (n >= 2) {
                if (delta[i] < fastest) { fastest = delta[i]; fastIdx = i; }
                if (delta[i] > slowest) { slowest = delta[i]; slowIdx = i; }
            }
        }
        lapInfo.setText(Lang.f("共 %d 次计次 · 总时长 %s", n, TimeU.clock(laps.get(n - 1))));
        for (int i = n - 1; i >= 0; i--) {
            LinearLayout row = Ui.row(host);
            row.setPadding(0, Ui.dp(host, 3), 0, Ui.dp(host, 3));
            TextView idx = Ui.text(host, Lang.f("第 %d 次", i + 1), 9,
                    i == fastIdx ? Ui.GREEN : (i == slowIdx ? Ui.RED : Ui.SUB));
            idx.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            row.addView(idx);
            TextView lapTime = Ui.number(host, TimeU.clockCs(delta[i]), 10,
                    i == fastIdx ? Ui.GREEN : (i == slowIdx ? Ui.RED : Ui.TEXT));
            row.addView(lapTime);
            if (i == fastIdx || i == slowIdx) {
                TextView tag = Ui.text(host, i == fastIdx ? Lang.tr("最快") : Lang.tr("最慢"),
                        7.5f, i == fastIdx ? Ui.GREEN : Ui.RED);
                tag.setPadding(Ui.dp(host, 5), 0, 0, 0);
                row.addView(tag);
            }
            lapList.addView(row);
            if (i > 0) lapList.addView(Ui.divider(host));
        }
    }
}

/** 细长进度条（保留给旧布局复用）。 */
class BarView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private float progress;

    BarView(android.content.Context c) {
        super(c);
    }

    void setProgress(float v) {
        progress = Math.max(0f, Math.min(1f, v));
        invalidate();
    }

    @Override protected void onDraw(Canvas cv) {
        float h = getHeight();
        float rad = h / 2f;
        p.setColor(Ui.isLight() ? 0xFFDCE4EE : 0xFF212B36);
        r.set(0, 0, getWidth(), h);
        cv.drawRoundRect(r, rad, rad, p);
        if (progress > 0.01f) {
            p.setColor(Ui.ACCENT);
            r.set(0, 0, Math.max(h, getWidth() * progress), h);
            cv.drawRoundRect(r, rad, rad, p);
        }
    }
}
