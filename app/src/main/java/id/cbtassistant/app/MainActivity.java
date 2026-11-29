
package id.cbtassistant.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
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

    private static final int REQUEST_SCANNER = 101;
    private static final int REQUEST_OVERLAY = 102;

    private static final String PREFS = "cbt_assistant_settings";
    private static final String KEY_SERVER = "server_url";
    private static final String KEY_HISTORY = "practice_history";
    private static final int MAX_HISTORY = 30;

    private EditText questionInput;
    private Spinner subjectSpinner;
    private TextView answerView;
    private TextView explanationView;
    private Button askButton;

    private StudyFrameOverlay studyFrame;

    private String serverUrl = "";
    private volatile boolean isLoading;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        SharedPreferences prefs =
                getSharedPreferences(PREFS, MODE_PRIVATE);

        serverUrl = prefs.getString(KEY_SERVER, "");

        buildScreen();

        if (state != null) {
            questionInput.setText(
                    state.getString("question", ""));

            answerView.setText(
                    state.getString(
                            "answer",
                            "Jawaban latihan akan tampil di sini."
                    ));

            explanationView.setText(
                    state.getString(
                            "explanation",
                            "Penjelasan langkah demi langkah akan tampil di sini."
                    ));
        }
    }

    private void buildScreen() {

        int pad = dp(16);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        root.setBackgroundColor(0xFFF4F6FA);

        TextView title = new TextView(this);
        title.setText("CBT ASSISTANT");
        title.setTextSize(24);
        title.setTextColor(0xFF173B70);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(null, 1);

        root.addView(title, params(-1, dp(48), 0, 0, 0, 0));

        TextView subtitle = new TextView(this);
        subtitle.setText(
                "Mode Belajar — latihan soal dan pembahasan"
        );
        subtitle.setTextSize(14);
        subtitle.setTextColor(0xFF555555);
        subtitle.setGravity(Gravity.CENTER);

        root.addView(subtitle);

        subjectSpinner = new Spinner(this);

        String[] subjects = {
                "Matematika",
                "Bahasa Indonesia",
                "Bahasa Inggris",
                "IPA",
                "IPS",
                "PAI",
                "PPKn",
                "Umum"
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

        root.addView(
                subjectSpinner,
                params(-1, dp(48), 0, 10, 0, 8)
        );

        questionInput = new EditText(this);
        questionInput.setHint("Ketik soal latihan di sini...");
        questionInput.setTextSize(16);
        questionInput.setGravity(Gravity.TOP | Gravity.START);
        questionInput.setMinLines(4);
        questionInput.setPadding(
                dp(12), dp(12), dp(12), dp(12)
        );
        questionInput.setBackgroundColor(0xFFFFFFFF);

        root.addView(
                questionInput,
                params(-1, dp(125), 0, 0, 0, 8)
        );

        Button scan = makeButton("Pindai soal latihan");
        root.addView(scan, buttonParams());
        scan.setOnClickListener(v -> openPracticeScanner());

        askButton = makeButton("Kirim untuk pembahasan");
        root.addView(askButton, buttonParams());
        askButton.setOnClickListener(v -> askForExplanation());

        Button server = makeButton("Pengaturan server AI");
        root.addView(server, buttonParams());
        server.setOnClickListener(v -> showServerSettings());

        Button floating = makeButton(
                "Aktifkan robot belajar mengambang"
        );
        root.addView(floating, buttonParams());
        floating.setOnClickListener(v -> enableFloatingRobot());

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);

        Button history = makeButton("Riwayat latihan");
        Button clear = makeButton("Hapus hasil");

        actions.addView(
                history,
                new LinearLayout.LayoutParams(0, dp(46), 1f)
        );

        actions.addView(
                clear,
                new LinearLayout.LayoutParams(0, dp(46), 1f)
        );

        root.addView(
                actions,
                params(-1, dp(46), 0, 0, 0, 8)
        );

        history.setOnClickListener(v -> showHistory());
        clear.setOnClickListener(v -> clearCurrentResult());

        // AREA KHUSUS BINGKAI LATIHAN
        TextView frameTitle = new TextView(this);
        frameTitle.setText("Bingkai latihan");
        frameTitle.setTextSize(14);
        frameTitle.setTextColor(0xFF173B70);
        frameTitle.setTypeface(null, 1);

        root.addView(
                frameTitle,
                params(-1, dp(24), 0, 4, 0, 4)
        );

        FrameLayout frameArea = new FrameLayout(this);
        frameArea.setBackgroundColor(0xFFFFFFFF);

        studyFrame = new StudyFrameOverlay(this);

        frameArea.addView(
                studyFrame,
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                )
        );

        root.addView(
                frameArea,
                params(-1, dp(140), 0, 0, 0, 8)
        );

        // AREA HASIL DAN PEMBAHASAN
        ScrollView scroll = new ScrollView(this);

        LinearLayout results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        results.setPadding(
                dp(12), dp(12), dp(12), dp(12)
        );
        results.setBackgroundColor(0xFFFFFFFF);

        results.addView(sectionTitle("Jawaban"));

        answerView = new TextView(this);
        answerView.setText(
                "Jawaban latihan akan tampil di sini."
        );
        answerView.setTextSize(16);
        answerView.setTextColor(0xFF202020);

        results.addView(answerView);

        results.addView(sectionTitle("Pembahasan"));

        explanationView = new TextView(this);
        explanationView.setText(
                "Penjelasan langkah demi langkah akan tampil di sini."
        );
        explanationView.setTextSize(15);
        explanationView.setTextColor(0xFF333333);

        results.addView(explanationView);

        Button copy = makeButton("Salin hasil");

        results.addView(
                copy,
                params(-1, dp(44), 0, 14, 0, 0)
        );

        copy.setOnClickListener(v -> copyResult());

        scroll.addView(results);

        root.addView(
                scroll,
                new LinearLayout.LayoutParams(-1, 0, 1f)
        );

        setContentView(root);
    }

    private void openPracticeScanner() {
        try {
            Intent intent = new Intent(
                    this,
                    PracticeScannerActivity.class
            );

            startActivityForResult(intent, REQUEST_SCANNER);

        } catch (Exception e) {
            toast(
                    "Pemindai tidak dapat dibuka: "
                            + safeMessage(e)
            );
        }
    }

    private void askForExplanation() {

        if (isLoading) return;

        String question =
                questionInput.getText().toString().trim();

        if (question.isEmpty()) {
            toast("Masukkan soal latihan terlebih dahulu.");
            return;
        }

        if (!isValidHttpsUrl(serverUrl)) {
            toast("Atur URL server HTTPS terlebih dahulu.");
            showServerSettings();
            return;
        }

        hideKeyboard();
        setLoading(true);

        String subject =
                String.valueOf(subjectSpinner.getSelectedItem());

        String endpoint = serverUrl;

        Thread requestThread = new Thread(() -> {

            HttpURLConnection connection = null;

            try {
                connection = (HttpURLConnection)
                        new URL(endpoint).openConnection();

                connection.setRequestMethod("POST");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(30000);
                connection.setUseCaches(false);
                connection.setInstanceFollowRedirects(false);
                connection.setDoInput(true);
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

                try (OutputStream out =
                             connection.getOutputStream()) {

                    out.write(
                            payload.toString().getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );

                    out.flush();
                }

                int status = connection.getResponseCode();

                InputStream stream =
                        status >= 200 && status < 300
                                ? connection.getInputStream()
                                : connection.getErrorStream();

                String body = readResponse(stream);

                if (status < 200 || status >= 300) {
                    throw new Exception(
                            "Server HTTP " + status
                                    + (body.isEmpty()
                                    ? "" : ": " + body)
                    );
                }

                JSONObject data = new JSONObject(body);

                String answer =
                        data.optString("answer", "").trim();

                String explanation =
                        data.optString("explanation", "").trim();

                if (answer.isEmpty() && explanation.isEmpty()) {
                    throw new Exception(
                            "Respons server tidak berisi answer atau explanation."
                    );
                }

                runOnUiThread(() -> {

                    if (!isFinishing() && !isDestroyed()) {

                        answerView.setText(
                                answer.isEmpty()
                                        ? "Server tidak mengirim jawaban."
                                        : answer
                        );

                        explanationView.setText(
                                explanation.isEmpty()
                                        ? "Server tidak mengirim pembahasan."
                                        : explanation
                        );

                        saveHistory(
                                subject,
                                question,
                                answer,
                                explanation
                        );
                    }

                    setLoading(false);
                });

            } catch (Exception e) {

                String error = safeMessage(e);

                runOnUiThread(() -> {

                    if (!isFinishing() && !isDestroyed()) {
                        answerView.setText(
                                "Gagal menghubungi server."
                        );

                        explanationView.setText(error);
                    }

                    setLoading(false);
                });

            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }

        }, "CBT-Practice-Request");

        requestThread.start();
    }

    private String readResponse(InputStream stream)
            throws Exception {

        if (stream == null) return "";

        StringBuilder body = new StringBuilder();

        try (BufferedReader reader =
                     new BufferedReader(
                             new InputStreamReader(
                                     stream,
                                     StandardCharsets.UTF_8
                             )
                     )) {

            String line;

            while ((line = reader.readLine()) != null) {
                body.append(line).append('\n');
            }
        }

        return body.toString().trim();
    }

    private void setLoading(boolean loading) {

        isLoading = loading;

        if (askButton != null
                && !isFinishing()
                && !isDestroyed()) {

            askButton.setEnabled(!loading);

            askButton.setText(
                    loading
                            ? "Memproses..."
                            : "Kirim untuk pembahasan"
            );
        }
    }

    private void showServerSettings() {

        EditText input = new EditText(this);

        input.setSingleLine(true);

        input.setInputType(
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_VARIATION_URI
        );

        input.setHint("https://alamat-server/ask");
        input.setText(serverUrl);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("URL server AI")
                .setMessage(
                        "Server menerima JSON subject/question "
                                + "dan mengembalikan answer/explanation."
                )
                .setView(input)
                .setNegativeButton("Batal", null)
                .setPositiveButton("Simpan", null)
                .create();

        dialog.setOnShowListener(ignored ->
                dialog.getButton(
                        AlertDialog.BUTTON_POSITIVE
                ).setOnClickListener(v -> {

                    String value =
                            input.getText().toString().trim();

                    if (!isValidHttpsUrl(value)) {
                        input.setError(
                                "Masukkan URL HTTPS yang valid"
                        );
                        return;
                    }

                    serverUrl = value;

                    getSharedPreferences(PREFS, MODE_PRIVATE)
                            .edit()
                            .putString(KEY_SERVER, serverUrl)
                            .apply();

                    toast("URL server disimpan.");
                    dialog.dismiss();
                })
        );

        dialog.show();
    }

    private boolean isValidHttpsUrl(String value) {

        if (value == null
                || value.trim().isEmpty()
                || value.contains(" ")) {
            return false;
        }

        try {
            Uri uri = Uri.parse(value.trim());
            int port = uri.getPort();

            return "https".equalsIgnoreCase(uri.getScheme())
                    && uri.getHost() != null
                    && uri.getUserInfo() == null
                    && (port == -1
                    || (port >= 1 && port <= 65535))
                    && value.trim().startsWith("https://");

        } catch (Exception e) {
            return false;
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
            startService(
                    new Intent(this, FloatingService.class)
            );

            toast("Robot belajar diaktifkan.");

        } catch (Exception e) {
            toast(
                    "Robot tidak dapat diaktifkan: "
                            + safeMessage(e)
            );
        }
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data) {

        super.onActivityResult(
                requestCode,
                resultCode,
                data
        );

        if (requestCode == REQUEST_SCANNER
                && resultCode == RESULT_OK
                && data != null) {

            String scanned =
                    data.getStringExtra("practice_ocr_text");

            if (scanned != null
                    && !scanned.trim().isEmpty()) {

                questionInput.setText(scanned.trim());

                questionInput.setSelection(
                        questionInput.length()
                );

            } else {
                toast(
                        "Tidak ada teks yang terbaca. Coba pindai ulang."
                );
            }

        } else if (requestCode == REQUEST_OVERLAY) {

            if (Settings.canDrawOverlays(this)) {
                startFloatingService();
            } else {
                toast(
                        "Izin tampil di atas aplikasi belum diberikan."
                );
            }
        }
    }

    private void saveHistory(
            String subject,
            String question,
            String answer,
            String explanation) {

        try {
            SharedPreferences prefs =
                    getSharedPreferences(PREFS, MODE_PRIVATE);

            JSONArray old = new JSONArray(
                    prefs.getString(KEY_HISTORY, "[]")
            );

            JSONObject item = new JSONObject();

            item.put("subject", subject);
            item.put("question", question);
            item.put("answer", answer);
            item.put("explanation", explanation);
            item.put("time", System.currentTimeMillis());

            JSONArray updated = new JSONArray();

            updated.put(item);

            int start = Math.max(
                    0,
                    old.length() - (MAX_HISTORY - 1)
            );

            for (int i = start; i < old.length(); i++) {

                JSONObject previous = old.optJSONObject(i);

                if (previous != null) {
                    updated.put(previous);
                }
            }

            prefs.edit()
                    .putString(KEY_HISTORY, updated.toString())
                    .apply();

        } catch (Exception e) {
            toast("Riwayat gagal disimpan: " + safeMessage(e));
        }
    }

    private void showHistory() {
        try {
            JSONArray history = new JSONArray(
                    getSharedPreferences(PREFS, MODE_PRIVATE)
                            .getString(KEY_HISTORY, "[]")
            );

            if (history.length() == 0) {
                toast("Belum ada riwayat latihan.");
                return;
            }

            StringBuilder content = new StringBuilder();

            for (int i = history.length() - 1; i >= 0; i--) {
                JSONObject item = history.optJSONObject(i);
                if (item == null) continue;

                content.append("Mata pelajaran: ")
                        .append(item.optString("subject", "-"))
                        .append("\nSoal: ")
                        .append(item.optString("question", "-"))
                        .append("\nJawaban: ")
                        .append(item.optString("answer", "-"))
                        .append("\nPembahasan: ")
                        .append(item.optString("explanation", "-"))
                        .append("\n\n--------------------\n\n");
            }

            TextView view = new TextView(this);
            view.setText(content.toString());
            view.setTextSize(14);
            view.setTextIsSelectable(true);
            view.setPadding(dp(16), dp(12), dp(16), dp(12));

            ScrollView scroll = new ScrollView(this);
            scroll.addView(view);

            new AlertDialog.Builder(this)
                    .setTitle("Riwayat latihan")
                    .setView(scroll)
                    .setPositiveButton("Tutup", null)
                    .show();

        } catch (Exception e) {
            toast("Riwayat tidak dapat dibaca: " + safeMessage(e));
        }
    }

    private void clearCurrentResult() {
        answerView.setText("Jawaban latihan akan tampil di sini.");
        explanationView.setText(
                "Penjelasan langkah demi langkah akan tampil di sini."
        );
        toast("Hasil pada layar dibersihkan. Riwayat tetap tersimpan.");
    }

    private void copyResult() {
        String result = "Jawaban:\n" + answerView.getText()
                + "\n\nPembahasan:\n" + explanationView.getText();

        ClipboardManager clipboard = (ClipboardManager)
                getSystemService(Context.CLIPBOARD_SERVICE);

        if (clipboard != null) {
            clipboard.setPrimaryClip(
                    ClipData.newPlainText("Hasil latihan", result)
            );
            toast("Hasil disalin.");
        } else {
            toast("Clipboard tidak tersedia.");
        }
    }

    private Button makeButton(String text) {
        Button button = new Button(this);
        button.setText(text);
        return button;
    }

    private LinearLayout.LayoutParams buttonParams() {
        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, dp(46));
        p.setMargins(0, 0, 0, dp(6));
        return p;
    }

    private LinearLayout.LayoutParams params(
            int width, int height,
            int left, int top, int right, int bottom) {

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(width, height);

        p.setMargins(
                dp(left), dp(top), dp(right), dp(bottom)
        );

        return p;
    }

    private TextView sectionTitle(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(18);
        view.setTextColor(0xFF173B70);
        view.setTypeface(null, 1);
        view.setPadding(0, dp(10), 0, dp(6));
        return view;
    }

    private int dp(int value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    private void hideKeyboard() {
        try {
            InputMethodManager imm = (InputMethodManager)
                    getSystemService(Context.INPUT_METHOD_SERVICE);

            if (imm != null && questionInput != null) {
                imm.hideSoftInputFromWindow(
                        questionInput.getWindowToken(), 0
                );
            }
        } catch (Exception ignored) {
        }
    }

    private String safeMessage(Exception e) {
        String message = e.getMessage();

        if (message == null || message.trim().isEmpty()) {
            return "Terjadi kesalahan yang tidak diketahui.";
        }

        return message;
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);

        outState.putString(
                "question", questionInput.getText().toString()
        );

        outState.putString(
                "answer", answerView.getText().toString()
        );

        outState.putString(
                "explanation", explanationView.getText().toString()
        );
    }
}

  
