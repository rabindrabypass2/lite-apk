package com.rabindra.lite;

import android.content.Context;
import android.util.DisplayMetrics;
import android.view.WindowManager;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.InputStreamReader;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Kernel-level physical touchscreen injector using root `getevent -lp` discovery + `sendevent`
 * on the real `/dev/input/eventX` digitizer node.
 * Produces genuine touchscreen PointerEvent telemetry (touchMajor, pressure, hardware deviceId).
 */
public class HardwareTouch {

    private static final Random RANDOM = new Random();

    private String eventPath = null;
    private int minX = 0, maxX = 0;
    private int minY = 0, maxY = 0;
    private int maxMajor = 0;
    private int maxPressure = 0;
    private boolean hasSlot = false;
    private boolean hasTrackingId = false;
    private boolean hasBtnTouch = false;
    private boolean discovered = false;

    public synchronized boolean isAvailable() {
        return eventPath != null && maxX > 0 && maxY > 0;
    }

    /** Discovers the primary multi-touch digitizer node from `su -c "getevent -lp"`. */
    public synchronized boolean discoverIfNeeded() {
        if (discovered) return isAvailable();
        discovered = true;
        try {
            Process p = Runtime.getRuntime().exec(new String[]{"su", "-c", "getevent -lp"});
            BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line;
            String curDev = null;
            int cMinX = 0, cMaxX = 0, cMinY = 0, cMaxY = 0, cMaxMaj = 0, cMaxPres = 0;
            boolean cSlot = false, cTrack = false, cBtn = false;

            Pattern patBounds = Pattern.compile("min\\s+(-?\\d+),\\s*max\\s+(\\d+)");

            while ((line = br.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.startsWith("add device")) {
                    if (curDev != null && cMaxX >= 400 && cMaxY >= 400) {
                        saveDevice(curDev, cMinX, cMaxX, cMinY, cMaxY, cMaxMaj, cMaxPres, cSlot, cTrack, cBtn);
                        break;
                    }
                    int idx = trimmed.indexOf("/dev/input/");
                    curDev = idx != -1 ? trimmed.substring(idx).trim() : null;
                    cMinX = 0; cMaxX = 0; cMinY = 0; cMaxY = 0; cMaxMaj = 0; cMaxPres = 0;
                    cSlot = false; cTrack = false; cBtn = false;
                } else if (curDev != null) {
                    if (trimmed.contains("BTN_TOUCH") || trimmed.contains("014a")) {
                        cBtn = true;
                    }
                    if (trimmed.contains("ABS_MT_SLOT") || trimmed.contains("002f")) {
                        cSlot = true;
                    }
                    if (trimmed.contains("ABS_MT_TRACKING_ID") || trimmed.contains("0039")) {
                        cTrack = true;
                    }
                    if (trimmed.contains("ABS_MT_POSITION_X") || trimmed.contains("0035")) {
                        Matcher m = patBounds.matcher(trimmed);
                        if (m.find()) {
                            cMinX = Integer.parseInt(m.group(1));
                            cMaxX = Integer.parseInt(m.group(2));
                        }
                    } else if (trimmed.contains("ABS_MT_POSITION_Y") || trimmed.contains("0036")) {
                        Matcher m = patBounds.matcher(trimmed);
                        if (m.find()) {
                            cMinY = Integer.parseInt(m.group(1));
                            cMaxY = Integer.parseInt(m.group(2));
                        }
                    } else if (trimmed.contains("ABS_MT_TOUCH_MAJOR") || trimmed.contains("0030")) {
                        Matcher m = patBounds.matcher(trimmed);
                        if (m.find()) {
                            cMaxMaj = Integer.parseInt(m.group(2));
                        }
                    } else if (trimmed.contains("ABS_MT_PRESSURE") || trimmed.contains("003a")) {
                        Matcher m = patBounds.matcher(trimmed);
                        if (m.find()) {
                            cMaxPres = Integer.parseInt(m.group(2));
                        }
                    }
                }
            }
            if (!isAvailable() && curDev != null && cMaxX >= 400 && cMaxY >= 400) {
                saveDevice(curDev, cMinX, cMaxX, cMinY, cMaxY, cMaxMaj, cMaxPres, cSlot, cTrack, cBtn);
            }
            p.waitFor();
        } catch (Exception ignored) {}
        return isAvailable();
    }

    private void saveDevice(String dev, int mnX, int mxX, int mnY, int mxY,
                            int mxMaj, int mxPres, boolean slot, boolean track, boolean btn) {
        this.eventPath = dev;
        this.minX = mnX;
        this.maxX = mxX;
        this.minY = mnY;
        this.maxY = mxY;
        this.maxMajor = mxMaj;
        this.maxPressure = mxPres;
        this.hasSlot = slot;
        this.hasTrackingId = track;
        this.hasBtnTouch = btn;
    }

    /** Sends a realistic physical finger tap at display pixel (screenX, screenY). */
    public boolean tapScreen(Context ctx, int screenX, int screenY) {
        if (!discoverIfNeeded()) return false;
        try {
            DisplayMetrics dm = new DisplayMetrics();
            WindowManager wm = (WindowManager) ctx.getSystemService(Context.WINDOW_SERVICE);
            if (wm != null) {
                wm.getDefaultDisplay().getRealMetrics(dm);
            } else {
                dm = ctx.getResources().getDisplayMetrics();
            }
            int dispW = dm.widthPixels;
            int dispH = dm.heightPixels;
            if (dispW <= 0 || dispH <= 0) return false;

            float jx = (RANDOM.nextFloat() - 0.5f) * 4.0f;
            float jy = (RANDOM.nextFloat() - 0.5f) * 4.0f;
            float fx = Math.max(0f, Math.min(dispW - 1f, screenX + jx));
            float fy = Math.max(0f, Math.min(dispH - 1f, screenY + jy));

            int rawX = minX + Math.round((fx / dispW) * (maxX - minX + 1));
            int rawY = minY + Math.round((fy / dispH) * (maxY - minY + 1));
            int trackId = 1 + RANDOM.nextInt(5000);
            int major = maxMajor > 0 ? Math.max(4, Math.min(maxMajor, 12 + RANDOM.nextInt(8))) : 0;
            int pressure = maxPressure > 0 ? Math.max(10, Math.min(maxPressure, Math.round(maxPressure * (0.22f + RANDOM.nextFloat() * 0.14f)))) : 0;

            StringBuilder sb = new StringBuilder();
            // Finger down
            if (hasSlot) sb.append("sendevent ").append(eventPath).append(" 3 47 0\n");
            if (hasTrackingId) sb.append("sendevent ").append(eventPath).append(" 3 57 ").append(trackId).append("\n");
            sb.append("sendevent ").append(eventPath).append(" 3 53 ").append(rawX).append("\n");
            sb.append("sendevent ").append(eventPath).append(" 3 54 ").append(rawY).append("\n");
            if (maxMajor > 0) sb.append("sendevent ").append(eventPath).append(" 3 48 ").append(major).append("\n");
            if (maxPressure > 0) sb.append("sendevent ").append(eventPath).append(" 3 58 ").append(pressure).append("\n");
            if (hasBtnTouch) sb.append("sendevent ").append(eventPath).append(" 1 330 1\n");
            if (!hasSlot && !hasTrackingId) sb.append("sendevent ").append(eventPath).append(" 0 2 0\n");
            sb.append("sendevent ").append(eventPath).append(" 0 0 0\n");

            // Micro-settling (~40ms hold with slight contact pressure increase)
            sb.append("usleep 45000 2>/dev/null || sleep 0.05\n");
            int rawX2 = Math.min(maxX, rawX + (RANDOM.nextBoolean() ? 1 : -1));
            int rawY2 = Math.min(maxY, rawY + (RANDOM.nextBoolean() ? 1 : 0));
            sb.append("sendevent ").append(eventPath).append(" 3 53 ").append(rawX2).append("\n");
            sb.append("sendevent ").append(eventPath).append(" 3 54 ").append(rawY2).append("\n");
            if (maxPressure > 0) sb.append("sendevent ").append(eventPath).append(" 3 58 ").append(Math.min(maxPressure, pressure + 6)).append("\n");
            if (!hasSlot && !hasTrackingId) sb.append("sendevent ").append(eventPath).append(" 0 2 0\n");
            sb.append("sendevent ").append(eventPath).append(" 0 0 0\n");

            // Finger release (~40ms later)
            sb.append("usleep 45000 2>/dev/null || sleep 0.05\n");
            if (hasTrackingId) sb.append("sendevent ").append(eventPath).append(" 3 57 -1\n");
            if (hasBtnTouch) sb.append("sendevent ").append(eventPath).append(" 1 330 0\n");
            if (!hasSlot && !hasTrackingId) sb.append("sendevent ").append(eventPath).append(" 0 2 0\n");
            sb.append("sendevent ").append(eventPath).append(" 0 0 0\n");
            sb.append("exit\n");

            Process p = Runtime.getRuntime().exec("su");
            DataOutputStream os = new DataOutputStream(p.getOutputStream());
            os.writeBytes(sb.toString());
            os.flush();
            return p.waitFor() == 0;
        } catch (Exception ignored) {
            return false;
        }
    }
}
