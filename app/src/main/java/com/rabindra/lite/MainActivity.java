package com.rabindra.lite;



import android.annotation.SuppressLint;

import android.content.Context;

import android.content.Intent;

import android.graphics.Bitmap;

import android.graphics.Color;

import android.graphics.Rect;

import android.net.http.SslError;

import android.os.Bundle;

import android.os.Handler;

import android.os.Looper;

import android.os.PowerManager;

import android.provider.Settings;

import android.text.TextUtils;

import android.view.View;

import android.webkit.ConsoleMessage;

import android.webkit.CookieManager;

import android.webkit.JsPromptResult;

import android.webkit.JsResult;

import android.webkit.SslErrorHandler;

import android.webkit.WebChromeClient;

import android.webkit.WebResourceError;

import android.webkit.WebResourceRequest;

import android.webkit.WebSettings;

import android.webkit.WebStorage;

import android.webkit.WebView;

import android.webkit.WebViewClient;

import android.widget.Button;

import android.widget.ProgressBar;

import android.widget.TextView;

import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import androidx.webkit.WebSettingsCompat;

import androidx.webkit.WebViewFeature;

import java.util.Collections;



import java.io.BufferedReader;

import java.io.DataOutputStream;

import java.io.InputStreamReader;

import java.net.HttpURLConnection;

import java.net.URL;

import java.util.Random;



public class MainActivity extends AppCompatActivity {



    private WebView webView;

    private Button btnAirplane;

    private Button btnReload;

    private TextView tvStatus;

    private TextView tvIp;

    private ProgressBar progressBar;

    private PowerManager.WakeLock wakeLock;



    private static final String TARGET_URL = "https://liteshort.com/TnpiIDW4";

    private static final Random RANDOM = new Random();



    // Paired Per-Cycle Device Profiles (UA + CPU + RAM + GPU) so every IP rotation gets a unique browser fingerprint
    private static class DeviceProfile {
        final String ua;
        final int cores;
        final int memGb;
        final String gpuVendor;
        final String gpuRenderer;
        DeviceProfile(String ua, int cores, int memGb, String gpuVendor, String gpuRenderer) {
            this.ua = ua;
            this.cores = cores;
            this.memGb = memGb;
            this.gpuVendor = gpuVendor;
            this.gpuRenderer = gpuRenderer;
        }
    }

    private static final DeviceProfile[] DEVICE_PROFILES = new DeviceProfile[]{
        // Flagship & Upper Mid-Range
        new DeviceProfile("Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.135 Mobile Safari/537.36", 8, 12, "ARM", "Mali-G715"),
        new DeviceProfile("Mozilla/5.0 (Linux; Android 14; SM-S928B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.135 Mobile Safari/537.36", 8, 12, "Qualcomm", "Adreno (TM) 750"),
        new DeviceProfile("Mozilla/5.0 (Linux; Android 14; CPH2581) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.86 Mobile Safari/537.36", 8, 16, "Qualcomm", "Adreno (TM) 750"),
        new DeviceProfile("Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.86 Mobile Safari/537.36", 8, 8, "ARM", "Mali-G710 MC10"),
        new DeviceProfile("Mozilla/5.0 (Linux; Android 13; SM-G998B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.6723.102 Mobile Safari/537.36", 8, 12, "ARM", "Mali-G78 MP14"),
        new DeviceProfile("Mozilla/5.0 (Linux; Android 14; NE2215) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.135 Mobile Safari/537.36", 8, 8, "Qualcomm", "Adreno (TM) 730"),
        new DeviceProfile("Mozilla/5.0 (Linux; Android 13; 2211133G) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.6723.102 Mobile Safari/537.36", 8, 8, "Qualcomm", "Adreno (TM) 740"),
        new DeviceProfile("Mozilla/5.0 (Linux; Android 14; CPH2449) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.135 Mobile Safari/537.36", 8, 16, "Qualcomm", "Adreno (TM) 740"),
        // Samsung A / M / F Series
        new DeviceProfile("Mozilla/5.0 (Linux; Android 14; SM-A556B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.6723.102 Mobile Safari/537.36", 8, 8, "Samsung", "Samsung Xclipse 530"),
        new DeviceProfile("Mozilla/5.0 (Linux; Android 14; SM-A546E) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.86 Mobile Safari/537.36", 8, 8, "ARM", "Mali-G68 MP5"),
        new DeviceProfile("Mozilla/5.0 (Linux; Android 14; SM-M346B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.6723.86 Mobile Safari/537.36", 8, 6, "ARM", "Mali-G68 MP4"),
        new DeviceProfile("Mozilla/5.0 (Linux; Android 13; SM-M146B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/129.0.6668.100 Mobile Safari/537.36", 8, 6, "ARM", "Mali-G68 MP2"),
        new DeviceProfile("Mozilla/5.0 (Linux; Android 14; SM-E546B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.6723.102 Mobile Safari/537.36", 8, 8, "ARM", "Mali-G68 MP5"),
        new DeviceProfile("Mozilla/5.0 (Linux; Android 14; SM-A156E) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.86 Mobile Safari/537.36", 8, 6, "ARM", "Mali-G57 MC2"),
        // Redmi / Xiaomi / POCO
        new DeviceProfile("Mozilla/5.0 (Linux; Android 14; 23090RA98G) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.135 Mobile Safari/537.36", 8, 8, "ARM", "Mali-G615 MC6"),
        new DeviceProfile("Mozilla/5.0 (Linux; Android 14; 2311DRK48I) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.135 Mobile Safari/537.36", 8, 12, "ARM", "Mali-G615 MC6"),
        new DeviceProfile("Mozilla/5.0 (Linux; Android 14; 23049PCD8I) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.6723.102 Mobile Safari/537.36", 8, 8, "Qualcomm", "Adreno (TM) 725"),
        new DeviceProfile("Mozilla/5.0 (Linux; Android 13; 2201116PI) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/129.0.6668.100 Mobile Safari/537.36", 8, 6, "Qualcomm", "Adreno (TM) 619"),
        new DeviceProfile("Mozilla/5.0 (Linux; Android 14; 23076RN4BI) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.6723.86 Mobile Safari/537.36", 8, 6, "Qualcomm", "Adreno (TM) 613"),
        // Vivo / iQOO
        new DeviceProfile("Mozilla/5.0 (Linux; Android 14; V2319) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.135 Mobile Safari/537.36", 8, 8, "Qualcomm", "Adreno (TM) 740"),
        new DeviceProfile("Mozilla/5.0 (Linux; Android 14; I2219) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.86 Mobile Safari/537.36", 8, 8, "Qualcomm", "Adreno (TM) 644"),
        new DeviceProfile("Mozilla/5.0 (Linux; Android 14; V2250) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.6723.102 Mobile Safari/537.36", 8, 8, "ARM", "Mali-G610 MC6"),
        // Realme / OnePlus Nord / OPPO
        new DeviceProfile("Mozilla/5.0 (Linux; Android 14; RMX3840) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.6723.86 Mobile Safari/537.36", 8, 12, "Qualcomm", "Adreno (TM) 735"),
        new DeviceProfile("Mozilla/5.0 (Linux; Android 14; RMX3771) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.6723.102 Mobile Safari/537.36", 8, 8, "ARM", "Mali-G68 MC4"),
        new DeviceProfile("Mozilla/5.0 (Linux; Android 14; CPH2613) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.135 Mobile Safari/537.36", 8, 8, "Qualcomm", "Adreno (TM) 732"),
        new DeviceProfile("Mozilla/5.0 (Linux; Android 13; CPH2493) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/129.0.6668.100 Mobile Safari/537.36", 8, 8, "Qualcomm", "Adreno (TM) 642L"),
        // Nothing / Motorola / Infinix / Tecno
        new DeviceProfile("Mozilla/5.0 (Linux; Android 14; A065) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.135 Mobile Safari/537.36", 8, 12, "Qualcomm", "Adreno (TM) 730"),
        new DeviceProfile("Mozilla/5.0 (Linux; Android 14; motorola edge 50 pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.135 Mobile Safari/537.36", 8, 12, "Qualcomm", "Adreno (TM) 720"),
        new DeviceProfile("Mozilla/5.0 (Linux; Android 14; Infinix X6850) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.6723.86 Mobile Safari/537.36", 8, 8, "ARM", "Mali-G57 MC2"),
        new DeviceProfile("Mozilla/5.0 (Linux; Android 13; TECNO CK7n) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/129.0.6668.100 Mobile Safari/537.36", 8, 8, "ARM", "Mali-G57 MC2")
    };

    private int lastProfileIdx = -1;
    private volatile DeviceProfile activeProfile = DEVICE_PROFILES[0];
    private volatile String activeUa = DEVICE_PROFILES[0].ua;
    private volatile String currentSpoofJs = "";

    private String getRealWebViewChromeVersion() {
        try {
            String defUa = WebSettings.getDefaultUserAgent(this);
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("Chrome/(\\d+\\.\\d+\\.\\d+\\.\\d+)").matcher(defUa);
            if (m.find()) return m.group(1);
        } catch (Exception ignored) {}
        return "131.0.6778.135";
    }

    private String getRealWebViewCleanUa() {
        try {
            String baseUa = WebSettings.getDefaultUserAgent(this);
            return baseUa.replace("; wv", "").replaceAll("Version/\\d+\\.\\d+\\s*", "").replaceAll("\\s{2,}", " ").trim();
        } catch (Exception ignored) {}
        return DEVICE_PROFILES[0].ua;
    }

    private void rotateDeviceProfile() {
        int nextIdx = RANDOM.nextInt(DEVICE_PROFILES.length);
        if (DEVICE_PROFILES.length > 1 && nextIdx == lastProfileIdx) {
            nextIdx = (nextIdx + 1 + RANDOM.nextInt(DEVICE_PROFILES.length - 1)) % DEVICE_PROFILES.length;
        }
        lastProfileIdx = nextIdx;
        DeviceProfile p = DEVICE_PROFILES[nextIdx];
        activeProfile = p;

        // Use real device cleanUa (no '; wv') so HTTP User-Agent, Sec-CH-UA, userAgentData, and GPU match 100% on Cloudflare
        activeUa = getRealWebViewCleanUa();
        String realVer = getRealWebViewChromeVersion();
        String majorVer = realVer.contains(".") ? realVer.substring(0, realVer.indexOf('.')) : "131";
        String androidVer = activeUa.contains("Android 13") ? "13.0.0" : "14.0.0";
        String model = android.os.Build.MODEL != null ? android.os.Build.MODEL.replace("'", "") : "K";

        int canvasXor = 1 + RANDOM.nextInt(250);
        int canvasCh = RANDOM.nextInt(3);
        double audioDelta = (1 + RANDOM.nextInt(95)) * 1e-7;
        int touchPts = (RANDOM.nextBoolean()) ? 5 : 10;
        String safeVendor = p.gpuVendor.replace("'", "");
        String safeRenderer = p.gpuRenderer.replace("'", "");

        currentSpoofJs =
            "(function(){" +
            "try{" +
            "var _locP=(location.pathname||'').toLowerCase(),_locH=(location.hostname||'').toLowerCase(),_docT=(document.title||'').toLowerCase(),_bodyT=(document.body&&document.body.innerText)?document.body.innerText.toLowerCase():'';" +
            "var _isCf=_locP.indexOf('/cdn-cgi/')!==-1||_locH.indexOf('cloudflare.com')!==-1||_docT.indexOf('just a moment')!==-1||_bodyT.indexOf('performing security verification')!==-1||!!document.querySelector('#challenge-form,#turnstile-wrapper,script[src*=\"/cdn-cgi/challenge-platform/\"]');" +
            // Leave Cloudflare challenge pages 100% untampered (no Function.toString/WebGL/Canvas/Chrome hooks)
            "if(_isCf)return;" +
            "if(window.__fp_applied)return;" +
            "window.__fp_applied=true;" +
            "var _nativeMap=typeof WeakMap!=='undefined'?new WeakMap():null;" +
            "var _origToStr=Function.prototype.toString;" +
            "function _maskFn(fn,name){if(_nativeMap)_nativeMap.set(fn,'function '+(name||'')+'() { [native code] }');return fn;}" +
            "if(_nativeMap){var _patToStr=function toString(){return _nativeMap.has(this)?_nativeMap.get(this):_origToStr.call(this);};_nativeMap.set(_patToStr,_origToStr.call(_origToStr));Function.prototype.toString=_patToStr;}" +
            "if(navigator.webdriver===true){try{Object.defineProperty(navigator,'webdriver',{get:_maskFn(function(){return false;},'get webdriver'),configurable:true});}catch(e){}}" +
            // Spoof userAgentData to report Google Chrome + synced model/version instead of 'Android WebView'
            "try{var _uad={brands:[{brand:'Chromium',version:'" + majorVer + "'},{brand:'Google Chrome',version:'" + majorVer + "'},{brand:'Not?A_Brand',version:'99'}],mobile:true,platform:'Android',getHighEntropyValues:_maskFn(function(hints){return Promise.resolve({brands:this.brands,mobile:true,platform:'Android',platformVersion:'" + androidVer + "',model:'" + model + "',uaFullVersion:'" + realVer + "',architecture:'',bitness:'',wow64:false});},'getHighEntropyValues'),toJSON:_maskFn(function(){return{brands:this.brands,mobile:true,platform:'Android'};},'toJSON')};Object.defineProperty(navigator,'userAgentData',{get:_maskFn(function(){return _uad;},'get userAgentData'),configurable:true});}catch(e){}" +
            "try{Object.defineProperty(navigator,'languages',{get:_maskFn(function(){return['en-IN','en-US','en'];},'get languages'),configurable:true});}catch(e){}" +
            "if(!window.chrome){" +
            "window.chrome={" +
            "runtime:{id:undefined,connect:function(){},sendMessage:function(){},onMessage:{addListener:function(){}}}," +
            "loadTimes:function(){return{requestTime:0,startLoadTime:0,commitLoadTime:0,finishDocumentLoadTime:0,finishLoadTime:0,firstPaintTime:0,navigationType:'Other',wasFetchedViaSpdy:false,wasNpnNegotiated:false,npnNegotiatedProtocol:'',wasAlternateProtocolAvailable:false,connectionInfo:'http/1.1'};}," +
            "csi:function(){return{startE:Date.now(),onloadT:Date.now(),pageT:0,tran:15};}," +
            "app:{isInstalled:false,getDetails:function(){},getIsInstalled:function(){},installState:function(){},runningState:function(){return 'cannot_run';}},tabs:{}" +
            "};}" +
            "try{Object.defineProperty(navigator,'hardwareConcurrency',{get:_maskFn(function(){return " + p.cores + ";},'get hardwareConcurrency'),configurable:true});}catch(e){}" +
            "try{Object.defineProperty(navigator,'deviceMemory',{get:_maskFn(function(){return " + p.memGb + ";},'get deviceMemory'),configurable:true});}catch(e){}" +
            "try{Object.defineProperty(navigator,'maxTouchPoints',{get:_maskFn(function(){return " + touchPts + ";},'get maxTouchPoints'),configurable:true});}catch(e){}" +
            "try{window.open=function(u){if(u&&typeof u==='string'&&u.indexOf('http')===0){window.location.href=u;}return window;};}catch(e){}" +
            "try{" +
            "var _gp1=WebGLRenderingContext.prototype.getParameter;" +
            "WebGLRenderingContext.prototype.getParameter=_maskFn(function(param){if(param===0x9245)return 'Google Inc. (" + safeVendor + ")';if(param===0x9246)return 'ANGLE (" + safeVendor + ", " + safeRenderer + ", OpenGL ES 3.2)';return _gp1.apply(this,arguments);},'getParameter');" +
            "if(window.WebGL2RenderingContext){var _gp2=WebGL2RenderingContext.prototype.getParameter;WebGL2RenderingContext.prototype.getParameter=_maskFn(function(param){if(param===0x9245)return 'Google Inc. (" + safeVendor + ")';if(param===0x9246)return 'ANGLE (" + safeVendor + ", " + safeRenderer + ", OpenGL ES 3.2)';return _gp2.apply(this,arguments);},'getParameter');}" +
            "}catch(e){}" +
            "try{" +
            "var _td=HTMLCanvasElement.prototype.toDataURL;" +
            "HTMLCanvasElement.prototype.toDataURL=_maskFn(function(){try{if(this.width>0&&this.height>0){var tmp=document.createElement('canvas');tmp.width=this.width;tmp.height=this.height;var tc=tmp.getContext('2d');tc.drawImage(this,0,0);var d=tc.getImageData(0,0,Math.min(8,this.width),Math.min(8,this.height));if(d&&d.data.length>4){d.data[" + canvasCh + "]=(d.data[" + canvasCh + "]^" + canvasXor + ");tc.putImageData(d,0,0);return _td.apply(tmp,arguments);}}}catch(e){}return _td.apply(this,arguments);},'toDataURL');" +
            "}catch(e){}" +
            "try{" +
            "if(window.AudioBuffer&&AudioBuffer.prototype.getChannelData){var _acd=AudioBuffer.prototype.getChannelData;AudioBuffer.prototype.getChannelData=_maskFn(function(){var r=_acd.apply(this,arguments);try{if(r&&r.length>0&&!this.__fpDone){this.__fpDone=true;r[0]=r[0]+" + audioDelta + ";}}catch(e){}return r;},'getChannelData');}" +
            "}catch(e){}" +
            "}catch(ex){}" +
            "})();";
    }

    private static final String SCRIPT_LITE = 

        "(function(){\n" +

        "    var _br = {\n" +

        "        onStatusUpdate: function(s) { try { console.debug('__LITE_BR__:S:' + s); } catch(e){} },\n" +

        "        setTargetDomain: function(d) { try { console.debug('__LITE_BR__:T:' + d); } catch(e){} },\n" +

        "        getTargetDomain: function() { return (typeof window.__lite_td === 'string') ? window.__lite_td : ''; },\n" +

        "        onMediafireDetected: function() { try { console.debug('__LITE_BR__:M'); } catch(e){} },\n" +

        "        onRogueRedirectDetected: function(u) {}\n" +

        "    };\n" +

        "    if (window.__lite_active) return;\n" +

        "\n" +

        "    function isCloudflareChallengePage() {\n" +

        "        try {\n" +

        "            var h = (location.hostname || '').toLowerCase();\n" +

        "            var p = (location.pathname || '').toLowerCase();\n" +

        "            var t = (document.title || '').toLowerCase();\n" +

        "            if (h.indexOf('cloudflare.com') !== -1 || p.indexOf('/cdn-cgi/') !== -1) return true;\n" +

        "            if (t.indexOf('just a moment') !== -1 || t.indexOf('attention required') !== -1) return true;\n" +

        "            if (document.querySelector('#challenge-form, #turnstile-wrapper, [name=\"cf-turnstile-response\"], script[src*=\"/cdn-cgi/challenge-platform/\"]')) return true;\n" +

        "            var bt = (document.body && document.body.innerText) ? document.body.innerText.toLowerCase() : '';\n" +

        "            if (bt.indexOf('performing security verification') !== -1 || bt.indexOf('protect against malicious bots') !== -1) return true;\n" +

        "        } catch(e){}\n" +

        "        return false;\n" +

        "    }\n" +

        "\n" +

        "    if (isCloudflareChallengePage()) {\n" +

        "        if (_br && typeof _br.onStatusUpdate === 'function') {\n" +

        "            _br.onStatusUpdate('Cloudflare Check (complete manually)');\n" +

        "        }\n" +

        "        return;\n" +

        "    }\n" +

        "\n" +

        "    window.__lite_active = true;\n" +

        "\n" +

        "    function isAdNetwork(u) {\n" +

        "        if (!u) return false;\n" +

        "        var l = (u + '').toLowerCase();\n" +

        "        return l.indexOf('omg10.com') !== -1 || l.indexOf('popads') !== -1 || l.indexOf('adsterra') !== -1 || l.indexOf('bet365') !== -1 || l.indexOf('1xbet') !== -1 || l.indexOf('trafficjunky') !== -1 || l.indexOf('exoclick') !== -1 || l.indexOf('hilltopads') !== -1 || l.indexOf('propellerads') !== -1 || l.indexOf('clickadu') !== -1 || l.indexOf('monetag') !== -1 || l.indexOf('coinhive') !== -1 || l.indexOf('doubleclick') !== -1 || l.indexOf('adtrue') !== -1 || l.indexOf('syndication') !== -1;\n" +

        "    }\n" +

        "\n" +

        "    try {\n" +

        "        var _origReplace = window.location.replace.bind(window.location);\n" +

        "        window.location.replace = function(u) {\n" +

        "            if (isAdNetwork(u)) {\n" +

        "                if (_br && typeof _br.onRogueRedirectDetected === 'function') {\n" +

        "                    _br.onRogueRedirectDetected(u);\n" +

        "                }\n" +

        "                return;\n" +

        "            }\n" +

        "            _origReplace(u);\n" +

        "        };\n" +

        "\n" +

        "        var _origOpen = window.open;\n" +

        "        window.open = function(u) {\n" +

        "            if (u && u !== 'about:blank' && !u.startsWith('javascript:')) {\n" +

        "                if (isAdNetwork(u)) {\n" +

        "                    if (_br && typeof _br.onRogueRedirectDetected === 'function') {\n" +

        "                        _br.onRogueRedirectDetected(u);\n" +

        "                    }\n" +

        "                    return null;\n" +

        "                }\n" +

        "                window.location.href = u;\n" +

        "            }\n" +

        "            return {\n" +

        "                location: {\n" +

        "                    set href(newU) {\n" +

        "                        if (newU && newU !== 'about:blank' && !isAdNetwork(newU)) {\n" +

        "                            window.location.href = newU;\n" +

        "                        }\n" +

        "                    },\n" +

        "                    get href() { return window.location.href; }\n" +

        "                },\n" +

        "                closed: false,\n" +

        "                close: function(){}\n" +

        "            };\n" +

        "        };\n" +

        "    } catch(e){}\n" +

        "\n" +

        "    function getDynamicTargetDomain() {\n" +

        "        if (_br && typeof _br.getTargetDomain === 'function') {\n" +

        "            var bd = _br.getTargetDomain();\n" +

        "            if (bd && bd.length > 2) return bd.toLowerCase();\n" +

        "        }\n" +

        "        try {\n" +

        "            var q = '';\n" +

        "            var p = new URLSearchParams(location.search);\n" +

        "            q = p.get('q') || '';\n" +

        "            if (!q) {\n" +

        "                var inp = document.querySelector('input[name=\"q\"], textarea[name=\"q\"]');\n" +

        "                if (inp && inp.value) q = inp.value;\n" +

        "            }\n" +

        "            var qLower = q.toLowerCase();\n" +

        "            var siteIdx = qLower.indexOf('site:');\n" +

        "            if (siteIdx === -1) siteIdx = qLower.indexOf('site%3a');\n" +

        "            if (siteIdx !== -1) {\n" +

        "                var rawD = q.substring(siteIdx + 5).trim().split('&')[0].split(' ')[0].split('/')[0];\n" +

        "                rawD = rawD.replace('https:', '').replace('http:', '').replace('//', '').trim().toLowerCase();\n" +

        "                if (rawD.startsWith('www.')) rawD = rawD.substring(4);\n" +

        "                if (rawD.length > 2) {\n" +

        "                    if (_br && typeof _br.setTargetDomain === 'function') {\n" +

        "                        _br.setTargetDomain(rawD);\n" +

        "                    }\n" +

        "                    return rawD;\n" +

        "                }\n" +

        "            }\n" +

        "        } catch(e){}\n" +

        "        try {\n" +

        "            if (document.referrer) {\n" +

        "                var refHost = new URL(document.referrer).hostname.toLowerCase();\n" +

        "                if (refHost.startsWith('www.')) refHost = refHost.substring(4);\n" +

        "                if (refHost && refHost.indexOf('google.') === -1 && refHost.indexOf('liteshort.com') === -1) {\n" +

        "                    return refHost;\n" +

        "                }\n" +

        "            }\n" +

        "        } catch(e){}\n" +

        "        return '';\n" +

        "    }\n" +

        "\n" +

        "    var googleClickTriggered = false;\n" +

        "    function handleGoogleSearch() {\n" +

        "        try {\n" +

        "            var h = (location.hostname || '').toLowerCase();\n" +

        "            if (h.indexOf('google.') === -1) return false;\n" +

        "            if (googleClickTriggered) return true;\n" +

        "\n" +

        "            var targetDomain = getDynamicTargetDomain();\n" +

        "            if (_br && typeof _br.onStatusUpdate === 'function') {\n" +

        "                _br.onStatusUpdate('Google: Target ' + (targetDomain || 'detecting...'));\n" +

        "            }\n" +

        "\n" +

        "            var anchors = document.querySelectorAll('a');\n" +

        "            for (var i = 0; i < anchors.length; i++) {\n" +

        "                var a = anchors[i];\n" +

        "                var rawHref = (a.getAttribute('href') || '') + ' ' + (a.href || '');\n" +

        "                var rawHrefLower = rawHref.toLowerCase();\n" +

        "                var textLower = ((a.innerText || '') + ' ' + (a.textContent || '')).toLowerCase();\n" +

        "\n" +

        "                if (rawHref.startsWith('/search?') && rawHref.indexOf('url?q=') === -1) continue;\n" +

        "                if (rawHrefLower.indexOf('google.com/search?') !== -1 && rawHrefLower.indexOf('url?q=') === -1) continue;\n" +

        "                if (rawHrefLower.indexOf('accounts.google') !== -1 || rawHrefLower.indexOf('support.google') !== -1) continue;\n" +

        "                if (rawHrefLower.indexOf('policies.google') !== -1 || rawHrefLower.indexOf('maps.google') !== -1) continue;\n" +

        "\n" +

        "                var isTarget = false;\n" +

        "                if (targetDomain) {\n" +

        "                    isTarget = (rawHrefLower.indexOf(targetDomain) !== -1 || textLower.indexOf(targetDomain) !== -1);\n" +

        "                } else {\n" +

        "                    if ((rawHrefLower.indexOf('http://') !== -1 || rawHrefLower.indexOf('https://') !== -1 || rawHrefLower.indexOf('/url?q=') !== -1) && rawHrefLower.indexOf('google.') === -1) {\n" +

        "                        isTarget = true;\n" +

        "                    }\n" +

        "                }\n" +

        "\n" +

        "                if (isTarget) {\n" +

        "                    if (textLower.indexOf('privacy policy') !== -1 || textLower.indexOf('contact us') !== -1 || textLower.indexOf('disclaimer') !== -1 || textLower.indexOf('page ') !== -1) {\n" +

        "                        continue;\n" +

        "                    }\n" +

        "\n" +

        "                    googleClickTriggered = true;\n" +

        "                    if (_br && typeof _br.onStatusUpdate === 'function') {\n" +

        "                        _br.onStatusUpdate('Clicking Link: ' + (targetDomain || 'First Link'));\n" +

        "                    }\n" +

        "\n" +

        "                    var destUrl = a.href || a.getAttribute('href') || '';\n" +

        "                    if (destUrl.indexOf('url?q=') !== -1) {\n" +

        "                        try {\n" +

        "                            var part = destUrl.split('url?q=')[1];\n" +

        "                            if (part) {\n" +

        "                                destUrl = decodeURIComponent(part.split('&')[0]);\n" +

        "                            }\n" +

        "                        } catch(e) {}\n" +

        "                    }\n" +

        "\n" +

        "                    try {\n" +

        "                        a.style.outline = '3px solid #00E676';\n" +

        "                        a.focus();\n" +

        "                        a.dispatchEvent(new MouseEvent('mousedown', {bubbles: true, cancelable: true}));\n" +

        "                        a.dispatchEvent(new MouseEvent('mouseup', {bubbles: true, cancelable: true}));\n" +

        "                        a.click();\n" +

        "                    } catch(err) {}\n" +

        "\n" +

        "                    setTimeout(function() {\n" +

        "                        if (location.hostname.indexOf('google.') !== -1 && destUrl) {\n" +

        "                            location.href = destUrl;\n" +

        "                        }\n" +

        "                    }, 350);\n" +

        "\n" +

        "                    setTimeout(function() {\n" +

        "                        if (location.hostname.indexOf('google.') !== -1) {\n" +

        "                            googleClickTriggered = false;\n" +

        "                        }\n" +

        "                    }, 2500);\n" +

        "\n" +

        "                    return true;\n" +

        "                }\n" +

        "            }\n" +

        "\n" +

        "            if (targetDomain) {\n" +

        "                var elements = document.querySelectorAll('h3, cite, span, div');\n" +

        "                for (var j = 0; j < elements.length; j++) {\n" +

        "                    var el = elements[j];\n" +

        "                    var t = (el.innerText || el.textContent || '').toLowerCase();\n" +

        "                    if (t.indexOf(targetDomain) !== -1) {\n" +

        "                        var parentAnchor = el.closest('a');\n" +

        "                        if (parentAnchor) {\n" +

        "                            var tAnchor = ((parentAnchor.innerText || '') + ' ' + (parentAnchor.textContent || '')).toLowerCase();\n" +

        "                            if (tAnchor.indexOf('privacy policy') !== -1 || tAnchor.indexOf('contact us') !== -1) continue;\n" +

        "\n" +

        "                            googleClickTriggered = true;\n" +

        "                            if (_br && typeof _br.onStatusUpdate === 'function') {\n" +

        "                                _br.onStatusUpdate('Clicking Card: ' + targetDomain);\n" +

        "                            }\n" +

        "                            try { parentAnchor.click(); } catch(e) {}\n" +

        "                            var pUrl = parentAnchor.href || parentAnchor.getAttribute('href');\n" +

        "                            if (pUrl && pUrl.indexOf('url?q=') !== -1) {\n" +

        "                                try {\n" +

        "                                    var p2 = pUrl.split('url?q=')[1];\n" +

        "                                    if (p2) pUrl = decodeURIComponent(p2.split('&')[0]);\n" +

        "                                } catch(e) {}\n" +

        "                            }\n" +

        "                            setTimeout(function() {\n" +

        "                                if (location.hostname.indexOf('google.') !== -1 && pUrl) {\n" +

        "                                    location.href = pUrl;\n" +

        "                                }\n" +

        "                            }, 350);\n" +

        "                            return true;\n" +

        "                        }\n" +

        "                    }\n" +

        "                }\n" +

        "            }\n" +

        "        } catch(e){}\n" +

        "        return false;\n" +

        "    }\n" +

        "\n" +

        "    function checkFastForward() {\n" +

        "        try {\n" +

        "            if (location.pathname.indexOf('new.php') !== -1 || document.getElementById('wpsafe-time')) {\n" +

        "                var d = (location.hostname || '').toLowerCase();\n" +

        "                if (d.startsWith('www.')) d = d.substring(4);\n" +

        "                if (d && _br && typeof _br.setTargetDomain === 'function') {\n" +

        "                    _br.setTargetDomain(d);\n" +

        "                }\n" +

        "                if (_br && typeof _br.onStatusUpdate === 'function') {\n" +

        "                    _br.onStatusUpdate('Fast forwarding to Google Search...');\n" +

        "                }\n" +

        "                if (typeof count !== 'undefined' && count > 0) {\n" +

        "                    count = 0;\n" +

        "                }\n" +

        "                var tm = document.getElementById('wpsafe-time');\n" +

        "                if (tm && parseInt(tm.innerText) > 0) {\n" +

        "                    tm.innerText = '0';\n" +

        "                }\n" +

        "            }\n" +

        "        } catch(e){}\n" +

        "    }\n" +

        "\n" +

        "    function handleLiteshortCloudTheme() {\n" +

        "        try {\n" +

        "            if (isCloudflareChallengePage()) return;\n" +

        "            var h = (location.hostname || '').toLowerCase();\n" +

        "            if (h.indexOf('liteshort.com') === -1) return;\n" +

        "            if (typeof app_vars !== 'undefined' && app_vars && (app_vars.enable_captcha === 'yes' || app_vars.captcha_shortlink === 'yes')) {\n" +

        "                var tkEl = document.querySelector('[name=\"cf-turnstile-response\"]');\n" +

        "                if (!tkEl || !tkEl.value) {\n" +

        "                    if (!window.__ls_cap_notice && _br && typeof _br.onStatusUpdate === 'function') {\n" +

        "                        window.__ls_cap_notice = true;\n" +

        "                        _br.onStatusUpdate('LiteShort: auto-solving Turnstile...');\n" +

        "                    }\n" +

        "                    return;\n" +

        "                }\n" +

        "                // token present — fall through so POST body includes cf-turnstile-response\n" +

        "            }\n" +

        "            if (window.__ls_xhr_done) return;\n" +

        "            var goForm = document.getElementById('go-link');\n" +

        "            if (!goForm) return;\n" +

        "            var inputs = goForm.querySelectorAll('input, select, textarea');\n" +

        "            var csrfVal = null;\n" +

        "            var adVal = null;\n" +

        "            var pairs = [];\n" +

        "            var hasMethod = false;\n" +

        "            for (var i = 0; i < inputs.length; i++) {\n" +

        "                var inp = inputs[i];\n" +

        "                if (!inp.name || inp.disabled) continue;\n" +

        "                if ((inp.type === 'checkbox' || inp.type === 'radio') && !inp.checked) continue;\n" +

        "                if (inp.name === '_method') hasMethod = true;\n" +

        "                if (inp.name === '_csrfToken') csrfVal = inp.value;\n" +

        "                if (inp.name === 'ad_form_data') adVal = inp.value;\n" +

        "                pairs.push(encodeURIComponent(inp.name) + '=' + encodeURIComponent(inp.value || ''));\n" +

        "            }\n" +

        "            if (!csrfVal || !adVal) return;\n" +

        "            if (!hasMethod) pairs.unshift('_method=POST');\n" +

        "            window.__ls_xhr_done = true;\n" +

        "            if (_br && typeof _br.onStatusUpdate === 'function') {\n" +

        "                _br.onStatusUpdate('LiteShort: posting links/go...');\n" +

        "            }\n" +

        "            var body = pairs.join('&');\n" +

        "            var actionUrl = goForm.getAttribute('action') || '/links/go';\n" +

        "            var xhrGo = new XMLHttpRequest();\n" +

        "            xhrGo.open('POST', actionUrl, true);\n" +

        "            xhrGo.setRequestHeader('Content-Type', 'application/x-www-form-urlencoded; charset=UTF-8');\n" +

        "            xhrGo.setRequestHeader('X-Requested-With', 'XMLHttpRequest');\n" +

        "            xhrGo.setRequestHeader('Accept', 'application/json, text/javascript, */*; q=0.01');\n" +

        "            xhrGo.onload = function() {\n" +

        "                try {\n" +

        "                    var r = JSON.parse(xhrGo.responseText);\n" +

        "                    if (r && r.status === 'success' && r.url) {\n" +

        "                        if (_br && typeof _br.onStatusUpdate === 'function') {\n" +

        "                            _br.onStatusUpdate('LiteShort: got link!');\n" +

        "                        }\n" +

        "                        setTimeout(function(){ window.location.href = r.url; }, 200);\n" +

        "                        return;\n" +

        "                    }\n" +

        "                    if (r && r.message && _br && typeof _br.onStatusUpdate === 'function') {\n" +

        "                        _br.onStatusUpdate('LiteShort: ' + r.message);\n" +

        "                    }\n" +

        "                } catch(e) {}\n" +

        "                window.__ls_xhr_tries = (window.__ls_xhr_tries || 0) + 1;\n" +

        "                if (window.__ls_xhr_tries < 4) {\n" +

        "                    setTimeout(function(){ window.__ls_xhr_done = false; }, 2500);\n" +

        "                }\n" +

        "            };\n" +

        "            xhrGo.onerror = function() {\n" +

        "                window.__ls_xhr_tries = (window.__ls_xhr_tries || 0) + 1;\n" +

        "                if (window.__ls_xhr_tries < 4) {\n" +

        "                    setTimeout(function(){ window.__ls_xhr_done = false; }, 2000);\n" +

        "                }\n" +

        "            };\n" +

        "            xhrGo.send(body);\n" +

        "        } catch(ex) {}\n" +

        "    }\n" +

        "\n" +

        "    function handleRedirectLink() {\n" +

        "        try {\n" +

        "            if (window.__dj_fired) return;\n" +

        "            var redir = document.getElementById('redirectLink');\n" +

        "            if (!redir) return;\n" +

        "            var dest = redir.href || redir.getAttribute('href') || '';\n" +

        "            if (!dest || dest.indexOf('http') !== 0) return;\n" +

        "            if (dest.indexOf('ey43') !== -1 || dest.indexOf('cdn-cgi') !== -1) return;\n" +

        "            window.__dj_fired = true;\n" +

        "            if (_br && typeof _br.onStatusUpdate === 'function') {\n" +

        "                _br.onStatusUpdate('Blog: navigating to destination...');\n" +

        "            }\n" +

        "            setTimeout(function(){ window.location.href = dest; }, 100);\n" +

        "        } catch(e) {}\n" +

        "    }\n" +

        "\n" +

        "    // dj's Direct Script: Embedded directly, zero external network dependency\n" +

        "    function runDjMainScript() {\n" +

        "        try {\n" +

        "            var h = (location.hostname || '').toLowerCase();\n" +

        "            var p = (location.pathname || '').toLowerCase();\n" +

        "            if (h.indexOf('google.') !== -1) return;\n" +

        "            if (p.indexOf('new.php') !== -1) return;\n" +

        "            if (isCloudflareChallengePage()) return;\n" +

        "            if (h.indexOf('mediafire.com') !== -1) return;\n" +

        "\n" +

        "            const d = document, $ = s => [...d.querySelectorAll(s)];\n" +

        "            try { d.cookie = 'ad_expire=true;path=/;max-age=86400'; } catch(e){}\n" +

        "\n" +

        "            $('.overlay,#overlay,#popup,span.countdown,#timer').forEach(e => e.style.setProperty('display','none','important'));\n" +

        "            $('button[disabled],input[disabled]').forEach(e => e.disabled = false);\n" +

        "            $('#getlink,#getlink1,#rtg-snp2,#rtg-snp21,#notarobot,[id^=\"rtg\"]').forEach(e => e.style.setProperty('display','inline-block','important'));\n" +

        "            d.documentElement.style.setProperty('overflow','auto','important');\n" +

        "            if (d.body) d.body.style.setProperty('overflow','auto','important');\n" +

        "\n" +

        "            // Scroll Down / Tap Scroll Down auto click\n" +

        "            try {\n" +

        "                const scrollBtn = [...d.querySelectorAll('button, a, input, div[role=\"button\"]')].find(e => {\n" +

        "                    const t = ((e.innerText || '') + ' ' + (e.value || '') + ' ' + (e.textContent || '')).toLowerCase();\n" +

        "                    return t.includes('scroll down');\n" +

        "                });\n" +

        "                if (scrollBtn) scrollBtn.click();\n" +

        "            } catch(err){}\n" +

        "\n" +

        "            if (window.__dj_fired) return;\n" +

        "            handleRedirectLink();\n" +

        "            if (window.__dj_fired) return;\n" +

        "            const curUrl = location.href;\n" +

        "            const snpBtn = d.querySelector('#rtg-snp2');\n" +

        "            const a = snpBtn ? (snpBtn.closest('a') || (snpBtn.tagName === 'A' ? snpBtn : null)) : null,\n" +

        "                  f = d.querySelector('#rtg-snp21 form,#notarobot form,form#rtg'),\n" +

        "                  b = d.querySelector('#getlink1,#getlink');\n" +

        "            const fReady = f && (d.readyState !== 'loading' || !!f.querySelector('button,input[type=submit]'));\n" +

        "            if (a) {\n" +

        "                window.__dj_fired = true;\n" +

        "                if (_br && typeof _br.onStatusUpdate === 'function') {\n" +

        "                    _br.onStatusUpdate('Clicking rtg-snp2...');\n" +

        "                }\n" +

        "                try { a.click(); } catch(err) {}\n" +

        "                setTimeout(function() {\n" +

        "                    try {\n" +

        "                        if (location.href === curUrl && a.href && a.href.indexOf('http') === 0) {\n" +

        "                            window.location.href = a.href;\n" +

        "                        }\n" +

        "                    } catch(err) {}\n" +

        "                }, 450);\n" +

        "            } else if (fReady) {\n" +

        "                window.__dj_fired = true;\n" +

        "                if (_br && typeof _br.onStatusUpdate === 'function') {\n" +

        "                    _br.onStatusUpdate('Submitting form...');\n" +

        "                }\n" +

        "                try {\n" +

        "                    HTMLFormElement.prototype.submit.call(f);\n" +

        "                } catch(err) {\n" +

        "                    try { f.requestSubmit ? f.requestSubmit() : f.submit(); } catch(e2) {}\n" +

        "                }\n" +

        "                setTimeout(function() {\n" +

        "                    if (location.href === curUrl) window.__dj_fired = false;\n" +

        "                }, 3500);\n" +

        "            } else if (b && !window.__dj_getlink_clicked) {\n" +

        "                window.__dj_getlink_clicked = true;\n" +

        "                if (_br && typeof _br.onStatusUpdate === 'function') {\n" +

        "                    _br.onStatusUpdate('Clicking Get Link...');\n" +

        "                }\n" +

        "                try { b.click(); } catch(err) {}\n" +

        "            } else if (!window.__dj_getlink_clicked) {\n" +

        "                if (_br && typeof _br.onStatusUpdate === 'function') {\n" +

        "                    _br.onStatusUpdate('Script Active: ' + location.hostname);\n" +

        "                }\n" +

        "            }\n" +

        "        } catch(e){}\n" +

        "    }\n" +

        "\n" +

        "    function checkMediafire() {\n" +

        "        try {\n" +

        "            var h = (location.href || '').toLowerCase();\n" +

        "            if (h.indexOf('mediafire.com') !== -1 || document.querySelector('a[href*=\"mediafire.com\"]')) {\n" +

        "                if (_br && typeof _br.onMediafireDetected === 'function') {\n" +

        "                    _br.onMediafireDetected();\n" +

        "                    return true;\n" +

        "                }\n" +

        "            }\n" +

        "        } catch(e){}\n" +

        "        return false;\n" +

        "    }\n" +

        "\n" +

        "    function checkKnownRogueAd() {\n" +

        "        try {\n" +

        "            var h = (location.hostname || '').toLowerCase();\n" +

        "            var href = (location.href || '').toLowerCase();\n" +

        "            var target = getDynamicTargetDomain();\n" +

        "            if (h.indexOf('google.') !== -1 || h.indexOf('liteshort.com') !== -1 || h.indexOf('mediafire.com') !== -1 || h.indexOf('cloudflare.com') !== -1 || href.indexOf('/cdn-cgi/') !== -1) {\n" +

        "                return false;\n" +

        "            }\n" +

        "            if (target && (h.indexOf(target) !== -1 || href.indexOf(target) !== -1)) {\n" +

        "                return false;\n" +

        "            }\n" +

        "            if (h.indexOf('gadinow.in') !== -1 || h.indexOf('telugujobzhub.in') !== -1 || h.indexOf('portalresult') !== -1) {\n" +

        "                return false;\n" +

        "            }\n" +

        "            if (isAdNetwork(h) || isAdNetwork(href)) {\n" +

        "                if (_br && typeof _br.onRogueRedirectDetected === 'function') {\n" +

        "                    _br.onRogueRedirectDetected(location.href);\n" +

        "                    return true;\n" +

        "                }\n" +

        "            }\n" +

        "        } catch(e){}\n" +

        "        return false;\n" +

        "    }\n" +

        "\n" +

        "    handleLiteshortCloudTheme();\n" +

        "    handleRedirectLink();\n" +

        "    handleGoogleSearch();\n" +

        "    checkFastForward();\n" +

        "    runDjMainScript();\n" +

        "    checkMediafire();\n" +

        "    checkKnownRogueAd();\n" +

        "\n" +

        "    setInterval(handleLiteshortCloudTheme, 400);\n" +

        "    setInterval(handleRedirectLink, 300);\n" +

        "    setInterval(handleGoogleSearch, 300);\n" +

        "    setInterval(checkFastForward, 300);\n" +

        "    setInterval(runDjMainScript, 250);\n" +

        "    setInterval(checkMediafire, 500);\n" +

        "    setInterval(checkKnownRogueAd, 800);\n" +

        "\n" +

        "    try {\n" +

        "        var observer = new MutationObserver(function() {\n" +

        "            handleGoogleSearch();\n" +

        "            runDjMainScript();\n" +

        "            checkMediafire();\n" +

        "            checkKnownRogueAd();\n" +

        "        });\n" +

        "        if (document.body) {\n" +

        "            observer.observe(document.body, { childList: true, subtree: true, characterData: true });\n" +

        "        }\n" +

        "    } catch(e){}\n" +

        "})();";



    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private boolean isRotating = false;

    private boolean isMediafireTriggering = false;

    private boolean isResetting = false;

    private boolean isHandlingError = false;

    private String currentIp = "...";

    private String previousIp = "";

    private volatile String dynamicTargetDomain = "";



    // 120-Second Watchdog Timer

    private final Runnable watchdogRunnable = new Runnable() {

        @Override

        public void run() {

            if (!isRotating && !isMediafireTriggering && !isResetting) {

                mainHandler.post(() -> {

                    tvStatus.setTextColor(Color.parseColor("#FFA500"));

                    tvStatus.setText("Watchdog: timeout! Rotating IP...");

                    triggerRogueRedirectReset("timeout_120s");

                });

            }

        }

    };



    private void armWatchdog() {

        mainHandler.removeCallbacks(watchdogRunnable);

        mainHandler.postDelayed(watchdogRunnable, 120000);

    }



    private void disarmWatchdog() {

        mainHandler.removeCallbacks(watchdogRunnable);

    }



    // ── PlayStore Auto-Clicker style Turnstile auto-click (AccessibilityService) ──

    private static final String JS_FIND_TURNSTILE_GLOBAL =
        "(function(){" +
        "try{" +
        "var vh=window.innerHeight||750,vw=window.innerWidth||360;" +
        // Strategy 1: Parent host box of cf-turnstile-response hidden input
        "var resp=document.querySelector('[name=\"cf-turnstile-response\"]');" +
        "if(resp){" +
        "var p=resp.parentElement;" +
        "for(var up=0;up<3&&p;up++,p=p.parentElement){" +
        "var pr=p.getBoundingClientRect();" +
        "if(pr.width>=240&&pr.width<=380&&pr.height>=48&&pr.height<=110){" +
        "return JSON.stringify({x:pr.left,y:pr.top,w:pr.width,h:pr.height,m:1,vw:vw,vh:vh});" +
        "}}}" +
        // Strategy 2: Closed Shadow-DOM Turnstile host div (~300x65 with empty light-DOM innerText)
        "var divs=document.querySelectorAll('div');" +
        "for(var i=0;i<divs.length;i++){" +
        "var dr=divs[i].getBoundingClientRect();" +
        "if(dr.width>=250&&dr.width<=360&&dr.height>=52&&dr.height<=95&&dr.top>120&&dr.bottom<vh-60){" +
        "var dt=(divs[i].innerText||'').trim();" +
        "if(dt.length===0)return JSON.stringify({x:dr.left,y:dr.top,w:dr.width,h:dr.height,m:2,vw:vw,vh:vh});" +
        "}}" +
        // Strategy 3: CF/Turnstile iframe or visible iframe
        "var iframes=document.querySelectorAll('iframe');" +
        "for(var i=0;i<iframes.length;i++){" +
        "var r=iframes[i].getBoundingClientRect();" +
        "if(r.width>=220&&r.height>=45&&r.top>60&&r.top<vh-40)return JSON.stringify({x:r.left,y:r.top,w:r.width,h:r.height,m:3,vw:vw,vh:vh});" +
        "}" +
        // Strategy 4: Checkbox input element
        "var cb=document.querySelector('input[type=\"checkbox\"]');" +
        "if(cb){var r=cb.getBoundingClientRect();if(r.width>0||r.height>0)return JSON.stringify({x:r.left,y:r.top,w:Math.max(r.width,26),h:Math.max(r.height,26),m:4,vw:vw,vh:vh});}" +
        // Strategy 5: Smallest leaf <p>/<span> with 'not a bot' — Turnstile box sits ~32px below it, aligned at r.left
        "var ps=document.querySelectorAll('p,span');" +
        "for(var i=ps.length-1;i>=0;i--){" +
        "var txt=(ps[i].innerText||'').toLowerCase();" +
        "if(txt.indexOf('not a bot')!==-1||txt.indexOf('malicious bots')!==-1){" +
        "var r=ps[i].getBoundingClientRect();" +
        "if(r.width>120&&r.height>10&&r.height<140&&r.bottom>0&&r.bottom<vh-90){" +
        "return JSON.stringify({x:r.left,y:r.bottom+32,w:300,h:65,m:5,vw:vw,vh:vh});" +
        "}}}" +
        // Strategy 6: Fallback calibrated to screenshot widget box (left ~4% vw, top ~42% vh, 300x65)
        "return JSON.stringify({x:Math.round(vw*0.042),y:Math.round(vh*0.415),w:300,h:65,m:6,vw:vw,vh:vh});" +
        "}catch(e){}" +
        "return 'none';" +
        "})()";

    private static final String JS_GET_TURNSTILE_TOKEN =
        "(function(){" +
        "try{" +
        "var el=document.querySelector('[name=\"cf-turnstile-response\"]');" +
        "return (el&&el.value&&el.value.length>10)?el.value:'';" +
        "}catch(e){return '';}" +
        "})()";

    private boolean tsSolving = false;
    private int tsGen = 0;
    private boolean promptedAccessibilitySettings = false;
    private boolean waitingA11yResume = false;
    private final HardwareTouch hardwareTouch = new HardwareTouch();

    // CF Cookie Bridge — Chrome-based fallback solver
    private final CfCookieBridge cfCookieBridge = new CfCookieBridge();
    private volatile boolean cfChromeLaunched = false;
    private volatile String cfChallengeHost = "liteshort.com";

    private void cancelTurnstileAutoClick() {
        tsSolving = false;
        tsGen++;
    }

    private void openAccessibilitySettings() {
        waitingA11yResume = true;
        Toast.makeText(MainActivity.this,
                "Enable 'Lite Auto Click' in Accessibility Services",
                Toast.LENGTH_LONG).show();
        try {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        } catch (Exception ignored) {}
    }

    /** Auto-enables AutoClickService via root `settings` if rooted; otherwise prompts once if needed */
    private void ensureAccessibilityServiceEnabled(boolean openSettingsFallback) {
        if (AutoClickService.isConnected()) return;
        new Thread(() -> {
            try {
                String comp = getPackageName() + "/" + AutoClickService.class.getName();
                Process p1 = Runtime.getRuntime().exec(new String[]{
                        "su", "-c", "settings get secure enabled_accessibility_services"
                });
                BufferedReader br = new BufferedReader(new InputStreamReader(p1.getInputStream()));
                String cur = br.readLine();
                p1.waitFor();
                if (cur == null || cur.trim().equals("null")) cur = "";
                cur = cur.trim();
                if (!cur.contains(comp)) {
                    String next = cur.isEmpty() ? comp : (cur + ":" + comp);
                    Process p2 = Runtime.getRuntime().exec(new String[]{
                            "su", "-c",
                            "settings put secure enabled_accessibility_services '" + next + "' && settings put secure accessibility_enabled 1"
                    });
                    p2.waitFor();
                }
            } catch (Exception ignored) {}

            mainHandler.postDelayed(() -> {
                if (openSettingsFallback && !AutoClickService.isConnected() && !promptedAccessibilitySettings) {
                    promptedAccessibilitySettings = true;
                    openAccessibilitySettings();
                }
            }, 600);
        }).start();
    }

    private void scheduleTurnstileAutoClick() {
        if (tsSolving) return;
        tsSolving = true;
        cfChromeLaunched = false; // reset chrome launched flag for new attempt
        final int gen = tsGen;
        if (!AutoClickService.isConnected()) {
            ensureAccessibilityServiceEnabled(false);
        }
        // Track which host we're on for Chrome fallback
        String curUrl = webView.getUrl();
        if (curUrl != null && !curUrl.isEmpty() && !curUrl.equals("about:blank")) {
            try {
                android.net.Uri uri = android.net.Uri.parse(curUrl);
                String h = uri.getHost();
                if (h != null && !h.isEmpty()) cfChallengeHost = h;
            } catch (Exception ignored) {}
        }
        tvStatus.setTextColor(Color.parseColor("#00BCD4"));
        tvStatus.setText("AutoClick: waiting for Turnstile...");
        int initialDelay = 3000 + RANDOM.nextInt(700);
        mainHandler.postDelayed(() -> findAndClickTurnstile(0, gen), initialDelay);
    }

    /** Hardware evdev touchscreen tap (root) first; AccessibilityService.dispatchGesture() fallback */
    private void performAutoClickAt(final int screenX, final int screenY, final int strategy, final int attempt, final int gen) {
        if (gen != tsGen || !tsSolving || isRotating || isMediafireTriggering || isResetting) return;

        final AutoClickService svc = AutoClickService.getInstance();
        if (svc != null) {
            svc.showTapIndicator(screenX, screenY);
        }

        new Thread(() -> {
            boolean hwOk = hardwareTouch.tapScreen(MainActivity.this, screenX, screenY);
            mainHandler.post(() -> {
                if (gen != tsGen || !tsSolving) return;
                if (hwOk) {
                    tvStatus.setTextColor(Color.parseColor("#00BCD4"));
                    tvStatus.setText("HwTap(s" + strategy + ") " + screenX + "," + screenY);
                    mainHandler.postDelayed(() -> pollTurnstileToken(0, attempt, gen), 2400);
                    return;
                }
                if (svc != null) {
                    boolean dispatched = svc.performTap((float) screenX, (float) screenY, () -> {
                        if (gen != tsGen) return;
                        tvStatus.setTextColor(Color.parseColor("#00BCD4"));
                        tvStatus.setText("A11yTap(s" + strategy + ") " + screenX + "," + screenY);
                        mainHandler.postDelayed(() -> pollTurnstileToken(0, attempt, gen), 2400);
                    });
                    if (!dispatched) {
                        mainHandler.postDelayed(() -> findAndClickTurnstile(attempt + 1, gen), 2000);
                    }
                    return;
                }

                tsSolving = false;
                waitingA11yResume = true;
                tvStatus.setTextColor(Color.parseColor("#FFA500"));
                tvStatus.setText("Tap here: Enable 'Lite Auto Click'");
                ensureAccessibilityServiceEnabled(true);
            });
        }).start();
    }

    /**
     * Launches Chrome for CF challenge resolution, then polls Chrome's cookie DB
     * for cf_clearance. On success, injects cookie into WebView and reloads.
     */
    private void launchChromeForCfSolve(final String host) {
        if (cfChromeLaunched) return;
        cfChromeLaunched = true;
        cfCookieBridge.cancel(); // cancel any prior poll

        tvStatus.setTextColor(Color.parseColor("#FF9800"));
        tvStatus.setText("Opening Chrome to solve CF...");

        // Launch Chrome with the CF challenge URL — Chrome passes natively
        final String cfUrl = "https://" + host;
        CfCookieBridge.launchChrome(this, cfUrl);
        Toast.makeText(this, "Chrome এ CF solve হচ্ছে... app এ ফিরুন", Toast.LENGTH_LONG).show();

        // Poll Chrome cookie DB in background
        cfCookieBridge.pollForCfClearance(host, 90000, new CfCookieBridge.Callback() {
            @Override
            public void onClearanceFound(String cookieValue) {
                mainHandler.post(() -> {
                    cfChromeLaunched = false;
                    tvStatus.setTextColor(Color.parseColor("#00E676"));
                    tvStatus.setText("CF cookie found! Injecting...");
                    // Inject into WebView CookieManager
                    CfCookieBridge.injectClearanceCookie(host, cookieValue);
                    // Also inject for liteshort.com root
                    CfCookieBridge.injectClearanceCookie("liteshort.com", cookieValue);
                    // Cancel turnstile auto-click and reload
                    cancelTurnstileAutoClick();
                    // Short delay then reload — WebView will now have cf_clearance so CF should let through
                    mainHandler.postDelayed(() -> {
                        if (!isRotating && !isResetting) {
                            String reloadUrl = webView.getUrl();
                            if (reloadUrl == null || reloadUrl.equals("about:blank")
                                    || reloadUrl.contains("/cdn-cgi/")) {
                                reloadUrl = TARGET_URL;
                            }
                            webView.loadUrl(reloadUrl);
                        }
                    }, 800);
                });
            }

            @Override
            public void onTimeout() {
                mainHandler.post(() -> {
                    cfChromeLaunched = false;
                    tvStatus.setTextColor(Color.parseColor("#FFA500"));
                    tvStatus.setText("CF: tap checkbox in app manually");
                    tsSolving = false;
                });
            }
        });
    }

    private void findAndClickTurnstile(final int attempt, final int gen) {
        if (gen != tsGen || !tsSolving || isRotating || isMediafireTriggering || isResetting) return;
        if (attempt >= 6) {
            // Click attempts exhausted — switch to Chrome-based solver
            tsSolving = false;
            launchChromeForCfSolve(cfChallengeHost);
            return;
        }

        final int[] wvLoc = new int[2];
        webView.getLocationOnScreen(wvLoc);
        final Rect wvRect = new Rect(wvLoc[0], wvLoc[1],
                wvLoc[0] + webView.getWidth(), wvLoc[1] + webView.getHeight());
        final float density = getResources().getDisplayMetrics().density;
        final AutoClickService svc = AutoClickService.getInstance();

        // Prefer exact JS DOM widget box (s1/s2/s3) for dead-center hit; fall back to A11y tree (s0) before s4-s6
        webView.evaluateJavascript(JS_FIND_TURNSTILE_GLOBAL, result -> {
            if (gen != tsGen || !tsSolving) return;
            try {
                if (result != null && !result.equals("null") && !result.equals("\"none\"")) {
                    String json = result.replaceAll("^\"|\"$", "").replace("\\\"", "\"").replace("\\'", "'");
                    org.json.JSONObject obj = new org.json.JSONObject(json);
                    float cssX = (float) obj.getDouble("x");
                    float cssY = (float) obj.getDouble("y");
                    float cssW = (float) obj.getDouble("w");
                    float cssH = (float) obj.getDouble("h");
                    float vw = (float) obj.optDouble("vw", 360.0);
                    float vh = (float) obj.optDouble("vh", 750.0);
                    int strategy = obj.optInt("m", 0);

                    if (strategy <= 3) {
                        int wvW = webView.getWidth();
                        int wvH = webView.getHeight();
                        float scaleX = (wvW > 0 && vw > 0) ? ((float) wvW / vw) : density;
                        float scaleY = (wvH > 0 && vh > 0) ? ((float) wvH / vh) : density;
                        int screenTapX = wvLoc[0] + Math.round((cssX + 30.0f) * scaleX);
                        int screenTapY = wvLoc[1] + Math.round((cssY + cssH * 0.5f) * scaleY);
                        performAutoClickAt(screenTapX, screenTapY, strategy, attempt, gen);
                        return;
                    }

                    if (svc != null) {
                        float[] a11yHit = svc.findTurnstileCheckboxCenter(wvRect, density);
                        if (a11yHit != null && a11yHit.length == 2 && a11yHit[0] >= wvLoc[0] + 34f * density) {
                            performAutoClickAt(Math.round(a11yHit[0]), Math.round(a11yHit[1]), 0, attempt, gen);
                            return;
                        }
                    }

                    int wvW = webView.getWidth();
                    int wvH = webView.getHeight();
                    float scaleX = (wvW > 0 && vw > 0) ? ((float) wvW / vw) : density;
                    float scaleY = (wvH > 0 && vh > 0) ? ((float) wvH / vh) : density;
                    float clickCssX = (strategy == 4) ? (cssX + cssW * 0.5f) : (cssX + 30.0f);
                    int screenTapX = wvLoc[0] + Math.round(clickCssX * scaleX);
                    int screenTapY = wvLoc[1] + Math.round((cssY + cssH * 0.5f) * scaleY);
                    performAutoClickAt(screenTapX, screenTapY, strategy, attempt, gen);
                    return;
                }
            } catch (Exception ignored) {}

            if (svc != null) {
                float[] a11yHit = svc.findTurnstileCheckboxCenter(wvRect, density);
                if (a11yHit != null && a11yHit.length == 2) {
                    performAutoClickAt(Math.round(a11yHit[0]), Math.round(a11yHit[1]), 0, attempt, gen);
                    return;
                }
            }
            mainHandler.postDelayed(() -> findAndClickTurnstile(attempt + 1, gen), 2200);
        });
    }

    private void pollTurnstileToken(final int poll, final int clickAttempt, final int gen) {
        if (gen != tsGen || !tsSolving || isRotating || isMediafireTriggering || isResetting) return;
        if (poll >= 15) {
            // 15s without navigation or token — retry click
            mainHandler.postDelayed(() -> findAndClickTurnstile(clickAttempt + 1, gen), 300);
            return;
        }
        webView.evaluateJavascript(JS_GET_TURNSTILE_TOKEN, token -> {
            if (gen != tsGen || !tsSolving) return;
            String t = (token != null) ? token.replaceAll("^\"|\"$", "") : "";
            if (!t.isEmpty()) {
                onTurnstileSolved();
            } else {
                mainHandler.postDelayed(() -> pollTurnstileToken(poll + 1, clickAttempt, gen), 1000);
            }
        });
    }

    private void onTurnstileSolved() {
        cancelTurnstileAutoClick();
        tvStatus.setTextColor(Color.parseColor("#00E676"));
        tvStatus.setText("Turnstile: solved! Submitting...");
        webView.evaluateJavascript(
            "try{window.__ls_cap_notice=false;window.__ls_xhr_done=false;}catch(e){}", null);
        mainHandler.postDelayed(() -> injectLiteScript(webView), 400);
    }

    private void injectLiteScript(WebView view) {
        if (view == null) return;
        String td = dynamicTargetDomain != null ? dynamicTargetDomain.replace("'", "") : "";
        if (!td.isEmpty()) {
            view.evaluateJavascript("window.__lite_td='" + td + "';" + SCRIPT_LITE, null);
        } else {
            view.evaluateJavascript(SCRIPT_LITE, null);
        }
    }

    private void handleBridgeMessage(String msg) {
        if (msg == null || !msg.startsWith("__LITE_BR__:")) return;
        String body = msg.substring("__LITE_BR__:".length());
        if (body.equals("M")) {
            runOnUiThread(() -> checkAndHandleMediafire("https://www.mediafire.com"));
        } else if (body.startsWith("T:")) {
            String domain = body.substring(2).toLowerCase().trim();
            if (!domain.isEmpty()) {
                dynamicTargetDomain = domain;
            }
        } else if (body.startsWith("S:")) {
            final String status = body.substring(2);
            runOnUiThread(() -> {
                if (!isRotating && !isMediafireTriggering && !isResetting && !status.isEmpty()) {
                    armWatchdog();
                    tvStatus.setTextColor(Color.parseColor("#00E676"));
                    tvStatus.setText(status);
                    if (status.contains("Cloudflare Check") || status.contains("solving Turnstile")) {
                        scheduleTurnstileAutoClick();
                    }
                }
            });
        }
    }



    @SuppressLint("SetJavaScriptEnabled")

    @Override

    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main);
        ensureAccessibilityServiceEnabled(false);
        new Thread(hardwareTouch::discoverIfNeeded).start();



        btnAirplane = findViewById(R.id.btn_airplane);

        btnReload = findViewById(R.id.btn_reload);

        tvStatus = findViewById(R.id.tv_status);
        tvStatus.setOnClickListener(v -> {
            if (!AutoClickService.isConnected()) {
                openAccessibilitySettings();
            }
        });

        tvIp = findViewById(R.id.tv_ip);

        progressBar = findViewById(R.id.progress_bar);

        webView = findViewById(R.id.webview);



        webView.setBackgroundColor(Color.WHITE);

        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null);



        // Keep CPU awake when screen is locked

        try {

            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);

            if (pm != null) {

                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Lite:WakeLock");

                wakeLock.acquire();

            }

        } catch (Exception ignored) {}



        CookieManager cookieManager = CookieManager.getInstance();

        cookieManager.setAcceptCookie(true);

        cookieManager.setAcceptThirdPartyCookies(webView, true);



        WebSettings settings = webView.getSettings();

        settings.setJavaScriptEnabled(true);

        settings.setDomStorageEnabled(true);

        settings.setDatabaseEnabled(true);

        settings.setAllowContentAccess(true);

        settings.setAllowFileAccess(true);

        settings.setLoadsImagesAutomatically(true);

        settings.setSupportMultipleWindows(false);

        settings.setJavaScriptCanOpenWindowsAutomatically(true);

        settings.setUseWideViewPort(true);

        settings.setLoadWithOverviewMode(true);

        settings.setCacheMode(WebSettings.LOAD_DEFAULT);

        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);



        // Suppress X-Requested-With header so request headers match standalone Chrome

        if (WebViewFeature.isFeatureSupported(WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST)) {

            WebSettingsCompat.setRequestedWithHeaderOriginAllowList(settings, Collections.emptySet());

        }



        // Initialize per-cycle device profile & User-Agent (synced Chrome version)
        rotateDeviceProfile();
        try {
            settings.setUserAgentString(activeUa);
        } catch (Exception ignored) {
            String baseUa = WebSettings.getDefaultUserAgent(this);
            String cleanUa = baseUa.replace("; wv", "").replaceAll("Version/\\d+\\.\\d+\\s*", "");
            settings.setUserAgentString(cleanUa);
        }

        // Console bridge replaces window.AndroidBridge to eliminate WebView bridge detection

        webView.setWebChromeClient(new WebChromeClient() {

            @Override
            public boolean onConsoleMessage(ConsoleMessage consoleMessage) {
                if (consoleMessage != null && consoleMessage.message() != null
                        && consoleMessage.message().startsWith("__LITE_BR__:")) {
                    handleBridgeMessage(consoleMessage.message());
                    return true;
                }
                return super.onConsoleMessage(consoleMessage);
            }

            @Override

            public void onProgressChanged(WebView view, int newProgress) {

                if (newProgress < 100) {

                    progressBar.setVisibility(View.VISIBLE);

                } else {

                    progressBar.setVisibility(View.GONE);

                }

                String curUrl = view.getUrl();

                if (newProgress >= 15 && curUrl != null && !curUrl.equals("about:blank")) {

                    view.evaluateJavascript(currentSpoofJs, null);

                    if (!tsSolving && !curUrl.contains("/cdn-cgi/") && !curUrl.contains("challenges.cloudflare.com")) {

                        injectLiteScript(view);

                    }

                }

            }



            @Override

            public boolean onJsAlert(WebView view, String url, String message, JsResult result) {

                result.confirm();

                return true;

            }



            @Override

            public boolean onJsConfirm(WebView view, String url, String message, JsResult result) {

                result.confirm();

                return true;

            }



            @Override

            public boolean onJsPrompt(WebView view, String url, String message, String defaultValue, JsPromptResult result) {

                result.confirm();

                return true;

            }

        });



        webView.setWebViewClient(new WebViewClient() {

            @SuppressLint("WebViewClientOnReceivedSslError")

            @Override

            public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {

                handler.proceed();

            }



            @Override

            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {

                return handleUrl(view, request.getUrl().toString());

            }



            @Override

            public boolean shouldOverrideUrlLoading(WebView view, String url) {

                return handleUrl(view, url);

            }



            @Override

            public void onPageStarted(WebView view, String url, Bitmap favicon) {

                super.onPageStarted(view, url, favicon);

                if (url != null && !url.equals("about:blank")) {

                    // New navigation cancels any pending Turnstile tap/poll from previous page
                    cancelTurnstileAutoClick();

                    // Chrome spoof first on every page — CF needs it before its JS runs
                    view.evaluateJavascript(currentSpoofJs, null);

                    if (url.contains("/cdn-cgi/") || url.contains("challenges.cloudflare.com")) {

                        tvStatus.setTextColor(Color.parseColor("#00BCD4"));

                        tvStatus.setText("CF Turnstile: auto-solving...");

                        armWatchdog();

                        scheduleTurnstileAutoClick();

                        return;

                    }

                    if (checkAndHandleMediafire(url)) return;

                    if (isKnownRogueAdUrl(url)) {

                        return;

                    }

                    injectLiteScript(view);

                }

            }



            @Override

            public void onLoadResource(WebView view, String url) {

                super.onLoadResource(view, url);

                if (url != null && !url.equals("about:blank")) {

                    checkAndHandleMediafire(url);

                }

            }



            @Override

            public void onPageFinished(WebView view, String url) {

                super.onPageFinished(view, url);

                progressBar.setVisibility(View.GONE);

                if (url == null || url.equals("about:blank")) return;



                view.evaluateJavascript(currentSpoofJs, null);

                if (url.contains("/cdn-cgi/") || url.contains("challenges.cloudflare.com")) {

                    tvStatus.setTextColor(Color.parseColor("#00BCD4"));

                    tvStatus.setText("CF Turnstile: auto-solving...");

                    scheduleTurnstileAutoClick();

                    return;

                }



                if (checkAndHandleMediafire(url)) return;



                if (isKnownRogueAdUrl(url)) {

                    triggerRogueRedirectReset(url);

                    return;

                }



                injectLiteScript(view);

            }



            @Override

            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {

                super.onReceivedError(view, errorCode, description, failingUrl);

                handleConnectionError();

            }



            @Override

            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {

                super.onReceivedError(view, request, error);

                if (request != null && request.isForMainFrame()) {

                    handleConnectionError();

                }

            }

        });



        btnAirplane.setOnClickListener(v -> startAirplaneReset());

        btnReload.setOnClickListener(v -> refreshIpAndLoad(true));



        updateIpAddress();

        refreshIpAndLoad(true);

    }



    private void handleConnectionError() {

        if (isRotating || isResetting || isHandlingError || isMediafireTriggering) return;

        isHandlingError = true;



        new Thread(() -> {

            for (int i = 0; i < 40; i++) {

                try { Thread.sleep(700); } catch (InterruptedException ignored) {}

                if (isInternetAvailable()) {

                    break;

                }

            }

            try { Thread.sleep(500); } catch (InterruptedException ignored) {}

            mainHandler.post(() -> {

                isHandlingError = false;

                if (!isRotating && !isResetting && !isMediafireTriggering) {

                    if (webView != null) webView.reload();

                }

            });

        }).start();

    }



    private boolean isKnownRogueAdUrl(String url) {

        if (url == null) return false;

        String lower = url.toLowerCase();

        // NEVER consider Google, telugujobzhub, portalresult, liteshort, cloudflare, or mediafire as rogue

        if (lower.contains("google.") || lower.contains("liteshort.com") || lower.contains("mediafire.com") ||

            lower.contains("cloudflare.com") || lower.contains("/cdn-cgi/")) {

            return false;

        }

        if (!dynamicTargetDomain.isEmpty() && lower.contains(dynamicTargetDomain)) {

            return false;

        }

        if (lower.contains("gadinow.in") || lower.contains("telugujobzhub.in") || lower.contains("portalresult")) {

            return false;

        }

        return lower.contains("omg10.com") ||

               lower.contains("popads") ||

               lower.contains("adsterra") ||

               lower.contains("bet365") ||

               lower.contains("1xbet") ||

               lower.contains("trafficjunky") ||

               lower.contains("exoclick") ||

               lower.contains("hilltopads") ||

               lower.contains("propellerads") ||

               lower.contains("clickadu") ||

               lower.contains("monetag") ||

               lower.contains("coinhive") ||

               lower.contains("doubleclick") ||

               lower.contains("adtrue") ||

               lower.contains("syndication") ||

               lower.contains("ey43.com") ||

               lower.contains("ouo.io") ||

               lower.contains("shrinkme.io");

    }



    private boolean handleUrl(WebView view, String url) {

        if (url == null) return false;

        String lower = url.toLowerCase();

        if (checkAndHandleMediafire(url)) {

            return true;

        }

        if (isKnownRogueAdUrl(url)) {

            mainHandler.post(() -> {

                tvStatus.setText("Blocked ad: " + (url.length() > 25 ? url.substring(0, 25) + "..." : url));

            });

            return true;

        }



        // Handle Android Chrome Intent schemes (intent://lucky.telugujobzhub.in/...)

        if (url.startsWith("intent://")) {

            try {

                Intent intent = Intent.parseUri(url, Intent.URI_INTENT_SCHEME);

                String fallbackUrl = intent.getStringExtra("browser_fallback_url");

                if (fallbackUrl != null && !fallbackUrl.isEmpty()) {

                    view.loadUrl(fallbackUrl);

                    return true;

                }

                String raw = url.substring("intent://".length());

                int hashIdx = raw.indexOf("#Intent;");

                if (hashIdx != -1) raw = raw.substring(0, hashIdx);

                String scheme = url.contains("scheme=http;") ? "http" : "https";

                String dest = scheme + "://" + raw;

                try {

                    android.net.Uri u = android.net.Uri.parse(dest);

                    if (u.getHost() != null) {

                        dynamicTargetDomain = u.getHost().toLowerCase().replace("www.", "");

                    }

                } catch (Exception ignored) {}

                view.loadUrl(dest);

                return true;

            } catch (Exception ignored) {}

        }



        if (url.startsWith("http://") || url.startsWith("https://")) {

            return false;

        }

        return true;

    }



    // Rogue Redirect Reset

    private synchronized void triggerRogueRedirectReset(String rogueUrl) {

        if (isRotating || isMediafireTriggering || isResetting) return;

        isResetting = true;

        disarmWatchdog();



        mainHandler.post(() -> {

            try {

                if (webView != null) {

                    webView.stopLoading();

                    webView.loadUrl("about:blank");

                }

            } catch (Exception ignored) {}



            tvStatus.setTextColor(Color.parseColor("#FF5252"));

            tvStatus.setText("Resetting...");

            Toast.makeText(MainActivity.this, "Resetting shortener...", Toast.LENGTH_SHORT).show();



            mainHandler.postDelayed(() -> {

                isResetting = false;

                startAirplaneReset();

            }, 1500);

        });

    }



    private synchronized boolean checkAndHandleMediafire(String url) {

        if (url == null) return false;

        String lower = url.toLowerCase();

        if (lower.contains("mediafire.com")) {

            if (isRotating || isMediafireTriggering || isResetting) {

                return true;

            }

            isMediafireTriggering = true;

            disarmWatchdog();



            mainHandler.post(() -> {

                try {

                    if (webView != null) {

                        webView.stopLoading();

                        webView.loadUrl("about:blank");

                    }

                } catch (Exception ignored) {}



                wipeSession();



                tvStatus.setTextColor(Color.parseColor("#00E676"));

                tvStatus.setText("MediaFire Detected! Rotating IP...");

                Toast.makeText(MainActivity.this, "MediaFire Detected! Rotating IP...", Toast.LENGTH_SHORT).show();



                mainHandler.postDelayed(() -> {

                    isMediafireTriggering = false;

                    startAirplaneReset();

                }, 2000);

            });

            return true;

        }

        return false;

    }



    private boolean runRootCommand(String command) {

        try {

            Process p = Runtime.getRuntime().exec("su");

            DataOutputStream os = new DataOutputStream(p.getOutputStream());

            os.writeBytes(command + "\n");

            os.writeBytes("exit\n");

            os.flush();

            int exit = p.waitFor();

            return (exit == 0);

        } catch (Exception ignored) {

            return false;

        }

    }



    private void updateIpAddress() {

        new Thread(() -> {

            String ip = fetchPublicIp();

            mainHandler.post(() -> {

                currentIp = ip;

                tvIp.setText("IP: " + ip);

            });

        }).start();

    }



    private String fetchPublicIp() {

        String[] endpoints = new String[]{

            "https://api.ipify.org",

            "https://icanhazip.com",

            "https://checkip.amazonaws.com"

        };

        for (String endpoint : endpoints) {

            try {

                URL url = new URL(endpoint);

                HttpURLConnection conn = (HttpURLConnection) url.openConnection();

                conn.setConnectTimeout(4000);

                conn.setReadTimeout(4000);

                conn.setRequestMethod("GET");

                if (conn.getResponseCode() == 200) {

                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));

                    String ip = reader.readLine();

                    reader.close();

                    if (ip != null && !ip.trim().isEmpty()) {

                        return ip.trim();

                    }

                }

            } catch (Exception ignored) {}

        }

        return "Unknown";

    }



    private void setButtonsEnabled(boolean enabled) {

        btnAirplane.setEnabled(enabled);

        btnReload.setEnabled(enabled);

    }



    private void startAirplaneReset() {

        if (isRotating) return;

        isRotating = true;
        cancelTurnstileAutoClick();

        isMediafireTriggering = false;

        isResetting = false;

        isHandlingError = false;

        disarmWatchdog();



        mainHandler.post(() -> {

            setButtonsEnabled(false);

            tvStatus.setTextColor(Color.parseColor("#FFA500"));

            tvStatus.setText("Airplane ON...");

        });



        new Thread(() -> {

            // Proven root airplane toggle (works across Android 11, 12, 13, 14)

            runRootCommand("cmd connectivity airplane-mode enable || settings put global airplane_mode_on 1");



            // Randomize Android ID silently via root during airplane mode toggle

            try {

                StringBuilder sb = new StringBuilder();

                for (int i = 0; i < 16; i++) {

                    sb.append(Integer.toHexString(RANDOM.nextInt(16)));

                }

                String newAid = sb.toString();
                runRootCommand("settings put secure android_id " + newAid + "; content call --uri content://settings/secure --method PUT_secure --arg android_id --extra value:s:" + newAid + "; rm -f /data/data/com.google.android.gms/shared_prefs/adid_settings.xml");

            } catch (Exception ignored) {}



            try { Thread.sleep(2000); } catch (InterruptedException ignored) {}



            mainHandler.post(() -> tvStatus.setText("Airplane OFF..."));

            runRootCommand("cmd connectivity airplane-mode disable || settings put global airplane_mode_on 0");



            mainHandler.post(() -> tvStatus.setText("Connecting 4G..."));



            boolean connected = false;

            for (int i = 0; i < 45; i++) {

                try { Thread.sleep(500); } catch (InterruptedException ignored) {}

                if (isInternetAvailable()) {

                    connected = true;

                    break;

                }

            }



            if (!connected) {

                mainHandler.post(() -> tvStatus.setText("Awaiting 4G..."));

                try { Thread.sleep(3000); } catch (InterruptedException ignored) {}

            } else {

                try { Thread.sleep(500); } catch (InterruptedException ignored) {}

            }



            String newIp = fetchPublicIp();



            for (int ipRetry = 1; ipRetry <= 3; ipRetry++) {
                if (previousIp.isEmpty() || previousIp.equals("...") || previousIp.equals("Connected") || previousIp.equals("Unknown") || !newIp.equals(previousIp)) {
                    break;
                }
                final int retryNum = ipRetry;
                mainHandler.post(() -> tvStatus.setText("Same IP! Re-toggling Airplane (" + retryNum + "/3)..."));
                runRootCommand("cmd connectivity airplane-mode enable || settings put global airplane_mode_on 1");
                try { Thread.sleep(2500); } catch (InterruptedException ignored) {}
                runRootCommand("cmd connectivity airplane-mode disable || settings put global airplane_mode_on 0");
                for (int i = 0; i < 40; i++) {
                    try { Thread.sleep(500); } catch (InterruptedException ignored) {}
                    if (isInternetAvailable()) break;
                }
                try { Thread.sleep(500); } catch (InterruptedException ignored) {}
                newIp = fetchPublicIp();
            }

            previousIp = newIp;



            final String finalIp = newIp;

            mainHandler.post(() -> {

                currentIp = finalIp;

                tvIp.setText("IP: " + finalIp);

                tvStatus.setText("Ready");

                setButtonsEnabled(true);

                isRotating = false;



                refreshIpAndLoad(true);

            });

        }).start();

    }



    private boolean isInternetAvailable() {

        try {

            HttpURLConnection conn = (HttpURLConnection) (new URL("https://connectivitycheck.gstatic.com/generate_204").openConnection());

            conn.setRequestProperty("User-Agent", "Android");

            conn.setConnectTimeout(1500);

            conn.setReadTimeout(1500);

            conn.connect();

            return (conn.getResponseCode() == 204);

        } catch (Exception e) {

            return false;

        }

    }



    private void wipeSession() {

        try {

            CookieManager.getInstance().removeAllCookies(null);

            CookieManager.getInstance().flush();

            WebStorage.getInstance().deleteAllData();

            if (webView != null) {

                webView.clearHistory();

                webView.clearCache(true);

                webView.clearFormData();

                webView.clearSslPreferences();

            }

        } catch (Exception ignored) {}

    }



    private void refreshIpAndLoad(boolean reloadWeb) {

        wipeSession();

        armWatchdog();



        // Rotate full device profile (UA + GPU + CPU/RAM + Canvas/Audio seeds) for new cycle
        rotateDeviceProfile();
        try {
            if (webView != null) {
                webView.getSettings().setUserAgentString(activeUa);
            }
        } catch (Exception ignored) {
            String baseUa = WebSettings.getDefaultUserAgent(this);
            String cleanUa = baseUa.replace("; wv", "").replaceAll("Version/\\d+\\.\\d+\\s*", "");
            if (webView != null) {
                webView.getSettings().setUserAgentString(cleanUa);
            }
        }

        if (reloadWeb && webView != null) {

            tvStatus.setTextColor(Color.parseColor("#29B6F6"));

            tvStatus.setText("Loading Shortener...");

            webView.loadUrl(TARGET_URL);

        }

    }



    @Override

    protected void onResume() {

        super.onResume();

        // Case 1: User enabled accessibility service manually — retry Turnstile auto-click
        if (waitingA11yResume && AutoClickService.isConnected()) {

            waitingA11yResume = false;

            cancelTurnstileAutoClick();

            scheduleTurnstileAutoClick();

        }

        // Case 2: User returned from Chrome after solving CF manually — try to extract cookie
        if (cfChromeLaunched && !cfCookieBridge.isPolling()) {
            // Resume polling in case it was cancelled or hadn't started yet
            final String host = cfChallengeHost;
            cfCookieBridge.pollForCfClearance(host, 30000, new CfCookieBridge.Callback() {
                @Override
                public void onClearanceFound(String cookieValue) {
                    mainHandler.post(() -> {
                        cfChromeLaunched = false;
                        tvStatus.setTextColor(Color.parseColor("#00E676"));
                        tvStatus.setText("CF cookie injected! Reloading...");
                        CfCookieBridge.injectClearanceCookie(host, cookieValue);
                        CfCookieBridge.injectClearanceCookie("liteshort.com", cookieValue);
                        cancelTurnstileAutoClick();
                        mainHandler.postDelayed(() -> {
                            if (!isRotating && !isResetting) {
                                webView.loadUrl(TARGET_URL);
                            }
                        }, 600);
                    });
                }
                @Override
                public void onTimeout() {
                    mainHandler.post(() -> {
                        cfChromeLaunched = false;
                    });
                }
            });
        }

    }



    @Override

    protected void onPause() {

        super.onPause();

        if (webView != null) {

            webView.resumeTimers();

        }

    }



    @Override

    protected void onStop() {

        super.onStop();

        if (webView != null) {

            webView.resumeTimers();

        }

    }



    @Override

    protected void onDestroy() {

        disarmWatchdog();

        cfCookieBridge.cancel();

        try {

            if (wakeLock != null && wakeLock.isHeld()) {

                wakeLock.release();

            }

        } catch (Exception ignored) {}

        super.onDestroy();

    }

}

