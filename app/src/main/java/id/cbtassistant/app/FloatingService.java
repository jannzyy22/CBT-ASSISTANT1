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
import android.widget.TextView;

public class FloatingService extends Service {
    private WindowManager wm;
    private TextView robot;
    private WindowManager.LayoutParams params;
    private float downX, downY;
    private int startX, startY;
    private boolean dragged = false;

    @Override public void onCreate() {
        super.onCreate();
        wm = (WindowManager)getSystemService(WINDOW_SERVICE);
        robot = new TextView(this);
        robot.setText("🤖");
        robot.setTextSize(25);
        robot.setTextColor(Color.WHITE);
        robot.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.rgb(37,99,235));
        bg.setShape(GradientDrawable.OVAL);
        robot.setBackground(bg);
        int size = dp(58);
        params = new WindowManager.LayoutParams(size, size,
                Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = dp(12);
        params.y = dp(220);
        robot.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    downX = event.getRawX(); downY = event.getRawY();
                    startX = params.x; startY = params.y; dragged = false;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    int dx = (int)(event.getRawX() - downX);
                    int dy = (int)(event.getRawY() - downY);
                    if (Math.abs(dx) > dp(5) || Math.abs(dy) > dp(5)) dragged = true;
                    params.x = Math.max(0, Math.min(startX + dx, getResources().getDisplayMetrics().widthPixels - dp(58)));
                    params.y = Math.max(0, Math.min(startY + dy, getResources().getDisplayMetrics().heightPixels - dp(70)));
                    wm.updateViewLayout(robot, params);
                    return true;
                case MotionEvent.ACTION_UP:
                    if (!dragged) {
                        Intent i = new Intent(this, MainActivity.class);
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(i);
                    } else {
                        int screen = getResources().getDisplayMetrics().widthPixels;
                        params.x = params.x < screen / 2 ? 0 : screen - dp(58);
                        wm.updateViewLayout(robot, params);
                    }
                    return true;
            }
            return false;
        });
        wm.addView(robot, params);
    }

    private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density); }
    @Override public void onDestroy() {
        if (robot != null && robot.isAttachedToWindow()) wm.removeView(robot);
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}
