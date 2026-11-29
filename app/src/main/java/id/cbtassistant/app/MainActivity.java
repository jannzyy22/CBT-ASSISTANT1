
package id.cbtassistant.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.*;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {

    private EditText questionInput;
    private EditText serverInput;
    private Spinner subjectSpinner;
    private TextView resultView;
    private TextView statusView;
    private Button sendButton;

    private static final int SCANNER_REQUEST = 72;

    private static final String DEFAULT_SERVER =
            "https://YOUR-SERVER-DOMAIN/ask";

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        buildScreen();

        if (state == null &&
                getIntent().getBooleanExtra("open_scanner", false)) {
            questionInput.post(this::openPracticeScanner);
        }
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(24));
        root.setBackgroundColor(Color.rgb(245, 247, 251));

        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("🤖 CBT ASSISTANT");
        title.setTextSize(25);
        title.setTextColor(Color.rgb(24, 39, 68));
        title.setTypeface(null, 1);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText(
                "AI Online • Pendamping latihan dan simulasi belajar"
        );
        subtitle.setTextSize(14);
        subtitle.setTextColor(Color.DKGRAY);
        subtitle.setPadding(0, dp(6), 0, dp(18));
        root.addView(subtitle);

        addLabel(root, "Mata pelajaran");

        subjectSpinner = new Spinner(this);

        String[] subjects = {
                "Pilih mata pelajaran",
                "PAI",
                "Bahasa Indonesia",
                "Bahasa Inggris",
                "PJOK",
                "Matematika",
                "Bahasa Cirebon",
                "IPA",
                "IPS",
                "PPKn",
                "Prakarya",
                "Informatika"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                subjects
        );

        subjectSpinner.setAdapter(adapter);
        root.addView(subjectSpinner, matchWrap());

        addLabel(root, "Soal latihan");

        questionInput = new EditText(this);
        questionInput.setGravity(Gravity.TOP);
        questionInput.setMinLines(5);
        questionInput.setTextSize(16);
        questionInput.setHint(
                "Ketik atau tempel soal latihan di sini..."
        );
        questionInput.setPadding(dp(12), dp(12), dp(12), dp(12));
        questionInput.setBackgroundColor(Color.WHITE);
        root.addView(questionInput, matchWrap());

        Button scannerButton = new Button(this);
        scannerButton.setText("📷 Pindai lembar latihan");
        root.addView(scannerButton, matchWrap());
        scannerButton.setOnClickListener(
                v -> openPracticeScanner()
        );

        sendButton = new Button(this);
        sendButton.setText("Kirim ke AI");
        root.addView(sendButton, matchWrap());

        statusView = new TextView(this);
        statusView.setText("Status: siap");
        statusView.setTextColor(Color.rgb(65, 80, 105));
        statusView.setPadding(0, dp(8), 0, dp(8));
        root.addView(statusView);

        addLabel(root, "Jawaban dan pembahasan AI");

        resultView = new TextView(this);
        resultView.setText("Jawaban AI akan muncul di sini.");
        resultView.setTextSize(15);
        resultView.setTextColor(Color.rgb(30, 40, 55));
        resultView.setPadding(dp(14), dp(14), dp(14), dp(14));
        resultView.setBackgroundColor(Color.WHITE);
        root.addView(resultView, matchWrap());

        Button historyButton = new Button(this);
        historyButton.setText("Lihat riwayat jawaban");
        root.addView(historyButton, matchWrap());
        historyButton.setOnClickListener(v -> showHistory());

        Button floatingButton = new Button(this);
        floatingButton.setText("Aktifkan tombol robot mengambang");
        root.addView(floatingButton, matchWrap());
        floatingButton.setOnClickListener(v -> enableFloating());

        addLabel(root, "Alamat server AI");

        serverInput = new EditText(this);
        serverInput.setSingleLine(true);
        serverInput.setText(
                getPreferences(0).getString(
                        "server_url",
                        DEFAULT_SERVER
                )
        );
        serverInput.setHint("https://alamat-server/ask");
        root.addView(serverInput, matchWrap());

        Button saveServer = new Button(this);
        saveServer.setText("Simpan alamat server");
        root.addView(saveServer, matchWrap());

        saveServer.setOnClickListener(v -> {
            String endpoint = serverInput.getText()
                    .toString()
                    .trim();

            if (!endpoint.startsWith("https://")) {
                Toast.makeText(
                        this,
                        "Gunakan alamat server HTTPS yang valid.",
                        Toast.LENGTH_LONG
                ).show();
                return;
            }

            getPreferences(0)
                    .edit()
                    .putString("server_url", endpoint)
                    .apply();

            Toast.makeText(
                    this,
                    "Alamat server disimpan.",
                    Toast.LENGTH_SHORT
            ).show();
        });

        TextView note = new TextView(this);
        note.setText(
                "\nCatatan: AI membutuhkan server backend online " +
                "yang sudah dikonfigurasi. Jangan masukkan API key " +
                "ke aplikasi. Gunakan hanya untuk latihan dan simulasi."
        );
        note.setTextSize(12);
        note.setTextColor(Color.GRAY);
        root.addView(note);

        sendButton.setOnClickListener(v -> sendQuestion());

        setContentView(scroll);
    }

    private void openPracticeScanner() {
        Intent intent = new Intent(
                this,
                PracticeScannerActivity.class
        );

        startActivityForResult(intent, SCANNER_REQUEST);
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == SCANNER_REQUEST
                && resultCode == RESULT_OK
                && data != null) {

            String scannedText =
                    data.getStringExtra("practice_ocr_text");

            if (scannedText != null
                    && !scannedText.trim().isEmpty()) {

                questionInput.setText(scannedText);

                statusView.setText(
                        "Status: teks latihan berhasil dipindai"
                );

                Toast.makeText(
                        this,
                        "Teks berhasil dimasukkan.",
                        Toast.LENGTH_SHORT
                ).show();

            } else {
                Toast.makeText(
                        this,
                        "Tidak ada teks yang terbaca.",
                        Toast.LENGTH_SHORT
                ).show();
            }
        }
    }

    private void sendQuestion() {
        String question = questionInput.getText()
                .toString()
                .trim();

        int pos = subjectSpinner.getSelectedItemPosition();

        if (pos == 0) {
            Toast.makeText(
                    this,
                    "Pilih mata pelajaran terlebih dahulu.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        if (question.length() < 3) {
            Toast.makeText(
                    this,
                    "Masukkan soal latihan terlebih dahulu.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        String endpoint = getPreferences(0)
                .getString("server_url", DEFAULT_SERVER);

        if (endpoint.contains("YOUR-SERVER-DOMAIN")) {
            statusView.setText(
                    "Status: server belum dikonfigurasi"
            );

            resultView.setText(
                    "Alamat server AI belum diisi. " +
                    "Konfigurasikan server backend terlebih dahulu."
            );
            return;
        }

        sendButton.setEnabled(false);
        statusView.setText("Status: mengirim dan memproses...");
        resultView.setText(
                "Mohon tunggu, AI sedang menyusun pembahasan."
        );

        String subject = subjectSpinner.getSelectedItem().toString();

        new Thread(() -> {
            HttpURLConnection conn = null;

            try {
                URL url = new URL(endpoint);
                conn = (HttpURLConnection) url.openConnection();

                conn.setRequestMethod("POST");
                conn.setConnectTimeout(20000);
                conn.setReadTimeout(60000);
                conn.setDoOutput(true);

                conn.setRequestProperty(
                        "Content-Type",
                        "application/json; charset=utf-8"
                );

                JSONObject payload = new JSONObject();
                payload.put("subject", subject);
                payload.put("question", question);

                try (OutputStream out = conn.getOutputStream()) {
                    out.write(
                            payload.toString().getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );
                }

                int code = conn.getResponseCode();

                InputStream stream =
                        (code >= 200 && code < 300)
                                ? conn.getInputStream()
                                : conn.getErrorStream();

                String body = readAll(stream);
                JSONObject response = new JSONObject(body);

                if (code < 200 || code >= 300) {
                    throw new Exception(
                            response.optString(
                                    "error",
                                    "Server error " + code
                            )
                    );
                }

                String answer = response.optString(
                        "answer",
                        "Server tidak mengirimkan teks pembahasan."
                );

                runOnUiThread(() -> {
                    resultView.setText(answer);
                    statusView.setText("Status: selesai");
                    sendButton.setEnabled(true);
                    saveHistory(subject, question, answer);
                });

            } catch (Exception e) {
                String msg = e.getMessage() == null
                        ? "Periksa koneksi internet dan alamat server."
                        : e.getMessage();

                runOnUiThread(() -> {
                    statusView.setText("Status: gagal");
                    resultView.setText(
                            "Belum berhasil menerima jawaban.\n\n" + msg
                    );
                    sendButton.setEnabled(true);
                });

            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        }).start();
    }

    private String readAll(InputStream in) throws Exception {
        if (in == null) {
            return "{}";
        }

        try (InputStream input = in;
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            byte[] buffer = new byte[4096];
            int n;

            while ((n = input.read(buffer)) != -1) {
                out.write(buffer, 0, n);
            }

            return out.toString("UTF-8");
        }
    }

    private void saveHistory(
            String subject,
            String question,
            String answer
    ) {
        try {
            String raw = getPreferences(0)
                    .getString("history", "[]");

            JSONArray arr = new JSONArray(raw);

            JSONObject item = new JSONObject();
            item.put("subject", subject);
            item.put("question", question);
            item.put("answer", answer);

            arr.put(item);

            while (arr.length() > 30) {
                arr.remove(0);
            }

            getPreferences(0)
                    .edit()
                    .putString("history", arr.toString())
                    .apply();

        } catch (Exception ignored) {
        }
    }

    private void showHistory() {
        try {
            JSONArray arr = new JSONArray(
                    getPreferences(0).getString("history", "[]")
            );

            if (arr.length() == 0) {
                new AlertDialog.Builder(this)
                        .setTitle("Riwayat")
                        .setMessage("Belum ada jawaban tersimpan.")
                        .setPositiveButton("Tutup", null)
                        .show();
                return;
            }

            StringBuilder b = new StringBuilder();

            for (int i = arr.length() - 1; i >= 0; i--) {
                JSONObject o = arr.getJSONObject(i);

                b.append("• ")
                        .append(o.optString("subject"))
                        .append("\n")
                        .append(o.optString("question"))
                        .append("\n")
                        .append(o.optString("answer"))
                        .append("\n\n────────────\n\n");
            }

            new AlertDialog.Builder(this)
                    .setTitle("Riwayat jawaban")
                    .setMessage(b.toString())
                    .setPositiveButton("Tutup", null)
                    .show();

        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "Riwayat belum dapat dibuka.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void enableFloating() {
        if (!Settings.canDrawOverlays(this)) {
            Intent i = new Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())
            );

            startActivity(i);

        } else {
            startService(
                    new Intent(this, FloatingService.class)
            );

            Toast.makeText(
                    this,
                    "Tombol robot diaktifkan.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void addLabel(LinearLayout root, String text) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextSize(15);
        label.setTypeface(null, 1);
        label.setTextColor(Color.rgb(35, 48, 70));
        label.setPadding(0, dp(14), 0, dp(6));
        root.addView(label);
    }

    private int dp(int v) {
        return (int) (
                v * getResources().getDisplayMetrics().density
        );
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
    }
                                          }
                
