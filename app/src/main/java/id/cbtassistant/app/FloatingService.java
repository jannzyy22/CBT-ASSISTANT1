
package id.cbtassistant.app;

import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class FloatingService extends Service {

    private WindowManager windowManager;
    private LinearLayout floatingLayout;
    private LinearLayout popupLayout;

    @Override
    public void onCreate() {
        super.onCreate();

        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);

        floatingLayout = new LinearLayout(this);
        floatingLayout.setPadding(12, 8, 12, 8);
        floatingLayout.setBackgroundColor(0xFF263A63);

        Button floatingButton = new Button(this);
        floatingButton.setText("CBT");
        floatingButton.setTextColor(0xFFFFFFFF);
        floatingButton.setOnClickListener(v -> showPopup());

        floatingLayout.addView(floatingButton);

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                        ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );

        params.gravity = Gravity.TOP | Gravity.END;
        params.x = 20;
        params.y = 200;

        windowManager.addView(floatingLayout, params);
    }

    private void showPopup() {
        if (popupLayout != null) return;

        popupLayout = new LinearLayout(this);
        popupLayout.setOrientation(LinearLayout.VERTICAL);
        popupLayout.setPadding(24, 20, 24, 20);
        popupLayout.setBackgroundColor(0xFFF4F6FA);

        TextView title = new TextView(this);
        title.setText("CBT ASSISTANT");
        title.setTextSize(20);
        title.setTextColor(0xFF17233C);
        popupLayout.addView(title);

        TextView info = new TextView(this);
        info.setText("Mode belajar dan latihan soal");
        info.setPadding(0, 12, 0, 12);
        popupLayout.addView(info);

        Button manual = new Button(this);
        manual.setText("Masukkan soal latihan");
        manual.setOnClickListener(v ->
                Toast.makeText(this,
                        "Fitur input soal tersedia di versi pengembangan berikutnya.",
                        Toast.LENGTH_SHORT).show()
        );
        popupLayout.addView(manual);

        Button close = new Button(this);
        close.setText("Tutup");
        close.setOnClickListener(v -> closePopup());
        popupLayout.addView(close);

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                        ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );

        params.gravity = Gravity.CENTER;
        windowManager.addView(popupLayout, params);
    }

    private void closePopup() {
        if (popupLayout != null) {
            windowManager.removeView(popupLayout);
            popupLayout = null;
        }
    }

    @Override
    public void onDestroy() {
        closePopup();

        if (floatingLayout != null) {
            windowManager.removeView(floatingLayout);
            floatingLayout = null;
        }

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
