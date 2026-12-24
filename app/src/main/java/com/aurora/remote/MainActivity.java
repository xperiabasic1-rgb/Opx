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
    private Laser laser;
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
        laser = new Laser(this);
        root.addView(laser, new LinearLayout.LayoutParams(-1, dp(130)));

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
            laser.fire(color);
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

    // Pemancar di bawah menembakkan sinyal ke atas tiap tombol ditekan.
    private class Laser extends View {
        private static final long DURATION = 600;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final java.util.ArrayList<long[]> shots = new java.util.ArrayList<>();

        Laser(Context c) {
            super(c);
            paint.setStrokeCap(Paint.Cap.ROUND);
        }

        void fire(int color) {
            shots.add(new long[]{android.os.SystemClock.uptimeMillis(), color});
            invalidate();
        }

        @Override protected void onDraw(Canvas c) {
            long now = android.os.SystemClock.uptimeMillis();
            float x = getWidth() / 2f, base = getHeight() - dp(12), top = dp(12);
            for (int i = shots.size() - 1; i >= 0; i--) {
                float t = (now - shots.get(i)[0]) / (float) DURATION;
                if (t >= 1f) {
                    shots.remove(i);
                    continue;
                }
                int color = (int) shots.get(i)[1];
                // Kepala melesat cepat, ekornya menyusul.
                float head = Math.min(1f, t / 0.55f);
                head = 1f - (1f - head) * (1f - head);
                float tail = Math.max(0f, (t - 0.15f) / 0.6f);
                tail = Math.min(1f, tail * tail);
                beam(c, x, base, top, tail, head, t, color, dp(16), 50);
                beam(c, x, base, top, tail, head, t, color, dp(7), 160);
                beam(c, x, base, top, tail, head, t, Color.WHITE, dp(2), 255);
                // Gelombang sinyal melebar di ujung.
                if (t > 0.35f) {
                    float w = (t - 0.35f) / 0.65f;
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(dp(3));
                    paint.setColor(color);
                    for (int k = 0; k < 3; k++) {
                        float r = dp(10) + w * dp(34) + k * dp(14);
                        paint.setAlpha((int) (220 * (1f - w) / (k + 1)));
                        c.drawArc(x - r, top + dp(20) - r, x + r, top + dp(20) + r, 225, 90, false, paint);
                    }
                }
            }
            // Pemancar: menyala sesaat ketika menembak.
            paint.setStyle(Paint.Style.FILL);
            float kick = 0f;
            int glow = Color.WHITE;
            if (!shots.isEmpty()) {
                long[] last = shots.get(shots.size() - 1);
                kick = Math.max(0f, 1f - (now - last[0]) / 250f);
                glow = (int) last[1];
            }
            paint.setColor(glow);
            paint.setAlpha(60 + (int) (140 * kick));
            c.drawCircle(x, base, dp(6) + dp(8) * kick, paint);
            paint.setColor(Color.WHITE);
            paint.setAlpha(90 + (int) (165 * kick));
            c.drawCircle(x, base, dp(4), paint);
            if (!shots.isEmpty()) postInvalidateOnAnimation();
        }

        // Sinar bergelombang halus supaya tidak kaku.
        private void beam(Canvas c, float x, float base, float top, float from, float to,
                          float t, int color, float width, int alpha) {
            if (to <= from) return;
            Path path = new Path();
            for (int i = 0; i <= 24; i++) {
                float f = from + (to - from) * i / 24f;
                float wave = (float) Math.sin(f * 14 - t * 22) * dp(5) * (float) Math.sin(f * Math.PI);
                float y = base - (base - top) * f;
                if (i == 0) path.moveTo(x + wave, y);
                else path.lineTo(x + wave, y);
            }
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(width);
            paint.setColor(color);
            paint.setAlpha(alpha);
            c.drawPath(path, paint);
        }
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
