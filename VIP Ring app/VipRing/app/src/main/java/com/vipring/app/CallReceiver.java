package com.vipring.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.telephony.TelephonyManager;

public class CallReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!TelephonyManager.ACTION_PHONE_STATE_CHANGED.equals(intent.getAction())) return;

        String state = intent.getStringExtra(TelephonyManager.EXTRA_STATE);
        String number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER);

        if (TelephonyManager.EXTRA_STATE_RINGING.equals(state)) {
            // Android may send RINGING twice; the first one can have no number.
            if (number != null && Prefs.isVip(context, number)) {
                Intent svc = new Intent(context, AlertService.class);
                svc.putExtra("number", number);
                try {
                    context.startForegroundService(svc);
                } catch (Exception e) {
                    // Background start refused: battery optimisation is probably not disabled.
                }
            }
        } else {
            // OFFHOOK (answered / on another call) or IDLE (ended / missed): stop ringing.
            context.stopService(new Intent(context, AlertService.class));
        }
    }
}
