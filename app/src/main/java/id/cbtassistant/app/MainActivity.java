
package id.cbtassistant.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.*;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int SCANNER_REQUEST = 101;
    private static final int OVERLAY_REQUEST = 102;

    private Spinner subjectSpinner;
    private EditText questionInput;
    private TextView resultView;
    private TextView statusView;
    private Button askButton;

    private boolean isLoading = false;

    private String serverUrl =
            "https://YOUR-SERVER-DOMAIN/ask";

    private final String PREFS = "cbt_practice_settings";
    private final String HISTORY_KEY = "practice_history";
    private final String URL_KEY = "server_url";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        serverUrl = getPreferences(
                MODE_PRIVATE
        ).getString(URL_KEY, serverUrl);

        buildInterface();

        if (getIntent() != null &&
                getIntent().getBooleanExtra("open_scanner", false)) {

            getIntent().removeExtra("open_scanner");
            questionInput.postDelayed(
                    this::openScanner, 300
            );
        }
    }

    private int dp(float value) {
        return (int) (value *
                getResources().getDisplayMetrics().density);
    }

    private void buildInterface() {

        ScrollView scroll = new ScrollView(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(18), dp(18), dp(24));
        root.setBackgroundColor(Color.rgb(245, 247, 250));

        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("🤖 CBT ASSISTANT");
        title.setTextSize(25);
        title.setTextColor(Color.rgb(20, 40, 70));
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(12), 0, dp(5));
        title.setTypeface(null, 1);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Ruang belajar dan latihan soal");
        subtitle.setTextSize(14);
        subtitle.setTextColor(Color.DKGRAY);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 0, 0, dp(20));
        root.addView(subtitle);

        addLabel(root, "Mata pelajaran");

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

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        subjects
                );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        subjectSpinner.setAdapter(adapter);
        root.addView(subjectSpinner);

        addLabel(root, "Masukkan soal latihan");

        questionInput = new EditText(this);
        questionInput.setHint("Tulis atau pindai soal latihan...");
        questionInput.setTextSize(15);
        questionInput.setGravity(Gravity.TOP);
        questionInput.setMinLines(5);
        questionInput.setPadding(dp(12), dp(12), dp(12), dp(12));
        questionInput.setBackgroundColor(Color.WHITE);

        root.addView(questionInput,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(140)
                ));

        Button scannerButton = makeButton(
                "📷 Pindai soal latihan",
                0xFF1976D2
        );

        scannerButton.setOnClickListener(v -> openScanner());
        root.addView(scannerButton);

        askButton = makeButton(
                "✨ Tanya AI dan bahas soal",
                0xFF16864A
        );

        askButton.setOnClickListener(v -> askAI());
        root.addView(askButton);

        statusView = new TextView(this);
        statusView.setText("Status: Siap belajar");
        statusView.setTextSize(13);
        statusView.setTextColor(Color.DKGRAY);
        statusView.setPadding(0, dp(15), 0, dp(8));
        root.addView(statusView);

        addLabel(root, "Hasil dan pembahasan");

        resultView = new TextView(this);
        resultView.setText("Hasil AI akan muncul di sini.");
        resultView.setTextSize(15);
        resultView.setTextColor(Color.rgb(30, 40, 50));
        resultView.setPadding(dp(14), dp(14), dp(14), dp(14));
        resultView.setBackgroundColor(Color.WHITE);

        root.addView(resultView,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                ));

        Button copyButton = makeButton(
                "Salin hasil",
                0xFF546E7A
        );

        copyButton.setOnClickListener(v -> copyResult());
        root.addView(copyButton);

        Button clearButton = makeButton(
                "Bersihkan soal dan hasil",
                0xFFB23A48
        );

        clearButton.setOnClickListener(v -> clearScreen());
        root.addView(clearButton);

        addLabel(root, "Fitur lainnya");

        Button historyButton = makeButton(
                "📚 Riwayat latihan",
                0xFF455A64
        );

        historyButton.setOnClickListener(v -> showHistory());
        root.addView(historyButton);

        Button floatingButton = makeButton(
                "🤖 Aktifkan robot mengambang",
                0xFF3949AB
        );

        floatingButton.setOnClickListener(
                v -> enableFloatingRobot()
        );

        root.addView(floatingButton);

        Button settingsButton = makeButton(
                "⚙ Pengaturan server AI",
                0xFF607D8B
        );

        settingsButton.setOnClickListener(
                v -> showServerSettings()
        );

        root.addView(settingsButton);

        TextView footer = new TextView(this);
        footer.setText(
                "CBT ASSISTANT • Gunakan untuk latihan dan belajar"
        );
        footer.setTextSize(11);
        footer.setTextColor(Color.GRAY);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(20), 0, dp(5));
        root.addView(footer);

        setContentView(scroll);

        getWindow().setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        );
    }

    private void addLabel(
            LinearLayout parent,
            String text
    ) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextSize(15);
        label.setTextColor(Color.rgb(30, 50, 70));
        label.setTypeface(null, 1);
        label.setPadding(0, dp(15), 0, dp(8));
        parent.addView(label);
    }

    private Button makeButton(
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

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(50)
                );

        params.topMargin = dp(7);
        params.bottomMargin = dp(3);

        button.setLayoutParams(params);

        return button;
    }

    private void openScanner() {

        try {
            Intent intent = new Intent(
                    MainActivity.this,
                    PracticeScannerActivity.class
            );

            startActivityForResult(
                    intent,
                    SCANNER_REQUEST
            );

        } catch (Exception e) {
            showMessage(
                    "Scanner tidak dapat dibuka: " + e.getMessage()
            );
        }
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {
        super.onActivityResult(
                requestCode,
                resultCode,
                data
        );

        if (requestCode == SCANNER_REQUEST &&
                resultCode == RESULT_OK &&
                data != null) {

            String scannedText = data.getStringExtra(
                    "practice_ocr_text"
            );

            if (scannedText != null &&
                    !scannedText.trim().isEmpty()) {

                questionInput.setText(scannedText);
                statusView.setText(
                        "Status: Teks hasil pemindaian berhasil dimasukkan"
                );
            } else {
                showMessage(
                        "Tidak ada teks yang berhasil dipindai."
                );
            }
        }
    }

    private void askAI() {

        if (isLoading) {
            return;
        }

        String question = questionInput.getText()
                .toString()
                .trim();

        if (question.isEmpty()) {
            showMessage("Masukkan soal latihan terlebih dahulu.");
            return;
        }

        if (serverUrl.contains("YOUR-SERVER-DOMAIN")) {
            showMessage(
                    "Atur alamat server AI terlebih dahulu."
            );
            return;
        }

        String subject = subjectSpinner.getSelectedItem()
                .toString();

        isLoading = true;
        askButton.setEnabled(false);
        askButton.setText("Memproses...");
        statusView.setText("Status: Menghubungi AI...");
        resultView.setText("Sedang menganalisis soal latihan...");

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {
                URL url = new URL(serverUrl);

                if (!"https".equalsIgnoreCase(url.getProtocol())) {
                    throw new Exception(
                            "Server harus menggunakan HTTPS."
                    );
                }

                connection = (HttpURLConnection)
                        url.openConnection();

                connection.setRequestMethod("POST");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(30000);
                connection.setDoOutput(true);

                connection.setRequestProperty(
                        "Content-Type",
                        "application/json; charset=UTF-8"
                );

                connection.setRequestProperty(
                        "Accept",
                        "application/json"
                );

                JSONObject payload = new JSONObject();
                payload.put("subject", subject);
                payload.put("question", question);
                payload.put("mode", "practice");
                payload.put("include_explanation", true);

                byte[] body = payload.toString()
                        .getBytes("UTF-8");

                try (OutputStream output =
                             connection.getOutputStream()) {
                    output.write(body);
                    output.flush();
                }

                int responseCode =
                        connection.getResponseCode();

                InputStream input;

                if (responseCode >= 200 &&
                        responseCode < 300) {
                    input = connection.getInputStream();
                } else {
                    input = connection.getErrorStream();
                }

                String responseText = readResponse(input);

                if (responseCode < 200 ||
                        responseCode >= 300) {

                    throw new Exception(
                            "Server memberikan HTTP " +
                                    responseCode + ": " +
                                    responseText
                    );
                }

                if (responseText.trim().isEmpty()) {
                    throw new Exception(
                            "Server mengirim respons kosong."
                    );
                }

                JSONObject response =
                        new JSONObject(responseText);

                String answer = response.optString(
                        "answer",
                        ""
                );

                String explanation = response.optString(
                        "explanation",
                        ""
                );

                if (answer.trim().isEmpty()) {
                    throw new Exception(
                            "Respons server tidak memiliki kolom answer."
                    );
                }

                String finalResult =
                        "JAWABAN:\n" + answer;

                if (!explanation.trim().isEmpty()) {
                    finalResult +=
                            "\n\nPEMBAHASAN:\n" + explanation;
                }

                String result = finalResult;

                runOnUiThread(() -> {

                    resultView.setText(result);
                    statusView.setText(
                            "Status: Pembahasan selesai"
                    );

                    saveHistory(
                            subject,
                            question,
                            result
                    );

                });

            } catch (Exception e) {

                String error = e.getMessage();

                if (error == null) {
                    error = "Terjadi kesalahan jaringan.";
                }

                String finalError = error;

                runOnUiThread(() -> {
                    resultView.setText(
                            "Gagal mendapatkan hasil AI.\n\n" +
                                    finalError
                    );

                    statusView.setText(
                            "Status: Gagal"
                    );
                });

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }

                runOnUiThread(() -> {
                    isLoading = false;
                    askButton.setEnabled(true);
                    askButton.setText(
                            "✨ Tanya AI dan bahas soal"
                    );
                });
            }

        }).start();
    }

    private String readResponse(
            InputStream input
    ) throws Exception {

        if (input == null) {
            return "";
        }

        StringBuilder result = new StringBuilder();

        try (BufferedReader reader =
                     new BufferedReader(
                             new InputStreamReader(
                                     input,
                                     "UTF-8"
                             )
                     )) {

            String line;

            while ((line = reader.readLine()) != null) {
                result.append(line);
            }
        }

        return result.toString();
    }

    private void saveHistory(
            String subject,
            String question,
            String answer
    ) {

        try {
            JSONArray history = new JSONArray(
                    getPreferences(MODE_PRIVATE)
                            .getString(HISTORY_KEY, "[]")
            );

            JSONObject item = new JSONObject();

            item.put("subject", subject);
            item.put("question", question);
            item.put("answer", answer);
            item.put(
                    "time",
                    new SimpleDateFormat(
                            "dd/MM/yyyy HH:mm",
                            Locale.getDefault()
                    ).format(new Date())
            );

            JSONArray updated = new JSONArray();

            updated.put(item);

            int start = Math.max(0, history.length() - 29);

            for (int i = start; i < history.length(); i++) {
                updated.put(history.getJSONObject(i));
            }

            getPreferences(MODE_PRIVATE)
                    .edit()
                    .putString(
                            HISTORY_KEY,
                            updated.toString()
                    )
                    .apply();

        } catch (Exception e) {
            statusView.setText(
                    "Status: Hasil tampil, tetapi riwayat gagal disimpan"
            );
        }
    }

    private void showHistory() {

        try {
            JSONArray history = new JSONArray(
                    getPreferences(MODE_PRIVATE)
                            .getString(HISTORY_KEY, "[]")
            );

            if (history.length() == 0) {
                showMessage("Belum ada riwayat latihan.");
                return;
            }

            String[] items = new String[history.length()];

            for (int i = history.length() - 1;
                 i >= 0; i--) {

                JSONObject item = history.getJSONObject(i);

                items[history.length() - 1 - i] =
                        item.optString("subject", "Latihan") +
                        " • " +
                        item.optString("time", "");
            }

            new AlertDialog.Builder(this)
                    .setTitle("Riwayat latihan")
                    .setItems(items, (dialog, which) -> {

                        try {
                            int index =
                                    history.length() - 1 - which;

                            JSONObject item =
                                    history.getJSONObject(index);

                            questionInput.setText(
                                    item.optString("question", "")
                            );

                            resultView.setText(
                                    item.optString("answer", "")
                            );

                            String subject =
                                    item.optString("subject", "");

                            ArrayAdapter adapter =
                                    (ArrayAdapter)
                                            subjectSpinner.getAdapter();

                            int position =
                                    adapter.getPosition(subject);

                            if (position >= 0) {
                                subjectSpinner.setSelection(position);
                            }

                        } catch (Exception e) {
                            showMessage(
                                    "Riwayat tidak dapat dibuka."
                            );
                        }

                    })
                    .setNegativeButton("Tutup", null)
                    .
