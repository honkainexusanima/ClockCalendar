package com.clockcalendar.watch;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** 桌面组件：查看三种组件说明、一键添加到桌面、立即刷新。 */
public class WidgetsActivity extends BaseActivity {

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.BG);
        setContentView(root);
        root.addView(Ui.topBar(this, Lang.tr("桌面组件"), new View.OnClickListener() {
            @Override public void onClick(View v) {
                finish();
            }
        }));

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        LinearLayout content = Ui.page(this);
        scroll.addView(content);

        content.addView(Ui.section(this, Lang.tr("组件")));
        content.addView(card(Lang.tr("时钟组件"),
                Lang.tr("数字时间、日期、农历/节气，以及下一个闹钟或今日日程数"),
                ClockWidget.class, 21));
        content.addView(card(Lang.tr("月历组件"),
                Lang.tr("整月日历，今天圈选、日程打点、农历与节气"),
                MonthWidget.class, 22));
        content.addView(card(Lang.tr("今日日程组件"),
                Lang.tr("今天最多 4 条日程，点一下进入日历日视图"),
                AgendaWidget.class, 23));

        TextView refresh = Ui.chip(this, Lang.tr("立即刷新全部组件"));
        refresh.setGravity(Gravity.CENTER);
        refresh.setBackground(Ui.stroke(Ui.CARD2, Ui.LINE, 10, this));
        refresh.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Widgets.refreshAll(WidgetsActivity.this);
                Ui.toast(WidgetsActivity.this, Lang.tr("已刷新组件"));
            }
        });
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(34));
        rlp.topMargin = dp(8);
        content.addView(refresh, rlp);

        TextView tip = Ui.text(this, Lang.tr("桌面上长按空白处 → 小部件 → 选择「时钟日历」即可添加；"
                + "部分手表桌面不支持小部件，手机桌面可直接用上面的「添加到桌面」。"), 8.5f, Ui.SUB);
        tip.setLineSpacing(0, 1.2f);
        tip.setPadding(0, dp(8), 0, dp(10));
        content.addView(tip);
    }

    private View card(String title, String desc, final Class<?> provider, final int code) {
        LinearLayout card = Ui.card(this, 10);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.topMargin = dp(4);
        card.setLayoutParams(clp);

        card.addView(Ui.bold(this, title, 12, Ui.TEXT));
        TextView d = Ui.text(this, desc, 8.5f, Ui.SUB);
        d.setLineSpacing(0, 1.15f);
        d.setPadding(0, dp(2), 0, dp(6));
        card.addView(d);

        boolean supported = false;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                supported = AppWidgetManager.getInstance(this).isRequestPinAppWidgetSupported();
            }
        } catch (Throwable ignored) {
        }
        TextView add = Ui.chip(this, supported ? Lang.tr("添加到桌面") : Lang.tr("查看添加方法"));
        add.setGravity(Gravity.CENTER);
        add.setBackground(Ui.stroke(Ui.CARD2, Ui.LINE, 9, this));
        add.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                add(provider, code);
            }
        });
        card.addView(add, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(30)));
        return card;
    }

    private void add(Class<?> provider, int code) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                AppWidgetManager m = AppWidgetManager.getInstance(this);
                if (m.isRequestPinAppWidgetSupported()) {
                    m.requestPinAppWidget(new ComponentName(this, provider), null, null);
                    return;
                }
            }
        } catch (Throwable ignored) {
        }
        Ui.toast(this, Lang.tr("请长按桌面空白处 → 小部件 → 时钟日历"));
    }
}
