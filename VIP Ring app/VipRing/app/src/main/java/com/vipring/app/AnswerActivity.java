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
        int dp = (int) getResources().getDisplayMetrics().density;
        root.setPadding(24 * dp, 96 * dp, 24 * dp, 56 * dp);
        // Keep clear of the status bar and the navigation bar / gesture area.
        root.setOnApplyWindowInsetsListener((v, ins) -> {
            v.setPadding(24 * dp, 72 * dp + ins.getSystemWindowInsetTop(),
                    24 * dp, 40 * dp + ins.getSystemWindowInsetBottom());
            return ins;
        });

        boolean test = "TEST".equals(number);
        String name = test ? "Test call" : Prefs.nameFor(this, number);
        text(root, "Incoming call", 18, "#B7C6CC");
        text(root, name.isEmpty() ? number : name, 40, "#FFFFFF");
        if (!name.isEmpty() && !test) text(root, number, 22, "#B7C6CC");
        root.addView(new android.view.View(this), new LinearLayout.LayoutParams(1, 0, 1f));

        // Decline on the left, Answer on the right, like the normal phone screen.
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setWeightSum(2f);
        row.addView(circle(-0f, "Decline", "#D9534F", () -> {
            if (!test) {
                try { ((TelecomManager) getSystemService(TELECOM_SERVICE)).endCall(); }
                catch (Exception ignored) { }
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(circle(-135f, "Answer", "#2FA866", () -> {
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

    private LinearLayout circle(float rotation, String label, String color, Runnable action) {
        int dp = (int) getResources().getDisplayMetrics().density;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        android.widget.FrameLayout b = new android.widget.FrameLayout(this);
        b.setBackground(MainActivity.round(color, 1000));
        b.setContentDescription(label);
        b.addView(new PhoneIcon(this, rotation), new android.widget.FrameLayout.LayoutParams(-1, -1));
        b.setOnClickListener(v -> {
            action.run();
            stopService(new Intent(this, AlertService.class));
            finish();
        });
        box.addView(b, new LinearLayout.LayoutParams(84 * dp, 84 * dp));
        text(box, label, 18, "#FFFFFF");
        return box;
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
