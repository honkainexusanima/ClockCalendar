package com.clockcalendar.watch;

import android.content.Context;
import android.widget.TextView;

/** setText 时自动查语言表，切换语言后所有文本同步更新。 */
public class LangTextView extends TextView {
    public LangTextView(Context c) {
        super(c);
    }

    @Override
    public void setText(CharSequence text, BufferType type) {
        super.setText(Lang.tr(text), type);
    }
}
