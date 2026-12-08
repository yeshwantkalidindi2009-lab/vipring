package com.vipring.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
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
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.parseColor("#111111"));
        root.setPadding(48, 48, 48, 48);

        TextView t = new TextView(this);
        t.setText("VIP CALL\n" + (number == null ? "" : number));
        t.setTextColor(Color.WHITE);
        t.setTextSize(32);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        root.addView(t, new LinearLayout.LayoutParams(-1, 0, 1f));

        Button answer = new Button(this);
        answer.setText("ANSWER");
        answer.setTextSize(28);
        answer.setBackgroundColor(Color.parseColor("#1B9E3E"));
        answer.setTextColor(Color.WHITE);
        answer.setOnClickListener(v -> {
            try {
                ((TelecomManager) getSystemService(TELECOM_SERVICE)).acceptRingingCall();
            } catch (Exception ignored) { }
            stopService(new Intent(this, AlertService.class));
            finish();
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 0, 1f);
        lp.bottomMargin = 32;
        root.addView(answer, lp);

        Button dismiss = new Button(this);
        dismiss.setText("STOP SOUND");
        dismiss.setTextSize(22);
        dismiss.setBackgroundColor(Color.parseColor("#B3261E"));
        dismiss.setTextColor(Color.WHITE);
        dismiss.setOnClickListener(v -> {
            stopService(new Intent(this, AlertService.class));
            finish();
        });
        root.addView(dismiss, new LinearLayout.LayoutParams(-1, 0, 0.5f));

        setContentView(root);
        handler.post(watcher);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
