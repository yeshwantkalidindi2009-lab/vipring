package com.vipring.app;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private EditText numbers;
    private TextView status;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(40, 40, 40, 40);

        root.addView(text("VIP Ring", 28, true));
        root.addView(text("Calls from these numbers will ring loudly, even on silent or during another call. "
                + "Enter one number per line.", 15, false));

        numbers = new EditText(this);
        numbers.setHint("+91 98765 43210");
        numbers.setMinLines(3);
        numbers.setGravity(Gravity.TOP);
        numbers.setText(Prefs.numbers(this));
        root.addView(numbers);

        root.addView(button("1. Save numbers", v -> {
            Prefs.setNumbers(this, numbers.getText().toString());
            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show();
            refresh();
        }));
        root.addView(button("2. Allow phone, call log & notifications", v -> askPermissions()));
        root.addView(button("3. Allow display over other apps", v -> startActivity(
                new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())))));
        root.addView(button("4. Turn off battery optimisation", v -> {
            try {
                startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:" + getPackageName())));
            } catch (Exception e) {
                startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            }
        }));
        if (Build.VERSION.SDK_INT >= 34) {
            root.addView(button("5. Allow full-screen alerts", v -> startActivity(
                    new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                            Uri.parse("package:" + getPackageName())))));
        }
        root.addView(button("Test ring now", v -> {
            Intent svc = new Intent(this, AlertService.class);
            svc.putExtra("number", "TEST");
            startForegroundService(svc);
        }));

        status = text("", 15, false);
        root.addView(status);

        ScrollView sv = new ScrollView(this);
        sv.addView(root);
        setContentView(sv);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void askPermissions() {
        List<String> p = new ArrayList<>();
        p.add(Manifest.permission.READ_PHONE_STATE);
        p.add(Manifest.permission.READ_CALL_LOG);
        p.add(Manifest.permission.ANSWER_PHONE_CALLS);
        if (Build.VERSION.SDK_INT >= 33) p.add(Manifest.permission.POST_NOTIFICATIONS);
        requestPermissions(p.toArray(new String[0]), 1);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        refresh();
    }

    private boolean has(String perm) {
        return checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED;
    }

    private void refresh() {
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        boolean battery = pm.isIgnoringBatteryOptimizations(getPackageName());
        boolean overlay = Settings.canDrawOverlays(this);
        boolean phone = has(Manifest.permission.READ_PHONE_STATE)
                && has(Manifest.permission.READ_CALL_LOG)
                && has(Manifest.permission.ANSWER_PHONE_CALLS);
        boolean fsi = true;
        if (Build.VERSION.SDK_INT >= 34) {
            fsi = getSystemService(NotificationManager.class).canUseFullScreenIntent();
        }
        status.setText("\nStatus\n"
                + mark(phone) + " Phone & call log permissions\n"
                + mark(overlay) + " Display over other apps\n"
                + mark(battery) + " Battery optimisation off\n"
                + mark(fsi) + " Full-screen alerts\n"
                + mark(!Prefs.numbers(this).trim().isEmpty()) + " At least one VIP number saved\n\n"
                + "On Xiaomi, Vivo, Oppo, Realme and Samsung also enable Autostart / "
                + "'Allow background activity' for this app in system settings.");
    }

    private String mark(boolean ok) { return ok ? "[OK]" : "[ ]"; }

    private TextView text(String s, int size, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setPadding(0, 12, 0, 12);
        if (bold) t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        return t;
    }

    private Button button(String s, android.view.View.OnClickListener l) {
        Button bt = new Button(this);
        bt.setText(s);
        bt.setAllCaps(false);
        bt.setOnClickListener(l);
        return bt;
    }
}
