
package id.cbtassistant.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {

    private static final int REQUEST_SCANNER = 1001;
    private static final int REQUEST_OVERLAY = 1002;

    private static final String PREFS = "cbt_assistant_prefs";
    private static final String KEY_SERVER = "server_url";
    private static final String KEY_HISTORY = "practice_history";

    private static final String DEFAULT_SERVER =
            "https://YOUR-SERVER-DOMAIN/ask";

    private Spinner subjectSpinner;
    private EditText questionInput;
    private TextView answerView;
    private TextView statusView;
    private Button askButton;

    private SharedPreferences preferences;

    private int dp(float value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        preferences = getSharedPreferences(PREFS, MODE_PRIVATE);

        getWindow().setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        );

        buildInterface();

        if (getIntent().getBooleanExtra("open_scanner", false)) {
            getIntent().removeExtra("open_scanner");
            questionInput.postDelayed(new Runnable() {
                @Override
                public void run() {
                    openScanner();
                }
            }, 300);
        }
    }

    private void buildInterface() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(18), dp(18), dp(24));
        root.setBackgroundColor(Color.rgb(245, 247, 250));

        scrollView.addView(root);

        TextView title = new TextView(this);
        title.setText("🤖 CBT ASSISTANT");
        title.setTextSize(25);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(Color.rgb(25, 45, 75));
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Asisten belajar dan latihan soal");
        subtitle.setTextSize(14);
        subtitle.setTextColor(Color.DKGRAY);
        addSpace(root, 4);
        root.addView(subtitle);

        addSpace(root, 18);

        addSectionTitle(root, "RUANG LATIHAN");

        TextView subjectLabel = createLabel("Mata pelajaran");
        root.addView(subjectLabel);

        subjectSpinner = new Spinner(this);

        String[] subjects = {
                "PAI",
                "Bahasa Indonesia",
                "Bahasa Inggris",
                "Matematika",
                "IPA",
                "IPS",
                "PPKn",
                "PJOK",
                "Prakarya",
                "Informatika",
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
        root.addView(subjectSpinner, matchWrap());

        addSpace(root, 12);

        TextView questionLabel = createLabel("Masukkan soal latihan");
        root.addView(questionLabel);

        questionInput = new EditText(this);
        questionInput.setHint("Ketik soal latihan di sini...");
        questionInput.setTextSize(15);
        questionInput.setGravity(Gravity.TOP);
        questionInput.setMinLines(5);
        questionInput.setPadding(dp(12), dp(12), dp(12), dp(12));
        questionInput.setBackgroundColor(Color.WHITE);

        root.addView(questionInput, matchWrap());

        addSpace(root, 10);

        Button scannerButton = createButton(
                "📷  Scan lembar latihan",
                Color.rgb(33, 115, 190)
        );

        scannerButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                openScanner();
            }
        });

        root.addView(scannerButton, matchWrap());

        addSpace(root, 10);

        askButton = createButton(
                "Kirim soal ke AI",
                Color.rgb(35, 145, 90)
        );

        askButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                askAI();
            }
        });

        root.addView(askButton, matchWrap());

        addSpace(root, 10);

        statusView = createLabel("Status: Siap untuk latihan");
        statusView.setTextColor(Color.rgb(65, 90, 110));
        root.addView(statusView);

        addSpace(root, 18);

        addSectionTitle(root, "HASIL DAN PEMBAHASAN");

        answerView = new TextView(this);
        answerView.setText(
                "Jawaban dan pembahasan AI akan muncul di sini."
        );
        answerView.setTextSize(15);
        answerView.setTextColor(Color.rgb(35, 45, 55));
        answerView.setPadding(dp(14), dp(14), dp(14), dp(14));
        answerView.setBackgroundColor(Color.WHITE);
        answerView.setMinHeight(dp(120));

        root.addView(answerView, matchWrap());

        addSpace(root, 18);

        addSectionTitle(root, "MENU");

        Button historyButton = createButton(
                "Riwayat latihan",
                Color.rgb(75, 90, 110)
        );

        historyButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showHistory();
            }
        });

        root.addView(historyButton, matchWrap());

        addSpace(root, 8);

        Button serverButton = createButton(
                "Pengaturan server AI",
                Color.rgb(75, 90, 110)
        );

        serverButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showServerSettings();
            }
        });

        root.addView(serverButton, matchWrap());

        addSpace(root, 8);

        Button floatingButton = createButton(
                "🤖 Aktifkan robot mengambang",
                Color.rgb(35, 115, 160)
        );

        floatingButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                enableFloatingRobot();
            }
        });

        root.addView(floatingButton, matchWrap());

        addSpace(root, 16);

        TextView footer = new TextView(this);
        footer.setText(
                "CBT ASSISTANT • Aplikasi pendamping belajar"
        );
        footer.setTextSize(12);
        footer.setTextColor(Color.GRAY);
        footer.setGravity(Gravity.CENTER);
        root.addView(footer);

        setContentView(scrollView);
    }

    private TextView createLabel(String text) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextSize(14);
        label.setTypeface(null, Typeface.BOLD);
        label.setTextColor(Color.rgb(45, 55, 70));
        return label;
    }

    private void addSectionTitle(
            LinearLayout parent,
            String text
    ) {
        TextView title = new TextView(this);
        title.setText(text);
        title.setTextSize(17);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(Color.rgb(25, 55, 85));
        parent.addView(title);
        addSpace(parent, 10);
    }

    private Button createButton(
            String text,
            int color
    ) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(Color.WHITE);
        button.setTextSize(14);
        button.setAllCaps(false);
        button.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(color)
        );
        return button;
    }

    private void addSpace(
            LinearLayout parent,
            int height
    ) {
        View space = new View(this);
        parent.addView(
                space,
                new LinearLayout.LayoutParams(
                        1,
                        dp(height)
                )
        );
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
    }

    private void openScanner() {
        Intent intent = new Intent(
                MainActivity.this,
                PracticeScannerActivity.class
        );

        try {
            startActivityForResult(intent, REQUEST_SCANNER);
        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "Scanner tidak dapat dibuka: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_SCANNER
                && resultCode == RESULT_OK
                && data != null) {

            String scannedText = data.getStringExtra(
                    "practice_ocr_text"
            );

            if (scannedText != null && !scannedText.trim().isEmpty()) {
                questionInput.setText(scannedText);
                questionInput.setSelection(
                        questionInput.getText().length()
                );

                statusView.setText(
                        "Status: Hasil scan berhasil dimasukkan"
                );
            } else {
                Toast.makeText(
                        this,
                        "Tidak ada teks yang berhasil dibaca.",
                        Toast.LENGTH_SHORT
                ).show();
            }
        }

        if (requestCode == REQUEST_OVERLAY) {
            if (Settings.canDrawOverlays(this)) {
                startFloatingService();
            } else {
                Toast.makeText(
                        this,
                        "Izin tampil di atas aplikasi belum diberikan.",
                        Toast.LENGTH_LONG
                ).show();
            }
        }
    }

    private void enableFloatingRobot() {
        if (!Settings.canDrawOverlays(this)) {
            Intent intent = new Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())
            );

            startActivityForResult(intent, REQUEST_OVERLAY);
        } else {
            startFloatingService();
        }
    }

    private void startFloatingService() {
        try {
            Intent serviceIntent = new Intent(
                    MainActivity.this,
                    FloatingService.class
            );

            startService(serviceIntent);

            Toast.makeText(
                    this,
                    "Permintaan mengaktifkan robot dikirim.",
                    Toast.LENGTH_SHORT
            ).show();

        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "Gagal mengaktifkan robot: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private void askAI() {
        final String question = questionInput.getText()
                .toString()
                .trim();

        final String subject = subjectSpinner
                .getSelectedItem()
                .toString();

        if (question.isEmpty()) {
            questionInput.setError("Masukkan soal latihan terlebih dahulu");
            questionInput.requestFocus();
            return;
        }

        final String serverUrl = preferences.getString(
                KEY_SERVER,
                DEFAULT_SERVER
        ).trim();

        if (serverUrl.isEmpty()
                || serverUrl.contains("YOUR-SERVER-DOMAIN")) {
            statusView.setText(
                    "Status: URL server AI belum diatur"
            );

            new AlertDialog.Builder(this)
                    .setTitle("Server AI belum tersedia")
                    .setMessage(
                            "Masukkan alamat server AI HTTPS yang sudah aktif " +
                            "melalui menu Pengaturan server AI."
                    )
                    .setPositiveButton("OK", null)
                    .show();

            return;
        }

        if (!serverUrl.startsWith("https://")) {
            statusView.setText(
                    "Status: Server harus menggunakan HTTPS"
            );
            return;
        }

        askButton.setEnabled(false);
        askButton.setText("Memproses...");
        statusView.setText("Status: Mengirim soal ke AI...");
        answerView.setText("Sedang memproses soal latihan...");

        Thread thread = new Thread(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection connection = null;

                try {
                    JSONObject requestData = new JSONObject();
                    requestData.put("subject", subject);
                    requestData.put("question", question);

                    URL url = new URL(serverUrl);

                    connection = (HttpURLConnection) url.openConnection();
                    connection.setRequestMethod("POST");
                    connection.setConnectTimeout(15000);
                    connection.setReadTimeout(25000);
                    connection.setDoOutput(true);
                    connection.setRequestProperty(
                            "Content-Type",
                            "application/json; charset=UTF-8"
                    );
                    connection.setRequestProperty(
                            "Accept",
                            "application/json"
                    );

                    byte[] body = requestData.toString().getBytes(
                            StandardCharsets.UTF_8
                    );

                    connection.setFixedLengthStreamingMode(body.length);

                    try (OutputStream output = connection.getOutputStream()) {
                        output.write(body);
                        output.flush();
                    }

                    int responseCode = connection.getResponseCode();

                    InputStream input;

                    if (responseCode >= 200 && responseCode < 300) {
                        input = connection.getInputStream();
                    } else {
                        input = connection.getErrorStream();
                    }

                    String responseText = readResponse(input);

                    if (responseCode < 200 || responseCode >= 300) {
                        throw new Exception(
                                "Server mengembalikan HTTP " + responseCode +
                                ". " + responseText
                        );
                    }

                    JSONObject responseJson = new JSONObject(responseText);

                    String answer = responseJson.optString(
                            "answer",
                            ""
                    );

                    String explanation = responseJson.optString(
                            "explanation",
                            ""
                    );

                    if (answer.trim().isEmpty()
                            && explanation.trim().isEmpty()) {
                        throw new Exception(
                                "Respons server tidak memiliki answer atau explanation."
                        );
                    }

                    final String result = buildResult(
                            answer,
                            explanation
                    );

                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            answerView.setText(result);
                            statusView.setText(
                                    "Status: Jawaban berhasil diterima"
                            );

                            saveHistory(
                                    subject,
                                    question,
                                    result
                            );

                            askButton.setEnabled(true);
                            askButton.setText("Kirim soal ke AI");
                        }
                    });

                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            answerView.setText(
                                    "Gagal mendapatkan jawaban.\n\n" +
                                    e.getMessage()
                            );

                            statusView.setText(
                                    "Status: Terjadi kesalahan koneksi"
                            );

                            askButton.setEnabled(true);
                            askButton.setText("Kirim soal ke AI");
                        }
                    });

                } finally {
                    if (connection != null) {
                        connection.disconnect();
                    }
                }
            }
        });

        thread.start();
    }

    private String buildResult(
            String answer,
            String explanation
    ) {
        StringBuilder result = new StringBuilder();

        if (!answer.trim().isEmpty()) {
            result.append("JAWABAN\n");
            result.append(answer.trim());
        }

        if (!explanation.trim().isEmpty()) {
            if (result.length() > 0) {
                result.append("\n\n");
            }

            result.append("PEMBAHASAN\n");
            result.append(explanation.trim());
        }

        return result.toString();
    }

    private String readResponse(InputStream input)
            throws Exception {

        if (input == null) {
            return "";
        }

        StringBuilder result = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        input,
                        StandardCharsets.UTF_8
                )
        )) {
            String line;

            while ((line = reader.readLine()) != null) {
                result.append(line);
            }
        }

        return result.toString();
    }

    
        try {
            String oldHistory = preferences.getString(
                    KEY_HISTORY,
                    "[]"
            );

            JSONArray history = new JSONArray(oldHistory);

            JSONObject item = new JSONObject();
            item.put("subject", subject);
            item.put("question", question);
            item.put("answer", answer);
            item.put("time", System.currentTimeMillis());

            JSONArray updated = new JSONArray();
            updated.put(item);

            int start = Math.max(0, history.length() - 29);

            for (int i = start; i < history.length(); i++) {
                updated.put(history.getJSONObject(i));
            }

            preferences.edit()
                    .putString(KEY_HISTORY, updated.toString())
                    .apply();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void showHistory() {
        try {
            JSONArray history = new JSONArray(
                    preferences.getString(KEY_HISTORY, "[]")
            );

            if (history.length() == 0) {
                new AlertDialog.Builder(this)
                        .setTitle("Riwayat latihan")
                        .setMessage("Belum ada riwayat latihan.")
                        .setPositiveButton("Tutup", null)
                        .show();
                return;
            }

            StringBuilder text = new StringBuilder();

            for (int i = history.length() - 1; i >= 0; i--) {
                JSONObject item = history.getJSONObject(i);

                text.append("Mata pelajaran: ")
                        .append(item.optString("subject"))
                        .append("\nSoal: ")
                        .append(item.optString("question"))
                        .append("\nHasil: ")
                        .append(item.optString("answer"))
                        .append("\n\n----------------------\n\n");
            }

            ScrollView scroll = new ScrollView(this);
            TextView content = new TextView(this);
            content.setText(text.toString());
            content.setTextSize(14);
            content.setPadding(dp(14), dp(14), dp(14), dp(14));
            scroll.addView(content);

            new AlertDialog.Builder(this)
                    .setTitle("Riwayat latihan")
                    .setView(scroll)
                    .setPositiveButton("Tutup", null)
                    .setNegativeButton("Hapus riwayat", (dialog, which) -> {
                        preferences.edit()
                                .remove(KEY_HISTORY)
                                .apply();

                        Toast.makeText(
                                this,
                                "Riwayat latihan dihapus.",
                                Toast.LENGTH_SHORT
                        ).show();
                    })
                    .show();

        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "Gagal membaca riwayat.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void showServerSettings() {
        final EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(
                preferences.getString(KEY_SERVER, DEFAULT_SERVER)
        );
        input.setHint("https://alamat-server/ask");

        new AlertDialog.Builder(this)
                .setTitle("Pengaturan server AI")
                .setMessage("Masukkan URL endpoint server AI HTTPS.")
                .setView(input)
                .setPositiveButton("Simpan", (dialog, which) -> {
                    String value = input.getText().toString().trim();

                    if (!value.startsWith("https://")) {
                        Toast.makeText(
                                this,
                                "Gunakan alamat HTTPS yang valid.",
                                Toast.LENGTH_LONG
                        ).show();
                        return;
                    }

                    preferences.edit()
                            .putString(KEY_SERVER, value)
                            .apply();

                    Toast.makeText(
                            this,
                            "Alamat server disimpan.",
                            Toast.LENGTH_SHORT
                    ).show();
                })
                .setNegativeButton("Batal", null)
                .show();
    }
}

