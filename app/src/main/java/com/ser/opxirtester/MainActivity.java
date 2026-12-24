package com.ser.opxirtester;

import android.app.Activity;
import android.content.Context;
import android.hardware.ConsumerIrManager;
import android.os.Bundle;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private ConsumerIrManager ir;
    private TextView status;
    private EditText addressInput;
    private RadioGroup formatGroup;
    private static final int FREQUENCY = 38000;
    // Full hexcode yang disimpan dari IrCode Finder untuk lampu pengguna.
    private static final String DISCOVERED_FULL_HEX = "00FFA25D";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ir = (ConsumerIrManager) getSystemService(Context.CONSUMER_IR_SERVICE);
        buildUi();
    }

    private void buildUi() {
        int p = dp(20);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(p, p, p, p);
        page.setBackgroundColor(0xFF101318);

        TextView title = new TextView(this);
        title.setText("OPX LIGHT REMOTE");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(25);
        title.setTypeface(null, 1);
        page.addView(title);

        TextView info = new TextView(this);
        info.setText("MODE EKSPERIMEN • CARRIER 38 kHz");
        info.setTextColor(0xFF9FE7D5);
        info.setTextSize(13);
        info.setPadding(0, dp(8), 0, dp(12));
        page.addView(info);

        addSection(page, "FORMAT PROTOKOL");
        formatGroup = new RadioGroup(this);
        formatGroup.setOrientation(RadioGroup.VERTICAL);
        RadioButton nec = new RadioButton(this);
        nec.setText("NEC standar (alamat 8-bit)");
        nec.setTextColor(0xFFFFFFFF);
        nec.setId(1);
        RadioButton extended = new RadioButton(this);
        extended.setText("Extended NEC (alamat 16-bit)");
        extended.setTextColor(0xFFFFFFFF);
        extended.setId(2);
        formatGroup.addView(nec);
        formatGroup.addView(extended);
        formatGroup.check(1);
        page.addView(formatGroup);

        TextView addressLabel = new TextView(this);
        addressLabel.setText("ADDRESS (HEX, contoh: 00 atau 00FF)");
        addressLabel.setTextColor(0xFFFFFFFF);
        addressLabel.setPadding(0, dp(10), 0, dp(4));
        page.addView(addressLabel);

        addressInput = new EditText(this);
        addressInput.setSingleLine(true);
        addressInput.setInputType(InputType.TYPE_CLASS_TEXT);
        addressInput.setText("00");
        addressInput.setHint("00");
        addressInput.setTextColor(0xFFFFFFFF);
        addressInput.setHintTextColor(0xFF888888);
        page.addView(addressInput, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52)));

        status = new TextView(this);
        status.setTextColor(0xFFFFFFFF);
        status.setTextSize(14);
        status.setText(ir != null && ir.hasIrEmitter()
                ? "IR Blaster terdeteksi. Atur format/alamat lalu tes POWER."
                : "IR Blaster tidak terdeteksi oleh Android.");
        status.setPadding(0, dp(12), 0, dp(12));
        page.addView(status);

        addSection(page, "KODE HASIL IRCODE FINDER");
        Button knownCode = new Button(this);
        knownCode.setText("UJI KODE TERSIMPAN • 00FFA25D");
        knownCode.setAllCaps(false);
        knownCode.setOnClickListener(v -> sendDiscoveredNecCode());
        page.addView(knownCode, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(50)));

        addSection(page, "DAYA & MODE");
        addTestButton(page, "POWER ON", 0x10);
        addTestButton(page, "POWER OFF", 0x11);
        addTestButton(page, "DMX", 0x12);
        addTestButton(page, "START", 0x13);
        addTestButton(page, "STOP", 0x14);

        addSection(page, "WARNA");
        addTestButton(page, "MERAH", 0x20);
        addTestButton(page, "HIJAU", 0x21);
        addTestButton(page, "BIRU", 0x22);
        addTestButton(page, "PUTIH", 0x23);

        addSection(page, "EFEK & KECEPATAN");
        addTestButton(page, "EFEK 1", 0x30);
        addTestButton(page, "EFEK 2", 0x31);
        addTestButton(page, "EFEK 3", 0x32);
        addTestButton(page, "SPEED -", 0x33);
        addTestButton(page, "SPEED +", 0x34);

        TextView warning = new TextView(this);
        warning.setText("Catatan: command tombol masih kode percobaan. NEC standar memakai address + inversi; Extended NEC memakai address 16-bit. Sent berarti Android mengirim pola, bukan bukti lampu menerimanya.");
        warning.setTextColor(0xFFFFD180);
        warning.setTextSize(12);
        warning.setPadding(0, dp(18), 0, dp(12));
        page.addView(warning);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);
        setContentView(scroll);
    }

    private void addSection(LinearLayout parent, String label) {
        TextView heading = new TextView(this);
        heading.setText(label);
        heading.setTextColor(0xFF9FE7D5);
        heading.setTextSize(14);
        heading.setTypeface(null, 1);
        heading.setPadding(0, dp(14), 0, dp(6));
        parent.addView(heading);
    }

    private void addTestButton(LinearLayout parent, String label, int command) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setOnClickListener(v -> sendNec(command));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(50));
        lp.bottomMargin = dp(5);
        parent.addView(button, lp);
    }

    private void sendNec(int command) {
        if (ir == null || !ir.hasIrEmitter()) {
            status.setText("Gagal: layanan/pemancar IR tidak tersedia pada ROM ini.");
            return;
        }
        try {
            String raw = addressInput.getText().toString().trim().replace("0x", "").replace("0X", "");
            int address = Integer.parseInt(raw, 16);
            boolean extended = formatGroup.getCheckedRadioButtonId() == 2;
            if ((!extended && (address < 0 || address > 0xFF)) ||
                    (extended && (address < 0 || address > 0xFFFF))) {
                status.setText(extended ? "Address Extended NEC harus 0000–FFFF." : "Address NEC harus 00–FF.");
                return;
            }
            int[] pattern = buildNecPattern(address, command, extended);
            ir.transmit(FREQUENCY, pattern);
            status.setText((extended ? "Extended NEC" : "NEC") + " • address 0x"
                    + Integer.toHexString(address).toUpperCase() + " • command 0x"
                    + Integer.toHexString(command).toUpperCase() + " dikirim pada 38 kHz.");
        } catch (NumberFormatException e) {
            status.setText("Address tidak valid. Masukkan angka hexadecimal, contoh 00 atau 00FF.");
        } catch (Exception e) {
            status.setText("Pengiriman gagal: " + e.getClass().getSimpleName() + " — " + e.getMessage());
        }
    }

    // Preset hasil scan IrCode Finder: full hexcode 00FFA25D.
    // Urutan byte yang dikirim: address 00, inverse FF, command A2, inverse 5D.
    private void sendDiscoveredNecCode() {
        if (ir == null || !ir.hasIrEmitter()) {
            status.setText("Gagal: layanan/pemancar IR tidak tersedia.");
            return;
        }
        try {
            int[] pattern = buildNecPatternFromHex(DISCOVERED_FULL_HEX);
            ir.transmit(FREQUENCY, pattern);
            status.setText("Preset " + DISCOVERED_FULL_HEX + " dikirim • NEC kandidat • 38 kHz. Pastikan lampu benar-benar merespons.");
        } catch (Exception e) {
            status.setText("Pengiriman kode hasil scan gagal: " + e.getMessage());
        }
    }

    private int[] buildNecPatternFromHex(String hex) {
        String value = hex.replace(" ", "").replace("0x", "").replace("0X", "");
        if (value.length() != 8) throw new IllegalArgumentException("Full hexcode harus 8 digit.");
        int[] bytes = new int[4];
        for (int n = 0; n < 4; n++) {
            bytes[n] = Integer.parseInt(value.substring(n * 2, n * 2 + 2), 16);
        }
        return buildNecPatternFromBytes(bytes);
    }

    private int[] buildNecPatternFromBytes(int[] bytes) {
        int[] pattern = new int[2 + 32 * 2 + 1];
        int i = 0;
        pattern[i++] = 9000;
        pattern[i++] = 4500;
        for (int value : bytes) {
            for (int bit = 0; bit < 8; bit++) {
                pattern[i++] = 560;
                pattern[i++] = ((value >> bit) & 1) == 1 ? 1690 : 560;
            }
        }
        pattern[i] = 560;
        return pattern;
    }

    private int[] buildNecPattern(int address, int command, boolean extended) {
        int[] bytes;
        if (extended) {
            bytes = new int[] { address & 0xFF, (address >> 8) & 0xFF,
                    command & 0xFF, (~command) & 0xFF };
        } else {
            bytes = new int[] { address & 0xFF, (~address) & 0xFF,
                    command & 0xFF, (~command) & 0xFF };
        }
        int[] pattern = new int[2 + 32 * 2 + 1];
        int i = 0;
        pattern[i++] = 9000;
        pattern[i++] = 4500;
        for (int value : bytes) {
            for (int bit = 0; bit < 8; bit++) {
                pattern[i++] = 560;
                pattern[i++] = ((value >> bit) & 1) == 1 ? 1690 : 560;
            }
        }
        pattern[i] = 560;
        return pattern;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
