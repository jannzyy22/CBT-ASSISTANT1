
package id.cbtassistant.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PracticeScannerActivity extends Activity {

    private static final int CAMERA_PERMISSION = 200;

    private PreviewView previewView;
    private TextView resultView;
    private Button scanButton;
    private Button useButton;

    private TextRecognizer recognizer;
    private ExecutorService cameraExecutor;

    private ProcessCameraProvider cameraProvider;

    private volatile boolean processing = false;
    private volatile boolean scanning = false;

    private String scannedText = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        recognizer = TextRecognition.getClient(
                TextRecognizerOptions.DEFAULT_OPTIONS
        );

        cameraExecutor = Executors.newSingleThreadExecutor();

        buildInterface();

        if (hasCameraPermission()) {
            startCamera();
        } else {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.CAMERA},
                    CAMERA_PERMISSION
            );
        }
    }

    private void buildInterface() {

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(12, 12, 12, 12);

        TextView title = new TextView(this);
        title.setText("PEMINDAI SOAL LATIHAN");
        title.setTextSize(21);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 12, 0, 12);

        root.addView(title);

        previewView = new PreviewView(this);

        root.addView(
                previewView,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        0,
                        1
                )
        );

        scanButton = new Button(this);
        scanButton.setText("MULAI PINDAI");

        root.addView(scanButton);

        resultView = new TextView(this);
        resultView.setText("Arahkan kamera ke soal latihan.");
        resultView.setTextSize(14);
        resultView.setPadding(8, 12, 8, 12);

        root.addView(
                resultView,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        130
                )
        );

        useButton = new Button(this);
        useButton.setText("GUNAKAN HASIL");
        useButton.setEnabled(false);

        root.addView(useButton);

        Button closeButton = new Button(this);
        closeButton.setText("KEMBALI");

        root.addView(closeButton);

        setContentView(root);

        scanButton.setOnClickListener(v -> {
            scanning = true;
            scannedText = "";
            useButton.setEnabled(false);
            resultView.setText("Sedang memindai teks...");
            scanButton.setEnabled(false);
        });

        useButton.setOnClickListener(v -> returnResult());

        closeButton.setOnClickListener(v -> finish());
    }

    private boolean hasCameraPermission() {
        return ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED;
    }

    private void startCamera() {

        ListenableFuture<ProcessCameraProvider> future =
                ProcessCameraProvider.getInstance(this);

        future.addListener(() -> {

            try {
                cameraProvider = future.get();

                Preview preview = new Preview.Builder()
                        .build();

                preview.setSurfaceProvider(
                        previewView.getSurfaceProvider()
                );

                ImageAnalysis analysis =
                        new ImageAnalysis.Builder()
                                .setBackpressureStrategy(
                                        ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
                                )
                                .build();

                analysis.setAnalyzer(
                        cameraExecutor,
                        this::analyzeImage
                );

                cameraProvider.unbindAll();

                cameraProvider.bindToLifecycle(
                        this,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis
                );

            } catch (Exception e) {
                showToast(
                        "Kamera gagal dibuka: " + e.getMessage()
                );
            }

        }, ContextCompat.getMainExecutor(this));
    }

    private void analyzeImage(@NonNull ImageProxy imageProxy) {

        if (!scanning || processing) {
            imageProxy.close();
            return;
        }

        if (imageProxy.getImage() == null) {
            imageProxy.close();
            return;
        }

        processing = true;

        InputImage image = InputImage.fromMediaImage(
                imageProxy.getImage(),
                imageProxy.getImageInfo().getRotationDegrees()
        );

        recognizer.process(image)
                .addOnSuccessListener(result -> {

                    String text = result.getText();

                    if (text != null && !text.trim().isEmpty()) {

                        scannedText = text.trim();

                        runOnUiThread(() -> {
                            resultView.setText(scannedText);
                            useButton.setEnabled(true);
                            scanButton.setEnabled(true);
                            scanButton.setText("PINDAI ULANG");
                            scanning = false;
                        });
                    }

                })
                .addOnFailureListener(e -> {

                    runOnUiThread(() -> {
                        resultView.setText(
                                "Gagal membaca teks: " +
                                e.getMessage()
                        );
                        scanButton.setEnabled(true);
                    });

                })
                .addOnCompleteListener(task -> {
                    processing = false;
                    imageProxy.close();
                });
    }

    private void returnResult() {

        if (scannedText.trim().isEmpty()) {
            showToast("Belum ada teks hasil pemindaian.");
            return;
        }

        Intent result = new Intent();

        result.putExtra(
                "practice_ocr_text",
                scannedText
        );

        setResult(RESULT_OK, result);
        finish();
    }

    private void showToast(String message) {
        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults
    ) {
        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        if (requestCode == CAMERA_PERMISSION) {

            if (grantResults.length > 0 &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED) {

                startCamera();

            } else {
                showToast("Izin kamera diperlukan untuk memindai soal.");
                finish();
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        scanning = false;

        if (cameraProvider != null) {
            cameraProvider.unbindAll();
        }

        if (recognizer != null) {
            recognizer.close();
        }

        if (cameraExecutor != null) {
            cameraExecutor.shutdown();
        }
    }
}
