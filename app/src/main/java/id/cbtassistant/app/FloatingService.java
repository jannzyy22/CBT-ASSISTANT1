
package id.cbtassistant.app;

import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

public class FloatingService extends Service {

    private WindowManager wm;
    private TextView robot;
    private LinearLayout panel;
    private WindowManager.LayoutParams bubbleParams;
    private WindowManager.LayoutParams panelParams;

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(radius));
        return bg;
    }

    @Override
    public void onCreate() {
        super.onCreate();

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);

        robot = new TextView(this);
        robot.setText("🤖");
        robot.setTextSize(27);
        robot.setGravity(Gravity.CENTER);
        robot.setBackground(shape(Color.rgb(37, 99, 235), 50));
        robot.setElevation(dp(8));

        bubbleParams = new WindowManager.LayoutParams(
                dp(58), dp(58),
                Build.VERSION.SDK_INT >= 26
                        ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );

        bubbleParams.gravity = Gravity.TOP | Gravity.LEFT;
        bubbleParams.x = 0;
        bubbleParams.y = dp(220);

        robot.setOnTouchListener(new View.OnTouchListener() {
            float startX, startY;
            int initialX, initialY;
            boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        startX = event.getRawX();
                        startY = event.getRawY();
                        initialX = bubbleParams.x;
                        initialY = bubbleParams.y;
                        moved = false;
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        float dx = event.getRawX() - startX;
                        float dy = event.getRawY() - startY;

                        if (Math.abs(dx) > dp(5) || Math.abs(dy) > dp(5)) {
                            moved = true;
                        }

                        if (moved) {
                            bubbleParams.x = Math.max(0, initialX + (int) dx);
                            bubbleParams.y = Math.max(0, initialY + (int) dy);
                            wm.updateViewLayout(robot, bubbleParams);
                        }
                        return true;

                    case MotionEvent.ACTION_UP:
                        if (moved) {
                            int screenWidth = getResources()
                                    .getDisplayMetrics().widthPixels;

                            if (event.getRawX() < screenWidth / 2f) {
                                bubbleParams.x = 0;
                            } else {
                                bubbleParams.x = screenWidth - dp(58);
                            }

                            int maxY = getResources()
                                    .getDisplayMetrics().heightPixels - dp(58);

                            bubbleParams.y = Math.max(0,
                                    Math.min(bubbleParams.y, maxY));

                            wm.updateViewLayout(robot, bubbleParams);
                        } else {
                            showPanel();
                        }
                        return true;
                }
                return false;
            }
        });

        wm.addView(robot, bubbleParams);
    }

    private TextView makeButton(String text) {
        TextView button = new TextView(this);
        button.setText(text);
        button.setTextSize(15);
        button.setTextColor(Color.WHITE);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(12), dp(12), dp(12), dp(12));
        button.setBackground(shape(Color.rgb(37, 99, 235), 12));
        return button;
    }

    private void showPanel() {
        if (panel != null) return;

        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(18), dp(18), dp(18), dp(18));
        panel.setBackground(shape(Color.rgb(24, 32, 50), 20));
        panel.setElevation(dp(12));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("🤖 CBT ASSISTANT");
        title.setTextColor(Color.WHITE);
        title.setTextSize(19);
        title.setLayoutParams(new LinearLayout.LayoutParams(
                0, -2, 1
        ));

        TextView minimize = makeButton("−");
        minimize.setOnClickListener(v -> closePanel());

        TextView close = makeButton("×");
        close.setOnClickListener(v -> closePanel());

        header.addView(title);
        header.addView(minimize);
        header.addView(close);
        panel.addView(header);

        TextView info = new TextView(this);
        info.setText("Mode belajar dan latihan soal");
        info.setTextColor(Color.LTGRAY);
        info.setTextSize(14);
        info.setPadding(0, dp(18), 0, dp(14));
        panel.addView(info);

        TextView input = makeButton("Masukkan soal latihan");
        input.setOnClickListener(v -> {
            android.widget.Toast.makeText(this,
                    "Fitur input soal akan dikembangkan berikutnya.",
                    android.widget.Toast.LENGTH_SHORT).show();
        });

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(-1, -2);
        buttonParams.bottomMargin = dp(10);
        panel.addView(input, buttonParams);

        TextView history = makeButton("Riwayat belajar");
        panel.addView(history, buttonParams);

        panelParams = new WindowManager.LayoutParams(
                dp(310), WindowManager.LayoutParams.WRAP_CONTENT,
                Build.VERSION.SDK_INT >= 26
                        ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );

        panelParams.gravity = Gravity.CENTER;
        wm.addView(panel, panelParams);
    }

    private void closePanel() {
        if (panel != null) {
            wm.removeView(panel);
            panel = null;
        }
    }

    @Override
    public void onDestroy() {
        closePanel();

        if (robot != null) {
            wm.removeView(robot);
            robot = null;
        }

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
    }
