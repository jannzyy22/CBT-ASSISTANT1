package id.cbtassistant.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends Activity {

    private static final int SCANNER_REQUEST = 72;

    // Ganti dengan alamat server AI milikmu setelah backend tersedia.
    private static final String AI_SERVER =
            "https://YOUR-SERVER-DOMAIN/ask";

    private EditText questionInput;
    private TextView resultText;
    private Spinner subjectSpinner;
    private LinearLayout root;

    private SharedPreferences preferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        preferences = getSharedPreferences("practice_data", MODE_PRIVATE);

        buildScreen();

        if (savedInstanceState == null &&
                getIntent().getBooleanExtra("open_scanner", false)) {
            questionInput.post(this::openPracticeScanner);
        }
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);
        root.setBackgroundColor(Color.rgb(245, 247, 250));

        scroll.addView(root);
        setContentView(scroll);

        TextView title = new TextView(this);
        title.setText("🤖 CBT ASSISTANT");
        title.setTextSize(25);
        title.setTextColor(Color.rgb(20, 110, 70));
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 15, 0, 20);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Ruang belajar dan latihan soal");
        subtitle.setTextSize(15);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setTextColor(Color.DKGRAY);
        root.addView(subtitle);

        addSpace();

        TextView subjectLabel = makeLabel("Mata Pelajaran");
        root.addView(subjectLabel);

        subjectSpinner = new Spinner(this);

        String[] subjects = {
                "Matematika",
                "Bahasa Indonesia",
                "Bahasa Inggris",
                "IPA",
                "IPS",
                "PAI",
                "PPKn",
                "PJOK",
                "Informatika",
                "Prakarya",
                "Bahasa Cirebon"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                subjects
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        subjectSpinner.setAdapter(adapter);
        root.addView(subjectSpinner);

        addSpace();

        root.addView(makeLabel("Masukkan soal latihan"));

        questionInput = new EditText(this);
        questionInput.setHint("Ketik soal di sini...");
        questionInput.setTextSize(16);
        questionInput.setGravity(Gravity.TOP);
        questionInput.setMinLines(4);
        questionInput.setPadding(15, 15, 15, 15);
        root.addView(questionInput, matchWrap());

        addSpace();

        Button scannerButton = makeButton("📷 Scan soal latihan");
        scannerButton.setOnClickListener(v -> openPracticeScanner());
        root.addView(scannerButton);

        Button askButton = makeButton("Tanyakan kepada AI");
        askButton.setOnClickListener(v -> askAI());
        root.addView(askButton);

        Button historyButton = makeButton("Riwayat pembahasan");
        historyButton.setOnClickListener(v -> showHistory());
        root.addView(historyButton);

        Button floatingButton = makeButton("Aktifkan robot mengambang");
        floatingButton.setOnClickListener(v -> enableFloating());
        root.addView(floatingButton);

        addSpace();

        root.addView(makeLabel("Hasil dan pembahasan"));

        resultText = new TextView(this);
        resultText.setText("Hasil jawaban AI akan muncul di sini.");
        resultText.setTextSize(16);
        resultText.setTextColor(Color.BLACK);
        resultText.setPadding(16, 16, 16, 16);
        resultText.setBackgroundColor(Color.WHITE);
        root.addView(resultText, matchWrap());
    }

    private void openPracticeScanner() {
        Intent intent = new Intent(
                MainActivity.this,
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

        if (requestCode == SCANNER_REQUEST &&
                resultCode == RESULT_OK &&
                data != null) {

            String scannedText =
                    data.getStringExtra("practice_ocr_text");

            if (scannedText != null && !scannedText.trim().isEmpty()) {
                questionInput.setText(scannedText);
                questionInput.setSelection(
                        questionInput.getText().length()
                );
            } else {
                Toast.makeText(
                        this,
                        "Tidak ada teks yang terbaca.",
                        Toast.LENGTH_SHORT
                ).show();
            }
        }
    }

    private void askAI() {
        String question = questionInput.getText().toString().trim();

        if (question.isEmpty()) {
            questionInput.setError("Masukkan soal latihan terlebih dahulu");
            return;
        }

        String subject = subjectSpinner.getSelectedItem().toString();

        if (AI_SERVER.contains("YOUR-SERVER-DOMAIN")) {
            resultText.setText(
                    "Server AI belum dikonfigurasi.\n\n" +
                    "Hubungkan aplikasi ke backend AI terlebih dahulu."
            );
            return;
        }

        resultText.setText("Sedang memproses soal latihan...");

        new Thread(() -> {
            HttpURLConnection connection = null;

            try {
                URL url = new URL(AI_SERVER);
                connection = (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("POST");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(20000);
                connection.setDoOutput(true);
                connection.setRequestProperty(
                        "Content-Type",
                        "application/json; charset=UTF-8"
                );

                JSONObject request = new JSONObject();
                request.put("subject", subject);
                request.put("question", question);

                byte[] body = request.toString().getBytes("UTF-8");

                try (OutputStream output = connection.getOutputStream()) {
                    output.write(body);
                }

                int status = connection.getResponseCode();

                InputStream stream = status >= 200 && status < 300
                        ? connection.getInputStream()
                        : connection.getErrorStream();

                StringBuilder response = new StringBuilder();

                if (stream != null) {
                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(stream, "UTF-8"))) {

                        String line;

                        while ((line = reader.readLine()) != null) {
                            response.append(line);
                        }
                    }
                }

                if (status < 200 || status >= 300) {
                    throw new Exception("Server error: " + status);
                }

                JSONObject json = new JSONObject(response.toString());

                String answer = json.optString(
                        "answer",
                        "Server tidak mengirimkan pembahasan."
                );

                runOnUiThread(() -> {
                    resultText.setText(answer);
                    saveHistory(subject, question, answer);
                });

            } catch (Exception e) {
                runOnUiThread(() ->
                        resultText.setText(
                                "Gagal menghubungi AI.\n\n" +
                                e.getMessage()
                        )
                );

            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        }).start();
    }

    private void saveHistory(
            String subject,
            String question,
            String answer
    ) {
        try {
            String oldHistory = preferences.getString("history", "");

            String entry =
                    "Mata pelajaran: " + subject +
                    "\nSoal: " + question +
                    "\nPembahasan: " + answer +
                    "\n--------------------\n";

            String updated = entry + oldHistory;

            if (updated.length() > 20000) {
                updated = updated.substring(0, 20000);
            }

            preferences.edit()
                    .putString("history", updated)
                    .apply();

        } catch (Exception ignored) {
        }
    }

    private void showHistory() {
        String history = preferences.getString(
                "history",
                "Belum ada riwayat."
        );

        new AlertDialog.Builder(this)
                .setTitle("Riwayat pembahasan")
                .setMessage(history)
                .setPositiveButton("Tutup", null)
                .setNeutralButton("Hapus riwayat", (dialog, which) -> {
                    preferences.edit()
                            .remove("history")
                            .apply();

                    Toast.makeText(
                            this,
                            "Riwayat dihapus",
                            Toast.LENGTH_SHORT
                    ).show();
                })
                .show();
    }

    private void enableFloating() {
        if (android.os.Build.VERSION.SDK_INT >= 23 &&
                !Settings.canDrawOverlays(this)) {

            Intent intent = new Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION
            );

            startActivity(intent);

            Toast.makeText(
                    this,
                    "Izinkan tampil di atas aplikasi lain.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        Intent service = new Intent(
                MainActivity.this,
                FloatingService.class
        );

        if (android.os.Build.VERSION.SDK_INT >= 26) {
            startForegroundService(service);
        } else {
            startService(service);
        }

        Toast.makeText(
                this,
                "Robot diaktifkan",
                Toast.LENGTH_SHORT
        ).show();
    }

    private TextView makeLabel(String text) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextSize(16);
        label.setTextColor(Color.BLACK);
        label.setPadding(0, 8, 0, 8);
        return label;
    }

    private Button makeButton(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        return button;
    }

    private void addSpace() {
        Space space = new Space(this);
        root.addView(space, new LinearLayout.LayoutParams(
                1,
                18
        ));
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
    }
            }
