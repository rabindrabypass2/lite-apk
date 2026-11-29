package com.rabindra.lite;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.ArrayDeque;

/**
 * PlayStore Auto-Clicker style AccessibilityService.
 * Uses single-point stationary AccessibilityService.dispatchGesture() (exact PlayStore method)
 * and flashes a non-touchable TYPE_ACCESSIBILITY_OVERLAY ring at the exact tapped pixel.
 */
public class AutoClickService extends AccessibilityService {

    private static volatile AutoClickService instance;
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());
    private WindowManager windowManager;

    public static AutoClickService getInstance() {
        return instance;
    }

    public static boolean isConnected() {
        return instance != null;
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Passive; taps and node lookups are driven on-demand by MainActivity
    }

    @Override
    public void onInterrupt() {
        // Required override
    }

    @Override
    public boolean onUnbind(Intent intent) {
        instance = null;
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        instance = null;
        super.onDestroy();
    }

    /**
     * Exact PlayStore Auto-Clicker tap:
     * Single-point Path.moveTo(x, y) with 45ms StrokeDescription via dispatchGesture().
     * No drag/swipe path so Turnstile registers a clean stationary finger tap.
     */
    public boolean performTap(float screenX, float screenY, final Runnable onDone) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            return false;
        }
        showTapIndicator(Math.round(screenX), Math.round(screenY));

        Path path = new Path();
        path.moveTo(screenX, screenY);

        GestureDescription.StrokeDescription stroke =
                new GestureDescription.StrokeDescription(path, 0, 45);
        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(stroke)
                .build();

        return dispatchGesture(gesture, new GestureResultCallback() {
            @Override
            public void onCompleted(GestureDescription gestureDescription) {
                if (onDone != null) mainHandler.post(onDone);
            }

            @Override
            public void onCancelled(GestureDescription gestureDescription) {
                if (onDone != null) mainHandler.post(onDone);
            }
        }, mainHandler);
    }

    /** Flashes a brief non-touchable ring at (screenX, screenY) in TYPE_ACCESSIBILITY_OVERLAY */
    private void showTapIndicator(final int screenX, final int screenY) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP_MR1 || windowManager == null) return;
        mainHandler.post(() -> {
            try {
                final float density = getResources().getDisplayMetrics().density;
                final int sizePx = Math.round(36f * density);
                final View dot = new View(AutoClickService.this) {
                    private final Paint pFill = new Paint(Paint.ANTI_ALIAS_FLAG);
                    private final Paint pStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
                    {
                        pFill.setColor(Color.argb(90, 0, 230, 118));
                        pFill.setStyle(Paint.Style.FILL);
                        pStroke.setColor(Color.rgb(0, 230, 118));
                        pStroke.setStyle(Paint.Style.STROKE);
                        pStroke.setStrokeWidth(2.5f * density);
                    }
                    @Override
                    protected void onDraw(Canvas canvas) {
                        float r = getWidth() * 0.42f;
                        canvas.drawCircle(getWidth() / 2f, getHeight() / 2f, r, pFill);
                        canvas.drawCircle(getWidth() / 2f, getHeight() / 2f, r, pStroke);
                    }
                };

                WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                        sizePx, sizePx,
                        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                                | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                        PixelFormat.TRANSLUCENT);
                lp.gravity = Gravity.TOP | Gravity.START;
                lp.x = screenX - sizePx / 2;
                lp.y = screenY - sizePx / 2;

                windowManager.addView(dot, lp);
                mainHandler.postDelayed(() -> {
                    try {
                        windowManager.removeView(dot);
                    } catch (Exception ignored) {}
                }, 450);
            } catch (Exception ignored) {}
        });
    }

    /**
     * Walks the live Accessibility node tree (which pierces closed Shadow DOM & cross-origin
     * iframes in WebView) to find the Turnstile checkbox bounds in physical screen pixels.
     */
    public float[] findTurnstileCheckboxCenter(Rect webViewScreenBounds, float density) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return null;

        float[] checkboxHit = null;
        float[] labelHit = null;

        ArrayDeque<AccessibilityNodeInfo> queue = new ArrayDeque<>();
        queue.add(root);
        int visited = 0;

        while (!queue.isEmpty() && visited < 400) {
            AccessibilityNodeInfo node = queue.poll();
            if (node == null) continue;
            visited++;

            Rect r = new Rect();
            node.getBoundsInScreen(r);
            boolean inWebView = Rect.intersects(webViewScreenBounds, r)
                    && r.width() > 8 && r.height() > 8;

            if (inWebView) {
                CharSequence clsCs = node.getClassName();
                String cls = clsCs != null ? clsCs.toString() : "";
                String txt = node.getText() != null ? node.getText().toString().toLowerCase() : "";
                String desc = node.getContentDescription() != null
                        ? node.getContentDescription().toString().toLowerCase() : "";

                boolean isCheckboxNode = cls.contains("CheckBox") || node.isCheckable();
                if (isCheckboxNode && r.width() <= 90 * density && r.height() <= 90 * density) {
                    checkboxHit = new float[]{r.centerX(), r.centerY()};
                    node.recycle();
                    break;
                }

                if (labelHit == null && (txt.contains("verify you are human")
                        || desc.contains("verify you are human"))) {
                    if (r.width() >= 240 * density && r.width() <= 360 * density
                            && r.height() >= 45 * density && r.height() <= 105 * density) {
                        // Exact Turnstile widget container: checkbox center sits ~29dp from box left
                        labelHit = new float[]{r.left + 29f * density, r.centerY()};
                    } else if (r.width() < 240 * density && r.height() <= 70 * density) {
                        // Label text node: checkbox sits ~24dp to the left of the text start
                        float cx = Math.max(webViewScreenBounds.left + 28f * density, r.left - 24f * density);
                        labelHit = new float[]{cx, r.centerY()};
                    }
                }
            }

            int childCount = node.getChildCount();
            for (int i = 0; i < childCount; i++) {
                AccessibilityNodeInfo child = node.getChild(i);
                if (child != null) {
                    queue.add(child);
                }
            }
            node.recycle();
        }

        while (!queue.isEmpty()) {
            AccessibilityNodeInfo rem = queue.poll();
            if (rem != null) rem.recycle();
        }

        return checkboxHit != null ? checkboxHit : labelHit;
    }
}
