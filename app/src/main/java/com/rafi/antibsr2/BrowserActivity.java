package com.rafi.antibsr2;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.text.InputType;
import android.view.Gravity;
import android.view.inputmethod.EditorInfo;
import android.webkit.URLUtil;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;
import org.mozilla.geckoview.AllowOrDeny;
import org.mozilla.geckoview.GeckoResult;
import org.mozilla.geckoview.GeckoRuntime;
import org.mozilla.geckoview.GeckoRuntimeSettings;
import org.mozilla.geckoview.GeckoSession;
import org.mozilla.geckoview.GeckoSessionSettings;
import org.mozilla.geckoview.GeckoView;
import org.mozilla.geckoview.WebExtension;
import org.mozilla.geckoview.WebResponse;

import java.io.File;
import java.io.FileOutputStream;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

public class BrowserActivity extends Activity {

    private static GeckoRuntime sRuntime;
    private static WebExtension.Port sPort;
    private static boolean sDefaultExtInstalled = false;

    private GeckoView geckoView;
    private LinearLayout tabStrip;
    private ProgressBar progressBar;
    private EditText etUrl;
    private JSONObject profile;
    private SharedPreferences sp;

    private List<GeckoSession> sessions = new ArrayList<>();
    private List<String> tabTitles = new ArrayList<>();
    private List<String> tabUrls = new ArrayList<>();
    private int activeIdx = 0;
    private boolean desktopMode = false;
    private boolean exitRecorded = false;

    private GeckoSession.PromptDelegate.FilePrompt pendingFilePrompt;
    private GeckoResult<GeckoSession.PromptDelegate.PromptResponse> pendingFileResult;
    private GeckoSession.PermissionDelegate.Callback pendingPermCallback;
    private String pendingDownloadUrl;

    private static final int REQ_FILE_UPLOAD = 707;
    private static final int REQ_RUNTIME_PERM = 708;
    private static final int REQ_DL_PERM = 709;

    private String lastHeaderCookies = "";
    private String lastJsonCookies = "[]";
    private String lastNetscapeCookies = "";
    private EditText activeCookieEditText = null;

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private GradientDrawable roundBox(String fill, String stroke, int rad) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.parseColor(fill));
        g.setCornerRadius(dp(rad));
        if (stroke != null) g.setStroke(dp(1), Color.parseColor(stroke));
        return g;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(null);
        sp = getSharedPreferences("ABSR_V2", MODE_PRIVATE);
        try {
            String raw = getIntent().getStringExtra("profile_json");
            profile = (raw != null && !raw.isEmpty()) ? new JSONObject(raw) : new JSONObject().put("id", "def").put("name", "X-ID-#1");
            desktopMode = profile.optBoolean("desktop", false);
            lastHeaderCookies = profile.optString("cookies_header", "");
            lastJsonCookies = profile.optString("cookies_json", "[]");
        } catch (Exception e) { profile = new JSONObject(); }

        setTaskDescription(new ActivityManager.TaskDescription(profile.optString("name", "Profile") + " • Ultra"));
        initGeckoRuntimeSingleton();
        buildBrowserUI();

        String startUrl = profile.optString("start_url", "https://x.com");
        if (startUrl.isEmpty()) startUrl = "https://x.com";
        createTab("Home", startUrl);
    }

    private void initGeckoRuntimeSingleton() {
        if (sRuntime == null) {
            try {
                File cfg = new File(getFilesDir(), "geckoview-config.yaml");
                boolean redMotion = sp.getBoolean("reduce_motion", true);
                String yaml = "prefs:\n"
                    + "  dom.webdriver.enabled: false\n"
                    + "  media.peerconnection.enabled: false\n"
                    + "  privacy.resistFingerprinting: false\n"
                    + "  ui.prefersReducedMotion: " + (redMotion ? "1" : "0") + "\n"
                    + "  general.smoothScroll: true\n";
                FileOutputStream fos = new FileOutputStream(cfg);
                fos.write(yaml.getBytes("UTF-8"));
                fos.close();

                GeckoRuntimeSettings settings = new GeckoRuntimeSettings.Builder()
                    .javaScriptEnabled(true)
                    .aboutConfigEnabled(true)
                    .consoleOutput(false)
                    .configFilePath(cfg.getAbsolutePath())
                    .build();
                sRuntime = GeckoRuntime.create(getApplicationContext(), settings);
            } catch (Exception e) {
                sRuntime = GeckoRuntime.create(getApplicationContext());
            }
        }

        sRuntime.getWebExtensionController()
            .ensureBuiltIn("resource://android/assets/antibsr_ext/", "antibsr@rafi.pro")
            .accept(ext -> {
                if (ext == null) return;
                ext.setMessageDelegate(new WebExtension.MessageDelegate() {
                    @Override
                    public void onConnect(WebExtension.Port port) {
                        sPort = port;
                        port.setDelegate(new WebExtension.PortDelegate() {
                            @Override public void onPortMessage(Object message, WebExtension.Port p) {
                                if (message instanceof JSONObject) handleExtMessage((JSONObject) message);
                            }
                            @Override public void onDisconnect(WebExtension.Port p) {
                                if (sPort == p) sPort = null;
                            }
                        });
                        pushConfigToExt();
                    }
                }, "antibsr_native");
            }, err -> ProfileStore.logBug(this, "EXT_ERR", String.valueOf(err)));

        pushConfigToExt();
        autoInstallEssentialExtensionsOnce();
    }

    private void autoInstallEssentialExtensionsOnce() {
        if (sDefaultExtInstalled || sRuntime == null) return;
        sDefaultExtInstalled = true;
        List<String> urls = new ArrayList<>();
        if (sp.getBoolean("ext_ublock", true)) urls.add("https://addons.mozilla.org/firefox/downloads/latest/ublock-origin/latest.xpi");
        if (sp.getBoolean("ext_cookie", false)) urls.add("https://addons.mozilla.org/firefox/downloads/latest/cookie-editor/latest.xpi");
        if (sp.getBoolean("ext_dark", false)) urls.add("https://addons.mozilla.org/firefox/downloads/latest/darkreader/latest.xpi");
        for (String u : urls) {
            try {
                sRuntime.getWebExtensionController().install(u).accept(
                    ok -> ProfileStore.logBug(this, "EXT_AUTO_OK", u),
                    err -> ProfileStore.logBug(this, "EXT_AUTO_SKIP", String.valueOf(err))
                );
            } catch (Exception ignored) {}
        }
    }

    private void pushConfigToExt() {
        if (sPort == null) return;
        try {
            JSONObject cfg = new JSONObject();
            cfg.put("cmd", "SET_CONFIG");
            cfg.put("profileId", profile.optString("id"));
            cfg.put("proxy", profile.optString("proxy", ""));
            cfg.put("geminiKey", sp.getString("gemini_key", ""));
            cfg.put("dockEnabled", profile.optBoolean("dock_on", true));
            cfg.put("hotPatchUrl", sp.getString("hot_patch_url", ""));
            cfg.put("bookmarklets", ProfileStore.loadBookmarklets(this));
            sPort.postMessage(cfg);
        } catch (Exception ignored) {}
    }

    private void handleExtMessage(final JSONObject m) {
        String type = m.optString("type");
        String pid = profile.optString("id");
        // Strictly ignore messages belonging to another profile ID!
        String msgPid = m.optString("profileId", pid);
        if (!msgPid.isEmpty() && !msgPid.equals(pid)) return;

        if ("USER_DETECTED".equals(type)) {
            String u = m.optString("user", "").trim();
            if (!u.isEmpty()) ProfileStore.updateProfileById(this, pid, "x_user", u, "LIVE");
        } else if ("CREDS_CAPTURED".equals(type)) {
            if (!m.optString("user").isEmpty()) ProfileStore.updateProfileById(this, pid, "x_user", m.optString("user"), null);
            if (!m.optString("email").isEmpty()) ProfileStore.updateProfileById(this, pid, "x_email", m.optString("email"), null);
            if (!m.optString("pass").isEmpty()) ProfileStore.updateProfileById(this, pid, "x_pass", m.optString("pass"), null);
        } else if ("COOKIES_EXPORTED".equals(type)) {
            lastHeaderCookies = m.optString("header", "");
            lastJsonCookies = m.optString("json", "[]");
            lastNetscapeCookies = m.optString("netscape", "");
            if (lastHeaderCookies.contains("auth_token")) {
                ProfileStore.updateProfileById(this, pid, "cookies_header", lastHeaderCookies, null);
                ProfileStore.updateProfileById(this, pid, "cookies_json", lastJsonCookies, null);
            }
            final int cnt = m.optInt("count", 0);
            runOnUiThread(() -> {
                if (activeCookieEditText != null) {
                    activeCookieEditText.setText(lastHeaderCookies.isEmpty() ? lastJsonCookies : lastHeaderCookies);
                }
                Toast.makeText(this, "Isolated Profile Cookies (" + cnt + ") ✅", Toast.LENGTH_SHORT).show();
            });
        } else if ("COOKIES_IMPORTED".equals(type)) {
            final int cnt = m.optInt("count", 0);
            runOnUiThread(() -> {
                Toast.makeText(this, cnt + "টি কুকি এই প্রোফাইলে সেট হয়েছে! X খুলছে... ✅", Toast.LENGTH_SHORT).show();
                if (!sessions.isEmpty()) sessions.get(activeIdx).loadUri("https://x.com/home");
            });
        } else if ("DOWNLOAD_URL".equals(type)) {
            final String u = m.optString("url", "");
            if (!u.isEmpty()) runOnUiThread(() -> triggerSafeDownload(u));
        } else if ("BUG_SNAPSHOT".equals(type)) {
            ProfileStore.logBug(this, "SNAPSHOT", profile.optString("name") + " | " + m.optString("url") + " | " + m.optString("note"));
        }
    }

    private void triggerSafeDownload(String url) {
        if (Build.VERSION.SDK_INT < 29 && Build.VERSION.SDK_INT >= 23 &&
            checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") != PackageManager.PERMISSION_GRANTED) {
            pendingDownloadUrl = url;
            requestPermissions(new String[]{"android.permission.WRITE_EXTERNAL_STORAGE"}, REQ_DL_PERM);
            return;
        }
        try {
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
            String fname = URLUtil.guessFileName(url, null, null);
            req.setTitle(fname);
            req.setDescription("Anti BSR v2.0 Ultra Download");
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fname);
            DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            if (dm != null) {
                dm.enqueue(req);
                Toast.makeText(this, "📥 Downloading: " + fname, Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "Download Err: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void buildBrowserUI() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0B0F17"));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.VERTICAL);
        top.setBackgroundColor(Color.parseColor("#121926"));
        top.setPadding(dp(8), dp(6), dp(8), dp(4));

        LinearLayout urlRow = new LinearLayout(this);
        urlRow.setOrientation(LinearLayout.HORIZONTAL);
        urlRow.setGravity(Gravity.CENTER_VERTICAL);

        etUrl = new EditText(this);
        etUrl.setHint("Search or enter URL...");
        etUrl.setTextColor(Color.WHITE);
        etUrl.setHintTextColor(Color.parseColor("#94A3B8"));
        etUrl.setTextSize(12); etUrl.setSingleLine(true);
        etUrl.setImeOptions(EditorInfo.IME_ACTION_GO);
        etUrl.setBackground(roundBox("#0B0F17", "#1F2937", 10));
        etUrl.setPadding(dp(10), dp(7), dp(10), dp(7));
        etUrl.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button bGo = new Button(this);
        bGo.setText("Go"); bGo.setTextColor(Color.BLACK); bGo.setTextSize(11); bGo.setTypeface(null, Typeface.BOLD);
        bGo.setAllCaps(false); bGo.setMinHeight(0); bGo.setMinimumHeight(0); bGo.setPadding(dp(10), dp(7), dp(10), dp(7));
        bGo.setBackground(roundBox("#00E676", null, 10));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        glp.setMargins(dp(6), 0, dp(4), 0); bGo.setLayoutParams(glp);

        Button bMenu = new Button(this);
        bMenu.setText("⋮"); bMenu.setTextColor(Color.WHITE); bMenu.setTextSize(16);
        bMenu.setMinHeight(0); bMenu.setMinimumHeight(0); bMenu.setPadding(dp(8), dp(4), dp(8), dp(4));
        bMenu.setBackground(roundBox("#1E293B", null, 10));

        urlRow.addView(etUrl); urlRow.addView(bGo); urlRow.addView(bMenu);

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(3)));

        HorizontalScrollView tScr = new HorizontalScrollView(this);
        tScr.setHorizontalScrollBarEnabled(false);
        tScr.setPadding(0, dp(4), 0, 0);
        tabStrip = new LinearLayout(this);
        tabStrip.setOrientation(LinearLayout.HORIZONTAL);
        tScr.addView(tabStrip);

        top.addView(urlRow); top.addView(progressBar); top.addView(tScr);

        geckoView = new GeckoView(this);
        geckoView.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout bot = new LinearLayout(this);
        bot.setOrientation(LinearLayout.HORIZONTAL);
        bot.setBackgroundColor(Color.parseColor("#121926"));
        bot.setPadding(dp(4), dp(6), dp(4), dp(6));

        bot.addView(botBtn("◀", v -> { if (!sessions.isEmpty()) sessions.get(activeIdx).goBack(); }));
        bot.addView(botBtn("↻", v -> { if (!sessions.isEmpty()) sessions.get(activeIdx).reload(); }));
        bot.addView(botBtn("🏠", v -> {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            startActivity(i);
        }));
        bot.addView(botBtn("🍪 Cookie", v -> openIsolatedCookieVault("x")));
        bot.addView(botBtn("🔖 JS", v -> openQuickBookmarkletRunner()));
        bot.addView(botBtn("✖ Exit", v -> finishAndCount()));

        root.addView(top); root.addView(geckoView); root.addView(bot);
        setContentView(root);

        bGo.setOnClickListener(v -> navigateSmart(etUrl.getText().toString().trim()));
        etUrl.setOnEditorActionListener((v, a, e) -> { bGo.performClick(); return true; });
        bMenu.setOnClickListener(v -> showBrowserMenu());
    }

    private void finishAndCount() {
        if (!exitRecorded) {
            exitRecorded = true;
            ProfileStore.recordProfileExit(this, profile.optString("id"));
        }
        finish();
    }

    private Button botBtn(String t, android.view.View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(t); b.setTextColor(Color.WHITE); b.setTextSize(10.5f);
        b.setAllCaps(false); b.setMinHeight(0); b.setMinimumHeight(0);
        b.setPadding(dp(3), dp(8), dp(3), dp(8));
        b.setBackgroundColor(Color.TRANSPARENT);
        b.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        b.setOnClickListener(click);
        return b;
    }

    private void openIsolatedCookieVault(String scope) {
        pushConfigToExt();
        if (sPort != null) {
            try { sPort.postMessage(new JSONObject().put("cmd", "EXPORT_COOKIES").put("scope", scope)); } catch (Exception ignored) {}
        }

        ScrollView sv = new ScrollView(this);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(14), dp(10), dp(14), dp(10));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Button bHdr = new Button(this); bHdr.setText("📋 Header"); bHdr.setAllCaps(false);
        Button bJsn = new Button(this); bJsn.setText("🍪 JSON"); bJsn.setAllCaps(false);
        Button bCur = new Button(this); bCur.setText("🌐 This Site"); bCur.setAllCaps(false);
        row.addView(bHdr); row.addView(bJsn); row.addView(bCur);

        final EditText et = new EditText(this);
        activeCookieEditText = et;
        et.setHint("Paste auth_token / Header / JSON / Netscape...");
        et.setText(lastHeaderCookies.isEmpty() ? lastJsonCookies : lastHeaderCookies);
        et.setMinLines(5); et.setTextSize(11);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        bHdr.setOnClickListener(v -> {
            et.setText(lastHeaderCookies);
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("hdr", lastHeaderCookies));
            Toast.makeText(this, "Header Copied ✅", Toast.LENGTH_SHORT).show();
        });
        bJsn.setOnClickListener(v -> {
            et.setText(lastJsonCookies);
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("json", lastJsonCookies));
            Toast.makeText(this, "JSON Copied ✅", Toast.LENGTH_SHORT).show();
        });
        bCur.setOnClickListener(v -> {
            if (sPort != null) {
                try { sPort.postMessage(new JSONObject().put("cmd", "EXPORT_COOKIES").put("scope", "current")); } catch (Exception ignored) {}
            }
        });

        lay.addView(row); lay.addView(et);
        sv.addView(lay);

        new AlertDialog.Builder(this)
            .setTitle("🍪 Isolated Cookie Vault (" + profile.optString("name") + ")")
            .setView(sv)
            .setPositiveButton("Import & Login X", (d, w) -> {
                String raw = et.getText().toString().trim();
                activeCookieEditText = null;
                if (raw.isEmpty()) return;
                if (sPort != null) {
                    try { sPort.postMessage(new JSONObject().put("cmd", "IMPORT_COOKIES").put("data", raw)); }
                    catch (Exception ignored) {}
                } else {
                    Toast.makeText(this, "Extension reconnecting, retry in 2s...", Toast.LENGTH_SHORT).show();
                }
            })
            .setNegativeButton("Close", (d, w) -> activeCookieEditText = null)
            .setOnDismissListener(d -> activeCookieEditText = null)
            .show();
    }

    private void openQuickBookmarkletRunner() {
        final JSONArray bms = ProfileStore.loadBookmarklets(this);
        String[] names = new String[bms.length()];
        for (int i = 0; i < bms.length(); i++) names[i] = "▶ " + bms.optJSONObject(i).optString("name");
        new AlertDialog.Builder(this).setTitle("🔖 Run Bookmarklet").setItems(names, (d, w) -> {
            if (sPort != null) {
                try { sPort.postMessage(new JSONObject().put("cmd", "RUN_CUSTOM_JS").put("code", bms.optJSONObject(w).optString("code"))); }
                catch (Exception ignored) {}
            }
        }).setNegativeButton("Close", null).show();
    }

    private void createTab(String title, String url) {
        GeckoSessionSettings.Builder b = new GeckoSessionSettings.Builder()
            .contextId("absr_" + profile.optString("id", "default"))
            .userAgentMode(desktopMode ? GeckoSessionSettings.USER_AGENT_MODE_DESKTOP : GeckoSessionSettings.USER_AGENT_MODE_MOBILE);

        // Authentic Native Mode does NOT force a fake UA override -> Prevents BrowserScan "Masking detected"!
        if ("custom".equals(profile.optString("fp_mode", "native"))) {
            String customUa = profile.optString("ua", "").trim();
            if (!customUa.isEmpty()) b.userAgentOverride(customUa);
        }

        final GeckoSession s = new GeckoSession(b.build());
        s.setProgressDelegate(new GeckoSession.ProgressDelegate() {
            @Override public void onPageStart(GeckoSession session, String u) {
                int i = sessions.indexOf(session);
                if (i >= 0) tabUrls.set(i, u);
                if (i == activeIdx) runOnUiThread(() -> { etUrl.setText(u); progressBar.setProgress(15); });
            }
            @Override public void onProgressChange(GeckoSession session, int progress) {
                if (sessions.indexOf(session) == activeIdx) {
                    runOnUiThread(() -> progressBar.setProgress(progress >= 100 ? 0 : progress));
                }
            }
        });
        s.setContentDelegate(new GeckoSession.ContentDelegate() {
            @Override public void onTitleChange(GeckoSession session, String t) {
                int i = sessions.indexOf(session);
                if (i >= 0 && t != null && !t.isEmpty()) {
                    tabTitles.set(i, t.length() > 11 ? t.substring(0, 11) + ".." : t);
                    runOnUiThread(BrowserActivity.this::renderTabs);
                }
            }
            @Override public void onExternalResponse(GeckoSession session, WebResponse response) {
                if (response != null && response.uri != null) {
                    runOnUiThread(() -> triggerSafeDownload(response.uri));
                }
            }
        });
        s.setNavigationDelegate(new GeckoSession.NavigationDelegate() {
            @Override public GeckoResult<AllowOrDeny> onLoadRequest(GeckoSession session, LoadRequest req) {
                if (req.uri != null && (req.uri.startsWith("intent://") || req.uri.startsWith("twitter://"))) {
                    return GeckoResult.fromValue(AllowOrDeny.DENY);
                }
                return GeckoResult.fromValue(AllowOrDeny.ALLOW);
            }
        });
        s.setPermissionDelegate(new GeckoSession.PermissionDelegate() {
            @Override public void onAndroidPermissionsRequest(GeckoSession session, String[] permissions, Callback callback) {
                if (Build.VERSION.SDK_INT >= 23 && permissions != null && permissions.length > 0) {
                    List<String> missing = new ArrayList<>();
                    for (String perm : permissions) {
                        if (checkSelfPermission(perm) != PackageManager.PERMISSION_GRANTED) missing.add(perm);
                    }
                    if (!missing.isEmpty()) {
                        pendingPermCallback = callback;
                        requestPermissions(missing.toArray(new String[0]), REQ_RUNTIME_PERM);
                        return;
                    }
                }
                callback.grant();
            }
            @Override public GeckoResult<Integer> onContentPermissionRequest(GeckoSession session, ContentPermission perm) {
                return GeckoResult.fromValue(ContentPermission.VALUE_ALLOW);
            }
            @Override public void onMediaPermissionRequest(GeckoSession session, String uri, MediaSource[] v, MediaSource[] a, MediaCallback cb) {
                cb.grant(v != null && v.length > 0 ? v[0] : null, a != null && a.length > 0 ? a[0] : null);
            }
        });
        s.setPromptDelegate(new GeckoSession.PromptDelegate() {
            @Override public GeckoResult<PromptResponse> onFilePrompt(GeckoSession session, FilePrompt prompt) {
                pendingFilePrompt = prompt;
                pendingFileResult = new GeckoResult<>();
                Intent in = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                in.addCategory(Intent.CATEGORY_OPENABLE); in.setType("*/*");
                startActivityForResult(Intent.createChooser(in, "Select File"), REQ_FILE_UPLOAD);
                return pendingFileResult;
            }
        });

        s.open(sRuntime);
        sessions.add(s); tabTitles.add(title); tabUrls.add(url);
        switchTab(sessions.size() - 1);
        s.loadUri(url);
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] grants) {
        super.onRequestPermissionsResult(req, perms, grants);
        if (req == REQ_RUNTIME_PERM && pendingPermCallback != null) {
            boolean ok = grants.length > 0;
            for (int g : grants) if (g != PackageManager.PERMISSION_GRANTED) ok = false;
            if (ok) pendingPermCallback.grant(); else pendingPermCallback.reject();
            pendingPermCallback = null;
        } else if (req == REQ_DL_PERM && pendingDownloadUrl != null) {
            String u = pendingDownloadUrl; pendingDownloadUrl = null;
            triggerSafeDownload(u);
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_FILE_UPLOAD && pendingFileResult != null && pendingFilePrompt != null) {
            if (res == RESULT_OK && data != null && data.getData() != null) {
                pendingFileResult.complete(pendingFilePrompt.confirm(this, data.getData()));
            } else pendingFileResult.complete(pendingFilePrompt.dismiss());
            pendingFilePrompt = null; pendingFileResult = null;
        }
    }

    private void switchTab(int idx) {
        if (idx < 0 || idx >= sessions.size()) return;
        activeIdx = idx;
        if (geckoView.getSession() != null) geckoView.releaseSession();
        geckoView.setSession(sessions.get(activeIdx));
        etUrl.setText(tabUrls.get(activeIdx));
        renderTabs();
    }

    private void closeTab(int idx) {
        if (sessions.size() <= 1) return;
        if (idx == activeIdx && geckoView.getSession() != null) geckoView.releaseSession();
        sessions.get(idx).close();
        sessions.remove(idx); tabTitles.remove(idx); tabUrls.remove(idx);
        if (activeIdx >= sessions.size()) activeIdx = sessions.size() - 1;
        switchTab(activeIdx);
    }

    private void renderTabs() {
        tabStrip.removeAllViews();
        for (int i = 0; i < sessions.size(); i++) {
            final int ti = i;
            boolean act = (i == activeIdx);
            LinearLayout pill = new LinearLayout(this);
            pill.setOrientation(LinearLayout.HORIZONTAL);
            pill.setBackground(roundBox(act ? "#1E293B" : "#0B0F17", act ? "#00E676" : "#1F2937", 8));
            pill.setPadding(dp(8), dp(4), dp(6), dp(4));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, dp(5), 0); pill.setLayoutParams(lp);

            TextView t = new TextView(this);
            t.setText(tabTitles.get(i)); t.setTextColor(act ? Color.WHITE : Color.parseColor("#94A3B8")); t.setTextSize(10);
            t.setOnClickListener(v -> switchTab(ti));

            TextView x = new TextView(this);
            x.setText("  ✕"); x.setTextColor(Color.parseColor("#EF4444")); x.setTextSize(10);
            x.setOnClickListener(v -> closeTab(ti));

            pill.addView(t); pill.addView(x);
            tabStrip.addView(pill);
        }
        Button add = new Button(this);
        add.setText("+"); add.setTextColor(Color.BLACK); add.setTextSize(12); add.setTypeface(null, Typeface.BOLD);
        add.setMinHeight(0); add.setMinimumHeight(0); add.setPadding(dp(9), dp(3), dp(9), dp(3));
        add.setBackground(roundBox("#00E676", null, 8));
        add.setOnClickListener(v -> createTab("Google", "https://www.google.com"));
        tabStrip.addView(add);
    }

    private void navigateSmart(String in) {
        if (in.isEmpty() || sessions.isEmpty()) return;
        GeckoSession s = sessions.get(activeIdx);
        if (in.startsWith("http://") || in.startsWith("https://") || in.startsWith("about:")) s.loadUri(in);
        else if (!in.contains(" ") && in.contains(".")) s.loadUri("https://" + in);
        else {
            try { s.loadUri("https://www.google.com/search?q=" + URLEncoder.encode(in, "UTF-8")); }
            catch (Exception e) { s.loadUri("https://www.google.com/search?q=" + in); }
        }
    }

    private void showBrowserMenu() {
        String[] items = {
            desktopMode ? "✅ Desktop Mode: ON" : "🖥️ Desktop Mode: OFF",
            "🧩 Install Firefox Extension (.xpi)",
            "🛡️ BrowserScan Check (browserscan.net)",
            "🌐 Whoer IP Check (whoer.net)",
            "⚙️ Firefox about:config",
            "🧹 Clear ONLY This Profile Data"
        };
        new AlertDialog.Builder(this).setTitle("Browser Tools (" + profile.optString("name") + ")").setItems(items, (d, w) -> {
            if (sessions.isEmpty()) return;
            GeckoSession s = sessions.get(activeIdx);
            if (w == 0) {
                desktopMode = !desktopMode;
                s.getSettings().setUserAgentMode(desktopMode ? GeckoSessionSettings.USER_AGENT_MODE_DESKTOP : GeckoSessionSettings.USER_AGENT_MODE_MOBILE);
                s.reload();
            } else if (w == 1) showXpiDialog();
            else if (w == 2) s.loadUri("https://www.browserscan.net/");
            else if (w == 3) s.loadUri("https://whoer.net");
            else if (w == 4) s.loadUri("about:config");
            else if (w == 5) {
                sRuntime.getStorageController().clearDataForSessionContext("absr_" + profile.optString("id"));
                Toast.makeText(this, "Only this profile cleared 🧹", Toast.LENGTH_SHORT).show();
                s.loadUri("https://x.com");
            }
        }).show();
    }

    private void showXpiDialog() {
        String[] presets = {
            "🛡️ uBlock Origin (Ad Blocker)",
            "🍪 Cookie-Editor",
            "🌙 Dark Reader",
            "🔗 Paste Custom .xpi URL",
            "🌐 Open Mozilla Add-ons Store"
        };
        final String[] urls = {
            "https://addons.mozilla.org/firefox/downloads/latest/ublock-origin/latest.xpi",
            "https://addons.mozilla.org/firefox/downloads/latest/cookie-editor/latest.xpi",
            "https://addons.mozilla.org/firefox/downloads/latest/darkreader/latest.xpi"
        };
        new AlertDialog.Builder(this).setTitle("🧩 Firefox .xpi Extensions").setItems(presets, (d, w) -> {
            if (w < 3) {
                Toast.makeText(this, "Installing .xpi...", Toast.LENGTH_SHORT).show();
                sRuntime.getWebExtensionController().install(urls[w]).accept(
                    ext -> runOnUiThread(() -> Toast.makeText(this, "Installed ✅", Toast.LENGTH_LONG).show()),
                    err -> runOnUiThread(() -> Toast.makeText(this, "Err: " + err, Toast.LENGTH_LONG).show())
                );
            } else if (w == 3) {
                final EditText et = new EditText(this); et.setHint("https://.../addon.xpi");
                new AlertDialog.Builder(this).setTitle("Custom .xpi URL").setView(et)
                    .setPositiveButton("Install", (d2, w2) -> {
                        String u = et.getText().toString().trim();
                        if (!u.isEmpty()) sRuntime.getWebExtensionController().install(u).accept(
                            ext -> runOnUiThread(() -> Toast.makeText(this, "Installed ✅", Toast.LENGTH_LONG).show()),
                            err -> runOnUiThread(() -> Toast.makeText(this, "Err: " + err, Toast.LENGTH_LONG).show())
                        );
                    }).setNegativeButton("Cancel", null).show();
            } else createTab("Add-ons", "https://addons.mozilla.org/en-US/android/");
        }).show();
    }

    @Override
    public void onBackPressed() {
        if (!exitRecorded) {
            exitRecorded = true;
            ProfileStore.recordProfileExit(this, profile.optString("id"));
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (!exitRecorded) {
            exitRecorded = true;
            ProfileStore.recordProfileExit(this, profile.optString("id"));
        }
        if (geckoView != null && geckoView.getSession() != null) geckoView.releaseSession();
        for (GeckoSession s : sessions) s.close();
        super.onDestroy();
    }
}
