package com.clockcalendar.watch;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import java.util.HashSet;
import java.util.Set;

/** 月历网格：今天圈、选中高亮、日程圆点、农历/节假日小字。 */
public class MonthView extends View {
    public interface Listener {
        void onSelect(long dayMs);

        void onLongPress(long dayMs);

        /** 左右滑动切换月份：dir = 1 下一月，-1 上一月。 */
        void onSwipe(int dir);
    }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint p2 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF cell = new RectF();
    private int year;
    private int month;
    private long selected;
    private final long today = System.currentTimeMillis();
    private final Set<Integer> eventDays = new HashSet<>();
    private final Set<Integer> systemDays = new HashSet<>();
    private final java.util.Map<Integer, Integer> dayColors = new java.util.HashMap<>();
    private Listener listener;
    private long downAt;
    private float downX, downY;

    public MonthView(Context c) {
        super(c);
        long now = System.currentTimeMillis();
        year = TimeU.year(now);
        month = TimeU.month1(now);
        selected = TimeU.startOfDay(now);
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public int year() {
        return year;
    }

    public int month() {
        return month;
    }

    public void setMonth(int y, int m) {
        year = y;
        month = m;
        if (month < 1) {
            month = 12;
            year--;
        } else if (month > 12) {
            month = 1;
            year++;
        }
        invalidate();
    }

    public void setSelected(long dayMs) {
        selected = TimeU.startOfDay(dayMs);
        invalidate();
    }

    public void setMarked(Set<Integer> events, Set<Integer> system) {
        setMarked(events, system, null);
    }

    public void setMarked(Set<Integer> events, Set<Integer> system,
                          java.util.Map<Integer, Integer> colors) {
        eventDays.clear();
        systemDays.clear();
        dayColors.clear();
        if (events != null) eventDays.addAll(events);
        if (system != null) systemDays.addAll(system);
        if (colors != null) dayColors.putAll(colors);
        invalidate();
    }

    private int weekStart() {
        return TimeU.weekStart();   // Calendar.SUNDAY / MONDAY
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        int mode = MeasureSpec.getMode(hSpec);
        int h;
        if (mode == MeasureSpec.EXACTLY) {
            h = MeasureSpec.getSize(hSpec);
        } else {
            h = Ui.dp(getContext(), 31) * 6;
        }
        setMeasuredDimension(w, h);
    }

    @Override protected void onDraw(Canvas cv) {
        int w = getWidth(), h = getHeight();
        float cw = w / 7f;
        float ch = h / 6f;
        int startDow = TimeU.dow(TimeU.at(year, month, 1, 0, 0));
        int startCol = weekStart() == java.util.Calendar.SUNDAY
                ? startDow : (startDow + 6) % 7;
        int days = TimeU.daysInMonth(year, month);

        for (int i = 0; i < 42; i++) {
            int col = i % 7;
            int row = i / 7;
            int dayNum = i - startCol + 1;
            if (dayNum < 1 || dayNum > days) continue;
            float left = col * cw;
            float top = row * ch;
            cell.set(left + cw * 0.06f, top + ch * 0.05f, left + cw * 0.94f, top + ch * 0.95f);

            long ms = TimeU.at(year, month, dayNum, 0, 0);
            boolean isToday = TimeU.sameDay(ms, today);
            boolean isSel = TimeU.sameDay(ms, selected);

            if (isSel) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(Ui.ACCENT);
                cv.drawRoundRect(cell, cw * 0.24f, cw * 0.24f, p);
            } else if (isToday) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Ui.dp(getContext(), 1.2f));
                p.setColor(Ui.ACCENT);
                cv.drawRoundRect(cell, cw * 0.24f, cw * 0.24f, p);
            }

            boolean off = Holidays.isOff(ms);
            String hol = Holidays.offDay(ms);
            String work = Holidays.workDay(ms);

            p.setStyle(Paint.Style.FILL);
            p.setTextAlign(Paint.Align.CENTER);
            p.setFakeBoldText(true);
            p.setTextSize(ch * 0.40f);
            if (isSel) {
                p.setColor(Color.WHITE);
            } else if (off) {
                p.setColor(Ui.RED);
            } else if (TimeU.dow(ms) == 0 || TimeU.dow(ms) == 6) {
                p.setColor(Ui.isLight() ? 0xFFB2543E : 0xFFFFB4A2);
            } else {
                p.setColor(Ui.TEXT);
            }
            float baseY = top + ch * 0.50f;
            cv.drawText(String.valueOf(dayNum), left + cw / 2f, baseY, p);
            p.setFakeBoldText(false);

            // 小字：节假日 > 农历
            Lunar.Date ld = Lunar.solar2lunar(year, month, dayNum);
            String sub = !hol.isEmpty() ? Lang.tr(hol) : (!work.isEmpty() ? Lang.tr("班") : Lang.tr(Lunar.shortLabel(ld)));
            p.setTextSize(ch * 0.26f);
            if (isSel) {
                p.setColor(0xFFFFFFFF);
            } else if (!hol.isEmpty()) {
                p.setColor(Ui.RED);
            } else if (!work.isEmpty()) {
                p.setColor(Ui.SUB);
            } else {
                p.setColor(Ui.SUB);
            }
            cv.drawText(sub, left + cw / 2f, top + ch * 0.82f, p);

            // 日程圆点（有颜色的用日程颜色）
            if (eventDays.contains(dayNum) || systemDays.contains(dayNum)) {
                p2.setStyle(Paint.Style.FILL);
                Integer c = dayColors.get(dayNum);
                int dot = isSel ? Color.WHITE
                        : (c != null ? c : (eventDays.contains(dayNum) ? Ui.GOLD : Ui.ACCENT));
                p2.setColor(dot);
                cv.drawCircle(left + cw / 2f, top + ch * 0.94f, ch * 0.050f, p2);
            }
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getAction()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX();
                downY = e.getY();
                downAt = System.currentTimeMillis();
                return true;
            case MotionEvent.ACTION_UP:
                if (Math.abs(e.getX() - downX) > Ui.dp(getContext(), 26)
                        && Math.abs(e.getY() - downY) < Ui.dp(getContext(), 26)
                        && System.currentTimeMillis() - downAt < 700) {
                    if (listener != null) listener.onSwipe(e.getX() < downX ? 1 : -1);
                    return true;
                }
                if (Math.abs(e.getX() - downX) < Ui.dp(getContext(), 8)
                        && Math.abs(e.getY() - downY) < Ui.dp(getContext(), 8)) {
                    int col = (int) (e.getX() / (getWidth() / 7f));
                    int row = (int) (e.getY() / (getHeight() / 6f));
                    int startDow = TimeU.dow(TimeU.at(year, month, 1, 0, 0));
                    int startCol = weekStart() == java.util.Calendar.SUNDAY
                            ? startDow : (startDow + 6) % 7;
                    int dayNum = row * 7 + col - startCol + 1;
                    if (dayNum >= 1 && dayNum <= TimeU.daysInMonth(year, month)) {
                        final long ms = TimeU.at(year, month, dayNum, 0, 0);
                        if (System.currentTimeMillis() - downAt > 550) {
                            if (listener != null) listener.onLongPress(ms);
                        } else {
                            selected = ms;
                            invalidate();
                            if (listener != null) listener.onSelect(ms);
                        }
                    }
                }
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }
}
