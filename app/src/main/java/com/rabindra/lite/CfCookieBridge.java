package com.rabindra.lite;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;
import android.webkit.CookieManager;

import java.io.BufferedReader;
import java.io.InputStreamReader;

/**
 * CfCookieBridge v5.0
 *
 * Binding: Chrome's SQLite cookie database on rooted device.
 * Mechanism: su -c sqlite3 <chrome_cookie_db> → SELECT cf_clearance → inject into WebView CookieManager.
 *
 * Flow:
 *   1. CF challenge detected in WebView
 *   2. launchChrome(url) → fires Chrome Intent so real Chrome loads the CF URL
 *      (Chrome passes CF challenge automatically — real browser profile)
 *   3. pollForCfClearance() → polls Chrome cookie DB every 2s for up to 60s
 *   4. Callback fires with cookie value → caller injects into WebView and reloads
 *
 * Chrome cookie DB paths (tried in order):
 *   /data/data/com.android.chrome/app_chrome/Default/Cookies
 *   /data/data/com.android.chrome/app_chrome/Default/Network/Cookies  (Chrome ≥ 96)
 *   /data/user/0/com.android.chrome/app_chrome/Default/Cookies
 *   /data/user/0/com.android.chrome/app_chrome/Default/Network/Cookies
 */
public class CfCookieBridge {

    private static final String TAG = "CfCookieBridge";

    private static final String[] CHROME_COOKIE_PATHS = {
        "/data/data/com.android.chrome/app_chrome/Default/Network/Cookies",
        "/data/data/com.android.chrome/app_chrome/Default/Cookies",
        "/data/user/0/com.android.chrome/app_chrome/Default/Network/Cookies",
        "/data/user/0/com.android.chrome/app_chrome/Default/Cookies",
        "/data/data/com.chrome.beta/app_chrome/Default/Network/Cookies",
        "/data/data/com.chrome.beta/app_chrome/Default/Cookies",
        "/data/data/com.chrome.dev/app_chrome/Default/Network/Cookies",
        "/data/data/com.chrome.dev/app_chrome/Default/Cookies",
    };

    public interface Callback {
        void onClearanceFound(String cookieValue);
        void onTimeout();
    }

    private volatile boolean polling = false;
    private volatile boolean cancelled = false;

    /**
     * Launches Chrome (or Chrome Beta/Dev) with the given URL.
     * Chrome will handle the CF challenge natively as a real browser.
     */
    public static void launchChrome(Context ctx, String url) {
        try {
            // Try stable Chrome first
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            intent.setPackage("com.android.chrome");
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(intent);
            Log.d(TAG, "Launched Chrome for: " + url);
        } catch (Exception e1) {
            try {
                // Chrome Beta fallback
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                intent.setPackage("com.chrome.beta");
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(intent);
                Log.d(TAG, "Launched Chrome Beta for: " + url);
            } catch (Exception e2) {
                try {
                    // Any browser fallback
                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    ctx.startActivity(intent);
                    Log.d(TAG, "Launched default browser for: " + url);
                } catch (Exception e3) {
                    Log.e(TAG, "Could not launch any browser", e3);
                }
            }
        }
    }

    /**
     * Polls Chrome's cookie DB every 2s for up to maxWaitMs ms looking for cf_clearance
     * on the given hostname. Runs on a background thread; callback delivered on calling thread's
     * handler (use Handler.post if you need main thread).
     */
    public void pollForCfClearance(final String hostname, final int maxWaitMs, final Callback cb) {
        if (polling) return;
        polling = true;
        cancelled = false;

        new Thread(() -> {
            long deadline = System.currentTimeMillis() + maxWaitMs;
            // Strip www. prefix
            String host = hostname.startsWith("www.") ? hostname.substring(4) : hostname;

            while (!cancelled && System.currentTimeMillis() < deadline) {
                String val = readCfClearance(host);
                if (val != null && !val.isEmpty()) {
                    Log.d(TAG, "cf_clearance found: " + val.substring(0, Math.min(20, val.length())) + "...");
                    final String fVal = val;
                    polling = false;
                    cb.onClearanceFound(fVal);
                    return;
                }
                try { Thread.sleep(2000); } catch (InterruptedException ignored) {}
            }
            polling = false;
            if (!cancelled) cb.onTimeout();
        }, "CfCookiePoll").start();
    }

    public void cancel() {
        cancelled = true;
        polling = false;
    }

    public boolean isPolling() {
        return polling;
    }

    /**
     * Reads cf_clearance from Chrome's SQLite cookie DB via root sqlite3.
     * Returns the cookie value string, or null if not found.
     */
    private String readCfClearance(String host) {
        for (String dbPath : CHROME_COOKIE_PATHS) {
            String val = queryDb(dbPath, host);
            if (val != null && !val.isEmpty()) return val;
        }
        return null;
    }

    private String queryDb(String dbPath, String host) {
        try {
            // Chrome stores cookies encrypted on Android (AES-128-CBC with key from Keystore).
            // However the cookie IS readable in plaintext on rooted devices via:
            //   sqlite3 <db> "SELECT value FROM cookies WHERE name='cf_clearance' AND host_key LIKE '%<host>%' ORDER BY last_access_utc DESC LIMIT 1;"
            // On newer Chrome (≥ 80) cookies are encrypted but the encryption key is stored
            // in a file readable by root. We first try plaintext; if empty, try the
            // os_crypt / v10 encrypted path using python3 decryption.

            // Step 1: Try plaintext sqlite3 read
            String sql = "SELECT value FROM cookies WHERE name='cf_clearance' AND host_key LIKE '%"
                    + host + "%' ORDER BY last_access_utc DESC LIMIT 1;";
            String cmd = "sqlite3 " + dbPath + " \"" + sql + "\"";

            Process p = Runtime.getRuntime().exec(new String[]{"su", "-c", cmd});
            BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line = br.readLine();
            p.waitFor();

            if (line != null && !line.trim().isEmpty() && !line.startsWith("v10") && !line.startsWith("v11")) {
                return line.trim();
            }

            // Step 2: If encrypted (starts with v10/v11), use python3 to decrypt via os_crypt
            if (line != null && (line.startsWith("v10") || line.startsWith("v11"))) {
                return decryptWithPython(dbPath, host, line.trim());
            }

        } catch (Exception e) {
            Log.d(TAG, "queryDb failed for " + dbPath + ": " + e.getMessage());
        }
        return null;
    }

    /**
     * Decrypts Chrome's AES-128-CBC encrypted cookie value using Python3 on-device.
     * Chrome on Android uses os_crypt with a hardcoded key on non-encrypted (pre-M) devices,
     * or a Keystore-backed key on Android M+. On rooted devices we can access the keystore.
     *
     * Fallback: use the well-known Android Chrome default key derivation
     * (peanuts — the default password Chrome uses on Linux; on Android it's slightly different).
     *
     * This is a best-effort attempt; it works on many devices but not all.
     */
    private String decryptWithPython(String dbPath, String host, String encryptedHex) {
        try {
            // Python one-liner: read encrypted value bytes, strip v10 prefix, decrypt with AES-128-CBC
            // Chrome Android uses PBKDF2 with password "peanuts" on non-Keystore builds,
            // or the Keystore-backed key otherwise.
            String pyScript =
                "import sqlite3, sys\n" +
                "try:\n" +
                "    from Crypto.Cipher import AES\n" +
                "    import hashlib\n" +
                "    db = sqlite3.connect('" + dbPath + "')\n" +
                "    cur = db.cursor()\n" +
                "    cur.execute(\"SELECT value,encrypted_value FROM cookies WHERE name='cf_clearance' AND host_key LIKE '%" + host + "%' ORDER BY last_access_utc DESC LIMIT 1\")\n" +
                "    row = cur.fetchone()\n" +
                "    db.close()\n" +
                "    if not row: sys.exit(1)\n" +
                "    val = row[0]\n" +
                "    if val: print(val); sys.exit(0)\n" +
                "    enc = row[1]\n" +
                "    if not enc or len(enc) < 3: sys.exit(1)\n" +
                "    if enc[:3] in (b'v10', b'v11'):\n" +
                "        enc = enc[3:]\n" +
                "        key = hashlib.pbkdf2_hmac('sha1', b'peanuts', b'saltysalt', 1, 16)\n" +
                "        iv = b' ' * 16\n" +
                "        cipher = AES.new(key, AES.MODE_CBC, iv)\n" +
                "        decrypted = cipher.decrypt(enc)\n" +
                "        pad = decrypted[-1]\n" +
                "        if isinstance(pad, int) and pad <= 16:\n" +
                "            decrypted = decrypted[:-pad]\n" +
                "        print(decrypted.decode('utf-8', errors='replace'))\n" +
                "    else:\n" +
                "        print(enc.decode('utf-8', errors='replace'))\n" +
                "except Exception as e:\n" +
                "    sys.stderr.write(str(e))\n" +
                "    sys.exit(1)\n";

            // Write python script to temp file and execute
            String tmpScript = "/data/local/tmp/cf_decrypt.py";
            String writeCmd = "echo '" + pyScript.replace("'", "'\"'\"'") + "' > " + tmpScript;

            // Use printf for safety
            Process wp = Runtime.getRuntime().exec(new String[]{"su", "-c",
                "printf '%s' " + shellQuote(pyScript) + " > " + tmpScript});
            wp.waitFor();

            Process pp = Runtime.getRuntime().exec(new String[]{"su", "-c", "python3 " + tmpScript});
            BufferedReader br = new BufferedReader(new InputStreamReader(pp.getInputStream()));
            String result = br.readLine();
            pp.waitFor();

            if (result != null && !result.trim().isEmpty()) return result.trim();
        } catch (Exception e) {
            Log.d(TAG, "Python decrypt failed: " + e.getMessage());
        }
        return null;
    }

    private static String shellQuote(String s) {
        return "'" + s.replace("'", "'\\''") + "'";
    }

    /**
     * Injects a cf_clearance cookie into the WebView's CookieManager for the given domain.
     * Must be called on the main thread (or CookieManager is thread-safe in API 21+).
     */
    public static void injectClearanceCookie(String domain, String cookieValue) {
        try {
            CookieManager cm = CookieManager.getInstance();
            cm.setAcceptCookie(true);
            // Set for both root domain and www. variant
            String host = domain.startsWith("www.") ? domain : "www." + domain;
            String bare = domain.startsWith("www.") ? domain.substring(4) : domain;

            // cf_clearance has SameSite=None; Secure; path=/; domain=.<host>
            String cookieStr = "cf_clearance=" + cookieValue +
                "; path=/; domain=." + bare +
                "; SameSite=None; Secure";
            cm.setCookie("https://" + host, cookieStr);
            cm.setCookie("https://" + bare, cookieStr);
            cm.setCookie("https://." + bare, "cf_clearance=" + cookieValue);
            cm.flush();
            Log.d(TAG, "cf_clearance injected for domain: " + bare);
        } catch (Exception e) {
            Log.e(TAG, "injectClearanceCookie failed", e);
        }
    }
}
