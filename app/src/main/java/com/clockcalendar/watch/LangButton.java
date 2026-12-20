package com.clockcalendar.watch;

import android.content.Context;
import android.widget.Button;

public class LangButton extends Button {
    public LangButton(Context c) {
        super(c);
    }

    @Override
    public void setText(CharSequence text, BufferType type) {
        super.setText(Lang.tr(text), type);
    }
}
