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

/** 计时页：计时器（预设、自定义、加时、前台倒计时）与秒表（全部计次、最快最慢）。 */
public class TimerPage extends MainActivity.Page {
    private TextView segTimer;
    private TextView segWatch;
    private LinearLayout timerPanel;
    private LinearLayout watchPanel;

    private TextView remainText;
    private TextView timerHint;
    private BarView bar;
    private LinearLayout presetRow;
    private TextView startBtn;
    private TextView extendBtn;
    private TextView customText;
    private long selectedMs = 5 * 60000L;

    private TextView elapsedText;
    private TextView lapInfo;
    private TextView watchBtn;
    private TextView lapBtn;
    private TextView watchResetBtn;
    private LinearLayout lapList;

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
        LinearLayout p = Ui.card(host, 11);
        p.setGravity(Gravity.CENTER_HORIZONTAL);

        remainText = Ui.number(host, "05:00", 46, Ui.TEXT);
        remainText.setGravity(Gravity.CENTER);
        p.addView(remainText);

        timerHint = Ui.text(host, Lang.tr("准备开始"), 9.5f, Ui.SUB);
        timerHint.setGravity(Gravity.CENTER);
        p.addView(timerHint);

        bar = new BarView(host);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(host, 5));
        blp.topMargin = Ui.dp(host, 10);
        p.addView(bar, blp);

        presetRow = Ui.col(host);
        LinearLayout.LayoutParams prlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        prlp.topMargin = Ui.dp(host, 10);
        p.addView(presetRow, prlp);
        int[] presets = {1, 3, 5, 10, 15, 30, 45, 60};
        for (int rowIdx = 0; rowIdx < 2; rowIdx++) {
            LinearLayout row = Ui.row(host);
            for (int i = 0; i < 4; i++) {
                final int min = presets[rowIdx * 4 + i];
                TextView chip = Ui.chip(host, min + Lang.tr("分"));
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, Ui.dp(host, 28), 1);
                clp.rightMargin = Ui.dp(host, 3);
                clp.bottomMargin = Ui.dp(host, 3);
                row.addView(chip, clp);
                chip.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (TimerStore.active()) return;
                        selectedMs = min * 60000L;
                        refreshTimer();
                    }
                });
            }
            presetRow.addView(row);
        }

        // 自定义加减
        LinearLayout custom = Ui.row(host);
        custom.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams clp2 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp2.topMargin = Ui.dp(host, 5);
        p.addView(custom, clp2);
        custom.addView(adjustChip(Lang.tr("−1 分"), -60000L));
        custom.addView(Ui.hgap(host, 4));
        custom.addView(adjustChip(Lang.tr("+1 分"), 60000L));
        custom.addView(Ui.hgap(host, 4));
        custom.addView(adjustChip(Lang.tr("+5 分"), 300000L));
        customText = Ui.text(host, "", 8.5f, Ui.SUB);
        customText.setPadding(Ui.dp(host, 6), 0, 0, 0);
        customText.setVisibility(View.GONE);
        custom.addView(customText);

        LinearLayout ctrl = Ui.row(host);
        ctrl.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams cplp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cplp.topMargin = Ui.dp(host, 10);
        p.addView(ctrl, cplp);

        startBtn = Ui.primaryButton(host, Lang.tr("开始"));
        startBtn.setGravity(Gravity.CENTER);
        startBtn.setPadding(0, Ui.dp(host, 9), 0, Ui.dp(host, 9));
        startBtn.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 2));
        startBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (TimerStore.running() || TimerStore.paused()) {
                    if (TimerStore.running()) {
                        TimerStore.pause(host);
                    } else {
                        TimerStore.resume(host);
                    }
                } else {
                    TimerStore.start(host, selectedMs, "");
                }
                refreshTimer();
            }
        });
        ctrl.addView(startBtn);

        extendBtn = Ui.button(host, Lang.tr("+1 分"));
        extendBtn.setGravity(Gravity.CENTER);
        extendBtn.setPadding(0, Ui.dp(host, 9), 0, Ui.dp(host, 9));
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        elp.leftMargin = Ui.dp(host, 5);
        ctrl.addView(extendBtn, elp);
        extendBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (TimerStore.running()) TimerStore.extend(host, 60000L);
                refreshTimer();
            }
        });

        TextView resetBtn = Ui.button(host, Lang.tr("重置"));
        resetBtn.setGravity(Gravity.CENTER);
        resetBtn.setPadding(0, Ui.dp(host, 9), 0, Ui.dp(host, 9));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        rlp.leftMargin = Ui.dp(host, 5);
        ctrl.addView(resetBtn, rlp);
        resetBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                TimerStore.reset(host);
                refreshTimer();
            }
        });

        return p;
    }

    private TextView adjustChip(String label, final long delta) {
        TextView t = Ui.chip(host, label);
        t.setPadding(Ui.dp(host, 6), Ui.dp(host, 5), Ui.dp(host, 6), Ui.dp(host, 5));
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (delta > 0 && TimerStore.running()) {
                    TimerStore.extend(host, delta);
                } else if (!TimerStore.active()) {
                    selectedMs = Math.max(60000L, selectedMs + delta);
                }
                refreshTimer();
            }
        });
        return t;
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
                if (Stopwatch.running()) {
                    Stopwatch.stop();
                } else {
                    Stopwatch.start();
                }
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
        if (timer) refreshTimer();
        else refreshWatch();
    }

    @Override void onShow() {
        Ui.applyTheme(host);
        setMode(timerMode);
    }

    @Override void tick() {
        if (timerMode) {
            String rt = TimeU.clock(TimerStore.active() ? TimerStore.remaining() : selectedMs);
            remainText.setText(rt);
            remainText.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, rt.length() > 5 ? 34 : 46);
            if (TimerStore.active()) {
                long total = Math.max(1, TimerStore.total());
                bar.setProgress(1f - Math.min(1f, TimerStore.remaining() / (float) total));
            } else {
                bar.setProgress(0f);
            }
            if (TimerStore.running()) {
                startBtn.setText(Lang.tr("暂停"));
                timerHint.setText(Lang.tr("计时中 · 点「+1 分」可加时"));
                extendBtn.setEnabled(true);
                extendBtn.setAlpha(1f);
            } else if (TimerStore.paused()) {
                startBtn.setText(Lang.tr("继续"));
                timerHint.setText(Lang.tr("已暂停"));
                extendBtn.setEnabled(false);
                extendBtn.setAlpha(0.5f);
            } else {
                startBtn.setText(Lang.tr("开始"));
                timerHint.setText(Lang.tr("准备开始"));
                extendBtn.setEnabled(false);
                extendBtn.setAlpha(0.5f);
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

    private void refreshTimer() {
        if (remainText == null) return;
        String rt = TimeU.clock(TimerStore.active() ? TimerStore.remaining() : selectedMs);
        remainText.setText(rt);
        remainText.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, rt.length() > 5 ? 34 : 46);
        bar.setProgress(TimerStore.active()
                ? 1f - Math.min(1f, TimerStore.remaining() / (float) Math.max(1, TimerStore.total())) : 0f);
        tick();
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
            if (i > 0) {
                lapList.addView(Ui.divider(host));
            }
        }
    }
}

/** 细长进度条。 */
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
