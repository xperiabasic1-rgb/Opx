package com.aurora.remote;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.hardware.ConsumerIrManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.*;

public class MainActivity extends Activity {
    static final int ADDRESS = 0x00;
    static final int BLUE = 0xFF1E9BE9, DARK = 0xFF17171A, RED = 0xFFD71920, GREEN = 0xFF0B8A3A;

    private ConsumerIrManager ir;
    private SharedPreferences prefs;
    private LinearLayout root;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ir = (ConsumerIrManager) getSystemService(Context.CONSUMER_IR_SERVICE);
        prefs = getSharedPreferences("codes", MODE_PRIVATE);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(16), dp(16), dp(24));
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF0C0C0E);
        scroll.addView(root);
        setContentView(scroll);
        build();
    }

    // Kode default: hanya ON/OFF (69) yang sudah terbukti. Lainnya tebakan (tanda ?).
    private void build() {
        root.removeAllViews();
        TextView title = text("LED Aurora", 24);
        root.addView(title);
        row(key("power", "⏻\nON/OFF", 69, RED), null, key("dmx", "DMX", 71, BLUE));
        row(null, key("stop", "STOP\nSTART", 70, GREEN), null);
        row(key("m1", "MUSIC\n1", 68, DARK), key("m2", "MUSIC\n2", 64, DARK), key("m3", "MUSIC\n3", 67, DARK));
        row(null, key("flash", "FLASH", 7, DARK), null);
        row(key("a1", "A1", 21, DARK), key("a2", "A2", 9, DARK), key("a3", "A3", 22, DARK));
        row(key("a4", "A4", 25, DARK), key("a5", "A5", 13, DARK), key("a6", "A6", 12, DARK));
        row(key("a7", "A7", 24, DARK), key("minus", "SPEED\n−", 94, DARK), key("plus", "SPEED\n+", 8, DARK));
        TextView help = text("Tekan = kirim. Tahan = cari dan simpan kode.\nTanda ? berarti kode belum dicek.", 13);
        root.addView(help);
        if (ir == null || !ir.hasIrEmitter()) help.setText("HP ini tidak punya IR blaster.");
    }

    private Button key(final String id, final String label, final int def, int color) {
        Button b = new Button(this);
        boolean checked = id.equals("power") || prefs.contains(id);
        b.setText(checked ? label : label + " ?");
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(color);
        bg.setStroke(dp(2), BLUE);
        b.setBackground(bg);
        b.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            send(prefs.getInt(id, def));
        });
        b.setOnLongClickListener(v -> {
            edit(id, label.replace('\n', ' '), prefs.getInt(id, def));
            return true;
        });
        return b;
    }

    private void edit(final String id, String name, int start) {
        final int[] cmd = {start};
        final TextView code = text("", 28);
        code.setTextColor(Color.WHITE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(code);
        LinearLayout nav = new LinearLayout(this);
        String[] names = {"◀", "TEST", "▶"};
        int[] steps = {-1, 0, 1};
        for (int i = 0; i < 3; i++) {
            final int step = steps[i];
            Button b = new Button(this);
            b.setText(names[i]);
            b.setOnClickListener(v -> {
                cmd[0] = (cmd[0] + step + 256) % 256;
                code.setText(describe(cmd[0]));
                send(cmd[0]);
            });
            nav.addView(b, new LinearLayout.LayoutParams(0, dp(64), 1));
        }
        box.addView(nav);
        code.setText(describe(start));
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Cari kode: " + name)
                .setView(box)
                .setPositiveButton("Simpan", (d, w) -> {
                    prefs.edit().putInt(id, cmd[0]).apply();
                    build();
                })
                .setNegativeButton("Batal", null)
                .show();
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

    private void row(View... views) {
        LinearLayout r = new LinearLayout(this);
        for (View v : views) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(84), 1);
            lp.setMargins(dp(10), dp(6), dp(10), dp(6));
            r.addView(v != null ? v : new View(this), lp);
        }
        root.addView(r);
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
