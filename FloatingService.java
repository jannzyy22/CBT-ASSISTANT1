package id.cbtassistant.app;

import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.IBinder;
import android.view.*;
import android.widget.*;
import java.util.Locale;

public class FloatingService extends Service {
    private WindowManager wm;
    private View bubble, panel;
    private WindowManager.LayoutParams bubbleParams, panelParams;
    private final String[] subjects = {"Otomatis", "PAI", "Bahasa Indonesia", "Bahasa Inggris", "PJOK",
        "Matematika", "Bahasa Cirebon", "IPA", "IPS", "PPKn", "Prakarya", "Informatika"};

    @Override public void onCreate() {
        super.onCreate();
        wm = (WindowManager)getSystemService(WINDOW_SERVICE);
        showBubble();
    }

    private int overlayType() {
        return WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
    }

    private void showBubble() {
        if (bubble != null) return;
        TextView b = new TextView(this);
        b.setText("AI");
        b.setTextColor(Color.WHITE);
        b.setTextSize(16);
        b.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF315CE8);
        bg.setCornerRadius(100);
        b.setBackground(bg);
        bubble = b;
        bubbleParams = new WindowManager.LayoutParams(58, 58, overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        bubbleParams.gravity = Gravity.TOP | Gravity.START;
        bubbleParams.x = 20; bubbleParams.y = 220;
        b.setOnTouchListener(new View.OnTouchListener() {
            float downX, downY; int startX, startY; long downAt;
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    downX=e.getRawX(); downY=e.getRawY();
                    startX=bubbleParams.x; startY=bubbleParams.y; downAt=System.currentTimeMillis(); return true;
                }
                if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    bubbleParams.x=startX+(int)(e.getRawX()-downX);
                    bubbleParams.y=startY+(int)(e.getRawY()-downY);
                    wm.updateViewLayout(bubble,bubbleParams); return true;
                }
                if (e.getAction() == MotionEvent.ACTION_UP) {
                    if (System.currentTimeMillis()-downAt < 250 &&
                        Math.abs(e.getRawX()-downX)<10 && Math.abs(e.getRawY()-downY)<10) openPanel();
                    return true;
                }
                return true;
            }
        });
        wm.addView(bubble, bubbleParams);
    }

    private void openPanel() {
        if (panel != null) { closePanel(); return; }
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(22, 18, 22, 18);
        box.setBackgroundColor(0xFFFAFBFF);

        TextView head = new TextView(this);
        head.setText("CBT ASSISTANT  •  MODE LATIHAN");
        head.setTextColor(0xFF17233C); head.setTextSize(16);
        box.addView(head);

        Spinner mode = new Spinner(this);
        String[] modes = {"Otomatis", "Pilih Pelajaran"};
        mode.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, modes));
        box.addView(mode);

        Spinner subject = new Spinner(this);
        subject.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, subjects));
        box.addView(subject);
        mode.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            public void onItemSelected(android.widget.AdapterView<?> p, View v, int pos, long id) {
                subject.setVisibility(pos == 0 ? View.GONE : View.VISIBLE);
            }
            public void onNothingSelected(android.widget.AdapterView<?> p) {}
        });
        subject.setVisibility(View.GONE);

        EditText question = new EditText(this);
        question.setHint("Ketik soal latihan di sini...");
        question.setMinLines(3);
        question.setGravity(Gravity.TOP);
        box.addView(question);

        TextView result = new TextView(this);
        result.setTextColor(0xFF24324B);
        result.setTextSize(14);
        result.setPadding(0, 12, 0, 8);
        box.addView(result);

        Button suggest = new Button(this);
        suggest.setText("Tampilkan demo saran & pembahasan");
        suggest.setOnClickListener(v -> {
            String q = question.getText().toString().trim();
            if (q.isEmpty()) {
                result.setText("Masukkan soal latihan terlebih dahulu.");
            } else {
                String chosen = mode.getSelectedItemPosition()==0 ? "Otomatis" : subject.getSelectedItem().toString();
                result.setText("Mode: " + chosen +
                    "\n\nDemo: soal sudah dimasukkan. AI online/offline belum terhubung pada versi starter ini. " +
                    "Saran jawaban dan pembahasan nyata memerlukan integrasi AI.");
            }
        });
        box.addView(suggest);

        Button close = new Button(this);
        close.setText("Tutup panel");
        close.setOnClickListener(v -> closePanel());
        box.addView(close);

        panel = box;
        panelParams = new WindowManager.LayoutParams(
            Math.min((int)(getResources().getDisplayMetrics().widthPixels * 0.88), 900),
            WindowManager.LayoutParams.WRAP_CONTENT, overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT);
        panelParams.gravity = Gravity.CENTER;
        wm.addView(panel, panelParams);
    }

    private void closePanel() {
        if (panel != null) { wm.removeView(panel); panel = null; }
    }

    @Override public void onDestroy() {
        closePanel();
        if (bubble != null) { wm.removeView(bubble); bubble = null; }
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}
