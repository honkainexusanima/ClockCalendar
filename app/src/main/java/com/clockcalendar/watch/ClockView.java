package com.clockcalendar.watch;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import java.util.Calendar;

/** 模拟表盘：刻度、时分秒针与中心圆点。 */
public class ClockView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thin = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF ring = new RectF();

    public ClockView(Context c) {
        super(c);
        paint.setStyle(Paint.Style.FILL);
    }

    @Override protected void onDraw(Canvas cv) {
        int w = getWidth();
        int h = getHeight();
        float s = Math.min(w, h);
        float cx = w / 2f;
        float cy = h / 2f;
        float r = s * 0.46f;

        // 表盘底
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Ui.isLight() ? 0xFFFFFFFF : 0xFF111923);
        cv.drawCircle(cx, cy, r, paint);

        // 外圈
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1f, s * 0.014f));
        paint.setColor(Ui.isLight() ? 0x22000000 : 0x22FFFFFF);
        cv.drawCircle(cx, cy, r, paint);

        // 刻度
        for (int i = 0; i < 60; i++) {
            double ang = Math.toRadians(i * 6 - 90);
            boolean major = i % 5 == 0;
            float inner = r * (major ? 0.80f : 0.88f);
            float outer = r * 0.93f;
            thin.setStrokeWidth(major ? Math.max(1.5f, s * 0.016f) : Math.max(1f, s * 0.006f));
            thin.setColor(major ? Ui.TEXT : (Ui.isLight() ? 0x55000000 : 0x66FFFFFF));
            cv.drawLine(cx + (float) Math.cos(ang) * inner, cy + (float) Math.sin(ang) * inner,
                    cx + (float) Math.cos(ang) * outer, cy + (float) Math.sin(ang) * outer, thin);
        }

        Calendar c = Calendar.getInstance();
        int hour = c.get(Calendar.HOUR);
        int minute = c.get(Calendar.MINUTE);
        int second = c.get(Calendar.SECOND);

        float hourAng = (hour + minute / 60f) * 30f - 90f;
        float minAng = (minute + second / 60f) * 6f - 90f;
        float secAng = second * 6f - 90f;

        // 时针
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(Math.max(2.5f, s * 0.030f));
        paint.setColor(Ui.TEXT);
        cv.drawLine(cx, cy, cx + (float) Math.cos(Math.toRadians(hourAng)) * r * 0.50f,
                cy + (float) Math.sin(Math.toRadians(hourAng)) * r * 0.50f, paint);

        // 分针
        paint.setStrokeWidth(Math.max(2f, s * 0.020f));
        paint.setColor(Ui.isLight() ? 0xFF2A3644 : 0xFFDCE7F3);
        cv.drawLine(cx, cy, cx + (float) Math.cos(Math.toRadians(minAng)) * r * 0.72f,
                cy + (float) Math.sin(Math.toRadians(minAng)) * r * 0.72f, paint);

        // 秒针
        if (Prefs.getBool("show_seconds", true)) {
            paint.setStrokeWidth(Math.max(1f, s * 0.010f));
            paint.setColor(Ui.ACCENT);
            cv.drawLine(cx - (float) Math.cos(Math.toRadians(secAng)) * r * 0.12f,
                    cy - (float) Math.sin(Math.toRadians(secAng)) * r * 0.12f,
                    cx + (float) Math.cos(Math.toRadians(secAng)) * r * 0.80f,
                    cy + (float) Math.sin(Math.toRadians(secAng)) * r * 0.80f, paint);
        }

        // 中心点
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Ui.ACCENT);
        cv.drawCircle(cx, cy, s * 0.026f, paint);
        ring.set(cx - s * 0.05f, cy - s * 0.05f, cx + s * 0.05f, cy + s * 0.05f);
    }

    public void tick() {
        invalidate();
    }
}
