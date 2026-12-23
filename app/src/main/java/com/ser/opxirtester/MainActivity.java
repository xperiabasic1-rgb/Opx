package com.ser.opxirtester;

import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.ConsumerIrManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Locale;

public class MainActivity extends Activity {
    private ConsumerIrManager irManager;
    private TextView statusView;
    private TextView detailView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        irManager = (ConsumerIrManager) getSystemService(Context.CONSUMER_IR_SERVICE);
        buildScreen();
        checkIr();
    }

    private void buildScreen() {
        int pad = dp(22);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        root.setBackgroundColor(0xFF101318);

        TextView title = new TextView(this);
        title.setText("OPX IR TESTER");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(25);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.setTypeface(null, 1);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Pemeriksa infrared untuk Redmi Note 10 Pro");
        subtitle.setTextColor(0xFFADB7C4);
        subtitle.setTextSize(14);
        LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(
                -1, -2);
        subParams.topMargin = dp(8);
        root.addView(subtitle, subParams);

        statusView = new TextView(this);
        statusView.setTextColor(0xFFFFFFFF);
        statusView.setTextSize(19);
        statusView.setTypeface(null, 1);
        statusView.setPadding(0, dp(28), 0, dp(12));
        root.addView(statusView);

        detailView = new TextView(this);
        detailView.setTextColor(0xFFD2D8E0);
        detailView.setTextSize(15);
        detailView.setLineSpacing(dp(5), 1f);
        root.addView(detailView, new LinearLayout.LayoutParams(-1, 0, 1));

        Button checkButton = new Button(this);
        checkButton.setText("PERIKSA LAGI");
        checkButton.setOnClickListener(v -> checkIr());
        root.addView(checkButton, new LinearLayout.LayoutParams(-1, -2));

        TextView note = new TextView(this);
        note.setText("Catatan: aplikasi ini hanya memeriksa kemampuan IR. "
                + "Belum mengirim kode ke lampu. Kita perlu kode remote yang tepat "
                + "sebelum melakukan transmisi.");
        note.setTextColor(0xFFFFD180);
        note.setTextSize(13);
        note.setPadding(0, dp(16), 0, 0);
        root.addView(note);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
    }

    private void checkIr() {
        boolean feature = getPackageManager().hasSystemFeature(
                PackageManager.FEATURE_CONSUMER_IR);

        if (irManager == null) {
            statusView.setText("IR tidak terdeteksi");
            detailView.setText("Android tidak menyediakan layanan Consumer IR "
                    + "pada ROM ini.\n\nFitur hardware terdaftar: "
                    + (feature ? "Ya" : "Tidak")
                    + "\nLayanan IR: tidak tersedia"
                    + "\n\nKemungkinan driver atau dukungan IR pada custom ROM "
                    + "belum aktif.");
            return;
        }

        boolean hasEmitter = irManager.hasIrEmitter();
        StringBuilder details = new StringBuilder();
        details.append("Fitur Consumer IR: ").append(feature ? "Ya" : "Tidak");
        details.append("\nPemancar IR terdeteksi: ")
                .append(hasEmitter ? "Ya" : "Tidak");

        if (hasEmitter) {
            try {
                ConsumerIrManager.CarrierFrequencyRange[] ranges = irManager.getCarrierFrequencies();
                if (ranges == null || ranges.length == 0) {
                    details.append("\nRentang frekuensi: tidak dilaporkan ROM");
                } else {
                    details.append("\n\nRentang frekuensi yang dilaporkan:");
                    for (ConsumerIrManager.CarrierFrequencyRange range : ranges) {
                        details.append(String.format(Locale.US,
                                "\n• %d–%d Hz", range.getMinFrequency(), range.getMaxFrequency()));
                    }
                }
                statusView.setText("Pemancar IR tersedia");
                details.append("\n\nHasil: HP melaporkan adanya IR Blaster. "
                        + "Ini belum membuktikan pancaran fisiknya berhasil.");
            } catch (Exception e) {
                statusView.setText("IR terdeteksi, pemeriksaan terbatas");
                details.append("\nGagal membaca frekuensi: ")
                        .append(e.getClass().getSimpleName());
            }
        } else {
            statusView.setText("Pemancar IR tidak tersedia");
            details.append("\n\nHasil: layanan IR ada, tetapi ROM melaporkan "
                    + "tidak ada pemancar yang bisa digunakan.");
        }

        detailView.setText(details.toString());
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
