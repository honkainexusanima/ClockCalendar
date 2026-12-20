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
import java.util.Locale;

/** 计时页：计时器（预设 + 前台倒计时）与秒表（计次）。 */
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
    private TextView resetBtn;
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
        LinearLayout root = Ui.col(host);
        root.setPadding(Ui.dp(host, 9), Ui.dp(host, 6), Ui.dp(host, 9), Ui.dp(host, 8));
        scroll.addView(root);

        LinearLayout seg = Ui.row(host);
        root.addView(seg);
        segTimer = Ui.chip(host, "计时器");
        segWatch = Ui.chip(host, "秒表");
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
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        plp.topMargin = Ui.dp(host, 8);
        root.addView(panels, plp);

        timerPanel = buildTimer();
        watchPanel = buildWatch();
        panels.addView(timerPanel);
        panels.addView(watchPanel);

        setMode(true);
        return scroll;
    }

    private LinearLayout buildTimer() {
        LinearLayout p = Ui.col(host);
        p.setGravity(Gravity.CENTER_HORIZONTAL);

        remainText = Ui.bold(host, "05:00", 40, Ui.TEXT);
        remainText.setGravity(Gravity.CENTER);
        remainText.setIncludeFontPadding(false);
        p.addView(remainText);

        timerHint = Ui.text(host, "计时器", 10, Ui.SUB);
        timerHint.setGravity(Gravity.CENTER);
        p.addView(timerHint);

        bar = new BarView(host);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(host, 4));
        blp.topMargin = Ui.dp(host, 8);
        blp.leftMargin = Ui.dp(host, 4);
        blp.rightMargin = Ui.dp(host, 4);
        p.addView(bar, blp);

        presetRow = Ui.row(host);
        presetRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams prlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        prlp.topMargin = Ui.dp(host, 8);
        p.addView(presetRow, prlp);
        int[] presets = {1, 3, 5, 10, 15, 30, 60};
        for (final int min : presets) {
            TextView chip = Ui.chip(host, min + Lang.tr("分"));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.rightMargin = Ui.dp(host, 3);
            clp.bottomMargin = Ui.dp(host, 3);
            presetRow.addView(chip, clp);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (TimerStore.active()) return;
                    selectedMs = min * 60000L;
                    refreshTimer();
                }
            });
        }

        LinearLayout ctrl = Ui.row(host);
        ctrl.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams cplp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cplp.topMargin = Ui.dp(host, 8);
        p.addView(ctrl, cplp);

        startBtn = Ui.primaryButton(host, "开始");
        startBtn.setGravity(Gravity.CENTER);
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

        resetBtn = Ui.button(host, "重置");
        resetBtn.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        rlp.leftMargin = Ui.dp(host, 6);
        ctrl.addView(resetBtn, rlp);
        resetBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                TimerStore.reset(host);
                refreshTimer();
            }
        });

        return p;
    }

    private LinearLayout buildWatch() {
        LinearLayout p = Ui.col(host);
        p.setGravity(Gravity.CENTER_HORIZONTAL);

        elapsedText = Ui.bold(host, "00:00", 40, Ui.TEXT);
        elapsedText.setGravity(Gravity.CENTER);
        elapsedText.setIncludeFontPadding(false);
        p.addView(elapsedText);

        lapInfo = Ui.text(host, "秒表", 10, Ui.SUB);
        lapInfo.setGravity(Gravity.CENTER);
        p.addView(lapInfo);

        LinearLayout ctrl = Ui.row(host);
        ctrl.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams cplp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cplp.topMargin = Ui.dp(host, 10);
        p.addView(ctrl, cplp);

        watchBtn = Ui.primaryButton(host, "开始");
        watchBtn.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        ctrl.addView(watchBtn, wlp);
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

        lapBtn = Ui.button(host, "计次");
        lapBtn.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        llp.leftMargin = Ui.dp(host, 5);
        ctrl.addView(lapBtn, llp);
        lapBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Stopwatch.lap();
                refreshWatch();
            }
        });

        watchResetBtn = Ui.button(host, "重置");
        watchResetBtn.setGravity(Gravity.CENTER);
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
        timerPanel.setVisibility(timer ? View.VISIBLE : View.GONE);
        watchPanel.setVisibility(timer ? View.GONE : View.VISIBLE);
        Ui.selectChip(segTimer, timer, host);
        Ui.selectChip(segWatch, !timer, host);
        if (timer) refreshTimer();
        else refreshWatch();
    }

    @Override void onShow() {
        Ui.applyTheme(host);
        setMode(timerMode);
    }

    @Override void tick() {
        if (timerMode) {
            remainText.setText(TimeU.clock(TimerStore.active() ? TimerStore.remaining() : selectedMs));
            if (TimerStore.active()) {
                long total = Math.max(1, TimerStore.total());
                bar.setProgress(1f - Math.min(1f, TimerStore.remaining() / (float) total));
            } else {
                bar.setProgress(0f);
            }
            if (TimerStore.running()) {
                startBtn.setText("暂停");
                timerHint.setText("计时中");
            } else if (TimerStore.paused()) {
                startBtn.setText("继续");
                timerHint.setText("已暂停");
            } else {
                startBtn.setText("开始");
                timerHint.setText("计时器");
            }
        } else {
            elapsedText.setText(Stopwatch.elapsed() >= 3600000
                    ? TimeU.clock(Stopwatch.elapsed()) : TimeU.clock(Stopwatch.elapsed()));
            watchBtn.setText(Stopwatch.running() ? "暂停" : "开始");
        }
    }

    private void refreshTimer() {
        remainText.setText(TimeU.clock(TimerStore.active() ? TimerStore.remaining() : selectedMs));
        bar.setProgress(TimerStore.active()
                ? 1f - Math.min(1f, TimerStore.remaining() / (float) Math.max(1, TimerStore.total())) : 0f);
        tick();
    }

    private void refreshWatch() {
        elapsedText.setText(TimeU.clock(Stopwatch.elapsed()));
        watchBtn.setText(Stopwatch.running() ? "暂停" : "开始");
        List<Long> laps = Stopwatch.laps();
        lapList.removeAllViews();
        if (laps.isEmpty()) {
            lapInfo.setText("秒表");
            return;
        }
        lapInfo.setText(Lang.f("共 %d 次计次", laps.size()));
        int start = Math.max(0, laps.size() - 6);
        for (int i = laps.size() - 1; i >= start; i--) {
            LinearLayout row = Ui.row(host);
            TextView idx = Ui.text(host, Lang.f("第 %d 次", i + 1), 9, Ui.SUB);
            idx.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            row.addView(idx);
            row.addView(Ui.text(host, TimeU.clock(laps.get(i)), 10, Ui.TEXT));
            lapList.addView(row);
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
