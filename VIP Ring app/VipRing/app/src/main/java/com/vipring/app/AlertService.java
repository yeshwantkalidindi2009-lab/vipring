package com.vipring.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.media.audiofx.LoudnessEnhancer;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import java.util.Locale;

public class AlertService extends Service {
    static volatile boolean running = false;
    private static final String CHANNEL = "vip_ring";
    private static final long MAX_RING_MS = 60_000;

    private MediaPlayer player;
    private LoudnessEnhancer booster;
    private Vibrator vibrator;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private String announcement = "";
    private AudioManager audio;
    private int oldAlarmVolume = -1;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String number = intent != null ? intent.getStringExtra("number") : "";
        running = true;

        // Phone in use: open the call screen directly with a quiet notification (no pop-up).
        // Locked or screen off: Android needs a high-priority notification to show full screen.
        boolean inUse = getSystemService(android.os.PowerManager.class).isInteractive()
                && !getSystemService(android.app.KeyguardManager.class).isKeyguardLocked()
                && android.provider.Settings.canDrawOverlays(this);
        String channel = inUse ? "vip_quiet" : CHANNEL;
        NotificationManager nm = getSystemService(NotificationManager.class);
        NotificationChannel ch = new NotificationChannel(channel, inUse ? "Ongoing ring" : "Incoming calls",
                inUse ? NotificationManager.IMPORTANCE_LOW : NotificationManager.IMPORTANCE_HIGH);
        ch.setSound(null, null); // we play the sound ourselves
        nm.createNotificationChannel(ch);

        Intent full = new Intent(this, AnswerActivity.class)
                .putExtra("number", number)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 1, full,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        Notification n = new Notification.Builder(this, channel)
                .setSmallIcon(android.R.drawable.sym_call_incoming)
                .setContentTitle("Incoming call")
                .setContentText(number)
                .setCategory(Notification.CATEGORY_CALL)
                .setOngoing(true)
                .setContentIntent(pi)
                .setFullScreenIntent(inUse ? null : pi, !inUse)
                .build();

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        } else {
            startForeground(1, n);
        }

        if (player == null) {
            startRinging();
            // Short delay so this screen opens on top of the phone's own call screen.
            if (android.provider.Settings.canDrawOverlays(this))
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    if (running) startActivity(full);
                }, 800);
        }
        handler.removeCallbacksAndMessages(null);
        handler.postDelayed(this::stopSelf, MAX_RING_MS);

        // After 5 seconds, say who is calling (and repeat while it keeps ringing).
        String name = "TEST".equals(number) ? "Test" : Prefs.nameFor(this, number);
        if (name.isEmpty() && number != null) name = number.replaceAll("[^0-9]", " ").trim().replaceAll("(?<=\\d)(?=\\d)", " ");
        announcement = "You are getting a call from " + name;
        if (tts == null) {
            tts = new TextToSpeech(this, st -> {
                if (st == TextToSpeech.SUCCESS) {
                    tts.setLanguage(Locale.getDefault());
                    tts.setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
                    tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                        @Override public void onStart(String id) { }
                        @Override public void onDone(String id) { handler.post(() -> duck(false)); }
                        @Override public void onError(String id) { handler.post(() -> duck(false)); }
                    });
                    ttsReady = true;
                }
            });
        }
        handler.postDelayed(announce, 5000);
        return START_NOT_STICKY;
    }

    private final Runnable announce = new Runnable() {
        @Override public void run() {
            if (!running) return;
            if (ttsReady && player != null) {
                duck(true);
                android.os.Bundle p = new android.os.Bundle();
                p.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1f);
                tts.speak(announcement, TextToSpeech.QUEUE_FLUSH, p, "vip");
            }
            handler.postDelayed(this, 12000);
        }
    };

    /** Make the ringtone quieter while the voice speaks, so the name is clear. */
    private void duck(boolean on) {
        try { if (player != null) player.setVolume(on ? 0.2f : 1f, on ? 0.2f : 1f); } catch (Exception ignored) { }
    }

    private void startRinging() {
        try {
            audio = (AudioManager) getSystemService(AUDIO_SERVICE);
            oldAlarmVolume = audio.getStreamVolume(AudioManager.STREAM_ALARM);
            audio.setStreamVolume(AudioManager.STREAM_ALARM,
                    audio.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0);
        } catch (Exception ignored) { }

        try {
            Uri uri = RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_RINGTONE);
            if (uri == null) uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build());
            player.setDataSource(this, uri);
            player.setLooping(true);
            player.prepare();
            player.setVolume(1f, 1f);
            try {
                booster = new LoudnessEnhancer(player.getAudioSessionId());
                booster.setTargetGain(2000); // extra 20 dB boost
                booster.setEnabled(true);
            } catch (Exception ignored) { }
            player.start();
        } catch (Exception ignored) { }

        try {
            vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0, 800, 600}, 0),
                    new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build());
        } catch (Exception ignored) { }
    }

    @Override
    public void onDestroy() {
        running = false;
        handler.removeCallbacksAndMessages(null);
        try { if (tts != null) { tts.stop(); tts.shutdown(); } } catch (Exception ignored) { }
        try { if (player != null) { player.stop(); player.release(); } } catch (Exception ignored) { }
        try { if (booster != null) booster.release(); } catch (Exception ignored) { }
        try { if (vibrator != null) vibrator.cancel(); } catch (Exception ignored) { }
        try {
            if (audio != null && oldAlarmVolume >= 0)
                audio.setStreamVolume(AudioManager.STREAM_ALARM, oldAlarmVolume, 0);
        } catch (Exception ignored) { }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
