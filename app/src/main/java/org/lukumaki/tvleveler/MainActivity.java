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
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The one screen: a panel over the bottom of whatever is playing. Countdown line, title and status on the left,
 * output and gain meter on the right, five strength cards. D-pad driven; closes on Back or after a quiet spell.
 */
public class MainActivity extends Activity {
    private static boolean askedMic; // once per process start, so a denied answer never loops
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT, WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
    private static final int[] ICONS = {R.drawable.ic_off, R.drawable.ic_light, R.drawable.ic_auto,
            R.drawable.ic_night, R.drawable.ic_dialogue};
    private static final long CLOSE_AFTER_MS = 8000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refresher = this::refresh;
    private final Runnable closer = this::finish;
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            refresh();
            handler.postDelayed(this, 1000);
        }
    };

    private Params params;
    private TextView badge, warning, output, gainValue;
    private View countdown;
    private final LinearLayout[] cards = new LinearLayout[ICONS.length];
    private final ImageView[] icons = new ImageView[ICONS.length];
    private final TextView[] checks = new TextView[ICONS.length];
    private final View[] barParts = new View[3]; // empty, fill, empty

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        params = Params.load(this);

        LinearLayout panel = column();
        panel.setBackground(Tiles.box(this, 20, 1, getColor(R.color.panel_edge), getColor(R.color.panel)));

        countdown = new View(this);
        countdown.setBackgroundColor(getColor(R.color.accent));
        countdown.setPivotX(0f);
        LinearLayout.LayoutParams line = new LinearLayout.LayoutParams(MATCH, dp(3));
        line.setMargins(dp(20), dp(1), dp(20), 0); // stays inside the rounded corners
        panel.addView(countdown, line);

        LinearLayout body = column();
        body.setPadding(dp(20), dp(12), dp(20), dp(16));
        body.addView(header(), new LinearLayout.LayoutParams(MATCH, WRAP));
        LinearLayout row = new LinearLayout(this);
        row.setClipChildren(false);
        for (int i = 0; i < cards.length; i++) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, MATCH, 1f);
            lp.setMarginStart(i == 0 ? 0 : dp(10));
            row.addView(card(i), lp);
        }
        body.addView(row, margins(MATCH, dp(76), 12));
        panel.addView(body, new LinearLayout.LayoutParams(MATCH, WRAP));

        FrameLayout root = new FrameLayout(this);
        root.setClipChildren(false);
        root.setPadding(dp(40), 0, dp(40), dp(28));
        root.addView(panel, new FrameLayout.LayoutParams(MATCH, WRAP, Gravity.BOTTOM));
        panel.setClipChildren(false);

        wireFocus();
        setContentView(root);
        cards[ScreenMath.activeCard(params.enabled, params.preset)].requestFocus();
    }

    // ---- building ----

    private View header() {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);

        ImageView wave = new ImageView(this);
        wave.setImageResource(R.drawable.ic_auto);
        wave.setImageTintList(ColorStateList.valueOf(getColor(R.color.accent)));
        row.addView(wave, new LinearLayout.LayoutParams(dp(24), dp(24)));
        TextView title = Tiles.text(this, 18, R.color.text_primary);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setText(R.string.app_name);
        title.setPadding(dp(10), 0, dp(10), 0);
        row.addView(title);
        badge = Tiles.text(this, 11, R.color.green);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setPadding(dp(8), dp(3), dp(8), dp(3));
        row.addView(badge);
        warning = Tiles.text(this, 11, R.color.text_warn);
        warning.setPadding(dp(10), 0, dp(10), 0);
        row.addView(warning, new LinearLayout.LayoutParams(0, WRAP, 1f));

        output = Tiles.text(this, 12, R.color.text_secondary);
        row.addView(output);
        gainValue = Tiles.text(this, 12, R.color.green);
        gainValue.setPadding(dp(16), 0, dp(10), 0);
        row.addView(gainValue);

        FrameLayout bar = new FrameLayout(this);
        bar.setBackground(Tiles.box(this, 4, 0, 0, getColor(R.color.bar_track)));
        LinearLayout parts = new LinearLayout(this);
        parts.setWeightSum(100f);
        for (int i = 0; i < barParts.length; i++) {
            barParts[i] = new View(this);
            if (i == 1) barParts[i].setBackground(Tiles.box(this, 4, 0, 0, getColor(R.color.accent)));
            parts.addView(barParts[i], new LinearLayout.LayoutParams(0, MATCH, 0f));
        }
        bar.addView(parts, new FrameLayout.LayoutParams(MATCH, MATCH));
        View zero = new View(this); // 0 dB mark
        zero.setBackgroundColor(getColor(R.color.text_secondary));
        bar.addView(zero, new FrameLayout.LayoutParams(dp(2), MATCH, Gravity.CENTER_HORIZONTAL));
        row.addView(bar, new LinearLayout.LayoutParams(dp(150), dp(8)));
        return row;
    }

    private View card(int i) {
        LinearLayout card = new LinearLayout(this);
        card.setFocusable(true);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(10), dp(8), dp(8), dp(8));
        icons[i] = new ImageView(this);
        icons[i].setImageResource(ICONS[i]);
        card.addView(icons[i], new LinearLayout.LayoutParams(dp(22), dp(22)));

        LinearLayout text = column();
        text.setPadding(dp(8), 0, 0, 0);
        LinearLayout nameRow = new LinearLayout(this);
        TextView name = Tiles.text(this, 14, R.color.text_primary);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setText(i == 0 ? getString(R.string.card_off) : Params.PRESET_NAMES[i - 1]);
        nameRow.addView(name, new LinearLayout.LayoutParams(0, WRAP, 1f));
        checks[i] = Tiles.text(this, 13, R.color.accent);
        checks[i].setTypeface(Typeface.DEFAULT_BOLD);
        checks[i].setText(R.string.check); // active is a mark, not colour alone
        nameRow.addView(checks[i]);
        text.addView(nameRow, new LinearLayout.LayoutParams(MATCH, WRAP));
        TextView desc = Tiles.text(this, 11, R.color.text_secondary);
        desc.setSingleLine(false);
        desc.setMaxLines(2);
        desc.setText(i == 0 ? getString(R.string.card_off_for) : Params.PRESET_FOR[i - 1]);
        text.addView(desc, margins(MATCH, WRAP, 2));
        card.addView(text, new LinearLayout.LayoutParams(0, WRAP, 1f));

        card.setOnClickListener(v -> choose(i));
        cards[i] = card;
        return card;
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

    // ---- focus and closing ----

    /** One row: Left/Right stop at the ends, Up/Down stay. */
    private void wireFocus() {
        for (View v : cards) {
            v.setId(View.generateViewId());
            v.setDefaultFocusHighlightEnabled(false); // our own ring only
            v.setOnFocusChangeListener((view, has) -> refresh());
        }
        for (int i = 0; i < cards.length; i++) {
            cards[i].setNextFocusUpId(cards[i].getId());
            cards[i].setNextFocusDownId(cards[i].getId());
            cards[i].setNextFocusLeftId(cards[Math.max(0, i - 1)].getId());
            cards[i].setNextFocusRightId(cards[Math.min(cards.length - 1, i + 1)].getId());
        }
    }

    /** (Re)starts the countdown: the line shrinks, then the panel closes. */
    private void restartCountdown() {
        handler.removeCallbacks(closer);
        handler.postDelayed(closer, CLOSE_AFTER_MS);
        countdown.animate().cancel();
        countdown.setScaleX(1f);
        countdown.animate().scaleX(0f).setDuration(CLOSE_AFTER_MS).setInterpolator(new LinearInterpolator()).start();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) restartCountdown();
        return super.dispatchKeyEvent(event);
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

    /** The service saves and applies; a refresh follows once it has. */
    private void send(Intent extras) {
        LevelerService.send(this, extras);
        refresh();
        handler.removeCallbacks(refresher);
        handler.postDelayed(refresher, 800);
    }

    // ---- lifecycle ----

    @Override
    protected void onResume() {
        super.onResume();
        LevelerService.send(this, null);
        handler.post(tick);
        restartCountdown();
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
        countdown.animate().cancel();
        super.onPause();
    }

    @Override
    protected void onStop() {
        super.onStop();
        finish(); // a panel left behind another app would come back stale
    }

    // ---- drawing ----

    private void refresh() {
        LevelerService svc = LevelerService.instance;
        if (svc != null) params = svc.params();
        boolean attached = svc != null && svc.attached(), control = svc != null && svc.hasControl();
        boolean working = attached && control;
        boolean mic = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;

        // Badge: green only while leveling really runs; otherwise grey Off or the problem in amber.
        ScreenMath.Status st = ScreenMath.status(params.enabled, working);
        boolean on = st == ScreenMath.Status.ACTIVE;
        int badgeColor = getColor(on ? R.color.green
                : st == ScreenMath.Status.OFF ? R.color.text_secondary : R.color.text_warn);
        badge.setText(on ? getString(R.string.badge_active)
                : st == ScreenMath.Status.OFF ? getString(R.string.badge_off)
                : getString(R.string.badge_problem, svc != null ? svc.status() : getString(R.string.status_not_running)));
        badge.setTextColor(badgeColor);
        badge.setBackground(Tiles.box(this, 6, 0, 0, getColor(on ? R.color.green_fill : R.color.card)));
        warning.setText(st == ScreenMath.Status.PROBLEM ? "" : Tiles.warning(this, attached || !params.enabled, control || !params.enabled));
        output.setText(Tiles.route(this).routeName);

        ScreenMath.Meter m = ScreenMath.meter(params.enabled, mic, working, svc != null && svc.meterOn());
        int[] span = {50, 50}; // empty bar unless the meter is live
        if (m == ScreenMath.Meter.LIVE) {
            float a = svc.adjustmentDb();
            gainValue.setText(getString(R.string.agc_gain, ScreenMath.tenthDb(a)));
            span = ScreenMath.barSpan(a, params.agcRange);
        } else {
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

        int active = ScreenMath.activeCard(params.enabled, params.preset);
        for (int i = 0; i < cards.length; i++) {
            boolean chosen = i == active, focused = cards[i].isFocused();
            int edge = getColor(focused ? R.color.accent : chosen ? R.color.accent_dim : R.color.card_edge);
            int fill = getColor(chosen ? R.color.card_active : focused ? R.color.card_focus : R.color.card);
            cards[i].setBackground(Tiles.box(this, 12, focused ? 3 : chosen ? 2 : 1, edge, fill));
            float s = focused ? 1.04f : 1f;
            cards[i].animate().scaleX(s).scaleY(s).setDuration(120).start();
            checks[i].setVisibility(chosen ? View.VISIBLE : View.INVISIBLE);
            icons[i].setImageTintList(ColorStateList.valueOf(
                    getColor(chosen || focused ? R.color.accent : R.color.text_secondary)));
        }
    }

    private int dp(int v) {
        return Tiles.dp(this, v);
    }
}
