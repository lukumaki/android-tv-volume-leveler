package org.lukumaki.tvleveler;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

/** The one screen: five glass tiles in a centered column, then the status strip. D-pad driven. */
public class MainActivity extends Activity {
    private static boolean askedMic; // once per process start, so a denied answer never loops
    private static final int MATCH = LinearLayout.LayoutParams.MATCH_PARENT, WRAP = LinearLayout.LayoutParams.WRAP_CONTENT;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refresher = this::refresh;
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            refresh();
            handler.postDelayed(this, 1000);
        }
    };

    private Params params;
    private Card title, output, profile, tone, board;
    private Card[] tiles;
    private Switch toggle;
    private TextView strip;
    private ProgressBar bar;
    private final TextView[] chips = new TextView[Params.PRESET_NAMES.length];
    private final TextView[] controls = new TextView[2]; // Voice, Bass
    private int chipCursor, toneCursor;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        params = Params.load(this);

        title = new Card(this, R.string.app_name);
        title.title.setTextSize(30);
        title.title.setTextColor(getColor(R.color.text_primary));
        title.value.setTextSize(15);
        title.value.setTypeface(Typeface.DEFAULT);
        title.value.setTextColor(getColor(R.color.text_secondary));
        title.value.setText(R.string.app_subtitle);
        toggle = Tiles.onOffSwitch(this);
        title.addEnd(toggle);

        output = new Card(this, R.string.tile_output);
        output.setFocusable(false); // information only, the cursor skips it

        profile = new Card(this, R.string.tile_profile);
        profile.value.setVisibility(View.GONE);
        profile.addBody(Tiles.row(this, chips, 18));
        tone = new Card(this, R.string.tile_tone);
        tone.value.setVisibility(View.GONE);
        tone.addBody(Tiles.row(this, controls, 20));
        board = new Card(this, R.string.tile_board);
        board.value.setVisibility(View.GONE);
        board.detail.setTextSize(14);
        tiles = new Card[] {title, output, profile, tone, board};

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setClipChildren(false);
        column.setPadding(0, dp(32), 0, dp(32));
        for (Card t : tiles) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, WRAP);
            lp.topMargin = t == title ? 0 : dp(12);
            column.addView(t, lp);
        }
        strip = new TextView(this);
        strip.setTextSize(16);
        strip.setTextColor(getColor(R.color.text_secondary));
        strip.setPadding(dp(4), dp(20), dp(4), dp(8));
        column.addView(strip);
        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setProgressTintList(ColorStateList.valueOf(getColor(R.color.switch_on)));
        column.addView(bar, new LinearLayout.LayoutParams(MATCH, dp(6)));

        ScrollView scroll = new ScrollView(this);
        scroll.setClipChildren(false);
        int width = Math.round(getResources().getDisplayMetrics().widthPixels * 0.64f);
        scroll.addView(column, new FrameLayout.LayoutParams(width, WRAP, Gravity.CENTER_HORIZONTAL));

        title.setOnClickListener(v -> {
            params.enabled = !params.enabled;
            send(new Intent().putExtra("enabled", params.enabled));
        });
        profile.setOnClickListener(v -> {
            if (chipCursor == params.preset) return; // re-applying would reset Voice/Bass and adb-tuned values
            params.applyPreset(chipCursor);
            send(new Intent().putExtra("preset", chipCursor));
        });
        profile.setOnKeyListener((v, code, ev) -> onProfileKey(code, ev));
        tone.setOnClickListener(v -> {
            tone.setAdjusting(!tone.adjusting());
            refresh();
        });
        tone.setOnKeyListener((v, code, ev) -> onToneKey(code, ev));
        column.getViewTreeObserver().addOnGlobalFocusChangeListener((oldF, newF) -> {
            if (newF == profile && oldF != profile) chipCursor = params.preset;
            // The status strip sits under the last focusable tile; bring it into view too.
            if (newF == board) scroll.post(() -> scroll.smoothScrollTo(0, column.getHeight()));
            dim(newF);
            refresh();
        });

        setContentView(scroll);
        title.requestFocus();
        dim(title); // the focus listener misses this first focus: the views have no window yet
    }

    private void dim(View focused) {
        boolean any = false;
        for (Card c : tiles) any |= c == focused;
        for (Card c : tiles) c.setAlpha(any && c != focused ? 0.7f : 1f);
    }

    private static int dir(int code) {
        return code == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : -1;
    }

    private static boolean leftRight(int code) {
        return code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT;
    }

    /** Left/Right move the chip cursor; consumed at the ends too, so focus never leaves sideways. */
    private boolean onProfileKey(int code, KeyEvent ev) {
        if (!leftRight(code)) return false;
        if (ev.getAction() == KeyEvent.ACTION_DOWN) {
            chipCursor = ScreenMath.cursorStep(chipCursor, dir(code), chips.length);
            refresh();
        }
        return true;
    }

    /** Left/Right pick Voice or Bass, or change the value in adjust mode. Back leaves adjust mode first. */
    private boolean onToneKey(int code, KeyEvent ev) {
        boolean down = ev.getAction() == KeyEvent.ACTION_DOWN;
        if (leftRight(code)) {
            if (down && tone.adjusting()) stepTone(dir(code));
            else if (down) toneCursor = ScreenMath.cursorStep(toneCursor, dir(code), controls.length);
            refresh();
            return true;
        }
        if (!tone.adjusting()) return false;
        if (code == KeyEvent.KEYCODE_BACK) {
            if (!down) {
                tone.setAdjusting(false);
                refresh();
            }
            return true; // down consumed too, so Back does not close the app
        }
        return code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN; // cursor stays while adjusting
    }

    /** One 1 dB step, stops at the ends. Sends only the changed value. */
    private void stepTone(int dir) {
        if (toneCursor == 0) {
            float v = Params.stepDb(params.lift, dir, 0f, 10f);
            if (v == params.lift) return;
            params.lift = v;
            send(new Intent().putExtra("lift", v));
        } else {
            float v = Params.stepDb(params.bassCut, dir, -12f, 6f);
            if (v == params.bassCut) return;
            params.bassCut = v;
            send(new Intent().putExtra("bass_cut", v));
        }
    }

    /** The service saves and applies; a refresh follows once it has. */
    private void send(Intent extras) {
        LevelerService.send(this, extras);
        refresh();
        handler.removeCallbacks(refresher);
        handler.postDelayed(refresher, 800);
    }

    @Override
    protected void onResume() {
        super.onResume();
        LevelerService.send(this, null);
        handler.post(tick);
        if (!askedMic && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            askedMic = true;
            requestPermissions(new String[] {Manifest.permission.RECORD_AUDIO}, 1);
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        // Granted: start the meter now instead of at the next watchdog tick. Changes no setting.
        if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
            startForegroundService(new Intent(this, LevelerService.class).setAction(LevelerService.ACTION_SYNC_METER));
        }
    }

    @Override
    protected void onPause() {
        handler.removeCallbacksAndMessages(null);
        super.onPause();
    }

    private void refresh() {
        LevelerService svc = LevelerService.instance;
        if (svc != null) params = svc.params();
        boolean attached = svc != null && svc.attached();
        boolean control = svc != null && svc.hasControl();

        int onColor = getColor(params.enabled ? R.color.switch_on : R.color.switch_off);
        toggle.setChecked(params.enabled);
        toggle.setTrackTintList(ColorStateList.valueOf(onColor));
        toggle.setText(params.enabled ? R.string.switch_on : R.string.switch_off);
        toggle.setTextColor(onColor);
        // Never a plain ON while the effect is not attached or has no control.
        boolean working = attached && control;
        title.detail.setTextColor(getColor(params.enabled && !working ? R.color.text_warn : R.color.text_secondary));
        title.detail.setText(!params.enabled ? getString(R.string.status_off_detail)
                : working ? getString(R.string.status_ok_detail)
                : getString(R.string.status_fail_detail, svc != null ? svc.status() : getString(R.string.status_not_running)));

        boolean pf = profile.isFocused();
        for (int i = 0; i < chips.length; i++) {
            chips[i].setText(Params.PRESET_NAMES[i]);
            chips[i].setTypeface(i == params.preset ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            Tiles.paint(chips[i], i == params.preset, pf && i == chipCursor, false);
        }
        profile.detail.setText(getString(R.string.detail_with_hint,
                Params.PRESET_FOR[params.preset], getString(R.string.hint_profile)));

        boolean adj = tone.adjusting();
        String[] values = {getString(R.string.voice_value, params.lift), params.bassCut == 0f
                ? getString(R.string.bass_off) : getString(R.string.bass_value, params.bassCut)};
        int[] labels = {R.string.voice, R.string.bass};
        for (int i = 0; i < controls.length; i++) {
            boolean here = tone.isFocused() && i == toneCursor;
            String v = here && adj ? getString(R.string.adjust_value, values[i]) : values[i];
            controls[i].setText(getString(R.string.detail_with_hint, getString(labels[i]), v));
            Tiles.paint(controls[i], here && adj, here, here && adj);
        }
        tone.detail.setText(getString(R.string.detail_with_hint, getString(R.string.tone_detail),
                getString(adj ? R.string.hint_adjusting : R.string.hint_tone)));

        boolean mic = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
        boolean live = params.enabled && mic && working && svc.meterOn();
        if (live) {
            float a = svc.adjustmentDb();
            double l = svc.loudnessLufs();
            strip.setText(ScreenMath.isReading(l)
                    ? getString(R.string.strip_processing, ScreenMath.wholeDb(l), ScreenMath.wholeDb(a))
                    : getString(R.string.strip_quiet, ScreenMath.wholeDb(a)));
            bar.setProgress(ScreenMath.barPercent(a, params.agcRange));
        } else {
            strip.setText(!params.enabled ? getString(R.string.strip_off)
                    : !mic ? getString(R.string.meter_no_permission)
                    : svc != null ? svc.meterStatus() : getString(R.string.status_not_running));
        }
        bar.setVisibility(live ? View.VISIBLE : View.INVISIBLE);

        Tiles.fillDevice(this, output, board, attached, control);
    }

    private int dp(int v) {
        return Tiles.dp(this, v);
    }
}
