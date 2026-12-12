package org.lukumaki.tvleveler;

// Adapted from colsonj/dialogue-mode (MIT).

import android.app.ForegroundServiceStartNotAllowedException;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioDeviceCallback;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

/**
 * Foreground service that keeps the global DynamicsProcessing effect alive.
 *
 * Remote tuning over adb, e.g.:
 *   adb shell am start-foreground-service -n org.lukumaki.tvleveler/.LevelerService \
 *       --ef comp_thr -34 --ef comp_makeup 13 --ei preset 3 --ez enabled true
 */
public class LevelerService extends Service {
    static final String EXTRA_RESTART = "restart";
    private static final String CHANNEL = "dsp";
    private static final long WATCHDOG_MS = 15_000;
    private static final long WATCHDOG_BACKOFF_MS = 60_000;
    private static final int BACKOFF_AFTER = 2;

    /** Re-attach interval: slows down once re-attaching has failed to win control this many times in a row. */
    static long nextWatchdogDelay(int failures) {
        return failures >= BACKOFF_AFTER ? WATCHDOG_BACKOFF_MS : WATCHDOG_MS;
    }

    static volatile LevelerService instance;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final DspEngine engine = new DspEngine();
    private Params params;
    private AudioManager audio;
    private int watchdogFailures; // consecutive re-attaches that still left us without control
    private boolean devicesPrimed; // first callback just lists existing devices

    private final Runnable watchdog = new Runnable() {
        @Override
        public void run() {
            if (!engine.isAttached() || !engine.hasControl()) {
                Log.w(DspEngine.TAG, "watchdog: effect missing or lost control, re-attaching");
                engine.start(params);
            }
            watchdogFailures = engine.isAttached() && engine.hasControl() ? 0 : watchdogFailures + 1;
            handler.postDelayed(this, nextWatchdogDelay(watchdogFailures));
        }
    };

    // Output routing changes can drop global effects; re-attach shortly afterwards.
    private final AudioDeviceCallback deviceCallback = new AudioDeviceCallback() {
        @Override
        public void onAudioDevicesAdded(AudioDeviceInfo[] added) {
            if (!devicesPrimed) {
                devicesPrimed = true;
                return;
            }
            scheduleRestart();
        }

        @Override
        public void onAudioDevicesRemoved(AudioDeviceInfo[] removed) {
            scheduleRestart();
        }
    };

    private final Runnable restart = () -> engine.start(params);

    static void send(Context c, Intent extras) {
        Intent i = new Intent(c, LevelerService.class);
        if (extras != null) i.putExtras(extras);
        c.startForegroundService(i);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        params = Params.load(this);
        audio = getSystemService(AudioManager.class);
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(
                CHANNEL, "TV Leveler", NotificationManager.IMPORTANCE_LOW));
        Notification n = new Notification.Builder(this, CHANNEL)
                .setContentTitle("TV Leveler running")
                .setSmallIcon(R.drawable.icon)
                .setOngoing(true)
                .build();
        // specialUse exists from API 34; older platforms do not know the type bit, so they get the plain call.
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(1, n);
            }
        } catch (IllegalStateException e) {
            // API 31+: the system may refuse a foreground start (e.g. from the background); give up quietly.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    && e instanceof ForegroundServiceStartNotAllowedException) {
                Log.w(DspEngine.TAG, "foreground start not allowed, stopping", e);
                stopSelf();
                return;
            }
            throw e;
        }

        engine.start(params);
        audio.registerAudioDeviceCallback(deviceCallback, handler);
        handler.postDelayed(watchdog, WATCHDOG_MS);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && intent.getExtras() != null) {
            java.util.Map<String, Object> extras = new java.util.HashMap<>();
            for (String key : intent.getExtras().keySet()) extras.put(key, intent.getExtras().get(key));
            params.applyExtras(extras);
            params.save(this);
            if (intent.getBooleanExtra(EXTRA_RESTART, false)) engine.start(params);
            else engine.apply(params);
        }
        Log.i(DspEngine.TAG, "status: " + engine.status() + " | " + params);
        return START_STICKY;
    }

    private void scheduleRestart() {
        handler.removeCallbacks(restart);
        handler.postDelayed(restart, 1500);
    }

    boolean attached() {
        return engine.isAttached();
    }

    boolean hasControl() {
        return engine.hasControl();
    }

    Params params() {
        return params;
    }

    String status() {
        if (watchdogFailures >= BACKOFF_AFTER) return "Another app holds the audio effect";
        return engine.status() + (engine.hasControl() || !engine.isAttached() ? "" : " (lost control)");
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        audio.unregisterAudioDeviceCallback(deviceCallback);
        engine.release();
        instance = null;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
