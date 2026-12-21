package com.clockcalendar.watch;

import android.content.Context;

/** 统一刷新所有桌面组件。 */
final class Widgets {
    private Widgets() {}

    static void refreshAll(Context c) {
        ClockWidget.refresh(c);
        MonthWidget.refresh(c);
        AgendaWidget.refresh(c);
    }
}
