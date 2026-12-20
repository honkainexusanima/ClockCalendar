package com.clockcalendar.watch;

import android.content.Intent;
import android.database.Cursor;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** 铃声选择：列出系统闹铃/铃声/通知音，可试听，选择后回传 Uri 与名称。 */
public class RingtoneActivity extends BaseActivity {
    public static final String EXTRA_URI = "uri";
    public static final String EXTRA_NAME = "name";

    private TextView current;
    private Ringtone playing;
    private LinearLayout list;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        build();
    }

    private void build() {
        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.BG);
        setContentView(root);
        root.addView(Ui.topBar(this, Lang.tr("铃声"), new View.OnClickListener() {
            @Override public void onClick(View v) {
                finish();
            }
        }));

        current = Ui.text(this, Lang.tr("点右侧试听，点整行选择"), 9, Ui.SUB);
        current.setPadding(dp(12), dp(2), dp(12), dp(6));
        root.addView(current);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        list = Ui.col(this);
        list.setPadding(dp(10), 0, dp(10), dp(10));
        scroll.addView(list);

        addRow(Lang.tr("系统默认闹铃"), "", "", true);

        addSection(Lang.tr("闹钟铃声"));
        load(RingtoneManager.TYPE_ALARM);
        addSection(Lang.tr("来电铃声"));
        load(RingtoneManager.TYPE_RINGTONE);
        addSection(Lang.tr("通知音"));
        load(RingtoneManager.TYPE_NOTIFICATION);
    }

    private void addSection(String title) {
        list.addView(Ui.section(this, title));
    }

    private void load(int type) {
        Cursor cur = null;
        try {
            RingtoneManager rm = new RingtoneManager(this);
            rm.setType(type);
            cur = rm.getCursor();
            int titleCol = cur.getColumnIndex(android.provider.MediaStore.Audio.Media.TITLE);
            int pos = 0;
            while (cur.moveToNext()) {
                String title = titleCol >= 0 ? cur.getString(titleCol) : "";
                if (title == null || title.isEmpty()) title = Lang.tr("铃声");
                Uri uri = rm.getRingtoneUri(pos);
                if (uri != null) addRow(title, uri.toString(), title, false);
                pos++;
            }
        } catch (Throwable ignored) {
        } finally {
            if (cur != null) try { cur.close(); } catch (Throwable ignored) {}
        }
    }

    private void addRow(String title, final String uri, final String name, boolean isDefault) {
        LinearLayout row = Ui.row(this);
        row.setBackground(Ui.glass(this, 13));
        int ph = dp(11);
        row.setPadding(ph, dp(9), dp(8), dp(9));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(5);
        row.setLayoutParams(lp);

        TextView t = Ui.text(this, title, 10.5f, Ui.TEXT);
        t.setMaxLines(1);
        t.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        row.addView(t);

        TextView play = Ui.text(this, Lang.tr("试听"), 9, Ui.ACCENT);
        play.setPadding(dp(8), dp(3), dp(8), dp(3));
        play.setBackground(Ui.stroke(Ui.CARD, Ui.LINE, 9, this));
        if (isDefault) play.setVisibility(View.GONE);
        play.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                preview(uri);
            }
        });
        row.addView(play);

        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                stopPreview();
                Intent data = new Intent();
                data.putExtra(EXTRA_URI, uri);
                data.putExtra(EXTRA_NAME, isDefault ? Lang.tr("系统默认") : name);
                setResult(RESULT_OK, data);
                finish();
            }
        });
        list.addView(row);
    }

    private void preview(String uri) {
        stopPreview();
        try {
            playing = RingtoneManager.getRingtone(this, Uri.parse(uri));
            if (playing != null) {
                if (android.os.Build.VERSION.SDK_INT >= 21) playing.setAudioAttributes(
                        new android.media.AudioAttributes.Builder()
                                .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build());
                playing.play();
                current.setText(Lang.tr("正在试听：") + playing.getTitle(this));
            }
        } catch (Throwable ignored) {
        }
    }

    private void stopPreview() {
        try {
            if (playing != null && playing.isPlaying()) playing.stop();
        } catch (Throwable ignored) {
        }
        playing = null;
    }

    @Override protected void onPause() {
        super.onPause();
        stopPreview();
    }

    @Override protected void onDestroy() {
        stopPreview();
        super.onDestroy();
    }
}
