package com.vipring.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private LinearLayout root;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(40, 60, 40, 40);
        ScrollView sv = new ScrollView(this);
        sv.setFitsSystemWindows(true);
        sv.addView(root);
        sv.setBackgroundColor(Color.parseColor("#F3F5F4"));
        getWindow().setStatusBarColor(Color.parseColor("#F3F5F4"));
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        setContentView(sv);
    }

    @Override
    protected void onResume() {
        super.onResume();
        draw();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        for (int i = 0; i < res.length; i++) {
            // Blocked by the system: send the person to the app's settings page.
            if (res[i] != PackageManager.PERMISSION_GRANTED
                    && !shouldShowRequestPermissionRationale(perms[i])) {
                open(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                break;
            }
        }
        draw();
    }

    private void draw() {
        root.removeAllViews();
        List<String> list = numbers();
        label("VIP Ring", 34);

        if (needsPermissions() || needsOverlay() || needsBattery() || needsFullScreen()) {
            button("Finish setup", "#A8641E", v -> nextStep());
        } else if (!list.isEmpty()) {
            label("\u2713 Ready", 20);
        }

        label("Important callers", 22);
        if (list.isEmpty()) label("No one added yet", 18);
        for (String n : list) {
            String shown = n.replace("|", "\n");
            label(shown, 24);
            button("Remove", "#FFFFFF", v -> new AlertDialog.Builder(this)
                    .setMessage("Remove " + shown + "?")
                    .setPositiveButton("Yes, remove", (d, w) -> {
                        List<String> l = numbers();
                        l.remove(n);
                        save(l);
                    })
                    .setNegativeButton("No", null)
                    .show());
        }

        button("Add caller", "#2F6F73", v -> addNumber());
        button("Test call", "#54666E", v -> {
            startForegroundService(new Intent(this, AlertService.class).putExtra("number", "TEST"));
            startActivity(new Intent(this, AnswerActivity.class).putExtra("number", "TEST"));
        });
    }

    private void addNumber() {
        EditText in = new EditText(this);
        in.setInputType(InputType.TYPE_CLASS_PHONE);
        in.setTextSize(24);
        in.setHint("Phone number");
        EditText who = new EditText(this);
        who.setTextSize(24);
        who.setHint("Name (e.g. Sir)");
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(48, 16, 48, 0);
        box.addView(who);
        box.addView(in);
        new AlertDialog.Builder(this)
                .setTitle("Add caller")
                .setView(box)
                .setPositiveButton("Save", (d, w) -> {
                    String n = in.getText().toString().trim();
                    if (Prefs.digits(n).length() < 7) {
                        Toast.makeText(this, "Number is too short", Toast.LENGTH_LONG).show();
                        return;
                    }
                    List<String> l = numbers();
                    String name = who.getText().toString().replaceAll("[|,;\\n]", " ").trim();
                    l.add(name.isEmpty() ? n : name + "|" + n.replaceAll("[,;]", ""));
                    save(l);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private List<String> numbers() {
        List<String> l = new ArrayList<>();
        for (String n : Prefs.numbers(this).split("[,;\\n]")) {
            if (!n.trim().isEmpty()) l.add(n.trim());
        }
        return l;
    }

    private void save(List<String> l) {
        Prefs.setNumbers(this, String.join("\n", l));
        draw();
    }

    private List<String> missing() {
        List<String> p = new ArrayList<>();
        p.add(Manifest.permission.READ_PHONE_STATE);
        p.add(Manifest.permission.READ_CALL_LOG);
        p.add(Manifest.permission.ANSWER_PHONE_CALLS);
        if (Build.VERSION.SDK_INT >= 33) p.add(Manifest.permission.POST_NOTIFICATIONS);
        p.removeIf(x -> checkSelfPermission(x) == PackageManager.PERMISSION_GRANTED);
        return p;
    }

    private boolean needsPermissions() { return !missing().isEmpty(); }

    private boolean needsOverlay() { return !Settings.canDrawOverlays(this); }

    private boolean needsBattery() {
        return !getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName());
    }

    private boolean needsFullScreen() {
        return Build.VERSION.SDK_INT >= 34
                && !getSystemService(NotificationManager.class).canUseFullScreenIntent();
    }

    private void nextStep() {
        if (needsPermissions()) requestPermissions(missing().toArray(new String[0]), 1);
        else if (needsOverlay()) open(Settings.ACTION_MANAGE_OVERLAY_PERMISSION);
        else if (needsBattery()) open(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
        else if (needsFullScreen()) open(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT);
    }

    private void open(String action) {
        try {
            startActivity(new Intent(action, Uri.parse("package:" + getPackageName())));
        } catch (Exception e) {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }

    static android.graphics.drawable.GradientDrawable round(String color, float radius) {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(Color.parseColor(color));
        g.setCornerRadius(radius);
        return g;
    }

    private void label(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(Color.parseColor("#1F2A30"));
        t.setPadding(8, 32, 8, 4);
        root.addView(t);
    }

    private void button(String s, String color, View.OnClickListener l) {
        Button bt = new Button(this);
        bt.setText(s);
        bt.setAllCaps(false);
        bt.setTextSize(21);
        bt.setTextColor(Color.parseColor(color.equals("#FFFFFF") ? "#A63D36" : "#FFFFFF"));
        bt.setBackground(round(color, 48));
        bt.setStateListAnimator(null);
        bt.setPadding(24, 36, 24, 36);
        bt.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = 24;
        root.addView(bt, lp);
    }
}
