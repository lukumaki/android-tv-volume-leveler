package org.lukumaki.tvleveler;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** The one screen: six glass cards in a 2x3 grid, D-pad driven. */
public class MainActivity extends Activity {
    private static final String[] CONFLICTING = {"local.dialoguemode", "org.steadyvolume.tv"};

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
    private Card status, output, profile, voice, bass, board;
    private Card[] cards;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        params = Params.load(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setClipChildren(false);
        status = new Card(this, R.string.card_status);
        int padH = status.dp(48), padV = status.dp(24);
        root.setPadding(padH, padV, padH, padV);

        TextView title = new TextView(this);
        title.setText(R.string.app_name);
        title.setTextSize(30);
        title.setTextColor(getColor(R.color.text_primary));
        root.addView(title);
        TextView subtitle = new TextView(this);
        subtitle.setText(R.string.app_subtitle);
        subtitle.setTextSize(15);
        subtitle.setTextColor(getColor(R.color.text_secondary));
        root.addView(subtitle);

        output = new Card(this, R.string.card_output);
        profile = new Card(this, R.string.card_profile);
        profile.value.setTextSize(24); // fits "◀ Movie night ▶" on one line
        voice = new Card(this, R.string.card_voice);
        bass = new Card(this, R.string.card_bass);
        board = new Card(this, R.string.card_board);
        board.value.setVisibility(View.GONE); // the check lines need the room
        board.detail.setTextSize(12);
        cards = new Card[] {status, output, profile, voice, bass, board};
        addRow(root, 1f, status, output, profile);
        addRow(root, 1.3f, voice, bass, board); // taller: worst-case board check is ~11 lines

        status.setOnClickListener(v -> {
            params.enabled = !params.enabled;
            push(false);
        });
        for (Card c : new Card[] {profile, voice, bass}) {
            c.setOnClickListener(v -> {
                c.setAdjusting(!c.adjusting());
                refresh();
            });
            c.setOnKeyListener((v, code, ev) -> onAdjustKey(c, code, ev));
        }
        // Dim every card except the focused one.
        root.getViewTreeObserver().addOnGlobalFocusChangeListener((oldF, newF) -> dim(newF));

        setContentView(root);
        status.requestFocus();
        dim(status); // the focus listener misses this first focus: the views have no window yet
    }

    private void dim(View focused) {
        boolean any = false;
        for (Card c : cards) any |= c == focused;
        for (Card c : cards) c.setAlpha(any && c != focused ? 0.7f : 1f);
    }

    private void addRow(LinearLayout root, float weight, Card... row) {
        LinearLayout r = new LinearLayout(this);
        r.setClipChildren(false);
        int m = status.dp(12);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, weight);
        root.addView(r, rp);
        for (Card c : row) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            lp.setMargins(m, m, m, m);
            r.addView(c, lp);
        }
    }

    /** In adjust mode Left/Right change the value and Back leaves; Select leaves via the click. */
    private boolean onAdjustKey(Card c, int code, KeyEvent ev) {
        if (!c.adjusting()) return false;
        boolean down = ev.getAction() == KeyEvent.ACTION_DOWN;
        switch (code) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (down) step(c, code == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : -1);
                return true;
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN:
                return true; // the cursor stays while adjusting
            case KeyEvent.KEYCODE_BACK:
                if (!down) {
                    c.setAdjusting(false);
                    refresh();
                }
                return true; // down consumed too, so Back does not close the app
            default:
                return false;
        }
    }

    /** Steps within the range and stops at the ends, no wrapping. Right = next profile / higher dB. */
    private void step(Card c, int dir) {
        if (c == profile) {
            int p = Math.max(0, Math.min(Params.PRESET_NAMES.length - 1, params.preset + dir));
            if (p == params.preset) return;
            params.applyPreset(p);
            push(true);
            return;
        } else if (c == voice) {
            float v = Params.stepDb(params.lift, dir, 0f, 10f);
            if (v == params.lift) return;
            params.lift = v;
        } else {
            float v = Params.stepDb(params.bassCut, dir, -12f, 6f);
            if (v == params.bassCut) return;
            params.bassCut = v;
        }
        push(false);
    }

    /** Persists params and sends them; preset only on a profile change, so adb-tuned values survive. */
    private void push(boolean withPreset) {
        params.save(this);
        Intent extras = new Intent();
        if (withPreset) extras.putExtra("preset", params.preset);
        extras.putExtra("enabled", params.enabled);
        extras.putExtra("comp_thr", params.compThr);
        extras.putExtra("comp_ratio", params.compRatio);
        extras.putExtra("comp_makeup", params.compMakeup);
        extras.putExtra("lift", params.lift);
        extras.putExtra("bass_cut", params.bassCut);
        LevelerService.send(this, extras);
        refresh();
        handler.postDelayed(refresher, 800);
    }

    @Override
    protected void onResume() {
        super.onResume();
        LevelerService.send(this, null);
        handler.post(tick);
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

        // Status: never a plain ON while the effect is not attached or has no control.
        status.value.setTextColor(getColor(R.color.text_primary));
        if (!params.enabled) {
            status.value.setText(R.string.status_off);
            status.detail.setText(R.string.status_off_detail);
        } else if (attached && control) {
            status.value.setText(R.string.status_on);
            status.detail.setText(R.string.status_ok_detail);
        } else {
            status.value.setText(R.string.status_on_warn);
            status.value.setTextColor(getColor(R.color.text_warn));
            status.detail.setText(getString(R.string.status_fail_detail,
                    svc != null ? svc.status() : getString(R.string.status_not_running)));
        }

        AudioManager am = getSystemService(AudioManager.class);
        AudioDeviceInfo[] devs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS);
        int[] types = new int[devs.length];
        for (int i = 0; i < devs.length; i++) types[i] = devs[i].getType();
        String soc = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ? Build.SOC_MANUFACTURER : Build.MANUFACTURER;
        RouteInfo route = RouteInfo.from(types, soc);
        output.value.setText(route.routeName);
        output.detail.setText(route.tunerNotCovered
                ? getString(R.string.detail_with_hint, getString(R.string.output_apps), getString(R.string.output_tuner))
                : getString(R.string.output_apps));

        setAdjustable(profile, Params.PRESET_NAMES[params.preset],
                getResources().getStringArray(R.array.profile_hints)[params.preset]);
        setAdjustable(voice, getString(R.string.voice_value, params.lift), getString(R.string.voice_detail));
        setAdjustable(bass, params.bassCut == 0f ? getString(R.string.bass_off)
                : getString(R.string.bass_value, params.bassCut), getString(R.string.bass_detail));

        BoardCheck.Inputs in = new BoardCheck.Inputs();
        in.socMaker = soc;
        in.effectAttached = attached;
        in.effectHasControl = control;
        in.surroundMode = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ? am.getEncodedSurroundMode() : -1;
        in.systemSounds = Settings.System.getInt(getContentResolver(), Settings.System.SOUND_EFFECTS_ENABLED, -1);
        for (String pkg : CONFLICTING) {
            try {
                getPackageManager().getPackageInfo(pkg, 0);
                in.conflictingPackages.add(pkg);
            } catch (PackageManager.NameNotFoundException ignored) {
                // not installed: nothing to report
            }
        }
        StringBuilder sb = new StringBuilder();
        for (BoardCheck.Line l : BoardCheck.evaluate(in)) {
            int mark = l.level == BoardCheck.Level.OK ? R.string.board_ok
                    : l.level == BoardCheck.Level.WARN ? R.string.board_warn : R.string.board_unknown;
            if (sb.length() > 0) sb.append('\n');
            sb.append(getString(R.string.board_line, getString(mark), l.text));
        }
        board.detail.setText(sb);
    }

    private void setAdjustable(Card c, String value, String detail) {
        c.value.setText(c.adjusting() ? getString(R.string.adjust_value, value) : value);
        c.detail.setText(getString(R.string.detail_with_hint, detail,
                getString(c.adjusting() ? R.string.hint_adjusting : R.string.hint_select)));
    }
}
