
package id.cbtassistant.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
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

    private static final String HISTORY_KEY = "practice_history";
    private static final String URL_KEY = "server_url";

    private Spinner subjectSpinner;
    private EditText questionInput;
    private TextView resultView;
    private TextView statusView;
    private Button askButton;

    private boolean isLoading = false;
    private Thread requestThread;

    private String serverUrl =
            "https://YOUR-SERVER-DOMAIN/ask";

    private final String[] subjects = {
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        serverUrl = getPreferences(MODE_PRIVATE)
                .getString(URL_KEY, serverUrl);

        buildInterface();

        if (savedInstanceState != null) {
            questionInput.setText(
                    savedInstanceState.getString("question", "")
            );

            resultView.setText(
                    savedInstanceState.getString(
                            "result",
                            "Hasil AI akan muncul di sini."
                    )
            );

            int selected =
                    savedInstanceState.getInt("subject", 0);

            if (selected >= 0 && selected < subjects.length) {
                subjectSpinner.setSelection(selected);
            }
        }

        handleScannerIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleScannerIntent(intent);
    }

    private void handleScannerIntent(Intent intent) {
        if (intent != null &&
                intent.getBooleanExtra("open_scanner", false)) {

            intent.removeExtra("open_scanner");

            questionInput.postDelayed(
                    this::openScanner,
                    300
            );
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);

        outState.putString(
                "question",
                questionInput.getText().toString()
        );

        outState.putString(
                "result",
                resultView.getText().toString()
        );

        outState.putInt(
                "subject",
                subjectSpinner.getSelectedItemPosition()
        );
    }

    private int dp(float value) {
        return (int) (
                value *
                getResources().getDisplayMetrics().density
        );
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
        title.setTypeface(null, 1);
        title.setPadding(0, dp(12), 0, dp(5));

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
        questionInput.setPadding(
                dp(12), dp(12), dp(12), dp(12)
        );
        questionInput.setBackgroundColor(Color.WHITE);

        root.addView(
                questionInput,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(140)
                )
        );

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
        resultView.setPadding(
                dp(14), dp(14), dp(14), dp(14)
        );
        resultView.setBackgroundColor(Color.WHITE);

        root.addView(
                resultView,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                )
        );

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
                "CBT ASSISTANT • Ruang belajar dan latihan"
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

    private void addLabel(LinearLayout parent, String text) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextSize(15);
        label.setTextColor(Color.rgb(30, 50, 70));
        label.setTypeface(null, 1);
        label.setPadding(0, dp(15), 0, dp(8));

        parent.addView(label);
    }

    private Button makeButton(String text, int color) {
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
                    this,
                    PracticeScannerActivity.class
            );

            startActivityForResult(
                    intent,
                    SCANNER_REQUEST
            );

        } catch (Exception e) {
            showMessage(
                    "Scanner gagal dibuka: " + e.getMessage()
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

            String scannedText =
                    data.getStringExtra("practice_ocr_text");

            if (scannedText != null &&
                    !scannedText.trim().isEmpty()) {

                questionInput.setText(scannedText);

                statusView.setText(
                        "Status: Hasil pemindaian berhasil dimasukkan"
                );

            } else {
                showMessage(
                        "Tidak ada teks yang berhasil dipindai."
                );
            }
        }

        if (requestCode == OVERLAY_REQUEST) {
            if (Settings.canDrawOverlays(this)) {
                startFloatingService();
            } else {
                showMessage(
                        "Izin robot mengambang belum diberikan."
                );
            }
        }
    }

    private void askAI() {

        if (isLoading) {
            return;
        }

        final String question =
                questionInput.getText().toString().trim();

        if (question.isEmpty()) {
            showMessage(
                    "Masukkan soal latihan terlebih dahulu."
            );
            return;
        }

        if (!isValidServerUrl(serverUrl)) {
            showMessage(
                    "Atur alamat server HTTPS yang valid terlebih dahulu."
            );
            return;
        }

        final String subject =
                subjectSpinner.getSelectedItem().toString();

        isLoading = true;

        askButton.setEnabled(false);
        askButton.setText("Memproses...");

        statusView.setText("Status: Menghubungi AI...");
        resultView.setText("Sedang menganalisis soal latihan...");

        requestThread = new Thread(() -> {

            HttpURLConnection connection = null;

            try {
                URL url = new URL(serverUrl);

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

                byte[] body =
                        payload.toString().getBytes("UTF-8");

                try (OutputStream output =
                             connection.getOutputStream()) {

                    output.write(body);
                    output.flush();
                }

                int responseCode =
                        connection.getResponseCode();

                InputStream input =
                        responseCode >= 200 &&
                                responseCode < 300
                                ? connection.getInputStream()
                                : connection.getErrorStream();

                String responseText = readResponse(input);

                if (responseCode < 200 ||
                        responseCode >= 300) {

                    throw new Exception(
                            "HTTP " + responseCode +
                                    ": " + responseText
                    );
                }

                if (responseText.trim().isEmpty()) {
                    throw new Exception(
                            "Server mengirim respons kosong."
                    );
                }

                JSONObject response =
                        new JSONObject(responseText);

                String answer =
                        response.optString("answer", "");

                String explanation =
                        response.optString("explanation", "");

                if (answer.trim().isEmpty()) {
                    throw new Exception(
                            "Respons server tidak memiliki jawaban."
                    );
                }

                String result = "JAWABAN:\n" + answer;

                if (!explanation.trim().isEmpty()) {
                    result += "\n\nPEMBAHASAN:\n" + explanation;
                }

                final String finalResult = result;

                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    resultView.setText(finalResult);
                    statusView.setText(
                            "Status: Pembahasan selesai"
                    );

                    saveHistory(
                            subject,
                            question,
                            finalResult
                    );
                });

            } catch (Exception e) {

                final String error =
                        e.getMessage() == null
                                ? "Terjadi kesalahan jaringan."
                                : e.getMessage();

                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    resultView.setText(
                            "Gagal mendapatkan hasil AI.\n\n" + error
                    );

                    statusView.setText("Status: Gagal");
                });

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }

                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    isLoading = false;
                    askButton.setEnabled(true);
                    askButton.setText(
                            "✨ Tanya AI dan bahas soal"
                    );
                });
            }
        });

        requestThread.start();
    }

    private boolean isValidServerUrl(String value) {
        try {
            URL url = new URL(value);

            return "https".equalsIgnoreCase(url.getProtocol())
                    && url.getHost() != null
                    && !url.getHost().isEmpty()
                    && !value.contains("YOUR-SERVER-DOMAIN");

        } catch (Exception e) {
            return false;
        }
    }

    private String readResponse(InputStream input) throws Exception {
        if (input == null) {
            return "";
        }

        StringBuilder result = new StringBuilder();

        try (BufferedReader reader =
                     new BufferedReader(
                             new InputStreamReader(input, "UTF-8")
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
                    .putString(HISTORY_KEY, updated.toString())
                    .apply();

        } catch (Exception e) {
            statusView.setText(
                    "Status: Riwayat gagal disimpan"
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

            String[] entries = new String[history.length()];

            for (int i = history.length() - 1, j = 0;
                 i >= 0; i--, j++) {

                JSONObject item = history.getJSONObject(i);

                entries[j] =
                        item.optString("subject", "Pelajaran") +
                  
