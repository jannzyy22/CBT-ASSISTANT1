
package id.cbtassistant.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

public class StudyFrameOverlay extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF frame = new RectF();

    private float frameWidth = 500f;
    private float frameHeight = 300f;
    private float lastX, lastY;
    private float handleRadius = 24f;
    private boolean moving = false;
    private boolean resizing = false;

    private final ScaleGestureDetector scaleDetector;

    public StudyFrameOverlay(Context context) {
        super(context);

        setLayerType(View.LAYER_TYPE_SOFTWARE, null);

        scaleDetector = new ScaleGestureDetector(
                context,
                new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    @Override
                    public boolean onScale(ScaleGestureDetector detector) {
                        frameWidth *= detector.getScaleFactor();
                        frameHeight *= detector.getScaleFactor();

                        frameWidth = Math.max(120f,
                                Math.min(frameWidth, getWidth() - 20f));
                        frameHeight = Math.max(100f,
                                Math.min(frameHeight, getHeight() - 20f));

                        clampFrame();
                        invalidate();
                        return true;
                    }
                }
        );
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);

        if (frame.isEmpty()) {
            frame.set(
                    (w - frameWidth) / 2f,
                    (h - frameHeight) / 2f,
                    (w + frameWidth) / 2f,
                    (h + frameHeight) / 2f
            );
        }

        clampFrame();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        paint.setColor(Color.GREEN);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(5f);
        canvas.drawRect(frame, paint);

        paint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(frame.right, frame.bottom,
                handleRadius, paint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        scaleDetector.onTouchEvent(event);

        float x = event.getX();
        float y = event.getY();

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                lastX = x;
                lastY = y;

                if (isOnHandle(x, y)) {
                    resizing = true;
                    moving = false;
                    return true;
                }

                if (frame.contains(x, y)) {
                    moving = true;
                    resizing = false;
                    return true;
                }

                return false;

            case MotionEvent.ACTION_MOVE:
                if (resizing) {
                    frame.right = Math.max(frame.left + 120f, x);
                    frame.bottom = Math.max(frame.top + 100f, y);
                    clampFrame();
                    invalidate();
                    return true;
                }

                if (moving) {
                    float dx = x - lastX;
                    float dy = y - lastY;

                    frame.offset(dx, dy);
                    clampFrame();

                    lastX = x;
                    lastY = y;

                    invalidate();
                    return true;
                }
                return false;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                moving = false;
                resizing = false;
                return true;
        }

        return true;
    }

    private boolean isOnHandle(float x, float y) {
        float dx = x - frame.right;
        float dy = y - frame.bottom;

        return dx * dx + dy * dy <= handleRadius * handleRadius * 4;
    }

    private void clampFrame() {
        if (getWidth() <= 0 || getHeight() <= 0) return;

        if (frame.left < 0) {
            frame.offset(-frame.left, 0);
        }

        if (frame.top < 0) {
            frame.offset(0, -frame.top);
        }

        if (frame.right > getWidth()) {
            frame.offset(getWidth() - frame.right, 0);
        }

        if (frame.bottom > getHeight()) {
            frame.offset(0, getHeight() - frame.bottom);
        }

        frameWidth = frame.width();
        frameHeight = frame.height();
    }
    }

