package org.lukumaki.tvleveler;

import android.content.Context;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** One glass tile: header row (title, optional view at the end), big value, small detail. Draws its own focus and adjust state. */
final class Card extends LinearLayout {
    final TextView title;
    final TextView value;
    final TextView detail;
    private final LinearLayout header;
    private boolean adjusting;

    Card(Context c, int titleRes) {
        super(c);
        setOrientation(VERTICAL);
        setFocusable(true);
        setClipChildren(false);
        int pad = dp(20);
        setPadding(pad, dp(16), pad, dp(16));
        header = new LinearLayout(c);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setClipChildren(false);
        addView(header);
        title = text(18, R.color.text_secondary);
        removeView(title);
        header.addView(title, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)); // wraps, never runs under the end view
        value = text(28, R.color.text_primary);
        value.setTypeface(Typeface.DEFAULT_BOLD);
        detail = text(15, R.color.text_secondary);
        title.setText(titleRes);
        updateBackground();
    }

    /** Puts a view at the right end of the title row, e.g. the ON/OFF switch. */
    void addEnd(View v) {
        LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        lp.setMarginStart(dp(40)); // also room for a scaled-up view's overhang
        lp.setMarginEnd(dp(16));
        header.addView(v, lp);
    }

    /** Puts a view between the value and the detail line, e.g. the chip row. */
    void addBody(View v) {
        LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(12), 0, dp(12));
        addView(v, indexOfChild(detail), lp);
    }

    boolean adjusting() {
        return adjusting;
    }

    void setAdjusting(boolean a) {
        adjusting = a;
    }

    @Override
    protected void onFocusChanged(boolean focused, int direction, Rect previous) {
        super.onFocusChanged(focused, direction, previous);
        if (!focused) adjusting = false;
        float s = focused ? 1.04f : 1f;
        animate().scaleX(s).scaleY(s).setDuration(120).start();
        updateBackground();
    }

    private void updateBackground() {
        setBackgroundResource(isFocused() ? R.drawable.card_focus : R.drawable.card_idle);
    }

    private TextView text(float sp, int color) {
        TextView t = new TextView(getContext());
        t.setTextSize(sp);
        t.setTextColor(getContext().getColor(color));
        addView(t);
        return t;
    }

    int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
