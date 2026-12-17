package org.lukumaki.tvleveler;

// Adapted from colsonj/dialogue-mode (MIT).

import android.Manifest;
import android.app.ForegroundServiceStartNotAllowedException;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.media.AudioDeviceCallback;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.audiofx.Visualizer;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import java.util.Locale;

/**
 * Foreground service that keeps the global DynamicsProcessing effect alive.
 *
 * Remote tuning over adb, e.g.:
 *   adb shell am start-foreground-service -n org.lukumaki.tvleveler/.LevelerService \
 *       --ef comp_thr -34 --ef comp_makeup 13 --ei preset 1 --ez enabled true
 */
public class LevelerService extends Service {
    static final String EXTRA_RESTART = "restart";
    /** Only (re)starts the loudness meter if it may run; changes no setting. Sent after RECORD_AUDIO is granted. */
    static final String ACTION_SYNC_METER = "org.lukumaki.tvleveler.SYNC_METER";
    private static final String CHANNEL = "dsp";
    private static final long WATCHDOG_MS = 15_000;
    private static final long WATCHDOG_BACKOFF_MS = 60_000;
    private static final int BACKOFF_AFTER = 2;

    /** Re-attach interval: slows down once re-attaching has failed to win control this many times in a row. */
    static long nextWatchdogDelay(int failures) {
        return failures >= BACKOFF_AFTER ? WATCHDOG_BACKOFF_MS : WATCHDOG_MS;
    }

    /** Off means no effect on the global mix at all, so only an enabled leveler may (re)attach. */
    static boolean shouldAttach(boolean enabled, boolean attached, boolean control) {
        return enabled && !(attached && control);
    }

    /**
     * Open-loop assumption: the Visualizer on session 0 reads the mix before this effect's input gain.
     * Indicated on the TV, not proven. If false, the applied gain is removed from the measured loudness.
     */
    static final boolean MEASURES_BEFORE_GAIN = true;
    private static final long METER_TICK_MS = 100;
    private static final long METER_STALE_MS = 1_000;  // older reading: hold the adjustment
    private static final long METER_DEAD_MS = 10_000;  // no snapshot this long: close, fall back, retry on watchdog

    static volatile LevelerService instance;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final DspEngine engine = new DspEngine();
    private Params params;
    private AudioManager audio;
    private int watchdogFailures; // consecutive re-attaches that still left us without control
    private boolean devicesPrimed; // first callback just lists existing devices

    // Meter: the Visualizer and its callbacks live on meterThread; the adjustment is owned by the main thread.
    private final LoudnessMeter meter = new LoudnessMeter();
    private final AutoLevel level = new AutoLevel(); // main thread
    private HandlerThread meterThread;      // one per service, serializes every Visualizer call
    private Handler meterHandler;
    private Visualizer visualizer;          // meter thread only
    private boolean meterWanted;            // main thread: open requested or running
    private int meterGen;                   // main thread: bumped on stop, so a late open result is ignored
    private volatile boolean meterOn;       // Visualizer capturing
    private volatile long lastSnapshotMs;
    private volatile double loudness = Double.NaN;
    private volatile float adjustment;
    private volatile String meterStatus = "Sound level meter off";
    private float pushedDb;                 // main thread: adjustment last sent to the engine
    private long lastTickMs;
    private int ticks;

    private final Visualizer.OnDataCaptureListener capture = new Visualizer.OnDataCaptureListener() {
        @Override
        public void onWaveFormDataCapture(Visualizer v, byte[] waveform, int samplingRate) {
            meter.addSnapshot(waveform);
            lastSnapshotMs = SystemClock.elapsedRealtime();
        }

        @Override
        public void onFftDataCapture(Visualizer v, byte[] fft, int samplingRate) {
        }
    };

    private final Runnable meterTick = new Runnable() {
        @Override
        public void run() {
            long now = SystemClock.elapsedRealtime();
            if (!meterOn) return;
            if (now - lastSnapshotMs > METER_DEAD_MS) {
                stopMeter("No sound level data for 10 s, using fixed makeup");
                return;
            }
            float dt = Math.min(0.25f, (now - lastTickMs) / 1000f); // bounded step: stable even if the meter reads after the gain
            lastTickMs = now;
            boolean stale = now - lastSnapshotMs > METER_STALE_MS;
            double measured = stale ? Double.NaN : meter.loudnessLufs();
            double gated = stale ? Double.NaN : meter.gatedLoudnessLufs();
            loudness = measured;
            float gain = engine.appliedInputGain();
            adjustment = level.next(adjustment,
                    LoudnessMeter.sourceLoudness(measured, gain, MEASURES_BEFORE_GAIN),
                    LoudnessMeter.sourceLoudness(gated, gain, MEASURES_BEFORE_GAIN),
                    params.liftFraction, params.agcRange, dt);
            if (Math.abs(adjustment - pushedDb) >= 0.1f) { // skip effect writes for tiny moves
                pushAutoLevel(true);
            }
            if (++ticks % 10 == 0) {
                Log.i(DspEngine.TAG, String.format(Locale.US,
                        "meter: loudness=%.1f LUFS gated=%.1f LUFS adjustment=%+.1f dB range=%.0f dB "
                                + "lift_fraction=%.2f input_gain=%+.1f dB",
                        measured, gated, adjustment, params.agcRange, params.liftFraction,
                        engine.appliedInputGain()));
            }
            handler.postDelayed(this, METER_TICK_MS);
        }
    };

    private final Runnable watchdog = new Runnable() {
        @Override
        public void run() {
            if (shouldAttach(params.enabled, engine.isAttached(), engine.hasControl())) {
                Log.w(DspEngine.TAG, "watchdog: effect missing or lost control, re-attaching");
                engine.start(params);
            }
            syncMeter();
            watchdogFailures = !shouldAttach(params.enabled, engine.isAttached(), engine.hasControl())
                    ? 0 : watchdogFailures + 1;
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

    private final Runnable restart = () -> {
        if (params.enabled) engine.start(params);
    };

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

        if (params.enabled) engine.start(params);
        syncMeter();
        audio.registerAudioDeviceCallback(deviceCallback, handler);
        handler.postDelayed(watchdog, WATCHDOG_MS);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_SYNC_METER.equals(intent.getAction())) {
            syncMeter();
            return START_STICKY;
        }
        if (intent != null && intent.getExtras() != null) {
            java.util.Map<String, Object> extras = new java.util.HashMap<>();
            for (String key : intent.getExtras().keySet()) extras.put(key, intent.getExtras().get(key));
            params.applyExtras(extras);
            params.save(this);
            // A smaller profile range takes effect at once, before the next meter tick.
            adjustment = level.next(adjustment, Double.NaN, Double.NaN, params.liftFraction, params.agcRange, 0f);
            pushAutoLevel(meterOn);
            if (!params.enabled) {
                engine.release();
                watchdogFailures = 0;
            } else if (intent.getBooleanExtra(EXTRA_RESTART, false) || !engine.isAttached()) {
                engine.start(params);
            } else {
                engine.apply(params);
            }
            syncMeter();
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

    float adjustmentDb() {
        return adjustment;
    }

    double loudnessLufs() {
        return loudness;
    }

    boolean meterOn() {
        return meterOn;
    }

    String meterStatus() {
        return meterStatus;
    }

    /** Runs the meter only while the leveler is enabled and RECORD_AUDIO is granted; otherwise falls back. */
    private void syncMeter() {
        if (!params.enabled) {
            if (meterWanted) stopMeter("Leveler off");
            return;
        }
        if (meterWanted) return; // running or opening
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            meterStatus = "No permission to measure loudness (RECORD_AUDIO), using fixed makeup";
            return;
        }
        if (meterThread == null) {
            meterThread = new HandlerThread("TVLevelerMeter");
            meterThread.start();
            meterHandler = new Handler(meterThread.getLooper());
        }
        meterWanted = true;
        int gen = meterGen;
        meterHandler.post(() -> openVisualizer(gen));
    }

    /** Meter thread. The listener fires on the Looper of the thread that sets it, so everything Visualizer is here. */
    private void openVisualizer(int gen) {
        try {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                throw new SecurityException("RECORD_AUDIO not granted");
            }
            meter.reset();
            visualizer = new Visualizer(0);
            check(visualizer.setCaptureSize(Visualizer.getCaptureSizeRange()[1]), "setCaptureSize");
            check(visualizer.setScalingMode(Visualizer.SCALING_MODE_AS_PLAYED), "setScalingMode");
            check(visualizer.setDataCaptureListener(capture, Visualizer.getMaxCaptureRate(), true, false),
                    "setDataCaptureListener");
            check(visualizer.setEnabled(true), "setEnabled");
            lastSnapshotMs = SystemClock.elapsedRealtime();
            handler.post(() -> {
                if (gen != meterGen) return; // stopped meanwhile; that stop already queued the close
                meterOn = true;
                level.reset();
                meterStatus = "Measuring loudness (approximate)";
                lastTickMs = SystemClock.elapsedRealtime();
                pushAutoLevel(true);
                handler.removeCallbacks(meterTick);
                handler.postDelayed(meterTick, METER_TICK_MS);
            });
        } catch (Throwable t) {
            Log.e(DspEngine.TAG, "sound level meter failed", t);
            closeVisualizer();
            String why = "Sound level meter failed (" + t.getClass().getSimpleName() + "), using fixed makeup";
            handler.post(() -> {
                if (gen == meterGen) stopMeter(why);
            });
        }
    }

    /** Main thread: the only path from the adjustment to the engine. */
    private void pushAutoLevel(boolean on) {
        pushedDb = adjustment;
        engine.setAutoLevel(adjustment, on);
    }

    private static void check(int result, String call) {
        if (result != Visualizer.SUCCESS) throw new IllegalStateException(call + " returned " + result);
    }

    /** Meter thread. */
    private void closeVisualizer() {
        Visualizer v = visualizer;
        visualizer = null;
        if (v == null) return;
        try {
            v.setEnabled(false);
        } catch (Throwable ignored) {
        }
        try {
            v.release();
        } catch (Throwable ignored) {
        }
    }

    /** Main thread: fallback (adjustment 0, stored makeup) and release; the watchdog may start it again. */
    private void stopMeter(String why) {
        handler.removeCallbacks(meterTick);
        meterOn = false;
        adjustment = 0f;
        level.reset();
        loudness = Double.NaN;
        meterStatus = why;
        pushAutoLevel(false);
        meterGen++;
        if (meterWanted) meterHandler.post(this::closeVisualizer);
        meterWanted = false;
        Log.i(DspEngine.TAG, "meter stopped: " + why);
    }

    @Override
    public void onDestroy() {
        if (meterThread != null) {
            stopMeter("Service stopped");
            meterThread.quitSafely(); // runs the queued close first
        }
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
