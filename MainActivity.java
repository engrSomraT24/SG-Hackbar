package com.sigma.hackbar;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.JsPromptResult;
import android.webkit.JsResult;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;

import androidx.webkit.WebViewAssetLoader;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.Charset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * SG Hackbar — শুধু Hackbar দিয়ে বানানো অ্যাপ।
 * assets/hackbar/index.html লোড করে (https://appassets.androidplatform.net/...),
 * আর ওয়েবসাইট iframe-এ খোলার সময় X-Frame-Options / frame-ancestors বাদ দেয়,
 * যাতে সব সাইট Hackbar-এর ভেতরে সরাসরি খোলে।
 */
public class MainActivity extends Activity {

    private static final String HOST = "appassets.androidplatform.net";
    private static final String HOME = "https://" + HOST + "/assets/hackbar/index.html";
    private static final int REQ_FILE = 1001;
    private static final int MAX_INJECT_BYTES = 4 * 1024 * 1024;

    private WebView web;
    private WebViewAssetLoader loader;
    private ValueCallback<Uri[]> fileCallback;

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);

        loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        web = new WebView(this);
        web.setBackgroundColor(Color.BLACK);
        web.setVerticalScrollBarEnabled(false);
        web.setHorizontalScrollBarEnabled(false);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setLoadWithOverviewMode(false);
        s.setUseWideViewPort(false);

        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(web, true);

        web.addJavascriptInterface(new Bridge(), "AndroidApp");
        web.setWebViewClient(new HackbarClient());
        web.setWebChromeClient(new HackbarChrome());

        if (savedInstanceState != null) {
            web.restoreState(savedInstanceState);
        } else {
            web.loadUrl(HOME);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (web != null) web.saveState(outState);
    }

    @Override
    protected void onPause() {
        super.onPause();
        CookieManager.getInstance().flush();
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }

    /** ব্যাক বোতাম: আগে সেটিংস/নোট বন্ধ, তারপর Hackbar-এর < (Back), শেষে পেজ হিস্ট্রি। Exit বাটনে অ্যাপ বন্ধ হয়। */
    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        if (web != null) {
            web.evaluateJavascript("window.__sgBack&&window.__sgBack()", null);
        } else {
            super.onBackPressed();
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQ_FILE) {
            if (fileCallback != null) {
                Uri[] r = WebChromeClient.FileChooserParams.parseResult(resultCode, data);
                fileCallback.onReceiveValue(r);
                fileCallback = null;
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    // ------------------------------------------------------------------ JS ব্রিজ
    private class Bridge {
        @JavascriptInterface
        public void exit() {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    finish();
                }
            });
        }

        @JavascriptInterface
        public void copy(String text) {
            ClipboardManager cb = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cb != null) cb.setPrimaryClip(ClipData.newPlainText("SG Hackbar", text == null ? "" : text));
        }

        @JavascriptInterface
        public String paste() {
            try {
                ClipboardManager cb = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cb != null && cb.hasPrimaryClip() && cb.getPrimaryClip().getItemCount() > 0) {
                    CharSequence t = cb.getPrimaryClip().getItemAt(0).coerceToText(MainActivity.this);
                    return t == null ? "" : t.toString();
                }
            } catch (Exception ignored) {
            }
            return "";
        }
    }

    // ------------------------------------------------------------------ WebViewClient
    private class HackbarClient extends WebViewClient {

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            Uri u = request.getUrl();
            if (HOST.equals(u.getHost())) return false;
            // Hackbar-এর বাইরের মূল-পেজ নেভিগেশন (যেমন window.open) → বাইরের ব্রাউজারে
            if (request.isForMainFrame()) {
                try {
                    Intent i = new Intent(Intent.ACTION_VIEW, u);
                    i.addCategory(Intent.CATEGORY_BROWSABLE);
                    startActivity(i);
                } catch (Exception ignored) {
                }
                return true;
            }
            return false;
        }

        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            Uri u = request.getUrl();
            if (HOST.equals(u.getHost())) {
                return loader.shouldInterceptRequest(u);
            }
            String scheme = u.getScheme();
            if (!request.isForMainFrame()
                    && "GET".equalsIgnoreCase(request.getMethod())
                    && ("http".equals(scheme) || "https".equals(scheme))) {
                String accept = request.getRequestHeaders().get("Accept");
                if (accept != null && accept.contains("text/html")) {
                    return fetchFrame(request);
                }
            }
            return null;
        }
    }

    /**
     * iframe-এ খোলা HTML পেজ নিজে এনে X-Frame-Options ও CSP frame-ancestors বাদ দিয়ে ফেরত দেয়।
     * কোনো সমস্যা হলে null ফেরত দেয় (তখন WebView নিজে লোড করে)।
     */
    private WebResourceResponse fetchFrame(WebResourceRequest r) {
        HttpURLConnection c = null;
        try {
            String orig = r.getUrl().toString();
            String cur = orig;
            int code = 0;
            for (int i = 0; i < 8; i++) {
                c = (HttpURLConnection) new URL(cur).openConnection();
                c.setInstanceFollowRedirects(false);
                c.setConnectTimeout(15000);
                c.setReadTimeout(30000);
                for (Map.Entry<String, String> h : r.getRequestHeaders().entrySet()) {
                    String k = h.getKey();
                    if (k.equalsIgnoreCase("Accept-Encoding") || k.equalsIgnoreCase("Cookie")
                            || k.equalsIgnoreCase("Host") || k.equalsIgnoreCase("Content-Length")) continue;
                    c.setRequestProperty(k, h.getValue());
                }
                String ck = CookieManager.getInstance().getCookie(cur);
                if (ck != null && !ck.isEmpty()) c.setRequestProperty("Cookie", ck);
                code = c.getResponseCode();
                saveCookies(cur, c);
                if (code >= 300 && code < 400) {
                    String loc = c.getHeaderField("Location");
                    if (loc == null) break;
                    cur = new URL(new URL(cur), loc).toString();
                    c.disconnect();
                    c = null;
                    continue;
                }
                break;
            }
            if (c == null || (code >= 300 && code < 400)) return null;

            String ctype = c.getContentType();
            String mime = "text/html";
            String enc = null;
            if (ctype != null) {
                String[] parts = ctype.split(";");
                if (parts.length > 0 && !parts[0].trim().isEmpty()) mime = parts[0].trim();
                Matcher m = Pattern.compile("charset=([^;\\s]+)", Pattern.CASE_INSENSITIVE).matcher(ctype);
                if (m.find()) enc = m.group(1).replace("\"", "");
            }

            Map<String, String> headers = new HashMap<String, String>();
            for (Map.Entry<String, List<String>> e : c.getHeaderFields().entrySet()) {
                String k = e.getKey();
                if (k == null) continue;
                String lk = k.toLowerCase();
                if (lk.equals("x-frame-options") || lk.equals("content-encoding") || lk.equals("content-length")
                        || lk.equals("transfer-encoding") || lk.equals("set-cookie") || lk.equals("content-type")
                        || lk.equals("connection") || lk.equals("keep-alive")) continue;
                StringBuilder v = new StringBuilder();
                for (String x : e.getValue()) {
                    if (v.length() > 0) v.append(", ");
                    v.append(x);
                }
                String val = v.toString();
                if (lk.equals("content-security-policy")) {
                    val = val.replaceAll("(?i)frame-ancestors[^;]*;?", "").trim();
                    if (val.isEmpty()) continue;
                }
                headers.put(k, val);
            }

            InputStream in;
            try {
                in = code >= 400 ? c.getErrorStream() : c.getInputStream();
            } catch (Exception e) {
                in = c.getErrorStream();
            }
            if (in == null) in = new ByteArrayInputStream(new byte[0]);

            // ঘুরে অন্য ঠিকানায় গেলে রিলেটিভ লিংক ঠিক রাখতে <base> বসাই
            if (!cur.equals(orig) && mime.toLowerCase().contains("html")) {
                byte[] body = readAll(in, MAX_INJECT_BYTES);
                Charset cs = Charset.forName("UTF-8");
                try {
                    if (enc != null) cs = Charset.forName(enc);
                } catch (Exception ignored) {
                }
                String html = new String(body, cs);
                if (!Pattern.compile("<base\\s", Pattern.CASE_INSENSITIVE).matcher(html).find()) {
                    String tag = "<base href=\"" + cur.replace("\"", "%22") + "\">";
                    Matcher hm = Pattern.compile("<head[^>]*>", Pattern.CASE_INSENSITIVE).matcher(html);
                    html = hm.find() ? html.substring(0, hm.end()) + tag + html.substring(hm.end()) : tag + html;
                }
                in = new ByteArrayInputStream(html.getBytes(cs));
                if (enc == null) enc = "UTF-8";
            }

            String reason = c.getResponseMessage();
            if (reason == null || reason.trim().isEmpty()) reason = code == 200 ? "OK" : "Status";
            return new WebResourceResponse(mime, enc, code, reason, headers, in);
        } catch (Exception e) {
            return null;
        }
    }

    private void saveCookies(String url, HttpURLConnection c) {
        List<String> sc = c.getHeaderFields().get("Set-Cookie");
        if (sc == null) return;
        CookieManager cm = CookieManager.getInstance();
        for (String s : sc) cm.setCookie(url, s);
    }

    private static byte[] readAll(InputStream in, int max) throws java.io.IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
            if (out.size() > max) break;
        }
        in.close();
        return out.toByteArray();
    }

    // ------------------------------------------------------------------ WebChromeClient
    private class HackbarChrome extends WebChromeClient {

        // ছবি আপলোড (Hackbar সেটিংসের "ছবি থেকে অটো ডিজাইন") ও যেকোনো <input type=file>
        @Override
        public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
            if (fileCallback != null) fileCallback.onReceiveValue(null);
            fileCallback = callback;
            try {
                startActivityForResult(params.createIntent(), REQ_FILE);
            } catch (Exception e) {
                fileCallback = null;
                return false;
            }
            return true;
        }

        @Override
        public boolean onJsAlert(WebView view, String url, String message, final JsResult result) {
            new AlertDialog.Builder(MainActivity.this)
                    .setMessage(message)
                    .setPositiveButton(android.R.string.ok, (d, w) -> result.confirm())
                    .setOnCancelListener(d -> result.cancel())
                    .show();
            return true;
        }

        @Override
        public boolean onJsConfirm(WebView view, String url, String message, final JsResult result) {
            new AlertDialog.Builder(MainActivity.this)
                    .setMessage(message)
                    .setPositiveButton(android.R.string.ok, (d, w) -> result.confirm())
                    .setNegativeButton(android.R.string.cancel, (d, w) -> result.cancel())
                    .setOnCancelListener(d -> result.cancel())
                    .show();
            return true;
        }

        @Override
        public boolean onJsPrompt(WebView view, String url, String message, String defaultValue, final JsPromptResult result) {
            final EditText et = new EditText(MainActivity.this);
            et.setText(defaultValue == null ? "" : defaultValue);
            new AlertDialog.Builder(MainActivity.this)
                    .setMessage(message)
                    .setView(et)
                    .setPositiveButton(android.R.string.ok, (d, w) -> result.confirm(et.getText().toString()))
                    .setNegativeButton(android.R.string.cancel, (d, w) -> result.cancel())
                    .setOnCancelListener(d -> result.cancel())
                    .show();
            return true;
        }
    }
}
