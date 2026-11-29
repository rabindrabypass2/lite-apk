package com.rabindra.lite;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.ArrayDeque;
import java.util.Random;

/**
 * PlayStore Auto-Clicker style AccessibilityService.
 * Uses AccessibilityService.dispatchGesture() (system-level touch injection)
 * and optionally reads WebView accessibility tree nodes to locate Turnstile checkboxes
 * inside closed Shadow DOM / cross-origin iframes.
 */
public class AutoClickService extends AccessibilityService {

    private static volatile AutoClickService instance;
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());
    private static final Random RANDOM = new Random();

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
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Passive listener; gestures and tree queries are driven on-demand by MainActivity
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
     * Dispatches a single tap gesture at exact screen coordinates via Android Accessibility
     * (API 24+). Uses tiny randomized drift and duration so repeated clicks look human.
     */
    public boolean performTap(float screenX, float screenY, final Runnable onDone) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            return false;
        }
        float jx = (RANDOM.nextFloat() - 0.5f) * 5.0f;
        float jy = (RANDOM.nextFloat() - 0.5f) * 4.0f;
        float sx = screenX + jx;
        float sy = screenY + jy;
        float ex = sx + (RANDOM.nextFloat() - 0.3f) * 2.5f;
        float ey = sy + (RANDOM.nextFloat() - 0.3f) * 2.0f;

        Path path = new Path();
        path.moveTo(sx, sy);
        path.quadTo((sx + ex) * 0.5f + 0.6f, (sy + ey) * 0.5f - 0.4f, ex, ey);
        long durationMs = 70 + RANDOM.nextInt(55);

        return dispatchSingleStroke(path, durationMs, onDone);
    }

    /** Dispatches a gentle finger swipe/scroll gesture via AccessibilityService */
    public boolean performSwipe(float x1, float y1, float x2, float y2, long durationMs, final Runnable onDone) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            return false;
        }
        Path path = new Path();
        path.moveTo(x1, y1);
        path.quadTo((x1 + x2) * 0.5f + 4f, (y1 + y2) * 0.5f, x2, y2);
        return dispatchSingleStroke(path, Math.max(80, durationMs), onDone);
    }

    private boolean dispatchSingleStroke(Path path, long durationMs, final Runnable onDone) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            return false;
        }
        GestureDescription.StrokeDescription stroke =
                new GestureDescription.StrokeDescription(path, 0, durationMs);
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
                if (isCheckboxNode && r.width() < 260 * density && r.height() < 160 * density) {
                    checkboxHit = new float[]{r.centerX(), r.centerY()};
                    // Prefer the checkbox node immediately; clean up remaining nodes and return
                    node.recycle();
                    break;
                }

                if (labelHit == null && (txt.contains("verify you are human")
                        || desc.contains("verify you are human"))) {
                    if (r.width() > 180 * density) {
                        // Whole widget row: checkbox sits ~28dp inside left edge
                        labelHit = new float[]{r.left + 28f * density, r.centerY()};
                    } else {
                        // Label only: checkbox sits ~24dp to the left of text
                        float cx = Math.max(webViewScreenBounds.left + 20f * density, r.left - 24f * density);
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
