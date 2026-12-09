package com.vipring.app;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {
    static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("vip", Context.MODE_PRIVATE);
    }

    static String numbers(Context c) {
        return sp(c).getString("numbers", "");
    }

    static void setNumbers(Context c, String s) {
        sp(c).edit().putString("numbers", s).apply();
    }

    /** Last 10 digits, so +91 98765 43210 and 09876543210 both match. */
    static String digits(String s) {
        if (s == null) return "";
        String d = s.replaceAll("[^0-9]", "");
        return d.length() > 10 ? d.substring(d.length() - 10) : d;
    }

    static String nameFor(Context c, String incoming) {
        for (String n : numbers(c).split("\\n")) {
            int i = n.indexOf('|');
            if (i > 0 && digits(n.substring(i + 1)).equals(digits(incoming))) return n.substring(0, i);
        }
        return "";
    }

    static boolean isVip(Context c, String incoming) {
        String in = digits(incoming);
        if (in.length() < 7) return false;
        for (String n : numbers(c).split("[,;\\n]")) {
            String d = digits(n.substring(n.indexOf('|') + 1));
            if (!d.isEmpty() && d.equals(in)) return true;
        }
        return false;
    }
}
