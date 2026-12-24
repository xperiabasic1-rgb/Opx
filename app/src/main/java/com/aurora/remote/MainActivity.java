package com.aurora.remote;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.hardware.ConsumerIrManager;
import android.os.Bundle;
import android.view.*;
import android.view.animation.OvershootInterpolator;
import android.widget.*;

public class MainActivity extends Activity {
    static final int ADDRESS = 0x00;

    private ConsumerIrManager ir;
    private LinearLayout root;
    private View led;
    private ObjectAnimator breathe;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ir = (ConsumerIrManager) getSystemService(Context.CONSUMER_IR_SERVICE);
        getWindow().setStatusBarColor(0xFF0B1430);
        getWindow().setNavigationBarColor(0xFF0B1430);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(24), dp(20), dp(24), dp(20));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackground(new Blueprint());
        scroll.addView(root);
        setContentView(scroll);
        build();
    }

    private void build() {
        led = new View(this);
        led.setBackground(circle(Color.WHITE));
        led.setAlpha(0.2f);
        root.addView(led, new LinearLayout.LayoutParams(dp(10), dp(10)));
        TextView title = new TextView(this);
        title.setText("Aurora");
        title.setTextSize(28);
        title.setTextColor(Color.WHITE);
        title.setPadding(0, dp(8), 0, dp(8));
        root.addView(title);

        // Tombol power dengan cahaya yang "bernapas".
        FrameLayout power = new FrameLayout(this);
        View glow = new View(this);
        GradientDrawable g = circle(0);
        g.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        g.setGradientRadius(dp(120));
        g.setColors(new int[]{0xFFE53935, 0xAAE53935, 0x00E53935});
        glow.setBackground(g);
        power.addView(glow, new FrameLayout.LayoutParams(dp(240), dp(240), Gravity.CENTER));
        Button on = key("ON / OFF", 69, 0xFFB71C1C, 100);
        on.setTextSize(24);
        power.addView(on, new FrameLayout.LayoutParams(dp(172), dp(172), Gravity.CENTER));
        add(power, 240);
        breathe = ObjectAnimator.ofFloat(glow, "alpha", 0.35f, 1f);
        breathe.setDuration(1800);
        breathe.setRepeatCount(ValueAnimator.INFINITE);
        breathe.setRepeatMode(ValueAnimator.REVERSE);

        add(key("STOP / START", 64, 0xFF1565C0, 32), 64);
        row(key("A1\nRed", 12, 0xFFC62828, 52), key("A2\nGreen", 24, 0xFF2E7D32, 52), key("A3\nBlue", 94, 0xFF1565C0, 52));
        row(key("A4\nR + G", 8, 0xFFFBC02D, 52), key("A5\nR + B", 28, 0xFFAD1457, 52), key("A6\nB + G", 90, 0xFF00695C, 52));
        if (ir == null || !ir.hasIrEmitter()) Toast.makeText(this, "HP ini tidak punya IR blaster", Toast.LENGTH_LONG).show();

        for (int i = 0; i < root.getChildCount(); i++) {
            View v = root.getChildAt(i);
            if (v == led) continue;
            v.setTranslationY(dp(40));
            v.setScaleX(0.9f);
            v.animate().translationY(0).scaleX(1f).setStartDelay(i * 70L).setDuration(400).start();
        }
    }

    @Override protected void onResume() {
        super.onResume();
        breathe.start();
    }

    @Override protected void onPause() {
        breathe.cancel();
        super.onPause();
    }

    private void blink(int color) {
        ((GradientDrawable) led.getBackground()).setColor(color);
        led.setAlpha(1f);
        led.setScaleX(2.4f);
        led.setScaleY(2.4f);
        led.animate().alpha(0.2f).scaleX(1f).scaleY(1f).setDuration(450).start();
    }

    private GradientDrawable circle(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        return d;
    }

    private Button key(String label, final int cmd, final int color, int radius) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(color == 0xFFFBC02D ? 0xFF141414 : Color.WHITE);
        b.setTextSize(15);
        b.setAllCaps(false);
        b.setPadding(0, 0, 0, 0);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(radius));
        bg.setStroke(dp(2), 0x55FFFFFF);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x66FFFFFF), bg, null));
        b.setStateListAnimator(null);
        b.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            send(cmd);
            blink(color);
        });
        b.setOnTouchListener((v, e) -> {
            int action = e.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                v.animate().scaleX(0.88f).scaleY(0.88f).setStartDelay(0).setDuration(80).start();
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                v.animate().scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(300)
                        .setInterpolator(new OvershootInterpolator(4f)).start();
            }
            return false;
        });
        return b;
    }

    // Kata NEC 32-bit, urutan kirim MSB dulu: 69 -> 00FFA25D
    static int hexCode(int command) {
        int c = Integer.reverse(command) >>> 24;
        int a = Integer.reverse(ADDRESS) >>> 24;
        return (a << 24) | ((~a & 0xFF) << 16) | (c << 8) | (~c & 0xFF);
    }

    private void send(int command) {
        if (ir == null || !ir.hasIrEmitter()) {
            Toast.makeText(this, "IR blaster tidak ada", Toast.LENGTH_SHORT).show();
            return;
        }
        int data = hexCode(command);
        int[] p = new int[67];
        p[0] = 9000;
        p[1] = 4500;
        for (int i = 0; i < 32; i++) {
            p[2 + i * 2] = 560;
            p[3 + i * 2] = ((data >>> (31 - i)) & 1) == 1 ? 1690 : 560;
        }
        p[66] = 560;
        ir.transmit(38000, p);
    }

    private void add(View v, int height) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(height));
        lp.topMargin = dp(12);
        root.addView(v, lp);
    }

    private void row(View... keys) {
        LinearLayout r = new LinearLayout(this);
        for (View k : keys) {
            FrameLayout cell = new FrameLayout(this);
            cell.addView(k, new FrameLayout.LayoutParams(dp(96), dp(96), Gravity.CENTER));
            r.addView(cell, new LinearLayout.LayoutParams(0, dp(100), 1));
        }
        add(r, 100);
    }

    // Latar kotak-kotak ala blueprint: garis tipis, tiap 5 kotak lebih tebal.
    private class Blueprint extends Drawable {
        private final Paint paint = new Paint();

        @Override public void draw(Canvas c) {
            c.drawColor(0xFF0B1430);
            Rect b = getBounds();
            int step = dp(24);
            for (int i = 0, x = 0; x <= b.width(); i++, x += step) {
                paint.setColor(i % 5 == 0 ? 0x446FA8FF : 0x1C6FA8FF);
                c.drawRect(x, 0, x + dp(1), b.height(), paint);
            }
            for (int i = 0, y = 0; y <= b.height(); i++, y += step) {
                paint.setColor(i % 5 == 0 ? 0x446FA8FF : 0x1C6FA8FF);
                c.drawRect(0, y, b.width(), y + dp(1), paint);
            }
        }

        @Override public void setAlpha(int alpha) {}
        @Override public void setColorFilter(ColorFilter filter) {}
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
