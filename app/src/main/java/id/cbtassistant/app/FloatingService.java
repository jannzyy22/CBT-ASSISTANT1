
package id.cbtassistant.app;

import android.app.Service;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

public class FloatingService extends Service {

    private WindowManager wm;

    private FrameLayout frameRoot;
    private TextView bubble;

    private WindowManager.LayoutParams frameParams;
    private WindowManager.LayoutParams bubbleParams;

    private TextView title;

    private int frameWidth;
    private int frameHeight;

    private float downX;
    private float downY;
    private int startX;
    private int startY;

    private static final int MIN_WIDTH = 150;
    private static final int MIN_HEIGHT = 120;

    @Override
    public void onCreate() {
        super.onCreate();

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);

        frameWidth = dp(260);
        frameHeight = dp(190);

        createFrame();
        showFrame();
    }

    private int windowType() {
        if (Build.VERSION.SDK_INT >= 26) {
            return WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        }
        return WindowManager.LayoutParams.TYPE_PHONE;
    }

    private WindowManager.LayoutParams createParams(
            int width, int height) {

        WindowManager.LayoutParams p =
                new WindowManager.LayoutParams(
                        width,
                        height,
                        windowType(),
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                        PixelFormat.TRANSLUCENT
                );

        p.gravity = Gravity.TOP | Gravity.START;
        return p;
    }

    private void createFrame() {

        frameRoot = new FrameLayout(this);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);

        GradientDrawable panelBackground = new GradientDrawable();
        panelBackground.setColor(Color.TRANSPARENT);
        panelBackground.setCornerRadius(dp(5));
        panel.setBackground(panelBackground);

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setBackgroundColor(Color.rgb(25, 75, 45));

        title = makeControl("BINGKAI");
        title.setTextSize(12);
        title.setGravity(Gravity.CENTER);
        title.setOnTouchListener((v, event) -> moveFrame(event));

        toolbar.addView(
                title,
                new LinearLayout.LayoutParams(0, dp(40), 1f)
        );

        TextView minus = makeControl("−");
        toolbar.addView(minus, controlParams());
        minus.setOnClickListener(v -> resizeFrame(-1));

        TextView plus = makeControl("+");
        toolbar.addView(plus, controlParams());
        plus.setOnClickListener(v -> resizeFrame(1));

        TextView open = makeControl("BUKA");
        toolbar.addView(open, controlParams());
        open.setOnClickListener(v -> {
            Intent intent = new Intent(
                    this,
                    MainActivity.class
            );
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        });

        TextView hide = makeControl("×");
        toolbar.addView(hide, controlParams());
        hide.setOnClickListener(v -> hideFrame());

        panel.addView(
                toolbar,
                new LinearLayout.LayoutParams(
                        -1,
                        dp(40)
                )
        );

        FrameView drawing = new FrameView();

        panel.addView(
                drawing,
                new LinearLayout.LayoutParams(
                        -1,
                        0,
                        1f
                )
        );

        frameRoot.addView(
                panel,
                new FrameLayout.LayoutParams(-1, -1)
        );

        frameParams = createParams(
                frameWidth,
                frameHeight
        );

        frameParams.x = dp(12);
        frameParams.y = dp(180);
    }

    private void showFrame() {

        try {
            if (bubble != null && bubble.isAttachedToWindow()) {
                wm.removeView(bubble);
            }

            if (frameRoot != null &&
                    !frameRoot.isAttachedToWindow()) {
                wm.addView(frameRoot, frameParams);
            }

        } catch (Exception e) {
            stopSelf();
        }
    }

    private void hideFrame() {

        try {
            if (frameRoot != null &&
                    frameRoot.isAttachedToWindow()) {
                wm.removeView(frameRoot);
            }

            createBubble();

            if (!bubble.isAttachedToWindow()) {
                wm.addView(bubble, bubbleParams);
            }

        } catch (Exception ignored) {
        }
    }

    private void createBubble() {

        if (bubble != null) return;

        bubble = new TextView(this);
        bubble.setText("□");
        bubble.setTextSize(26);
        bubble.setTextColor(Color.WHITE);
        bubble.setGravity(Gravity.CENTER);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.rgb(25, 150, 70));
        bg.setShape(GradientDrawable.OVAL);
        bubble.setBackground(bg);

        bubbleParams = createParams(dp(55), dp(55));
        bubbleParams.x = dp(12);
        bubbleParams.y = dp(220);

        bubble.setOnClickListener(v -> showFrame());
    }

    private void resizeFrame(int direction) {

        int step = dp(25);

        int maxWidth =
                getResources().getDisplayMetrics().widthPixels - dp(20);

        int maxHeight =
                getResources().getDisplayMetrics().heightPixels - dp(100);

        frameWidth = Math.max(
                dp(MIN_WIDTH),
                Math.min(maxWidth, frameWidth + direction * step)
        );

        frameHeight = Math.max(
                dp(MIN_HEIGHT),
                Math.min(maxHeight, frameHeight + direction * step)
        );

        frameParams.width = frameWidth;
        frameParams.height = frameHeight;

        try {
            if (frameRoot.isAttachedToWindow()) {
                wm.updateViewLayout(frameRoot, frameParams);
            }
        } catch (Exception ignored) {
        }
    }

    private boolean moveFrame(MotionEvent event) {

        switch (event.getAction()) {

            case MotionEvent.ACTION_DOWN:
                downX = event.getRawX();
                downY = event.getRawY();

                startX = frameParams.x;
                startY = frameParams.y;

                return true;

            case MotionEvent.ACTION_MOVE:

                int dx = (int) (event.getRawX() - downX);
                int dy = (int) (event.getRawY() - downY);

                int screenWidth =
                        getResources().getDisplayMetrics().widthPixels;

                int screenHeight =
                        getResources().getDisplayMetrics().heightPixels;

                frameParams.x = Math.max(
                        0,
                        Math.min(
                                startX + dx,
                                screenWidth - frameWidth
                        )
                );

                frameParams.y = Math.max(
                        0,
                        Math.min(
                                startY + dy,
                                screenHeight - frameHeight
                        )
                );

                try {
                    wm.updateViewLayout(frameRoot, frameParams);
                } catch (Exception ignored) {
                }

                return true;

            case MotionEvent.ACTION_UP:
                return true;
        }

        return false;
    }

    private TextView makeControl(String text) {

        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(Color.WHITE);
        view.setTextSize(14);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(5), 0, dp(5), 0);

        return view;
    }

    private LinearLayout.LayoutParams controlParams() {
        return new LinearLayout.LayoutParams(
                dp(42),
                dp(40)
        );
    }

    private int dp(int value) {
        return (int) (
                value * getResources()
                        .getDisplayMetrics().density + 0.5f
        );
    }

    private class FrameView extends View {

        private final Paint paint = new Paint(
                Paint.ANTI_ALIAS_FLAG
        );

        FrameView() {
            super(FloatingService.this);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            paint.setColor(Color.GREEN);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(3));

            float inset = dp(5);

            RectF rect = new RectF(
                    inset,
                    inset,
                    getWidth() - inset,
                    getHeight() - inset
            );

            canvas.drawRect(rect, paint);

            paint.setStrokeWidth(dp(5));

            float corner = dp(22);

            canvas.drawLine(
                    rect.left, rect.top,
                    rect.left + corner, rect.top,
                    paint
            );

            canvas.drawLine(
                    rect.left, rect.top,
                    rect.left, rect.top + corner,
                    paint
            );

            canvas.drawLine(
                    rect.right, rect.top,
                    rect.right - corner, rect.top,
                    paint
            );

            canvas.drawLine(
                    rect.right, rect.top,
                    rect.right, rect.top + corner,
                    paint
            );

            canvas.drawLine(
                    rect.left, rect.bottom,
                    rect.left + corner, rect.bottom,
                    paint
            );

            canvas.drawLine(
                    rect.left, rect.bottom,
                    rect.left, rect.bottom - corner,
                    paint
            );

            canvas.drawLine(
                    rect.right, rect.bottom,
                    rect.right - corner, rect.bottom,
                    paint
            );

            canvas.drawLine(
                    rect.right, rect.bottom,
                    rect.right, rect.bottom - corner,
                    paint
            );
        }
    }

    @Override
    public void onDestroy() {

        try {
            if (frameRoot != null &&
                    frameRoot.isAttachedToWindow()) {
                wm.removeView(frameRoot);
            }

            if (bubble != null &&
                    bubble.isAttachedToWindow()) {
                wm.removeView(bubble);
            }

        } catch (Exception ignored) {
        }

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
            }
