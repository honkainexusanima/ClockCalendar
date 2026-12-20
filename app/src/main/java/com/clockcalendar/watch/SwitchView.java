package com.clockcalendar.watch;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** 小尺寸开关，适合手表屏幕。 */
public class SwitchView extends View {
    public interface OnChange {
        void onChange(boolean checked);
    }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private boolean checked;
    private OnChange listener;

    public SwitchView(Context c, boolean checked) {
        super(c);
        this.checked = checked;
        setLayoutParams(new android.widget.LinearLayout.LayoutParams(
                Ui.dp(c, 36), Ui.dp(c, 20)));
    }

    public void setOnChange(OnChange l) {
        listener = l;
    }

    public boolean isChecked() {
        return checked;
    }

    public void setChecked(boolean v) {
        checked = v;
        invalidate();
    }

    @Override protected void onMeasure(int w, int h) {
        setMeasuredDimension(Ui.dp(getContext(), 36), Ui.dp(getContext(), 20));
    }

    @Override protected void onDraw(Canvas cv) {
        float w = getWidth(), h = getHeight();
        float r = h / 2f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(checked ? Ui.ACCENT : (Ui.isLight() ? 0xFFC7D2DE : 0xFF2B3644));
        box.set(0, 0, w, h);
        cv.drawRoundRect(box, r, r, p);
        float knobR = r - Ui.dp(getContext(), 2);
        float cx = checked ? w - r : r;
        p.setColor(0xFFFFFFFF);
        cv.drawCircle(cx, h / 2f, knobR, p);
    }

    @Override public boolean onTouchEvent(android.view.MotionEvent e) {
        if (e.getAction() == android.view.MotionEvent.ACTION_UP) {
            checked = !checked;
            invalidate();
            if (listener != null) listener.onChange(checked);
            performClick();
        }
        return true;
    }

    @Override public boolean performClick() {
        return super.performClick();
    }
}
