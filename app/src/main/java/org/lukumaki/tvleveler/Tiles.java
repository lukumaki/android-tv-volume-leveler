package org.lukumaki.tvleveler;

import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/** Stateless parts of the screen: pill rows (profile chips, Voice/Bass) and the Output and Board check tiles. */
final class Tiles {
    private static final String[] CONFLICTING = {"local.dialoguemode", "org.steadyvolume.tv"};

    private Tiles() {
    }

    /** The ON/OFF switch drawn in the title tile, label beside it (not colour only). The tile takes Select. */
    static Switch onOffSwitch(Context c) {
        Switch s = new Switch(c);
        s.setFocusable(false);
        s.setClickable(false);
        s.setTextSize(16);
        s.setTypeface(Typeface.DEFAULT_BOLD);
        s.setSwitchPadding(dp(c, 12));
        s.setThumbTintList(ColorStateList.valueOf(c.getColor(R.color.text_primary)));
        s.setScaleX(1.5f); // big enough to read from the sofa; Card.addEnd leaves room for the overhang
        s.setScaleY(1.5f);
        return s;
    }

    /** A row of equal-width pills; the text wraps inside each pill. */
    static LinearLayout row(Context c, TextView[] cells, float sp) {
        LinearLayout r = new LinearLayout(c);
        for (int i = 0; i < cells.length; i++) {
            TextView t = new TextView(c);
            t.setTextSize(sp);
            t.setTextColor(c.getColor(R.color.text_primary));
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(c, 8), dp(c, 10), dp(c, 8), dp(c, 10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMarginStart(i == 0 ? 0 : dp(c, 12));
            r.addView(t, lp);
            cells[i] = t;
        }
        return r;
    }

    /** Pill look: filled = selected chip or adjust mode; cursor = 4 dp edge (white, or accent while adjusting). */
    static void paint(TextView t, boolean filled, boolean cursor, boolean adjusting) {
        Context c = t.getContext();
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, filled
                ? new int[] {c.getColor(R.color.card_adjust_top), c.getColor(R.color.card_adjust_bottom)}
                : new int[] {c.getColor(R.color.card_idle_top), c.getColor(R.color.card_idle_bottom)});
        d.setCornerRadius(dp(c, 12));
        d.setStroke(dp(c, cursor ? 4 : 1), c.getColor(adjusting ? R.color.card_adjust_edge
                : cursor ? R.color.card_focus_edge : R.color.card_idle_edge));
        t.setBackground(d);
    }

    /** Output and Board check tiles: what the TV reports. */
    static void fillDevice(Activity a, Card output, Card board, boolean attached, boolean control) {
        AudioManager am = a.getSystemService(AudioManager.class);
        AudioDeviceInfo[] devs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS);
        int[] types = new int[devs.length];
        for (int i = 0; i < devs.length; i++) types[i] = devs[i].getType();
        String soc = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ? Build.SOC_MANUFACTURER : Build.MANUFACTURER;
        RouteInfo route = RouteInfo.from(types, soc);
        output.value.setText(route.routeName);
        output.detail.setText(route.tunerNotCovered
                ? a.getString(R.string.detail_with_hint, a.getString(R.string.output_apps), a.getString(R.string.output_tuner))
                : a.getString(R.string.output_apps));

        BoardCheck.Inputs in = new BoardCheck.Inputs();
        in.socMaker = soc;
        in.effectAttached = attached;
        in.effectHasControl = control;
        in.surroundMode = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ? am.getEncodedSurroundMode() : -1;
        in.systemSounds = Settings.System.getInt(a.getContentResolver(), Settings.System.SOUND_EFFECTS_ENABLED, -1);
        for (String pkg : CONFLICTING) {
            try {
                a.getPackageManager().getPackageInfo(pkg, 0);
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
            sb.append(a.getString(R.string.board_line, a.getString(mark), l.text));
        }
        board.detail.setText(sb);
    }

    static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }
}
