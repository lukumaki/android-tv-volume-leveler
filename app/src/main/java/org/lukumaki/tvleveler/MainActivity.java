package org.lukumaki.tvleveler;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The one screen (960x540 dp, no scrolling): header with status badge and Info, five strength cards with the
 * gain bar, the Voice/Bass row, the key hint. D-pad driven; the vertical budget is in the README.
 */
public class MainActivity extends Activity {
    private static boolean askedMic; // once per process start, so a denied answer never loops
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT, WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
    private static final int[] ICONS = {R.drawable.ic_off, R.drawable.ic_light, R.drawable.ic_auto,
            R.drawable.ic_night, R.drawable.ic_dialogue};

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
    private TextView badge, profileLine, info, gainValue, hint;
    private final FrameLayout[] cards = new FrameLayout[ICONS.length];
    private final ImageView[] icons = new ImageView[ICONS.length];
    private final TextView[] checks = new TextView[ICONS.length];
    private final View[] barParts = new View[3]; // empty, fill, empty
    private final TextView[] tickLabels = new TextView[5];
    private final TextView[] tones = new TextView[2]; // Voice, Bass
    private int adjusting = -1; // tone control in adjust mode, -1 none
    private AlertDialog infoDialog;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        params = Params.load(this);

        LinearLayout root = column();
        root.setPadding(dp(48), dp(27), dp(48), dp(27));
        root.addView(header(), new LinearLayout.LayoutParams(MATCH, WRAP));
        root.addView(strengthPanel(), margins(MATCH, WRAP, 12));
        root.addView(toneRow(), margins(MATCH, dp(44), 12));
        root.addView(new View(this), new LinearLayout.LayoutParams(MATCH, 0, 1f)); // slack goes above the hint
        hint = Tiles.text(this, 13, R.color.text_secondary);
        hint.setGravity(Gravity.CENTER);
        root.addView(hint, margins(MATCH, WRAP, 10));

        wireFocus();
        setContentView(root);
        cards[ScreenMath.activeCard(params.enabled, params.preset)].requestFocus();
    }

    // ---- building ----

    private View header() {
        LinearLayout row = new LinearLayout(this);
        row.setClipChildren(false);
        LinearLayout left = column();

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        ImageView wave = new ImageView(this);
        wave.setImageResource(R.drawable.ic_auto);
        wave.setImageTintList(ColorStateList.valueOf(getColor(R.color.text_primary)));
        titleRow.addView(wave, new LinearLayout.LayoutParams(dp(28), dp(28)));
        TextView title = Tiles.text(this, 26, R.color.text_primary);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setText(R.string.app_name);
        title.setPadding(dp(10), 0, 0, 0);
        titleRow.addView(title);
        left.addView(titleRow);

        badge = Tiles.text(this, 13, R.color.green);
        badge.setPadding(dp(10), dp(4), dp(10), dp(4));
        left.addView(badge, margins(WRAP, WRAP, 6));
        profileLine = Tiles.text(this, 13, R.color.text_secondary);
        left.addView(profileLine, margins(WRAP, WRAP, 4));
        row.addView(left, new LinearLayout.LayoutParams(0, WRAP, 1f));

        info = Tiles.text(this, 13, R.color.text_primary);
        info.setText(R.string.info);
        info.setGravity(Gravity.CENTER);
        info.setPadding(dp(18), dp(7), dp(18), dp(7));
        info.setOnClickListener(v -> showInfo());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(WRAP, WRAP);
        lp.setMarginStart(dp(24));
        row.addView(info, lp);
        return row;
    }

    private View strengthPanel() {
        LinearLayout panel = column();
        panel.setBackground(Tiles.box(this, 16, 1, getColor(R.color.panel_edge), getColor(R.color.panel)));
        int pad = dp(14);
        panel.setPadding(pad, pad, pad, pad);
        panel.addView(label(R.string.panel_strength));

        LinearLayout row = new LinearLayout(this);
        row.setClipChildren(false);
        for (int i = 0; i < cards.length; i++) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, MATCH, 1f);
            lp.setMarginStart(i == 0 ? 0 : dp(10));
            row.addView(card(i), lp);
        }
        panel.addView(row, margins(MATCH, dp(128), 10));
        panel.addView(gainPanel(), margins(MATCH, WRAP, 12));
        return panel;
    }

    private View card(int i) {
        FrameLayout card = new FrameLayout(this);
        card.setFocusable(true);
        card.setClipChildren(false);
        LinearLayout body = column();
        body.setGravity(Gravity.CENTER);
        body.setPadding(dp(10), dp(10), dp(10), dp(10));
        icons[i] = new ImageView(this);
        icons[i].setImageResource(ICONS[i]);
        body.addView(icons[i], new LinearLayout.LayoutParams(dp(28), dp(28)));
        TextView name = Tiles.text(this, 17, R.color.text_primary);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setText(i == 0 ? getString(R.string.card_off) : Params.PRESET_NAMES[i - 1]);
        body.addView(name, margins(WRAP, WRAP, 6));
        TextView desc = Tiles.text(this, 12, R.color.text_secondary);
        desc.setSingleLine(false);
        desc.setMaxLines(2); // the longest texts need two lines at 1.0 font scale; longer ones end in an ellipsis
        desc.setGravity(Gravity.CENTER);
        desc.setText(i == 0 ? getString(R.string.card_off_for) : Params.PRESET_FOR[i - 1]);
        body.addView(desc, margins(WRAP, WRAP, 2));
        card.addView(body, new FrameLayout.LayoutParams(MATCH, MATCH));

        checks[i] = Tiles.text(this, 16, R.color.teal);
        checks[i].setTypeface(Typeface.DEFAULT_BOLD);
        checks[i].setText(R.string.check); // active is a mark, not colour alone
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.TOP | Gravity.END);
        cp.setMargins(0, dp(6), dp(10), 0);
        card.addView(checks[i], cp);

        card.setOutlineSpotShadowColor(getColor(R.color.teal));
        card.setOutlineAmbientShadowColor(getColor(R.color.teal));
        card.setOnClickListener(v -> choose(i));
        cards[i] = card;
        return card;
    }

    private View gainPanel() {
        LinearLayout gain = column();
        gain.setBackground(Tiles.box(this, 12, 1, getColor(R.color.panel_edge), getColor(R.color.card)));
        gain.setPadding(dp(12), dp(10), dp(12), dp(10));

        LinearLayout head = new LinearLayout(this);
        head.addView(label(R.string.panel_gain));
        gainValue = Tiles.text(this, 13, R.color.green);
        gainValue.setGravity(Gravity.END);
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(0, WRAP, 1f);
        vp.setMarginStart(dp(16));
        head.addView(gainValue, vp);
        gain.addView(head);

        FrameLayout bar = new FrameLayout(this);
        bar.setBackground(Tiles.box(this, 5, 0, 0, getColor(R.color.bar_track)));
        LinearLayout parts = new LinearLayout(this);
        parts.setWeightSum(100f);
        for (int i = 0; i < barParts.length; i++) {
            barParts[i] = new View(this);
            if (i == 1) barParts[i].setBackground(Tiles.box(this, 5, 0, 0, getColor(R.color.green)));
            parts.addView(barParts[i], new LinearLayout.LayoutParams(0, MATCH, 0f));
        }
        bar.addView(parts, new FrameLayout.LayoutParams(MATCH, MATCH));
        View zero = new View(this); // 0 dB mark
        zero.setBackgroundColor(getColor(R.color.text_secondary));
        bar.addView(zero, new FrameLayout.LayoutParams(dp(2), MATCH, Gravity.CENTER_HORIZONTAL));
        gain.addView(bar, margins(MATCH, dp(10), 8));

        // Label slots 1:2:2:2:1 put the five labels under 0, 1/4, 1/2, 3/4 and the end of the bar.
        LinearLayout ticks = new LinearLayout(this);
        int[] gravity = {Gravity.START, Gravity.CENTER, Gravity.CENTER, Gravity.CENTER, Gravity.END};
        for (int i = 0; i < tickLabels.length; i++) {
            tickLabels[i] = Tiles.text(this, 11, R.color.text_secondary);
            tickLabels[i].setGravity(gravity[i]);
            ticks.addView(tickLabels[i], new LinearLayout.LayoutParams(0, WRAP, i == 0 || i == 4 ? 1f : 2f));
        }
        gain.addView(ticks, margins(MATCH, WRAP, 4));
        return gain;
    }

    private View toneRow() {
        LinearLayout row = new LinearLayout(this);
        row.setClipChildren(false);
        for (int i = 0; i < tones.length; i++) {
            TextView t = Tiles.text(this, 15, R.color.text_primary);
            t.setFocusable(true);
            t.setGravity(Gravity.CENTER);
            int idx = i;
            t.setOnClickListener(v -> {
                adjusting = adjusting == idx ? -1 : idx;
                refresh();
            });
            t.setOnKeyListener((v, code, ev) -> onToneKey(idx, code, ev));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, MATCH, 1f);
            lp.setMarginStart(i == 0 ? 0 : dp(12));
            row.addView(t, lp);
            tones[i] = t;
        }
        return row;
    }

    private TextView label(int res) {
        TextView t = Tiles.text(this, 13, R.color.text_secondary);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLetterSpacing(0.06f);
        t.setText(res);
        return t;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setClipChildren(false);
        l.setClipToPadding(false);
        return l;
    }

    private LinearLayout.LayoutParams margins(int w, int h, int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, h);
        lp.topMargin = dp(topDp);
        return lp;
    }

    // ---- focus ----

    /** Explicit D-pad map: rows stop at their ends, Up/Down go Info - cards - tone row. Moving targets in refresh(). */
    private void wireFocus() {
        View[] all = {info, cards[0], cards[1], cards[2], cards[3], cards[4], tones[0], tones[1]};
        for (View v : all) {
            v.setId(View.generateViewId());
            v.setDefaultFocusHighlightEnabled(false); // our white ring only; the framework wash would cover the teal edge
            v.setOnFocusChangeListener((view, has) -> {
                if (!has && adjusting >= 0 && view == tones[adjusting]) adjusting = -1;
                refresh();
            });
        }
        info.setNextFocusUpId(info.getId());
        info.setNextFocusLeftId(info.getId());
        info.setNextFocusRightId(info.getId());
        for (int i = 0; i < cards.length; i++) {
            cards[i].setNextFocusUpId(info.getId());
            cards[i].setNextFocusDownId(tones[i < 3 ? 0 : 1].getId());
            cards[i].setNextFocusLeftId(cards[Math.max(0, i - 1)].getId());
            cards[i].setNextFocusRightId(cards[Math.min(cards.length - 1, i + 1)].getId());
        }
        tones[0].setNextFocusLeftId(tones[0].getId());
        tones[0].setNextFocusRightId(tones[1].getId());
        tones[1].setNextFocusLeftId(tones[0].getId());
        tones[1].setNextFocusRightId(tones[1].getId());
        for (TextView t : tones) t.setNextFocusDownId(t.getId());
    }

    /** In adjust mode: Left/Right change the value, Up/Down stay, Back leaves (consumed so the app stays open). */
    private boolean onToneKey(int idx, int code, KeyEvent ev) {
        if (adjusting != idx) return false;
        boolean down = ev.getAction() == KeyEvent.ACTION_DOWN;
        switch (code) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (down) stepTone(idx, code == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : -1);
                return true;
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN:
                return true;
            case KeyEvent.KEYCODE_BACK:
                if (!down) {
                    adjusting = -1;
                    refresh();
                }
                return true;
            default:
                return false; // OK goes on to the click listener, which leaves adjust mode
        }
    }

    // ---- actions ----

    /** Off sends enabled=false; a profile sends preset and enabled=true; the active card sends nothing. */
    private void choose(int card) {
        switch (ScreenMath.cardAction(card, params.enabled, params.preset)) {
            case DISABLE:
                params.enabled = false;
                send(new Intent().putExtra("enabled", false));
                break;
            case ENABLE: // the stored profile while off: its Voice/Bass and adb-tuned values stay
                params.enabled = true;
                send(new Intent().putExtra("enabled", true));
                break;
            case PRESET:
                params.applyPreset(card - 1);
                params.enabled = true;
                send(new Intent().putExtra("preset", card - 1).putExtra("enabled", true));
                break;
            default:
                break;
        }
    }

    /** One 1 dB step, stops at the ends. Sends only the changed value. */
    private void stepTone(int idx, int dir) {
        if (idx == 0) {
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

    private void showInfo() {
        LevelerService svc = LevelerService.instance;
        infoDialog = new AlertDialog.Builder(this)
                .setTitle(R.string.info)
                .setMessage(Tiles.infoText(this, svc != null && svc.attached(), svc != null && svc.hasControl()))
                .setPositiveButton(R.string.close, null)
                .show(); // Back closes it too
    }

    // ---- lifecycle ----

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
    protected void onDestroy() {
        if (infoDialog != null) infoDialog.dismiss(); // no leaked window when the activity goes
        super.onDestroy();
    }

    @Override
    protected void onPause() {
        handler.removeCallbacksAndMessages(null);
        super.onPause();
    }

    // ---- drawing ----

    private void refresh() {
        LevelerService svc = LevelerService.instance;
        if (svc != null) params = svc.params();
        boolean working = svc != null && svc.attached() && svc.hasControl();
        boolean mic = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;

        // Badge: green only while leveling really runs; otherwise grey Off or the problem in amber.
        ScreenMath.Status st = ScreenMath.status(params.enabled, working);
        int badgeColor = getColor(st == ScreenMath.Status.ACTIVE ? R.color.green
                : st == ScreenMath.Status.OFF ? R.color.text_secondary : R.color.text_warn);
        String state = st == ScreenMath.Status.ACTIVE ? getString(R.string.badge_active)
                : st == ScreenMath.Status.OFF ? getString(R.string.badge_off)
                : getString(R.string.badge_problem, svc != null ? svc.status() : getString(R.string.status_not_running));
        badge.setText(getString(R.string.badge, Tiles.route(this).routeName, state));
        badge.setTextColor(badgeColor);
        badge.setBackground(Tiles.box(this, 8, 1, badgeColor,
                getColor(st == ScreenMath.Status.ACTIVE ? R.color.green_fill : R.color.panel)));

        String profile = params.enabled ? Params.PRESET_NAMES[params.preset] : getString(R.string.card_off);
        ScreenMath.Meter m = ScreenMath.meter(params.enabled, mic, working, svc != null && svc.meterOn());
        int[] span = {50, 50}; // empty bar unless the meter is live
        if (m == ScreenMath.Meter.LIVE) {
            float a = svc.adjustmentDb();
            double l = svc.loudnessLufs();
            profileLine.setText(ScreenMath.isReading(l)
                    ? getString(R.string.profile_loudness, profile, ScreenMath.wholeDb(l))
                    : getString(R.string.profile_quiet, profile));
            gainValue.setText(getString(R.string.agc_gain, ScreenMath.tenthDb(a)));
            span = ScreenMath.barSpan(a, params.agcRange);
        } else {
            profileLine.setText(getString(R.string.profile_line, profile));
            gainValue.setText(m == ScreenMath.Meter.OFF ? getString(R.string.strip_off)
                    : m == ScreenMath.Meter.NO_MIC ? getString(R.string.meter_no_permission)
                    : svc != null ? svc.meterStatus() : getString(R.string.status_not_running));
        }
        gainValue.setTextColor(getColor(m == ScreenMath.Meter.LIVE ? R.color.green : R.color.text_secondary));
        float[] weights = {span[0], span[1] - span[0], 100 - span[1]};
        for (int i = 0; i < barParts.length; i++) {
            ((LinearLayout.LayoutParams) barParts[i].getLayoutParams()).weight = weights[i];
        }
        barParts[0].requestLayout();
        int[] ticks = ScreenMath.ticks(params.agcRange);
        for (int i = 0; i < ticks.length; i++) {
            tickLabels[i].setText(ticks[i] == 0 ? getString(R.string.tick_zero) : getString(R.string.tick_db, ticks[i]));
        }

        int active = ScreenMath.activeCard(params.enabled, params.preset);
        for (int i = 0; i < cards.length; i++) {
            boolean on = i == active;
            Drawable bg = on
                    ? Tiles.box(this, 14, 2, getColor(R.color.teal), getColor(R.color.teal_glow), getColor(R.color.card))
                    : Tiles.box(this, 14, 1, getColor(R.color.card_edge), getColor(R.color.card));
            paint(cards[i], bg, 18);
            cards[i].setElevation(on ? dp(10) : 0); // teal shadow under the active card: the glow
            checks[i].setVisibility(on ? View.VISIBLE : View.INVISIBLE);
            icons[i].setImageTintList(ColorStateList.valueOf(getColor(on ? R.color.teal : R.color.text_primary)));
        }
        info.setNextFocusDownId(cards[active].getId());
        for (TextView t : tones) t.setNextFocusUpId(cards[active].getId());
        paint(info, Tiles.box(this, 18, 1, getColor(R.color.card_edge), getColor(R.color.card)), 22);

        String[] values = {getString(R.string.voice_value, params.lift), params.bassCut == 0f
                ? getString(R.string.bass_off) : getString(R.string.bass_value, params.bassCut)};
        int[] names = {R.string.voice, R.string.bass};
        for (int i = 0; i < tones.length; i++) {
            boolean adj = adjusting == i;
            tones[i].setText(getString(R.string.tone_control, getString(names[i]),
                    adj ? getString(R.string.adjust_value, values[i]) : values[i]));
            paint(tones[i], adj
                    ? Tiles.box(this, 12, 2, getColor(R.color.adjust_edge), getColor(R.color.adjust_fill))
                    : Tiles.box(this, 12, 1, getColor(R.color.card_edge), getColor(R.color.panel)), 16);
        }
        hint.setText(adjusting >= 0 ? R.string.hint_adjusting : R.string.hint);
    }

    /** Background plus, when focused, the white ring and a slight scale (also catches the first focus). */
    private void paint(View v, Drawable bg, int ringRadiusDp) {
        boolean f = v.isFocused();
        int l = v.getPaddingLeft(), t = v.getPaddingTop(), r = v.getPaddingRight(), b = v.getPaddingBottom();
        v.setBackground(f ? Tiles.focusRing(this, bg, ringRadiusDp) : bg);
        v.setPadding(l, t, r, b); // the ring's layer inset would otherwise become the view's padding
        float s = f ? 1.05f : 1f;
        v.animate().scaleX(s).scaleY(s).setDuration(120).start();
    }

    private int dp(int v) {
        return Tiles.dp(this, v);
    }
}
