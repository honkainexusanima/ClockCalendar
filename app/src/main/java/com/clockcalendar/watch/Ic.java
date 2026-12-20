package com.clockcalendar.watch;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** 内置矢量图标：时钟 / 日历 / 闹钟 / 秒表 / 齿轮 / 加号 / 左右箭头 / 勾。 */
public class Ic extends View {
    public static final int CLOCK = 0;
    public static final int CALENDAR = 1;
    public static final int BELL = 2;
    public static final int TIMER = 3;
    public static final int GEAR = 4;
    public static final int PLUS = 5;
    public static final int LEFT = 6;
    public static final int RIGHT = 7;
    public static final int CHECK = 8;
    public static final int TRASH = 9;
    public static final int SEARCH = 10;
    public static final int MOON = 11;
    public static final int WORLD = 12;
    public static final int MUSIC = 13;
    public static final int BELL_OFF = 14;
    public static final int SUN = 15;

    private final int type;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int color;

    public Ic(Context c, int type, int sizePx, int color) {
        super(c);
        this.type = type;
        this.color = color;
        paint.setColor(color);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1.5f, sizePx * 0.09f));
        paint.setStrokeCap(Paint.Cap.ROUND);
        setLayoutParams(new android.widget.LinearLayout.LayoutParams(sizePx, sizePx));
    }

    public void setColor(int c) {
        color = c;
        paint.setColor(c);
        invalidate();
    }

    @Override protected void onDraw(Canvas cv) {
        int w = getWidth(), h = getHeight();
        float s = Math.min(w, h);
        float cx = w / 2f, cy = h / 2f;
        float r = s * 0.34f;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1.2f, s * 0.085f));
        paint.setColor(color);
        switch (type) {
            case CLOCK: {
                cv.drawCircle(cx, cy, r, paint);
                cv.drawLine(cx, cy, cx, cy - r * 0.62f, paint);
                cv.drawLine(cx, cy, cx + r * 0.48f, cy + r * 0.18f, paint);
                break;
            }
            case CALENDAR: {
                RectF box = new RectF(cx - s * 0.36f, cy - s * 0.30f, cx + s * 0.36f, cy + s * 0.34f);
                paint.setStyle(Paint.Style.FILL);
                cv.drawRoundRect(box, s * 0.10f, s * 0.10f, paint);
                // 顶部条
                RectF top = new RectF(box.left, box.top, box.right, box.top + s * 0.16f);
                Paint p2 = new Paint(paint);
                p2.setColor(0xFF0A0E13);
                p2.setAlpha(color == 0xFF0A0E13 ? 0 : 160);
                cv.drawRoundRect(top, s * 0.10f, s * 0.10f, p2);
                // 日期点
                Paint dot = new Paint(paint);
                dot.setColor(color == 0xFF0A0E13 ? Color.WHITE : 0xFF0A0E13);
                float dd = s * 0.075f;
                for (int i = 0; i < 4; i++) {
                    float dx = cx - s * 0.18f + (i % 2) * s * 0.24f;
                    float dy = cy + s * 0.02f + (i / 2) * s * 0.16f;
                    cv.drawCircle(dx, dy, dd, dot);
                }
                break;
            }
            case BELL: {
                Path p = new Path();
                p.moveTo(cx - r * 0.85f, cy + r * 0.55f);
                p.lineTo(cx - r * 0.62f, cy + r * 0.30f);
                p.lineTo(cx - r * 0.62f, cy - r * 0.15f);
                p.quadTo(cx, cy - r * 1.35f, cx + r * 0.62f, cy - r * 0.15f);
                p.lineTo(cx + r * 0.62f, cy + r * 0.30f);
                p.lineTo(cx + r * 0.85f, cy + r * 0.55f);
                p.close();
                cv.drawPath(p, paint);
                paint.setStyle(Paint.Style.FILL);
                cv.drawCircle(cx, cy + r * 0.78f, s * 0.05f, paint);
                break;
            }
            case TIMER: {
                cv.drawCircle(cx, cy + s * 0.04f, r * 0.92f, paint);
                cv.drawLine(cx, cy + s * 0.04f, cx, cy - r * 0.42f, paint);
                cv.drawLine(cx - s * 0.10f, cy - r * 1.22f, cx + s * 0.10f, cy - r * 1.22f, paint);
                cv.drawLine(cx, cy - r * 1.22f, cx, cy - r * 0.92f, paint);
                break;
            }
            case GEAR: {
                Paint fill = new Paint(paint);
                fill.setStyle(Paint.Style.FILL);
                cv.drawCircle(cx, cy, r * 0.62f, fill);
                Paint hole = new Paint(fill);
                hole.setColor(0xFF000000);
                cv.drawCircle(cx, cy, r * 0.24f, hole);
                paint.setStyle(Paint.Style.STROKE);
                cv.drawCircle(cx, cy, r * 0.95f, paint);
                break;
            }
            case PLUS: {
                cv.drawLine(cx - r * 0.8f, cy, cx + r * 0.8f, cy, paint);
                cv.drawLine(cx, cy - r * 0.8f, cx, cy + r * 0.8f, paint);
                break;
            }
            case LEFT: {
                cv.drawLine(cx + r * 0.35f, cy - r * 0.6f, cx - r * 0.35f, cy, paint);
                cv.drawLine(cx - r * 0.35f, cy, cx + r * 0.35f, cy + r * 0.6f, paint);
                break;
            }
            case RIGHT: {
                cv.drawLine(cx - r * 0.35f, cy - r * 0.6f, cx + r * 0.35f, cy, paint);
                cv.drawLine(cx + r * 0.35f, cy, cx - r * 0.35f, cy + r * 0.6f, paint);
                break;
            }
            case CHECK: {
                cv.drawLine(cx - r * 0.6f, cy, cx - r * 0.12f, cy + r * 0.5f, paint);
                cv.drawLine(cx - r * 0.12f, cy + r * 0.5f, cx + r * 0.68f, cy - r * 0.5f, paint);
                break;
            }
            case TRASH: {
                RectF box = new RectF(cx - r * 0.55f, cy - r * 0.35f, cx + r * 0.55f, cy + r * 0.85f);
                cv.drawRoundRect(box, s * 0.06f, s * 0.06f, paint);
                cv.drawLine(cx - r * 0.9f, cy - r * 0.55f, cx + r * 0.9f, cy - r * 0.55f, paint);
                cv.drawLine(cx - r * 0.3f, cy - r * 0.55f, cx - r * 0.3f, cy - r * 0.85f, paint);
                cv.drawLine(cx + r * 0.3f, cy - r * 0.55f, cx + r * 0.3f, cy - r * 0.85f, paint);
                break;
            }
            case SEARCH: {
                cv.drawCircle(cx - r * 0.18f, cy - r * 0.18f, r * 0.72f, paint);
                cv.drawLine(cx + r * 0.36f, cy + r * 0.36f, cx + r * 0.92f, cy + r * 0.92f, paint);
                break;
            }
            case MOON: {
                Path p = new Path();
                p.addArc(new RectF(cx - r, cy - r, cx + r, cy + r), 60, 240);
                p.arcTo(new RectF(cx - r * 0.62f, cy - r * 1.1f, cx + r * 1.35f, cy + r * 0.86f), 300, -240);
                p.close();
                paint.setStyle(Paint.Style.FILL);
                cv.drawPath(p, paint);
                break;
            }
            case WORLD: {
                cv.drawCircle(cx, cy, r, paint);
                cv.drawOval(new RectF(cx - r * 1.05f, cy - r * 0.55f, cx + r * 1.05f, cy + r * 0.55f), paint);
                cv.drawLine(cx - r, cy, cx + r, cy, paint);
                cv.drawLine(cx, cy - r, cx, cy + r, paint);
                break;
            }
            case MUSIC: {
                paint.setStyle(Paint.Style.FILL);
                cv.drawCircle(cx - r * 0.42f, cy + r * 0.55f, r * 0.34f, paint);
                cv.drawCircle(cx + r * 0.62f, cy + r * 0.30f, r * 0.34f, paint);
                paint.setStyle(Paint.Style.STROKE);
                cv.drawLine(cx - r * 0.10f, cy + r * 0.55f, cx - r * 0.10f, cy - r * 0.72f, paint);
                cv.drawLine(cx + r * 0.94f, cy + r * 0.30f, cx + r * 0.94f, cy - r * 0.95f, paint);
                cv.drawLine(cx - r * 0.10f, cy - r * 0.72f, cx + r * 0.94f, cy - r * 0.95f, paint);
                break;
            }
            case SUN: {
                paint.setStyle(Paint.Style.FILL);
                cv.drawCircle(cx, cy, r * 0.55f, paint);
                paint.setStyle(Paint.Style.STROKE);
                for (int i = 0; i < 8; i++) {
                    double ang = Math.PI / 4 * i;
                    float x1 = (float) (cx + Math.cos(ang) * r * 0.85f);
                    float y1 = (float) (cy + Math.sin(ang) * r * 0.85f);
                    float x2 = (float) (cx + Math.cos(ang) * r * 1.25f);
                    float y2 = (float) (cy + Math.sin(ang) * r * 1.25f);
                    cv.drawLine(x1, y1, x2, y2, paint);
                }
                paint.setStyle(Paint.Style.STROKE);
                break;
            }
            case BELL_OFF: {
                Path p = new Path();
                p.moveTo(cx - r * 0.85f, cy + r * 0.55f);
                p.lineTo(cx - r * 0.62f, cy + r * 0.30f);
                p.lineTo(cx - r * 0.62f, cy - r * 0.15f);
                p.quadTo(cx, cy - r * 1.35f, cx + r * 0.62f, cy - r * 0.15f);
                p.lineTo(cx + r * 0.62f, cy + r * 0.30f);
                p.lineTo(cx + r * 0.85f, cy + r * 0.55f);
                p.close();
                cv.drawPath(p, paint);
                cv.drawLine(cx - r * 1.0f, cy - r * 0.95f, cx + r * 1.0f, cy + r * 0.95f, paint);
                break;
            }
            default:
                break;
        }
    }
}
