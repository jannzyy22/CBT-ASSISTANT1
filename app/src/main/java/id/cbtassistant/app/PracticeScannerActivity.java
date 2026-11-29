
package id.cbtassistant.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Switch;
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
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PracticeScannerActivity extends Activity {

    private static final int CAMERA_PERMISSION = 200;

    private PreviewView previewView;
    private FrameOverlay frameOverlay;

    private TextView resultView;
    private TextView statusView;

    private Button scanButton;
    private Button useButton;

    private Switch frameSwitch;

    private TextRecognizer recognizer;
    private ExecutorService cameraExecutor;
    private ProcessCameraProvider cameraProvider;

    private volatile boolean processing = false;
    private volatile boolean scanning = false;
    private volatile boolean frameEnabled = true;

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
        title.setPadding(0, 8, 0, 12);

        root.addView(title);

        frameSwitch = new Switch(this);
        frameSwitch.setText("Bingkai OCR");
        frameSwitch.setTextSize(15);
        frameSwitch.setChecked(true);

        root.addView(frameSwitch);

        FrameLayout cameraContainer = new FrameLayout(this);

        previewView = new PreviewView(this);
        previewView.setScaleType(
                PreviewView.ScaleType.FILL_CENTER
        );

        cameraContainer.addView(
                previewView,
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                )
        );

        frameOverlay = new FrameOverlay(this);

        cameraContainer.addView(
                frameOverlay,
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                )
        );

        LinearLayout.LayoutParams cameraParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        0,
                        1
                );

        cameraParams.topMargin = 8;
        cameraParams.bottomMargin = 8;

        root.addView(cameraContainer, cameraParams);

        statusView = new TextView(this);
        statusView.setText("Status: Siap memindai");
        statusView.setTextSize(13);

        root.addView(statusView);

        scanButton = new Button(this);
        scanButton.setText("MULAI PINDAI");

        root.addView(scanButton);

        resultView = new TextView(this);
        resultView.setText("Arahkan soal ke kamera.");
        resultView.setTextSize(14);
        resultView.setTextColor(Color.BLACK);
        resultView.setPadding(10, 12, 10, 12);
        resultView.setBackgroundColor(
                Color.rgb(240, 240, 240)
        );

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

        frameSwitch.setOnCheckedChangeListener(
                (button, checked) -> {

                    frameEnabled = checked;

                    frameOverlay.setVisibility(
                            checked ? View.VISIBLE : View.INVISIBLE
                    );

                    statusView.setText(
                            checked
                                    ? "Bingkai OCR aktif"
                                    : "Bingkai OCR nonaktif"
                    );
                }
        );

        scanButton.setOnClickListener(v -> {

            scannedText = "";
            scanning = true;

            useButton.setEnabled(false);
            scanButton.setEnabled(false);

            resultView.setText("Sedang membaca teks...");
            statusView.setText("Status: Memindai soal");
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

            if (isFinishing() || isDestroyed()) {
                return;
            }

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

        if (!scanning || processing ||
                isFinishing() || isDestroyed()) {

            imageProxy.close();
            return;
        }

        if (imageProxy.getImage() == null) {
            imageProxy.close();
            return;
        }

        processing = true;

        try {

            InputImage image = InputImage.fromMediaImage(
                    imageProxy.getImage(),
                    imageProxy.getImageInfo().getRotationDegrees()
            );

            recognizer.process(image)
                    .addOnSuccessListener(result -> {

                        if (!scanning ||
                                isFinishing() ||
                                isDestroyed()) {
                            return;
                        }

                        String text = getFilteredText(
                                result,
                                image.getWidth(),
                                image.getHeight()
                        );

                        if (!text.trim().isEmpty()) {

                            scannedText = text.trim();

                            runOnUiThread(() -> {

                                if (isFinishing() || isDestroyed()) {
                                    return;
                                }

                                scanning = false;

                                resultView.setText(scannedText);

                                statusView.setText(
                                        "Status: Pemindaian berhasil"
                                );

                                scanButton.setEnabled(true);
                                scanButton.setText("PINDAI ULANG");

                                useButton.setEnabled(true);
                            });
                        }

                    })
                    .addOnFailureListener(e -> {

                        runOnUiThread(() -> {

                            if (isFinishing() || isDestroyed()) {
                                return;
                            }

                            scanning = false;
                            scanButton.setEnabled(true);

                            statusView.setText(
                                    "Status: Pemindaian gagal"
                            );

                            resultView.setText(
                                    "Gagal membaca teks: " +
                                            e.getMessage()
                            );
                        });

                    })
                    .addOnCompleteListener(task -> {

                        processing = false;
                        imageProxy.close();
                    });

        } catch (Exception e) {

            processing = false;
            imageProxy.close();

            runOnUiThread(() -> {

                if (!isFinishing() && !isDestroyed()) {

                    scanning = false;
                    scanButton.setEnabled(true);

                    showToast(
                            "Kesalahan OCR: " + e.getMessage()
                    );
                }
            });
        }
    }

    private String getFilteredText(
            Text result,
            int imageWidth,
            int imageHeight
    ) {

        if (!frameEnabled) {
            return result.getText();
        }

        if (previewView.getWidth() == 0 ||
                previewView.getHeight() == 0 ||
                imageWidth == 0 ||
                imageHeight == 0) {

            return "";
        }

        RectF frame = frameOverlay.getFrameRect();

        float scale = Math.max(
                (float) previewView.getWidth() / imageWidth,
                (float) previewView.getHeight() / imageHeight
        );

        float offsetX =
                (previewView.getWidth() - imageWidth * scale) / 2f;

        float offsetY =
                (previewView.getHeight() - imageHeight * scale) / 2f;

        StringBuilder output = new StringBuilder();

        for (Text.TextBlock block : result.getTextBlocks()) {

            Rect bounds = block.getBoundingBox();

            if (bounds == null) {
                continue;
            }

            float centerX =
                    bounds.centerX() * scale + offsetX;

            float centerY =
                    bounds.centerY() * scale + offsetY;

            if (frame.contains(centerX, centerY)) {

                output.append(block.getText());
                output.append("\n");
            }
        }

        return output.toString().trim();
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
                    grantResults[0] ==
                            PackageManager.PERMISSION_GRANTED) {

                startCamera();

            } else {

                showToast("Izin kamera diperlukan.");
                finish();
            }
        }
    }

    @Override
    protected void onDestroy() {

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

        super.onDestroy();
    }

    private class FrameOverlay extends View {

        private final Paint paint = new Paint(
                Paint.ANTI_ALIAS_FLAG
        );

        public FrameOverlay(Activity context) {
            super(context);

            paint.setColor(Color.GREEN);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(5f);
        }

        public RectF getFrameRect() {

            float width = getWidth();
            float height = getHeight();

            return new RectF(
                    width * 0.08f,
                    height * 0.30f,
                    width * 0.92f,
                    height * 0.70f
            );
        }

        @Override
        protected void onDraw(Canvas canvas) {

            super.onDraw(canvas);

            RectF frame = getFrameRect();

            float left = frame.left;
            float right = frame.right;
            float top = frame.top;
            float bottom = frame.bottom;

            canvas.drawRect(frame, paint);

            paint.setStrokeWidth(9f);

            float corner = 35f;

            canvas.drawLine(
                    left, top, left + corner, top, paint
            );

            canvas.drawLine(
                    left, top, left, top + corner, paint
            );

            canvas.drawLine(
                    right, top, right - corner, top, paint
            );

            canvas.drawLine(
                    right, top, right, top + corner, paint
            );

            canvas.drawLine(
                    left, bottom, left + corner, bottom, paint
            );

            canvas.drawLine(
                    left, bottom, left, bottom - corner, paint
            );

            canvas.drawLine(
                    right, bottom, right - corner, bottom, paint
            );

            canvas.drawLine(
                    right, bottom, right, bottom - corner, paint
            );

            paint.setStrokeWidth(5f);
        }
    }
    }
                
