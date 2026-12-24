package com.aurora.remote;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.hardware.ConsumerIrManager;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.view.MotionEvent;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.*;

public class MainActivity extends Activity {
    static final int ADDRESS = 0x00;
    static final int BLUE = 0xFF1976D2, GRAY = 0xFF34343B, RED = 0xFFD71920;

    private ConsumerIrManager ir;
    private SharedPreferences prefs;
    private LinearLayout root;
    private ValueAnimator aurora;
    private View led;
    private boolean intro = true;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ir = (ConsumerIrManager) getSystemService(Context.CONSUMER_IR_SERVICE);
        prefs = getSharedPreferences("codes", MODE_PRIVATE);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(16), dp(16), dp(24));
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF0C0C0E);
        GradientDrawable body = new GradientDrawable();
        body.setColor(0xFF18181C);
        body.setCornerRadius(dp(36));
        body.setStroke(dp(2), 0xFF3A3A42);
        root.setBackground(body);
        FrameLayout frame = new FrameLayout(this);
        frame.setPadding(dp(14), dp(14), dp(14), dp(14));
        frame.addView(root);
        scroll.addView(frame);
        setContentView(scroll);
        startAurora(scroll);
        build();
        intro = false;
    }

    // Latar aurora yang warnanya bergerak pelan.
    private void startAurora(View target) {
        final GradientDrawable sky = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF07070A, 0xFF07070A, 0xFF07070A});
        target.setBackground(sky);
        aurora = ValueAnimator.ofFloat(0f, 360f);
        aurora.setDuration(16000);
        aurora.setRepeatCount(ValueAnimator.INFINITE);
        aurora.setInterpolator(new LinearInterpolator());
        aurora.addUpdateListener(a -> {
            float h = (float) a.getAnimatedValue();
            sky.setColors(new int[]{
                    Color.HSVToColor(new float[]{h, 0.8f, 0.35f}),
                    0xFF07070A,
                    Color.HSVToColor(new float[]{(h + 120) % 360, 0.8f, 0.30f})});
        });
    }

    @Override protected void onResume() {
        super.onResume();
        aurora.start();
    }

    @Override protected void onPause() {
        aurora.cancel();
        super.onPause();
    }

    // Lampu indikator berkedip saat sinyal dikirim.
    private void blink(int color) {
        ((GradientDrawable) led.getBackground()).setColor(color);
        led.setAlpha(1f);
        led.setScaleX(2.2f);
        led.setScaleY(2.2f);
        led.animate().alpha(0.25f).scaleX(1f).scaleY(1f).setDuration(450).start();
    }

    // Hanya ON/OFF (69) yang terverifikasi. Tombol lain tidak mengirim apa pun
    // sampai kodenya dicari lalu disimpan lewat tekan-tahan.
    static final int POWER = 69, UNMAPPED = -1;

    private void build() {
        root.removeAllViews();
        led = new View(this);
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(RED);
        led.setBackground(dot);
        led.setAlpha(0.25f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(10), dp(10));
        lp.gravity = Gravity.CENTER;
        lp.topMargin = dp(4);
        root.addView(led, lp);
        SpannableString title = new SpannableString("LED Aurora");
        int[] rgb = {0xFFFF5252, 0xFF4CD964, 0xFF40A9FF};
        for (int i = 0; i < 3; i++) title.setSpan(new ForegroundColorSpan(rgb[i]), i, i + 1, 0);
        TextView header = text("", 24);
        header.setText(title);
        root.addView(header);
        row(key("power", "⏻\nON / OFF", RED), key("dmx", "DMX", GRAY));
        row(key("stop", "STOP /\nSTART", BLUE), key("flash", "FLASH", GRAY));
        root.addView(text("Warna", 14));
        row(key("a1", "A1\nRed", 0xFFD32F2F), key("a2", "A2\nGreen", 0xFF2E7D32), key("a3", "A3\nBlue", 0xFF1565C0));
        row(key("a4", "A4\nR + G", 0xFFF9A825), key("a5", "A5\nR + B", 0xFFAD1457), key("a6", "A6\nB + G", 0xFF00838F));
        row(key("a7", "A7\nSemua", 0xFFD32F2F, 0xFF2E7D32, 0xFF1565C0));
        root.addView(text("Kecepatan putar", 14));
        row(key("minus", "−", GRAY), key("plus", "+", GRAY));
        root.addView(text(ir == null || !ir.hasIrEmitter() ? "HP ini tidak punya IR blaster."
                : "Tahan tombol untuk memetakan kode.\nTombol redup belum dipetakan.", 12));
    }

    private Button key(final String id, final String label, int... colors) {
        final boolean power = id.equals("power");
        final int cmd = power ? POWER : prefs.getInt(id, UNMAPPED);
        final String name = label.replace('\n', ' ');
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.WHITE);
        b.setTextSize(label.length() == 1 ? 28 : 13);
        b.setAllCaps(false);
        b.setPadding(0, 0, 0, 0);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        if (colors.length > 1) bg.setColors(colors); else bg.setColor(colors[0]);
        bg.setStroke(dp(3), 0xFF55555E);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x66FFFFFF), bg, null));
        b.setElevation(dp(4));
        if (cmd == UNMAPPED) b.setAlpha(0.45f);
        b.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            if (cmd == UNMAPPED) {
                Toast.makeText(this, name + " belum dipetakan. Tahan untuk mencari kode.", Toast.LENGTH_SHORT).show();
            } else {
                send(cmd);
                blink(colors[0]);
            }
        });
        // Tombol mengecil saat ditekan, lalu memantul.
        b.setOnTouchListener((v, e) -> {
            int action = e.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                v.animate().scaleX(0.86f).scaleY(0.86f).setStartDelay(0).setDuration(80).start();
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                v.animate().scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(300)
                        .setInterpolator(new OvershootInterpolator(4f)).start();
            }
            return false;
        });
        if (!power) b.setOnLongClickListener(v -> {
            edit(id, name, cmd);
            return true;
        });
        return b;
    }

    private void edit(final String id, String name, int saved) {
        final int[] cmd = {saved == UNMAPPED ? prefs.getInt("last", 0) : saved};
        final TextView code = text(describe(cmd[0]), 24);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(code);
        LinearLayout nav = new LinearLayout(this);
        String[] names = {"◀", "TEST", "▶"};
        int[] steps = {-1, 0, 1};
        final AlertDialog[] dialog = new AlertDialog[1];
        for (int i = 0; i < 3; i++) {
            final int step = steps[i];
            Button b = new Button(this);
            b.setText(names[i]);
            b.setOnClickListener(v -> {
                cmd[0] = (cmd[0] + step + 256) % 256;
                code.setText(describe(cmd[0]));
                send(cmd[0]);
                prefs.edit().putInt("last", cmd[0]).apply();
                dialog[0].getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
            });
            nav.addView(b, new LinearLayout.LayoutParams(0, dp(64), 1));
        }
        box.addView(nav);
        dialog[0] = new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Petakan " + name)
                .setView(box)
                .setPositiveButton("Simpan", (d, w) -> {
                    prefs.edit().putInt(id, cmd[0]).apply();
                    build();
                })
                .setNeutralButton("Hapus kode", (d, w) -> {
                    prefs.edit().remove(id).apply();
                    build();
                })
                .setNegativeButton("Batal", null)
                .show();
        // Simpan baru aktif setelah kode dikirim sekali.
        dialog[0].getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
    }

    // Kata NEC 32-bit, urutan kirim MSB dulu: 69 -> 00FFA25D
    static int hexCode(int command) {
        int c = Integer.reverse(command) >>> 24;
        int a = Integer.reverse(ADDRESS) >>> 24;
        return (a << 24) | ((~a & 0xFF) << 16) | (c << 8) | (~c & 0xFF);
    }

    private String describe(int command) {
        return command + "  •  " + String.format("%08X", hexCode(command));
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

    private void row(View... keys) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER);
        for (View k : keys) {
            FrameLayout cell = new FrameLayout(this);
            cell.addView(k, new FrameLayout.LayoutParams(dp(78), dp(78), Gravity.CENTER));
            r.addView(cell, new LinearLayout.LayoutParams(0, dp(92), 1));
        }
        root.addView(r);
        if (intro) {
            r.setAlpha(0f);
            r.setTranslationY(dp(40));
            r.animate().alpha(1f).translationY(0).setStartDelay(root.getChildCount() * 55L)
                    .setDuration(380).start();
        }
    }

    private TextView text(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(12), 0, dp(12));
        return t;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
