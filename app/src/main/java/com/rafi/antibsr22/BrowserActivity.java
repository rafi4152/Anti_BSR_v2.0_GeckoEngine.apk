package com.rafi.antibsr22;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Message;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.OpenableColumns;
import android.text.InputType;
import android.view.Gravity;
import android.view.SoundEffectConstants;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.webkit.ProxyConfig;
import androidx.webkit.ProxyController;
import androidx.webkit.WebSettingsCompat;
import androidx.webkit.WebViewFeature;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class BrowserActivity extends Activity {

    private static final String[] AD_DOMAINS = {
        "doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "adnxs.com", "taboola.com", "outbrain.com", "popads.net",
        "propellerads.com", "exoclick.com", "juicyads.com", "mc.yandex.ru"
    };

    private FrameLayout webContainer;
    private LinearLayout tabStrip, shortcutStrip;
    private ProgressBar progressBar;
    private EditText etUrl;
    private SharedPreferences sp;
    private JSONObject profile;

    private List<WebView> tabs = new ArrayList<>();
    private List<String> tabTitles = new ArrayList<>();
    private List<String> tabUrls = new ArrayList<>();
    private int activeIdx = 0;

    private CopyOnWriteArrayList<String> sniffedMp4 = new CopyOnWriteArrayList<>();
    private ValueCallback<Uri[]> pendingUploadCallback;
    private String pendingDownloadUrl;
    private static final int REQ_FILE_UPLOAD = 807;
    private static final int REQ_DL_PERM = 808;

    private boolean desktopMode = false;
    private boolean forceDarkLocal = false;
    private boolean adBlockLocal = true;
    private long lastBackPressMs = 0L;
    private String cachedDockJs = "";

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private void feedback(View v) {
        if (sp == null) return;
        if (sp.getBoolean("ui_sound", true) && v != null) {
            try { v.playSoundEffect(SoundEffectConstants.CLICK); } catch (Exception ignored) {}
        }
        if (sp.getBoolean("ui_vibrate", true)) {
            try {
                Vibrator vb = (Vibrator) getSystemService(VIBRATOR_SERVICE);
                if (vb != null && vb.hasVibrator()) {
                    if (Build.VERSION.SDK_INT >= 26) vb.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE));
                    else vb.vibrate(18);
                }
            } catch (Exception ignored) {}
        }
    }

    private Drawable btn3DBox(String topHex, String botHex, String stroke, int rad) {
        GradientDrawable g = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{ Color.parseColor(topHex), Color.parseColor(botHex) }
        );
        g.setCornerRadius(dp(rad));
        if (stroke != null) g.setStroke(dp(1), Color.parseColor(stroke));
        if (Build.VERSION.SDK_INT >= 21) return new RippleDrawable(ColorStateList.valueOf(Color.parseColor("#55FFFFFF")), g, null);
        return g;
    }

    private void copyClip(String label, String val) {
        if (val == null || val.trim().isEmpty()) { Toast.makeText(this, label + " খালি!", Toast.LENGTH_SHORT).show(); return; }
        ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText(label, val));
        Toast.makeText(this, "📋 " + label + " কপি হয়েছে ✅", Toast.LENGTH_SHORT).show();
    }

    private String loadAssetDockJs() {
        if (!cachedDockJs.isEmpty()) return cachedDockJs;
        try {
            BufferedReader br = new BufferedReader(new InputStreamReader(getAssets().open("dock_22.js"), "UTF-8"));
            StringBuilder sb = new StringBuilder(); String l;
            while ((l = br.readLine()) != null) sb.append(l).append("\n");
            br.close();
            cachedDockJs = sb.toString();
        } catch (Exception ignored) {}
        return cachedDockJs;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(null);
        sp = getSharedPreferences("ABSR_V22", MODE_PRIVATE);
        forceDarkLocal = sp.getBoolean("global_force_dark", false);
        adBlockLocal = sp.getBoolean("global_adblock", false);
        try {
            String raw = getIntent().getStringExtra("profile_json");
            profile = (raw != null && !raw.isEmpty()) ? new JSONObject(raw) : new JSONObject().put("id", "def").put("name", "X-22-#1");
            desktopMode = profile.optBoolean("desktop", false);
        } catch (Exception e) { profile = new JSONObject(); }

        setTaskDescription(new ActivityManager.TaskDescription("⚡ " + profile.optString("name", "Profile") + " • 2.2"));

        // STRICT ISOLATION: Wipe global WebView cookies/storage & restore ONLY this profile's vault!
        String pid = profile.optString("id", "def");
        CookieVaultEngine.restoreProfileCookies(this, pid, profile.optString("cookies_header", ""));

        // Apply Per-Profile Proxy via AndroidX ProxyController if set
        applyProfileProxy(profile.optString("proxy", ""));

        buildBrowserUI();
        renderShortcuts();

        String startUrl = profile.optString("start_url", "https://x.com");
        if (startUrl.isEmpty()) startUrl = "https://x.com";
        createNewTab("Home", startUrl, true);
    }

    private void applyProfileProxy(String proxyStr) {
        try {
            if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) return;
            String s = proxyStr == null ? "" : proxyStr.trim();
            if (s.isEmpty()) {
                ProxyController.getInstance().clearProxyOverride(Runnable::run, () -> {});
                return;
            }
            String scheme = "http://";
            String clean = s;
            if (clean.startsWith("socks5://")) { scheme = "socks5://"; clean = clean.substring(9); }
            else if (clean.startsWith("https://")) { scheme = "https://"; clean = clean.substring(8); }
            else if (clean.startsWith("http://")) { clean = clean.substring(7); }
            if (clean.contains("@")) clean = clean.substring(clean.indexOf("@") + 1);
            String[] p = clean.split(":");
            if (p.length >= 2) {
                ProxyConfig cfg = new ProxyConfig.Builder().addProxyRule(scheme + p[0] + ":" + p[1]).build();
                ProxyController.getInstance().setProxyOverride(cfg, Runnable::run, () -> {});
            }
        } catch (Throwable ignored) {}
    }

    private void buildBrowserUI() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#051412"));
        root.setFitsSystemWindows(true);
        if (Build.VERSION.SDK_INT >= 20) {
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                v.setPadding(0, insets.getSystemWindowInsetTop(), 0, insets.getSystemWindowInsetBottom());
                return insets;
            });
        }

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.VERTICAL);
        top.setBackgroundColor(Color.parseColor("#091F1C"));
        top.setPadding(dp(8), dp(7), dp(8), dp(4));

        LinearLayout urlRow = new LinearLayout(this);
        urlRow.setOrientation(LinearLayout.HORIZONTAL); urlRow.setGravity(Gravity.CENTER_VERTICAL);

        etUrl = new EditText(this);
        etUrl.setHint("Search Google or enter URL..."); etUrl.setTextColor(Color.WHITE); etUrl.setHintTextColor(Color.parseColor("#94A3B8"));
        etUrl.setTextSize(13); etUrl.setSingleLine(true); etUrl.setImeOptions(EditorInfo.IME_ACTION_GO);
        etUrl.setBackground(btn3DBox("#0A1D1A", "#051210", "#115E59", 11));
        etUrl.setPadding(dp(10), dp(7), dp(10), dp(7));
        etUrl.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button bGo = new Button(this);
        bGo.setText("Go"); bGo.setTextColor(Color.BLACK); bGo.setTextSize(12); bGo.setTypeface(null, Typeface.BOLD);
        bGo.setAllCaps(false); bGo.setMinHeight(0); bGo.setMinimumHeight(0); bGo.setPadding(dp(12), dp(7), dp(12), dp(7));
        bGo.setBackground(btn3DBox("#34FA92", "#00C853", null, 11));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        glp.setMargins(dp(5), 0, dp(4), 0); bGo.setLayoutParams(glp);

        Button bMenu = new Button(this);
        bMenu.setText("⋮"); bMenu.setTextColor(Color.WHITE); bMenu.setTextSize(17);
        bMenu.setMinHeight(0); bMenu.setMinimumHeight(0); bMenu.setPadding(dp(9), dp(5), dp(9), dp(5));
        bMenu.setBackground(btn3DBox("#134E4A", "#0C2E2A", "#14B8A6", 11));

        urlRow.addView(etUrl); urlRow.addView(bGo); urlRow.addView(bMenu);

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(3)));

        HorizontalScrollView sScr = new HorizontalScrollView(this);
        sScr.setHorizontalScrollBarEnabled(false); sScr.setPadding(0, dp(4), 0, dp(2));
        shortcutStrip = new LinearLayout(this); shortcutStrip.setOrientation(LinearLayout.HORIZONTAL);
        sScr.addView(shortcutStrip);

        HorizontalScrollView tScr = new HorizontalScrollView(this);
        tScr.setHorizontalScrollBarEnabled(false); tScr.setPadding(0, dp(3), 0, 0);
        tabStrip = new LinearLayout(this); tabStrip.setOrientation(LinearLayout.HORIZONTAL);
        tScr.addView(tabStrip);

        top.addView(urlRow); top.addView(progressBar); top.addView(sScr); top.addView(tScr);

        webContainer = new FrameLayout(this);
        webContainer.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // 3D Glossy Bottom Control Bar: Purple [🎬 X Video Card] + Gold [🍪Vault] + Red [■Exit]
        LinearLayout bot = new LinearLayout(this);
        bot.setOrientation(LinearLayout.HORIZONTAL);
        bot.setBackgroundColor(Color.parseColor("#091F1C"));
        bot.setPadding(dp(5), dp(6), dp(5), dp(7));

        bot.addView(botBtn("◀", "#134E4A", "#0A2A27", Color.WHITE, 0.7f, v -> {
            if (!tabs.isEmpty() && tabs.get(activeIdx).canGoBack()) tabs.get(activeIdx).goBack();
        }));
        bot.addView(botBtn("🏠", "#1A3A2E", "#0C2119", Color.parseColor("#00E676"), 0.75f, v -> saveSnapshotAndExit()));
        bot.addView(botBtn("🎬 X Video Card", "#A855F7", "#6B21A8", Color.WHITE, 1.75f, v -> launchXVideoCard()));
        bot.addView(botBtn("🍪Vault", "#134E4A", "#0A2A27", Color.parseColor("#FACC15"), 1.0f, v -> openInstantCookieVault()));
        bot.addView(botBtn("■Exit", "#E11D48", "#9F1239", Color.WHITE, 0.9f, v -> saveSnapshotAndExit()));

        root.addView(top); root.addView(webContainer); root.addView(bot);
        setContentView(root);

        bGo.setOnClickListener(v -> { feedback(v); navigateSmart(etUrl.getText().toString().trim()); });
        etUrl.setOnEditorActionListener((v, a, e) -> { bGo.performClick(); return true; });
        bMenu.setOnClickListener(v -> { feedback(v); showColorful3DMenu(); });
    }

    private Button botBtn(String t, String topHex, String botHex, int txtColor, float weight, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(t); b.setTextColor(txtColor); b.setTextSize(10.5f); b.setTypeface(null, Typeface.BOLD);
        b.setAllCaps(false); b.setMinHeight(0); b.setMinimumHeight(0); b.setSingleLine(true);
        b.setPadding(dp(2), dp(9), dp(2), dp(9));
        b.setBackground(btn3DBox(topHex, botHex, "#1E6B61", 10));
        if (Build.VERSION.SDK_INT >= 21) b.setElevation(dp(4));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight);
        lp.setMargins(dp(2), 0, dp(2), 0); b.setLayoutParams(lp);
        b.setOnClickListener(v -> { feedback(v); click.onClick(v); });
        return b;
    }

    private WebView createNewTab(String title, String url, boolean loadUrlNow) {
        final WebView wv = new WebView(this);
        wv.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        WebSettings ws = wv.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setDatabaseEnabled(true);
        ws.setAllowFileAccess(true);
        ws.setAllowContentAccess(true);
        ws.setJavaScriptCanOpenWindowsAutomatically(true);
        ws.setSupportMultipleWindows(true);
        ws.setMediaPlaybackRequiresUserGesture(false);
        ws.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        ws.setUseWideViewPort(true);
        ws.setLoadWithOverviewMode(true);
        ws.setBuiltInZoomControls(true);
        ws.setDisplayZoomControls(false);

        // MAX WEBVIEW STEALTH: Strip X-Requested-With header so X does NOT see app package ID!
        try {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST)) {
                WebSettingsCompat.setRequestedWithHeaderOriginAllowList(ws, Collections.emptySet());
            }
        } catch (Throwable ignored) {}

        // Clean Chrome Mobile UA (strips "; wv)" marker!)
        String ua = profile.optString("ua", "").trim();
        if (ua.isEmpty() || ua.contains("; wv)")) {
            ua = ProfileStore.generateCleanChromeUA(ws.getUserAgentString());
        }
        if (desktopMode) {
            ua = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36";
        }
        ws.setUserAgentString(ua);

        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(wv, true);

        wv.addJavascriptInterface(new JsBridge(), "AntiBSRBridge");

        wv.setDownloadListener((dlUrl, userAgent, contentDisposition, mimetype, contentLength) ->
            runOnUiThread(() -> triggerSafeDownload(dlUrl, mimetype))
        );

        wv.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                String u = req.getUrl().toString();
                if (u.startsWith("intent://") || u.startsWith("twitter://")) return true;
                return false;
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest req) {
                String raw = req.getUrl().toString();
                String low = raw.toLowerCase();
                if (adBlockLocal) {
                    for (String ad : AD_DOMAINS) {
                        if (low.contains(ad)) return new WebResourceResponse("text/plain", "utf-8", new ByteArrayInputStream(new byte[0]));
                    }
                }
                if (low.contains(".mp4") && !low.contains(".m4s") && !low.contains(".m3u8") && !low.contains(".ts") && !low.contains("init.mp4") && !low.contains("mp4a") && !low.contains("byterange") && (!low.contains("video.twimg.com") || low.contains("/vid/") || low.contains("tweet_video"))) {
                    if (!sniffedMp4.contains(raw)) {
                        sniffedMp4.add(0, raw);
                        if (sniffedMp4.size() > 20) sniffedMp4.remove(sniffedMp4.size() - 1);
                    }
                }
                return super.shouldInterceptRequest(view, req);
            }
            @Override public void onPageStarted(WebView view, String u, Bitmap fav) {
                if (u != null && u.startsWith("javascript:")) return;
                int i = tabs.indexOf(view);
                if (i >= 0) tabUrls.set(i, u);
                if (i == activeIdx) { etUrl.setText(u); progressBar.setProgress(20); }
                view.evaluateJavascript(StealthInjector.buildStealthJs(getApplicationContext(), profile), null);
            }
            @Override public void onPageFinished(WebView view, String u) {
                if (tabs.indexOf(view) == activeIdx) progressBar.setProgress(0);
                // Auto-snapshot cookies silently on x.com load so auth_token is ALWAYS saved!
                if (u != null && (u.contains("x.com") || u.contains("twitter.com"))) {
                    CookieVaultEngine.snapshotProfileCookies(getApplicationContext(), profile.optString("id"));
                }
                injectPageScripts(view);
            }
        });

        wv.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView view, int p) {
                if (tabs.indexOf(view) == activeIdx) progressBar.setProgress(p >= 100 ? 0 : p);
            }
            @Override public void onReceivedTitle(WebView view, String t) {
                int i = tabs.indexOf(view);
                if (i >= 0 && t != null && !t.isEmpty()) {
                    tabTitles.set(i, t.length() > 11 ? t.substring(0, 11) + ".." : t);
                    ProfileStore.addHistory(getApplicationContext(), t, tabUrls.get(i));
                    renderTabs();
                }
            }
            // NATIVE POPUP / NEW TAB SUPPORT -> 100% FIXES X Ads "View post ↗" & ALL target="_blank" LINKS!
            @Override public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture, Message resultMsg) {
                WebView newTab = createNewTab("New Tab", "about:blank", false);
                WebView.WebViewTransport transport = (WebView.WebViewTransport) resultMsg.obj;
                transport.setWebView(newTab);
                resultMsg.sendToTarget();
                return true;
            }
            @Override public void onPermissionRequest(PermissionRequest request) {
                runOnUiThread(() -> { try { request.grant(request.getResources()); } catch (Exception ignored) {} });
            }
            @Override public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> filePathCallback, FileChooserParams params) {
                if (pendingUploadCallback != null) pendingUploadCallback.onReceiveValue(null);
                pendingUploadCallback = filePathCallback;
                Intent in = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                in.addCategory(Intent.CATEGORY_OPENABLE);
                in.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                in.setType("*/*");
                startActivityForResult(Intent.createChooser(in, "Select Media / File"), REQ_FILE_UPLOAD);
                return true;
            }
        });

        tabs.add(wv);
        tabTitles.add(title);
        tabUrls.add(url != null ? url : "about:blank");
        switchTab(tabs.size() - 1);
        if (loadUrlNow && url != null && !url.isEmpty()) wv.loadUrl(url);
        return wv;
    }

    private void injectPageScripts(WebView wv) {
        if (wv == null) return;
        if (forceDarkLocal) {
            wv.evaluateJavascript("(function(){if(!document.getElementById('_absr22_dk')){let s=document.createElement('style');s.id='_absr22_dk';s.textContent='html{filter:invert(0.92) hue-rotate(180deg)!important;background:#111!important;}img,video,canvas{filter:invert(1) hue-rotate(180deg)!important;}';(document.head||document.documentElement).appendChild(s);}})();", null);
        }
        if (profile.optBoolean("dock_on", true)) {
            String dock = loadAssetDockJs();
            if (!dock.isEmpty()) wv.evaluateJavascript(dock, null);
        }
        try {
            JSONArray gs = ProfileStore.loadGlobalScripts(getApplicationContext());
            for (int i = 0; i < gs.length(); i++) {
                JSONObject sc = gs.optJSONObject(i);
                if (sc != null && sc.optBoolean("enabled", true) && !sc.optString("code").trim().isEmpty()) {
                    wv.evaluateJavascript("try{" + sc.optString("code") + "}catch(e){}", null);
                }
            }
        } catch (Exception ignored) {}

        String hotPatch = AppPaths.readHotPatchCode(getApplicationContext()).trim();
        if (hotPatch.length() > 20) wv.evaluateJavascript("try{" + hotPatch + "}catch(e){}", null);
    }

    private void launchXVideoCard() {
        if (tabs.isEmpty()) return;
        tabs.get(activeIdx).evaluateJavascript(ProfileStore.BUILTIN_X_VIDEO_CARD_JS, null);
        Toast.makeText(this, "🎬 X Video Card চালু হয়েছে ✅", Toast.LENGTH_SHORT).show();
    }

    // 100% INSTANT Cookie Vault (Reads live HttpOnly auth_token in 1 millisecond!)
    private void openInstantCookieVault() {
        String pid = profile.optString("id");
        JSONObject live = CookieVaultEngine.readLiveXCookies();
        String hdr = live.optString("header", profile.optString("cookies_header", ""));
        String jsn = live.optString("json", profile.optString("cookies_json", "[]"));
        String tok = live.optString("authToken", profile.optString("auth_token", ProfileStore.extractAuthTokenFromHeader(hdr)));
        if (!tok.isEmpty()) {
            CookieVaultEngine.snapshotProfileCookies(this, pid);
            try { profile.put("auth_token", tok); profile.put("cookies_header", hdr); profile.put("cookies_json", jsn); } catch (Exception ignored) {}
        }

        final String formattedTok = tok.isEmpty() ? "" : ("auth_token=" + tok + ";");
        final boolean fullMode = sp.getBoolean("full_cookies_mode", false);

        ScrollView sv = new ScrollView(this);
        LinearLayout lay = new LinearLayout(this); lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(14), dp(10), dp(14), dp(10));

        String u = profile.optString("x_user", ""), pw = profile.optString("x_pass", ""), em = profile.optString("x_email", "");
        lay.addView(miniCopyStrip("👤 User", u.isEmpty() ? "(খালি)" : "@" + u, u));
        lay.addView(miniCopyStrip("🔒 Pass", pw.isEmpty() ? "(খালি)" : pw, pw));
        lay.addView(miniCopyStrip("📧 Mail", em.isEmpty() ? "(খালি)" : em, em));
        lay.addView(miniCopyStrip("🔑 auth_token", tok.isEmpty() ? "(খালি)" : formattedTok, formattedTok));

        LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setPadding(0, dp(6), 0, dp(4));
        Button bTok = new Button(this); bTok.setText("🔑 Token;"); bTok.setAllCaps(false);
        Button bHdr = new Button(this); bHdr.setText("📋 Full"); bHdr.setAllCaps(false);
        Button bJsn = new Button(this); bJsn.setText("🍪 JSON"); bJsn.setAllCaps(false);
        row.addView(bTok); row.addView(bHdr); row.addView(bJsn);

        final EditText et = new EditText(this);
        et.setHint("Paste auth_token=...; or Header or JSON...");
        et.setText((!fullMode && !formattedTok.isEmpty()) ? formattedTok : (hdr.isEmpty() ? jsn : hdr));
        et.setMinLines(4); et.setTextSize(11f);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        final String fHdr = hdr, fJsn = jsn;
        bTok.setOnClickListener(v -> { feedback(v); et.setText(formattedTok); copyClip("auth_token", formattedTok); });
        bHdr.setOnClickListener(v -> { feedback(v); et.setText(fHdr); copyClip("Full Cookies", fHdr); });
        bJsn.setOnClickListener(v -> { feedback(v); et.setText(fJsn); copyClip("JSON Cookies", fJsn); });

        lay.addView(row); lay.addView(et); sv.addView(lay);

        new AlertDialog.Builder(this)
            .setTitle("🍪 Instant Vault 2.2 (" + live.optInt("count", 0) + " Live Cookies)")
            .setView(sv)
            .setPositiveButton("Import & Login X", (d, w) -> {
                String raw = et.getText().toString().trim();
                if (raw.isEmpty()) return;
                int cnt = CookieVaultEngine.importCookiesToLiveManager(raw);
                CookieVaultEngine.snapshotProfileCookies(this, pid);
                Toast.makeText(this, cnt > 0 ? ("🍪 " + cnt + "টি কুকি ইমপোর্ট সফল! X খুলছে... ✅") : "⚠️ ফরম্যাট ভুল!", Toast.LENGTH_SHORT).show();
                if (cnt > 0 && !tabs.isEmpty()) tabs.get(activeIdx).loadUrl("https://x.com/home");
            })
            .setNegativeButton("Close", null).show();
    }

    private LinearLayout miniCopyStrip(final String lbl, String disp, final String val) {
        LinearLayout r = new LinearLayout(this); r.setOrientation(LinearLayout.HORIZONTAL); r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(7), dp(4), dp(5), dp(4)); r.setBackground(btn3DBox("#123631", "#091F1C", "#14B8A6", 8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(4)); r.setLayoutParams(lp);
        TextView tv = new TextView(this); tv.setText(lbl + ": " + disp); tv.setTextColor(Color.WHITE); tv.setTextSize(11); tv.setSingleLine(true);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Button b = new Button(this); b.setText("📋"); b.setTextSize(11); b.setMinHeight(0); b.setMinimumHeight(0); b.setPadding(dp(8), dp(3), dp(8), dp(3));
        b.setBackground(btn3DBox("#34FA92", "#00C853", null, 7));
        b.setOnClickListener(v -> { feedback(v); copyClip(lbl, val); });
        r.addView(tv); r.addView(b); return r;
    }

    // 3D Colorful Card 3-Dot Menu with BIG RED [↻ REFRESH PAGE] on TOP!
    private void showColorful3DMenu() {
        if (tabs.isEmpty()) return;
        final WebView wv = tabs.get(activeIdx);
        final String curUrl = tabUrls.get(activeIdx);

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Color.parseColor("#051412"));
        LinearLayout lay = new LinearLayout(this); lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(12), dp(12), dp(12), dp(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(sv).create();

        Button bRef = new Button(this);
        bRef.setText("↻  REFRESH PAGE"); bRef.setTextColor(Color.WHITE); bRef.setTextSize(13.5f); bRef.setTypeface(null, Typeface.BOLD);
        bRef.setBackground(btn3DBox("#F43F5E", "#BE123C", "#FDA4AF", 14));
        if (Build.VERSION.SDK_INT >= 21) bRef.setElevation(dp(6));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        rlp.setMargins(0, 0, 0, dp(10)); bRef.setLayoutParams(rlp);
        bRef.setOnClickListener(v -> { feedback(v); wv.reload(); dlg.dismiss(); });
        lay.addView(bRef);

        lay.addView(menuRow(
            menuCard("▶ Forward", "#0EA5E9", "#0369A1", v -> { if (wv.canGoForward()) wv.goForward(); dlg.dismiss(); }),
            menuCard("🎭 Change UA", "#8B5CF6", "#5B21B6", v -> { dlg.dismiss(); showUaSwitcher(); })
        ));
        lay.addView(menuRow(
            menuCard("🔖 Bookmarklets", "#F59E0B", "#B45309", v -> { dlg.dismiss(); openBookmarkletRunner(); }),
            menuCard("🕒 History", "#10B981", "#047857", v -> { dlg.dismiss(); showHistoryDialog(); })
        ));
        lay.addView(menuRow(
            menuCard("🔎 Find in Page", "#EC4899", "#9D174D", v -> { dlg.dismiss(); showFindInPage(); }),
            menuCard(forceDarkLocal ? "☀️ Day Mode" : "🌙 Night Mode", "#6366F1", "#3730A3", v -> { forceDarkLocal = !forceDarkLocal; wv.reload(); dlg.dismiss(); })
        ));
        lay.addView(menuRow(
            menuCard("🔍 Page Zoom", "#14B8A6", "#0F766E", v -> { dlg.dismiss(); showZoomDialog(); }),
            menuCard("📤 Copy URL", "#3B82F6", "#1D4ED8", v -> { copyClip("URL", curUrl); dlg.dismiss(); })
        ));
        lay.addView(menuRow(
            menuCard("🛡️ BrowserScan", "#22C55E", "#15803D", v -> { wv.loadUrl("https://www.browserscan.net/"); dlg.dismiss(); }),
            menuCard(adBlockLocal ? "🛡️ AdBlock: ON" : "🛡️ AdBlock: OFF", "#0D9488", "#115E59", v -> { adBlockLocal = !adBlockLocal; wv.reload(); dlg.dismiss(); })
        ));
        lay.addView(menuRow(
            menuCard("🧹 Wipe Profile", "#EA580C", "#9A3412", v -> { CookieVaultEngine.wipeGlobalWebViewState(); wv.clearCache(true);
                try {
                    String nUa = ProfileStore.generateRandomChromeUA();
                    profile.put("ua", nUa); ProfileStore.updateProfileById(this, profile.optString("id"), "ua", nUa, null);
                    wv.getSettings().setUserAgentString(nUa);
                } catch (Exception ignored) {}
                Toast.makeText(this, "🧹 Deep Wiped + Fresh Chrome UA ✅", Toast.LENGTH_LONG).show();
                wv.loadUrl("https://x.com"); dlg.dismiss(); }),
            menuCard("✕ Close Menu", "#334155", "#1E293B", v -> dlg.dismiss())
        ));

        sv.addView(lay); dlg.show();
    }

    private LinearLayout menuRow(View l, View r) {
        LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(8)); row.setLayoutParams(lp);
        row.addView(l); row.addView(r); return row;
    }

    private Button menuCard(String lbl, String tH, String bH, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(lbl); b.setTextColor(Color.WHITE); b.setTextSize(11.5f); b.setTypeface(null, Typeface.BOLD); b.setAllCaps(false);
        b.setMinHeight(0); b.setMinimumHeight(0); b.setPadding(dp(8), dp(12), dp(8), dp(12));
        b.setBackground(btn3DBox(tH, bH, "#44FFFFFF", 13));
        if (Build.VERSION.SDK_INT >= 21) b.setElevation(dp(4));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(3), 0, dp(3), 0); b.setLayoutParams(lp);
        b.setOnClickListener(v -> { feedback(v); click.onClick(v); });
        return b;
    }

    private void showUaSwitcher() {
        String[] opts = {"🎲 Rotate Updated Chrome Mobile UA", "🖥️ Toggle Desktop Mode (" + (desktopMode ? "ON" : "OFF") + ")", "✏️ Custom UA"};
        new AlertDialog.Builder(this).setTitle("🎭 UA Switcher").setItems(opts, (d, w) -> {
            if (tabs.isEmpty()) return;
            WebView wv = tabs.get(activeIdx);
            try {
                if (w == 0) {
                    String ua = ProfileStore.generateRandomChromeUA();
                    profile.put("ua", ua); ProfileStore.updateProfileById(this, profile.optString("id"), "ua", ua, null);
                    wv.getSettings().setUserAgentString(ua); wv.reload(); Toast.makeText(this, "🎲 UA Changed ✅", Toast.LENGTH_SHORT).show();
                } else if (w == 1) {
                    desktopMode = !desktopMode;
                    String ua = desktopMode ? "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36" : profile.optString("ua", ProfileStore.generateRandomChromeUA());
                    wv.getSettings().setUserAgentString(ua); wv.reload();
                } else {
                    final EditText et = new EditText(this); et.setText(wv.getSettings().getUserAgentString());
                    new AlertDialog.Builder(this).setTitle("Custom UA").setView(et).setPositiveButton("Apply", (d2, w2) -> {
                        String u = et.getText().toString().trim();
                        if (!u.isEmpty()) { try { profile.put("ua", u); ProfileStore.updateProfileById(this, profile.optString("id"), "ua", u, null); wv.getSettings().setUserAgentString(u); wv.reload(); } catch (Exception ignored) {} }
                    }).setNegativeButton("Cancel", null).show();
                }
            } catch (Exception ignored) {}
        }).show();
    }

    private void showFindInPage() {
        final EditText et = new EditText(this); et.setHint("Text to find...");
        new AlertDialog.Builder(this).setTitle("🔎 Find in Page").setView(et).setPositiveButton("Find", (d, w) -> {
            String q = et.getText().toString().trim();
            if (!q.isEmpty() && !tabs.isEmpty()) tabs.get(activeIdx).findAllAsync(q);
        }).setNegativeButton("Cancel", null).show();
    }

    private void showZoomDialog() {
        String[] zs = {"85%", "100%", "115%", "130%"}; final int[] zv = {85, 100, 115, 130};
        new AlertDialog.Builder(this).setTitle("🔍 Text Zoom").setItems(zs, (d, w) -> {
            if (!tabs.isEmpty()) tabs.get(activeIdx).getSettings().setTextZoom(zv[w]);
        }).show();
    }

    private void openBookmarkletRunner() {
        final JSONArray bms = ProfileStore.loadBookmarklets(this);
        String[] names = new String[bms.length()];
        for (int i = 0; i < bms.length(); i++) names[i] = "▶ " + bms.optJSONObject(i).optString("name");
        new AlertDialog.Builder(this).setTitle("🔖 Run Bookmarklet").setItems(names, (d, w) -> {
            if (tabs.isEmpty()) return;
            String code = bms.optJSONObject(w).optString("code").trim();
            if (code.startsWith("javascript:")) code = code.substring(11);
            tabs.get(activeIdx).evaluateJavascript(code, null);
        }).setNegativeButton("Close", null).show();
    }

    private void showHistoryDialog() {
        final JSONArray hist = ProfileStore.loadHistory(this);
        if (hist.length() == 0) { Toast.makeText(this, "No history yet", Toast.LENGTH_SHORT).show(); return; }
        String[] labels = new String[hist.length()];
        for (int i = 0; i < hist.length(); i++) { JSONObject o = hist.optJSONObject(i); labels[i] = o.optString("time") + " • " + o.optString("title"); }
        new AlertDialog.Builder(this).setTitle("🕒 History").setItems(labels, (d, w) -> {
            if (!tabs.isEmpty()) tabs.get(activeIdx).loadUrl(hist.optJSONObject(w).optString("url"));
        }).setNegativeButton("Close", null).show();
    }

    private void renderShortcuts() {
        if (shortcutStrip == null) return;
        shortcutStrip.removeAllViews();
        JSONArray bms = ProfileStore.loadBookmarks(this);
        for (int i = 0; i < bms.length(); i++) {
            final JSONObject o = bms.optJSONObject(i); if (o == null) continue;
            Button b = new Button(this);
            b.setText(o.optString("title")); b.setTextColor(Color.WHITE); b.setTextSize(10f); b.setAllCaps(false); b.setTypeface(null, Typeface.BOLD);
            b.setMinHeight(0); b.setMinimumHeight(0); b.setPadding(dp(8), dp(4), dp(8), dp(4));
            b.setBackground(btn3DBox("#123631", "#091F1C", "#14B8A6", 12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, dp(5), 0); b.setLayoutParams(lp);
            b.setOnClickListener(v -> { feedback(v); navigateSmart(o.optString("url")); });
            shortcutStrip.addView(b);
        }
        Button add = new Button(this);
        add.setText("＋Save"); add.setTextColor(Color.BLACK); add.setTextSize(10f); add.setAllCaps(false); add.setTypeface(null, Typeface.BOLD);
        add.setMinHeight(0); add.setMinimumHeight(0); add.setPadding(dp(8), dp(4), dp(8), dp(4));
        add.setBackground(btn3DBox("#FACC15", "#CA8A04", null, 12));
        add.setOnClickListener(v -> {
            feedback(v);
            if (tabs.isEmpty()) return;
            try {
                JSONArray arr = ProfileStore.loadBookmarks(this);
                arr.put(new JSONObject().put("title", "⭐ " + tabTitles.get(activeIdx)).put("url", tabUrls.get(activeIdx)));
                ProfileStore.saveBookmarks(this, arr); renderShortcuts(); Toast.makeText(this, "⭐ Saved ✅", Toast.LENGTH_SHORT).show();
            } catch (Exception ignored) {}
        });
        shortcutStrip.addView(add);
    }

    private void switchTab(int idx) {
        if (idx < 0 || idx >= tabs.size()) return;
        activeIdx = idx;
        webContainer.removeAllViews();
        webContainer.addView(tabs.get(activeIdx));
        etUrl.setText(tabUrls.get(activeIdx));
        renderTabs();
    }

    private void closeTab(int idx) {
        if (tabs.size() <= 1) return;
        WebView w = tabs.remove(idx);
        tabTitles.remove(idx); tabUrls.remove(idx);
        try { w.destroy(); } catch (Exception ignored) {}
        if (activeIdx >= tabs.size()) activeIdx = tabs.size() - 1;
        switchTab(activeIdx);
    }

    private void renderTabs() {
        tabStrip.removeAllViews();
        for (int i = 0; i < tabs.size(); i++) {
            final int ti = i; boolean act = (i == activeIdx);
            LinearLayout pill = new LinearLayout(this); pill.setOrientation(LinearLayout.HORIZONTAL);
            pill.setBackground(btn3DBox(act ? "#134E4A" : "#091F1C", act ? "#0A2A27" : "#051412", act ? "#00E676" : "#1E4D45", 9));
            pill.setPadding(dp(9), dp(4), dp(7), dp(4));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, dp(5), 0); pill.setLayoutParams(lp);
            TextView t = new TextView(this); t.setText(tabTitles.get(i)); t.setTextColor(act ? Color.WHITE : Color.parseColor("#94A3B8")); t.setTextSize(10.5f);
            t.setOnClickListener(v -> { feedback(v); switchTab(ti); });
            TextView x = new TextView(this); x.setText("  ✕"); x.setTextColor(Color.parseColor("#EF4444")); x.setTextSize(10.5f);
            x.setOnClickListener(v -> { feedback(v); closeTab(ti); });
            pill.addView(t); pill.addView(x); tabStrip.addView(pill);
        }
        Button add = new Button(this); add.setText("+"); add.setTextColor(Color.BLACK); add.setTextSize(12); add.setTypeface(null, Typeface.BOLD);
        add.setMinHeight(0); add.setMinimumHeight(0); add.setPadding(dp(10), dp(3), dp(10), dp(3));
        add.setBackground(btn3DBox("#34FA92", "#00C853", null, 9));
        add.setOnClickListener(v -> { feedback(v); createNewTab("Google", "https://www.google.com", true); });
        tabStrip.addView(add);
    }

    private void navigateSmart(String in) {
        if (in.isEmpty() || tabs.isEmpty()) return;
        WebView wv = tabs.get(activeIdx);
        if (in.startsWith("http://") || in.startsWith("https://")) wv.loadUrl(in);
        else if (!in.contains(" ") && in.contains(".")) wv.loadUrl("https://" + in);
        else {
            try { wv.loadUrl("https://www.google.com/search?q=" + URLEncoder.encode(in, "UTF-8")); }
            catch (Exception e) { wv.loadUrl("https://www.google.com/search?q=" + in); }
        }
    }

    private void triggerSafeDownload(String url, String mime) {
        if (Build.VERSION.SDK_INT < 29 && Build.VERSION.SDK_INT >= 23 &&
            checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") != PackageManager.PERMISSION_GRANTED) {
            pendingDownloadUrl = url;
            requestPermissions(new String[]{"android.permission.WRITE_EXTERNAL_STORAGE"}, REQ_DL_PERM);
            return;
        }
        try {
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
            boolean isMp4 = url.toLowerCase().contains(".mp4") || url.toLowerCase().contains("video.twimg.com");
            String fname = URLUtil.guessFileName(url, null, isMp4 ? "video/mp4" : mime);
            if (isMp4 && !fname.toLowerCase().endsWith(".mp4")) fname = "AntiBSR22_" + System.currentTimeMillis() + ".mp4";
            req.setTitle(fname); req.setDescription("Anti BSR 2.2 Download");
            if (isMp4) req.setMimeType("video/mp4");
            String ck = CookieManager.getInstance().getCookie(url);
            if (ck != null && !ck.isEmpty()) req.addRequestHeader("Cookie", ck);
            if (!tabs.isEmpty()) req.addRequestHeader("User-Agent", tabs.get(activeIdx).getSettings().getUserAgentString());
            req.allowScanningByMediaScanner();
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, AppPaths.getDownloadSubDir(this) + "/" + fname);
            DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            if (dm != null) { dm.enqueue(req); Toast.makeText(this, "📥 Downloading: " + fname, Toast.LENGTH_LONG).show(); }
        } catch (Exception e) { Toast.makeText(this, "Download Err: " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
    }

    private Uri copyUriToTempFile(Uri src) {
        try {
            String fname = "up22_" + System.currentTimeMillis();
            Cursor c = getContentResolver().query(src, null, null, null, null);
            if (c != null) {
                if (c.moveToFirst()) {
                    int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (idx >= 0 && c.getString(idx) != null) fname = c.getString(idx).replaceAll("[^a-zA-Z0-9._-]", "_");
                }
                c.close();
            }
            File dir = new File(getCacheDir(), "uploads"); if (!dir.exists()) dir.mkdirs();
            File dst = new File(dir, fname);
            InputStream is = getContentResolver().openInputStream(src);
            if (is == null) return src;
            FileOutputStream fos = new FileOutputStream(dst);
            byte[] buf = new byte[8192]; int n;
            while ((n = is.read(buf)) > 0) fos.write(buf, 0, n);
            fos.close(); is.close();
            return Uri.fromFile(dst);
        } catch (Exception e) { return src; }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_FILE_UPLOAD && pendingUploadCallback != null) {
            if (res == RESULT_OK && data != null && data.getData() != null) {
                pendingUploadCallback.onReceiveValue(new Uri[]{ copyUriToTempFile(data.getData()) });
            } else {
                pendingUploadCallback.onReceiveValue(null);
            }
            pendingUploadCallback = null;
        }
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] grants) {
        super.onRequestPermissionsResult(req, perms, grants);
        if (req == REQ_DL_PERM && pendingDownloadUrl != null) {
            String u = pendingDownloadUrl; pendingDownloadUrl = null; triggerSafeDownload(u, null);
        }
    }

    private void saveSnapshotAndExit() {
        if (profile != null) {
            CookieVaultEngine.snapshotProfileCookies(getApplicationContext(), profile.optString("id"));
            ProfileStore.recordProfileExit(getApplicationContext());
        }
        finish();
    }

    @Override
    public void onBackPressed() {
        if (!tabs.isEmpty() && tabs.get(activeIdx).canGoBack()) {
            tabs.get(activeIdx).goBack();
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastBackPressMs < 2000) saveSnapshotAndExit();
        else { lastBackPressMs = now; Toast.makeText(this, "◀ আবার Back চাপলে কুকি সেভ করে Home-এ যাবে", Toast.LENGTH_SHORT).show(); }
    }

    @Override
    protected void onDestroy() {
        if (profile != null) CookieVaultEngine.snapshotProfileCookies(getApplicationContext(), profile.optString("id"));
        for (WebView w : tabs) { try { w.destroy(); } catch (Exception ignored) {} }
        tabs.clear();
        super.onDestroy();
    }

    private class JsBridge {
        @JavascriptInterface public void onUserDetected(String u) {
            if (u == null || u.trim().isEmpty() || profile == null) return;
            try { profile.put("x_user", u.trim()); profile.put("x_status", "LIVE"); } catch (Exception ignored) {}
            ProfileStore.updateProfileById(getApplicationContext(), profile.optString("id"), "x_user", u.trim(), "LIVE");
        }
        @JavascriptInterface public void onCredsCaptured(String u, String em, String pw) {
            if (profile == null) return;
            try {
                JSONObject upd = new JSONObject();
                if (u != null && !u.isEmpty()) { profile.put("x_user", u); upd.put("x_user", u); }
                if (em != null && !em.isEmpty()) { profile.put("x_email", em); upd.put("x_email", em); }
                if (pw != null && !pw.isEmpty()) { profile.put("x_pass", pw); upd.put("x_pass", pw); }
                ProfileStore.updateProfileFields(getApplicationContext(), profile.optString("id"), upd);
            } catch (Exception ignored) {}
        }
        @JavascriptInterface public String getAiConfig() {
            try {
                return new JSONObject()
                    .put("provider", sp.getString("ai_provider", "gemini"))
                    .put("key", sp.getString("ai_key", ""))
                    .put("model", sp.getString("ai_model", "gemini-2.0-flash"))
                    .put("url", sp.getString("ai_url", "")).toString();
            } catch (Exception e) { return "{}"; }
        }
        @JavascriptInterface public String getSniffedVideos() {
            JSONArray a = new JSONArray();
            for (String s : sniffedMp4) a.put(s);
            return a.toString();
        }
        @JavascriptInterface public void downloadUrl(String u) {
            if (u != null && u.startsWith("http")) runOnUiThread(() -> triggerSafeDownload(u, "video/mp4"));
        }
        @JavascriptInterface public void copyText(String lbl, String txt) {
            runOnUiThread(() -> copyClip(lbl, txt));
        }
        @JavascriptInterface public void logBugNote(String url, String note) {
            ProfileStore.logBug(getApplicationContext(), "USER_NOTE", profile.optString("name") + " | " + url + " | " + note);
        }
    }
}
