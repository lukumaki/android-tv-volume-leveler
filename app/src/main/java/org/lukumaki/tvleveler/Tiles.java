package org.lukumaki.tvleveler;

import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.os.Build;
import android.provider.Settings;
import android.text.TextUtils;
import android.widget.TextView;

/** Stateless parts of the screen: shapes, text views, and what the TV reports (route, setup warning). */
final class Tiles {
    private static final String[] CONFLICTING = {"local.dialoguemode", "org.steadyvolume.tv"};

    private Tiles() {
    }

    static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    /** Rounded box; fill top to bottom (one colour = flat), edge of strokeDp. */
    static GradientDrawable box(Context c, int radiusDp, int strokeDp, int strokeColor, int... fill) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                fill.length == 1 ? new int[] {fill[0], fill[0]} : fill);
        d.setCornerRadius(dp(c, radiusDp));
        d.setStroke(dp(c, strokeDp), strokeColor);
        return d;
    }

    /** One-line text; too long ends in an ellipsis instead of growing the screen. */
    static TextView text(Context c, float sp, int colorRes) {
        TextView t = new TextView(c);
        t.setTextSize(sp);
        t.setTextColor(c.getColor(colorRes));
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    private static String soc() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ? Build.SOC_MANUFACTURER : Build.MANUFACTURER;
    }

    static RouteInfo route(Context c) {
        AudioDeviceInfo[] devs = c.getSystemService(AudioManager.class).getDevices(AudioManager.GET_DEVICES_OUTPUTS);
        int[] types = new int[devs.length];
        for (int i = 0; i < devs.length; i++) types[i] = devs[i].getType();
        return RouteInfo.from(types, soc());
    }

    /** The first thing wrong with the setup (surround mode, system sounds, a second leveler), or empty. */
    static String warning(Context c, boolean attached, boolean control) {
        BoardCheck.Inputs in = new BoardCheck.Inputs();
        in.socMaker = soc();
        in.effectAttached = attached;
        in.effectHasControl = control;
        in.surroundMode = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                ? c.getSystemService(AudioManager.class).getEncodedSurroundMode() : -1;
        in.systemSounds = Settings.System.getInt(c.getContentResolver(), Settings.System.SOUND_EFFECTS_ENABLED, -1);
        for (String pkg : CONFLICTING) {
            try {
                c.getPackageManager().getPackageInfo(pkg, 0);
                in.conflictingPackages.add(pkg);
            } catch (PackageManager.NameNotFoundException ignored) {
                // not installed: nothing to report
            }
        }
        for (BoardCheck.Line l : BoardCheck.evaluate(in)) {
            if (l.level == BoardCheck.Level.WARN) return l.text;
        }
        return "";
    }
}
