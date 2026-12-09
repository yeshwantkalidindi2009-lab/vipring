package com.vipring.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.telecom.TelecomManager;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class AnswerActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable watcher = new Runnable() {
        @Override public void run() {
            if (!AlertService.running) { finish(); return; }
            handler.postDelayed(this, 500);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
                | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);

        String number = getIntent().getStringExtra("number");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackground(new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#243B47"), Color.parseColor("#0E151A")}));
        root.setPadding(48, 160, 48, 120);

        boolean test = "TEST".equals(number);
        String name = test ? "Test call" : Prefs.nameFor(this, number);
        text(root, "Incoming call", 18, "#B7C6CC");
        text(root, name.isEmpty() ? number : name, 40, "#FFFFFF");
        if (!name.isEmpty() && !test) text(root, number, 22, "#B7C6CC");
        root.addView(new android.view.View(this), new LinearLayout.LayoutParams(1, 0, 1f));

        LinearLayout row = new LinearLayout(this);
        row.addView(circle("\u2715", "Decline", "#D9534F", () -> {
            if (!test && android.os.Build.VERSION.SDK_INT >= 28) {
                try { ((TelecomManager) getSystemService(TELECOM_SERVICE)).endCall(); }
                catch (Exception ignored) { }
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(circle("\u260E", "Answer", "#2FA866", () -> {
            if (!test) {
                try { ((TelecomManager) getSystemService(TELECOM_SERVICE)).acceptRingingCall(); }
                catch (Exception ignored) { }
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        root.addView(row, new LinearLayout.LayoutParams(-1, -2));

        setContentView(root);
        handler.post(watcher);
    }

    private void text(LinearLayout parent, String s, int size, String color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(Color.parseColor(color));
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, 12, 0, 12);
        parent.addView(t);
    }

    private LinearLayout circle(String icon, String label, String color, Runnable action) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        Button b = new Button(this);
        b.setText(icon);
        b.setContentDescription(label);
        b.setTextSize(34);
        b.setTextColor(Color.WHITE);
        b.setBackground(MainActivity.round(color, 500));
        b.setStateListAnimator(null);
        b.setOnClickListener(v -> {
            action.run();
            stopService(new Intent(this, AlertService.class));
            finish();
        });
        int size = (int) (88 * getResources().getDisplayMetrics().density);
        box.addView(b, new LinearLayout.LayoutParams(size, size));
        text(box, label, 20, "#FFFFFF");
        return box;
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
