package org.lukumaki.tvleveler;

import android.content.Context;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.widget.LinearLayout;
import android.widget.TextView;

/** One glass card: title, big value, small detail. Draws its own focus and adjust state. */
final class Card extends LinearLayout {
    final TextView title;
    final TextView value;
    final TextView detail;
    private boolean adjusting;

    Card(Context c, int titleRes) {
        super(c);
        setOrientation(VERTICAL);
        setFocusable(true);
        int pad = dp(16);
        setPadding(pad, pad, pad, pad);
        title = text(18, R.color.text_secondary);
        value = text(28, R.color.text_primary);
        value.setTypeface(Typeface.DEFAULT_BOLD);
        detail = text(14, R.color.text_secondary);
        title.setText(titleRes);
        updateBackground();
    }

    boolean adjusting() {
        return adjusting;
    }

    void setAdjusting(boolean a) {
        adjusting = a;
        updateBackground();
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
        setBackgroundResource(adjusting ? R.drawable.card_adjust
                : isFocused() ? R.drawable.card_focus : R.drawable.card_idle);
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
