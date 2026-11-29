
package id.cbtassistant.app;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.activity.ComponentActivity;
import androidx.camera.core.*;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.*;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class PracticeScannerActivity extends ComponentActivity {

    private static final int CAMERA_REQUEST = 501;

    private PreviewView previewView;
    private FrameOverlay frameOverlay;
    private TextView status, recognizedText;
    private ImageAnalysis imageAnalysis;
    private ProcessCameraProvider cameraProvider;
    private ExecutorService cameraExecutor;
    private TextRecognizer recognizer;
    private final AtomicBoolean scanRequested = new AtomicBoolean(false);

    private int dp(float value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        cameraExecutor = Executors.newSingleThreadExecutor();
        recognizer = TextRecognition.getClient(
            TextRecognizerOptions.DEFAULT_OPTIONS
        );

        buildScanner();

        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            requestPermissions(
                new String[]{Manifest.permission.CAMERA},
                CAMERA_REQUEST
            );
        }
    }

    private void buildScanner() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        previewView = new PreviewView(this);
        previewView.setScaleType(PreviewView.ScaleType.FILL_CENTER);
        previewView.setImplementationMode(
            PreviewView.ImplementationMode.COMPATIBLE
        );
        root.addView(previewView, new FrameLayout.LayoutParams(
            -1, -1
        ));

        frameOverlay = new FrameOverlay();
        root.addView(frameOverlay, new FrameLayout.LayoutParams(
            -1, -1
        ));

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.VERTICAL);
        bottom.setPadding(dp(14), dp(10), dp(14), dp(12));
        bottom.setBackgroundColor(Color.rgb(245, 248, 255));

        status = new TextView(this);
        status.setText("Arahkan bingkai ke lembar kerja latihan.");
        status.setTextColor(Color.DKGRAY);
        bottom.addView(status);

        recognizedText = new TextView(this);
        recognizedText.setText("Hasil OCR akan muncul di sini.");
        recognizedText.setTextColor(Color.BLACK);
        recognizedText.setTextSize(14);
        recognizedText.setMinLines(2);
        bottom.addView(recognizedText);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);

        Button scan = new Button(this);
        scan.setText("Pindai");
        scan.setAllCaps(false);
        actions.addView(scan, new LinearLayout.LayoutParams(
            0, dp(48), 1
        ));

        Button use = new Button(this);
        use.setText("Gunakan hasil");
        use.setAllCaps(false);
        actions.addView(use, new LinearLayout.LayoutParams(
            0, dp(48), 1
        ));

        Button close = new Button(this);
        close.setText("Tutup");
        close.setAllCaps(false);
        actions.addView(close, new LinearLayout.LayoutParams(
            0, dp(48), 1
        ));

        bottom.addView(actions);

        FrameLayout.LayoutParams bottomParams =
            new FrameLayout.LayoutParams(
                -1, -2, Gravity.BOTTOM
            );
        root.addView(bottom, bottomParams);

        scan.setOnClickListener(v -> {
            if (cameraProvider == null) {
                status.setText("Kamera belum siap.");
                return;
            }

            scanRequested.set(true);
            status.setText("Sedang membaca area bingkai...");
        });

        use.setOnClickListener(v -> {
            String value = recognizedText.getText().toString().trim();

            if (value.isEmpty()
                    || value.equals("Hasil OCR akan muncul di sini.")) {
                status.setText("Pindai materi latihan terlebih dahulu.");
                return;
            }

            android.content.Intent data =
                new android.content.Intent();
            data.putExtra("practice_ocr_text", value);
            setResult(RESULT_OK, data);
            finish();
        });

        close.setOnClickListener(v -> finish());

        setContentView(root);
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> future =
            ProcessCameraProvider.getInstance(this);

        future.addListener(() -> {
            try {
                cameraProvider = future.get();

                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(
                    previewView.getSurfaceProvider()
                );

                imageAnalysis = new ImageAnalysis.Builder()
                    .setBackpressureStrategy(
                        ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
                    )
                    .build();

                imageAnalysis.setAnalyzer(
                    cameraExecutor,
                    this::analyzeFrame
                );

                cameraProvider.unbindAll();

                cameraProvider.bindToLifecycle(
                    this,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageAnalysis
                );

                status.setText(
                    "Kamera aktif. Posisikan bingkai pada materi latihan."
                );

            } catch (Exception e) {
                status.setText(
                    "Gagal membuka kamera: " + e.getMessage()
                );
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void analyzeFrame(ImageProxy proxy) {
        if (!scanRequested.compareAndSet(true, false)) {
            proxy.close();
            return;
        }

        android.media.Image media = proxy.getImage();

        if (media == null) {
            proxy.close();
            return;
        }

        int rotation = proxy.getImageInfo().getRotationDegrees();

        try {
            InputImage image = InputImage.fromMediaImage(
                media, rotation
            );

            recognizer.process(image)
                .addOnSuccessListener(text -> {
                    String found = extractFrameText(
                        text, proxy.getWidth(),
                        proxy.getHeight(), rotation
                    );

                    runOnUiThread(() -> {
                        if (found.isEmpty()) {
                            recognizedText.setText(
                                "Belum ada teks terbaca di dalam bingkai. " +
                                "Atur posisi bingkai dan coba lagi."
                            );
                            status.setText("Teks belum terbaca.");
                        } else {
                            recognizedText.setText(found);
                            status.setText(
                                "Teks latihan berhasil dibaca. Periksa hasilnya."
                            );
                        }
                    });
                })
                .addOnFailureListener(error ->
                    runOnUiThread(() ->
                        status.setText("OCR gagal: " + error.getMessage())
                    )
                )
                .addOnCompleteListener(task -> proxy.close());

        } catch (Exception e) {
            proxy.close();
            runOnUiThread(() ->
                status.setText("Kesalahan pemindaian: " + e.getMessage())
            );
        }
    }

    private String extractFrameText(
            Text text, int imageWidth,
            int imageHeight, int rotation) {

        int uprightWidth =
            (rotation == 90 || rotation == 270)
            ? imageHeight : imageWidth;

        int uprightHeight =
            (rotation == 90 || rotation == 270)
            ? imageWidth : imageHeight;

        float viewWidth = previewView.getWidth();
        float viewHeight = previewView.getHeight();

        if (viewWidth <= 0 || viewHeight <= 0) return "";

        float scale = Math.max(
            viewWidth / uprightWidth,
            viewHeight / uprightHeight
        );

        float offsetX =
            (viewWidth - uprightWidth * scale) / 2f;
        float offsetY =
            (viewHeight - uprightHeight * scale) / 2f;

        RectF frame = frameOverlay.getFrameRect();
        StringBuilder output = new StringBuilder();

        for (Text.TextBlock block : text.getTextBlocks()) {
            Rect box = block.getBoundingBox();
            if (box == null) continue;

            float centerX = (box.left + box.right) / 2f;
            float centerY = (box.top + box.bottom) / 2f;

            float screenX = centerX * scale + offsetX;
            float screenY = centerY * scale + offsetY;

            if (frame.contains(screenX, screenY)) {
                output.append(block.getText()).append("\n");
            }
        }

        return output.toString().trim();
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(
            requestCode, permissions, results
        );

        if (requestCode == CAMERA_REQUEST) {
            if (results.length > 0
                    && results[0] == PackageManager.PERMISSION_GRANTED) {
                startCamera();
            } else {
                Toast.makeText(
                    this,
                    "Izin kamera diperlukan untuk scanner latihan.",
                    Toast.LENGTH_LONG
                ).show();
                finish();
            }
        }
    }

    @Override
    protected void onDestroy() {
        if (cameraProvider != null) {
            cameraProvider.unbindAll();
        }
        if (cameraExecutor != null) {
            cameraExecutor.shutdown();
        }
        if (recognizer != null) {
            recognizer.close();
        }
        super.onDestroy();
    }

    private class FrameOverlay extends View {

        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF frame = new RectF();
        private float downX, downY;
        private boolean resizing = false;
        private boolean moving = false;

        FrameOverlay() {
            super(PracticeScannerActivity.this);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        RectF getFrameRect() {
            return new RectF(frame);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            if (frame.isEmpty()) {
                float w = getWidth() * 0.78f;
                float h = getHeight() * 0.27f;
                float left = (getWidth() - w) / 2f;
                float top = getHeight() * 0.24f;
                frame.set(left, top, left + w, top + h);
            }

            paint.setColor(0x66000000);
            canvas.drawRect(0, 0, getWidth(), frame.top, paint);
            canvas.drawRect(0, frame.bottom, getWidth(),
                getHeight(), paint);
            canvas.drawRect(0, frame.top, frame.left,
                frame.bottom, paint);
            canvas.drawRect(frame.right, frame.top,
                getWidth(), frame.bottom, paint);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(3));
            paint.setColor(Color.rgb(35, 220, 130));
            canvas.drawRoundRect(frame, dp(8), dp(8), paint);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.rgb(35, 220, 130));
            canvas.drawCircle(
                frame.right, frame.bottom, dp(13), paint
            );

            paint.setTextSize(dp(12));
            paint.setColor(Color.WHITE);
            canvas.drawText(
                "Geser bingkai • Tarik titik untuk ubah ukuran",
                frame.left, Math.max(dp(20), frame.top - dp(10)),
                paint
            );
        }

        @Override
        public boolean onTouchEvent(android.view.MotionEvent event) {
            float x = event.getX();
            float y = event.getY();

            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    downX = x;
                    downY = y;

                    resizing = Math.abs(x - frame.right) < dp(35)
                        && Math.abs(y - frame.bottom) < dp(35);

                    moving = !resizing && frame.contains(x, y);
                    return resizing || moving;

                case MotionEvent.ACTION_MOVE:
                    float dx = x - downX;
                    float dy = y - downY;

                    if (moving) {
                        frame.offset(dx, dy);

                        if (frame.left < 0) frame.offset(-frame.left, 0);
                        if (frame.top < 0) frame.offset(0, -frame.top);
                        if (frame.right > getWidth())
                            frame.offset(getWidth() - frame.right, 0);
                        if (frame.bottom > getHeight())
                            frame.offset(0, getHeight() - frame.bottom);

                    } else if (resizing) {
                        frame.right = Math.max(
                            frame.left + dp(100),
                            Math.min(getWidth(), x)
                        );
                        frame.bottom = Math.max(
                            frame.top + dp(65),
                            Math.min(getHeight(), y)
                        );
                    }

                    downX = x;
                    downY = y;
                    invalidate();
                    return true;

                case MotionEvent.ACTION_UP:
                    moving = false;
                    resizing = false;
                    return true;
            }

            return false;
        }
    }
                       }
                      
