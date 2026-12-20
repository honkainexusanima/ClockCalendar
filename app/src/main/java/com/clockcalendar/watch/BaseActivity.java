package com.clockcalendar.watch;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Window;
import android.view.WindowManager;

/** 所有页面的基类：主题、字体、权限与尺寸换算。 */
public abstract class BaseActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.applyMetrics(this);
        Ui.applyTheme(this);
        Window w = getWindow();
        w.setBackgroundDrawable(new ColorDrawable(Ui.BG));
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            w.setStatusBarColor(Ui.BG);
            w.setNavigationBarColor(Ui.BG);
        }
    }

    @Override protected void onResume() {
        super.onResume();
        Ui.applyMetrics(this);
        FontManager.attach(this);
    }

    protected int dp(float v) {
        return Ui.dp(this, v);
    }

    protected int sp(float v) {
        return Ui.sp(this, v);
    }

    protected boolean has(String perm) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true;
        return checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED;
    }

    protected void ask(String[] perms, int code) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return;
        try {
            requestPermissions(perms, code);
        } catch (Throwable ignored) {
        }
    }

    protected boolean notificationsOk() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true;
        return has("android.permission.POST_NOTIFICATIONS");
    }

    /** 语言/字体/主题改动后重建界面。 */
    protected void refreshUi() {
        Ui.resetMetrics();
        Ui.applyMetrics(this);
        FontManager.clearCache();
        recreate();
    }
}
