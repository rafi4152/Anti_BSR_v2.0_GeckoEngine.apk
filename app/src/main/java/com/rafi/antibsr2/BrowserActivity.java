package com.rafi.antibsr2;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.DownloadManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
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
import java.util.Calendar;
import java.util.List;

public class BrowserActivity extends Activity {

    private static GeckoRuntime sRuntime;
    private static WebExtension.Port sPort;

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

    private Drawable rippleBox(String fill, String stroke, int rad) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.parseColor(fill));
        g.setCornerRadius(dp(rad));
        if (stroke != null) g.setStroke(dp(1), Color.parseColor(stroke));
        if (Build.VERSION.SDK_INT >= 21) {
            return new RippleDrawable(ColorStateList.valueOf(Color.parseColor("#44FFFFFF")), g, null);
        }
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

        setTaskDescription(new ActivityManager.TaskDescription(profile.optString("name", "Profile") + " • v2.0"));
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
            }, err -> ProfileStore.logBug(getApplicationContext(), "EXT_ERR", String.valueOf(err)));

        pushConfigToExt();
    }

    private void pushConfigToExt() {
        if (sPort == null || profile == null) return;
        try {
            JSONObject cfg = new JSONObject();
            cfg.put("cmd", "SET_CONFIG");
            cfg.put("profileId", profile.optString("id"));
            cfg.put("proxy", profile.optString("proxy", ""));
            cfg.put("geminiKey", sp.getString("gemini_key", ""));
            cfg.put("dockEnabled", profile.optBoolean("dock_on", true));
            cfg.put("hotPatchUrl", sp.getString("hot_patch_url", ""));
            cfg.put("bookmarklets", ProfileStore.loadBookmarklets(getApplicationContext()));
            sPort.postMessage(cfg);
        } catch (Exception ignored) {}
    }

    private void safeUi(Runnable r) {
        if (isFinishing() || isDestroyed()) return;
        runOnUiThread(() -> {
            if (!isFinishing() && !isDestroyed()) {
                try { r.run(); } catch (Exception ignored) {}
            }
        });
    }

    private void handleExtMessage(final JSONObject m) {
        if (profile == null) return;
        String type = m.optString("type");
        String pid = profile.optString("id");
        String msgPid = m.optString("profileId", pid);
        if (!msgPid.isEmpty() && !msgPid.equals(pid)) return;

        if ("USER_DETECTED".equals(type)) {
            String u = m.optString("user", "").trim();
            if (!u.isEmpty()) ProfileStore.updateProfileById(getApplicationContext(), pid, "x_user", u, "LIVE");
        } else if ("CREDS_CAPTURED".equals(type)) {
            if (!m.optString("user").isEmpty()) ProfileStore.updateProfileById(getApplicationContext(), pid, "x_user", m.optString("user"), null);
            if (!m.optString("email").isEmpty()) ProfileStore.updateProfileById(getApplicationContext(), pid, "x_email", m.optString("email"), null);
            if (!m.optString("pass").isEmpty()) ProfileStore.updateProfileById(getApplicationContext(), pid, "x_pass", m.optString("pass"), null);
        } else if ("COOKIES_EXPORTED".equals(type)) {
            lastHeaderCookies = m.optString("header", "");
            lastJsonCookies = m.optString("json", "[]");
            lastNetscapeCookies = m.optString("netscape", "");
            if (lastHeaderCookies.contains("auth_token")) {
                ProfileStore.updateProfileById(getApplicationContext(), pid, "cookies_header", lastHeaderCookies, null);
                ProfileStore.updateProfileById(getApplicationContext(), pid, "cookies_json", lastJsonCookies, null);
            }
            final int cnt = m.optInt("count", 0);
            safeUi(() -> {
                if (activeCookieEditText != null) {
                    activeCookieEditText.setText(lastHeaderCookies.isEmpty() ? lastJsonCookies : lastHeaderCookies);
                }
                Toast.makeText(this, "Isolated Profile Cookies (" + cnt + ") ✅", Toast.LENGTH_SHORT).show();
            });
        } else if ("COOKIES_IMPORTED".equals(type)) {
            final int cnt = m.optInt("count", 0);
            safeUi(() -> {
                Toast.makeText(this, cnt + "টি কুকি সেট হয়েছে! X খুলছে... ✅", Toast.LENGTH_SHORT).show();
                if (!sessions.isEmpty()) sessions.get(activeIdx).loadUri("https://x.com/home");
            });
        } else if ("DOWNLOAD_URL".equals(type)) {
            final String u = m.optString("url", "");
            if (!u.isEmpty()) safeUi(() -> triggerSafeDownload(u));
        } else if ("BUG_SNAPSHOT".equals(type)) {
            ProfileStore.logBug(getApplicationContext(), "SNAPSHOT", profile.optString("name") + " | " + m.optString("url") + " | " + m.optString("note"));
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
            req.setDescription("Anti BSR v2.0 Download");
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
        root.setFitsSystemWindows(true);
        if (Build.VERSION.SDK_INT >= 20) {
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                v.setPadding(0, insets.getSystemWindowInsetTop(), 0, insets.getSystemWindowInsetBottom());
                return insets;
            });
        }

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.VERTICAL);
        top.setBackgroundColor(Color.parseColor("#121926"));
        top.setPadding(dp(8), dp(8), dp(8), dp(5));

        LinearLayout urlRow = new LinearLayout(this);
        urlRow.setOrientation(LinearLayout.HORIZONTAL);
        urlRow.setGravity(Gravity.CENTER_VERTICAL);

        etUrl = new EditText(this);
        etUrl.setHint("Search or enter URL...");
        etUrl.setTextColor(Color.WHITE);
        etUrl.setHintTextColor(Color.parseColor("#94A3B8"));
        etUrl.setTextSize(13); etUrl.setSingleLine(true);
        etUrl.setImeOptions(EditorInfo.IME_ACTION_GO);
        etUrl.setBackground(rippleBox("#0B0F17", "#243247", 11));
        etUrl.setPadding(dp(11), dp(8), dp(11), dp(8));
        etUrl.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button bGo = new Button(this);
        bGo.setText("Go"); bGo.setTextColor(Color.BLACK); bGo.setTextSize(12); bGo.setTypeface(null, Typeface.BOLD);
        bGo.setAllCaps(false); bGo.setMinHeight(0); bGo.setMinimumHeight(0); bGo.setPadding(dp(12), dp(8), dp(12), dp(8));
        bGo.setBackground(rippleBox("#00E676", null, 11));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        glp.setMargins(dp(6), 0, dp(5), 0); bGo.setLayoutParams(glp);

        Button bMenu = new Button(this);
        bMenu.setText("⋮"); bMenu.setTextColor(Color.WHITE); bMenu.setTextSize(17);
        bMenu.setMinHeight(0); bMenu.setMinimumHeight(0); bMenu.setPadding(dp(10), dp(6), dp(10), dp(6));
        bMenu.setBackground(rippleBox("#1E293B", "#334155", 11));

        urlRow.addView(etUrl); urlRow.addView(bGo); urlRow.addView(bMenu);

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(3)));

        HorizontalScrollView tScr = new HorizontalScrollView(this);
        tScr.setHorizontalScrollBarEnabled(false);
        tScr.setPadding(0, dp(5), 0, 0);
        tabStrip = new LinearLayout(this);
        tabStrip.setOrientation(LinearLayout.HORIZONTAL);
        tScr.addView(tabStrip);

        top.addView(urlRow); top.addView(progressBar); top.addView(tScr);

        geckoView = new GeckoView(this);
        geckoView.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // Clean Pill-Styled Bottom Bar (Zero Overlap + Smooth Ripple!)
        LinearLayout bot = new LinearLayout(this);
        bot.setOrientation(LinearLayout.HORIZONTAL);
        bot.setBackgroundColor(Color.parseColor("#121926"));
        bot.setPadding(dp(6), dp(7), dp(6), dp(8));

        bot.addView(botBtn("◀", v -> { if (!sessions.isEmpty()) sessions.get(activeIdx).goBack(); }));
        bot.addView(botBtn("↻", v -> { if (!sessions.isEmpty()) sessions.get(activeIdx).reload(); }));
        bot.addView(botBtn("🎭 UA", v -> showQuickUaSwitcher()));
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
        if (!exitRecorded && profile != null) {
            exitRecorded = true;
            ProfileStore.recordProfileExit(getApplicationContext(), profile.optString("id"));
        }
        finish();
    }

    private Button botBtn(String t, android.view.View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(t); b.setTextColor(Color.WHITE); b.setTextSize(10.5f); b.setTypeface(null, Typeface.BOLD);
        b.setAllCaps(false); b.setMinHeight(0); b.setMinimumHeight(0);
        b.setPadding(dp(2), dp(9), dp(2), dp(9));
        b.setBackground(rippleBox("#1A2333", "#263449", 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(2), 0, dp(2), 0);
        b.setLayoutParams(lp);
        b.setOnClickListener(click);
        return b;
    }

    private void showQuickUaSwitcher() {
        String curMode = profile.optString("fp_mode", "native");
        String curUa = profile.optString("ua", ProfileStore.generateAuthenticNativeUA());
        String[] opts = {
            "🟢 Authentic Native (0-Masking Default)",
            "🎲 Rotate Random Firefox Mobile UA (Instant Reload)",
            "🖥️ Toggle Desktop Mode (" + (desktopMode ? "ON" : "OFF") + ")",
            "✏️ Enter Custom User-Agent Manually"
        };
        new AlertDialog.Builder(this)
            .setTitle("🎭 User-Agent Switcher (" + curMode.toUpperCase() + ")")
            .setItems(opts, (d, w) -> {
                if (sessions.isEmpty()) return;
                GeckoSession s = sessions.get(activeIdx);
                try {
                    if (w == 0) {
                        profile.put("fp_mode", "native");
                        profile.put("ua", ProfileStore.generateAuthenticNativeUA());
                        ProfileStore.updateProfileById(getApplicationContext(), profile.optString("id"), "fp_mode", "native", null);
                        s.getSettings().setUserAgentOverride(null);
                        s.reload();
                        Toast.makeText(this, "🟢 Native 0-Mask UA Active!", Toast.LENGTH_SHORT).show();
                    } else if (w == 1) {
                        String ua = ProfileStore.generateRandomFirefoxUA();
                        profile.put("fp_mode", "custom");
                        profile.put("ua", ua);
                        ProfileStore.updateProfileById(getApplicationContext(), profile.optString("id"), "fp_mode", "custom", null);
                        ProfileStore.updateProfileById(getApplicationContext(), profile.optString("id"), "ua", ua, null);
                        s.getSettings().setUserAgentOverride(ua);
                        s.reload();
                        Toast.makeText(this, "🎲 New UA Applied ✅\n" + ua, Toast.LENGTH_LONG).show();
                    } else if (w == 2) {
                        desktopMode = !desktopMode;
                        s.getSettings().setUserAgentMode(desktopMode ? GeckoSessionSettings.USER_AGENT_MODE_DESKTOP : GeckoSessionSettings.USER_AGENT_MODE_MOBILE);
                        s.reload();
                        Toast.makeText(this, "Desktop Mode: " + (desktopMode ? "ON" : "OFF"), Toast.LENGTH_SHORT).show();
                    } else if (w == 3) {
                        final EditText et = new EditText(this);
                        et.setText(curUa);
                        new AlertDialog.Builder(this).setTitle("Custom User-Agent").setView(et)
                            .setPositiveButton("Apply & Reload", (d2, w2) -> {
                                String u = et.getText().toString().trim();
                                if (!u.isEmpty()) {
                                    try {
                                        profile.put("fp_mode", "custom");
                                        profile.put("ua", u);
                                        ProfileStore.updateProfileById(getApplicationContext(), profile.optString("id"), "fp_mode", "custom", null);
                                        ProfileStore.updateProfileById(getApplicationContext(), profile.optString("id"), "ua", u, null);
                                        s.getSettings().setUserAgentOverride(u);
                                        s.reload();
                                        Toast.makeText(this, "Custom UA Applied ✅", Toast.LENGTH_SHORT).show();
                                    } catch (Exception ignored) {}
                                }
                            }).setNegativeButton("Cancel", null).show();
                    }
                } catch (Exception ignored) {}
            }).show();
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
        et.setMinLines(5); et.setTextSize(11.5f);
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
        final JSONArray bms = ProfileStore.loadBookmarklets(getApplicationContext());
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

        if ("custom".equals(profile.optString("fp_mode", "native"))) {
            String customUa = profile.optString("ua", "").trim();
            if (!customUa.isEmpty()) b.userAgentOverride(customUa);
        }

        final GeckoSession s = new GeckoSession(b.build());
        s.setProgressDelegate(new GeckoSession.ProgressDelegate() {
            @Override public void onPageStart(GeckoSession session, String u) {
                int i = sessions.indexOf(session);
                if (i >= 0) tabUrls.set(i, u);
                if (i == activeIdx) safeUi(() -> { etUrl.setText(u); progressBar.setProgress(15); });
            }
            @Override public void onProgressChange(GeckoSession session, int progress) {
                if (sessions.indexOf(session) == activeIdx) {
                    safeUi(() -> progressBar.setProgress(progress >= 100 ? 0 : progress));
                }
            }
        });
        s.setContentDelegate(new GeckoSession.ContentDelegate() {
            @Override public void onTitleChange(GeckoSession session, String t) {
                int i = sessions.indexOf(session);
                if (i >= 0 && t != null && !t.isEmpty()) {
                    tabTitles.set(i, t.length() > 11 ? t.substring(0, 11) + ".." : t);
                    safeUi(BrowserActivity.this::renderTabs);
                }
            }
            @Override public void onExternalResponse(GeckoSession session, WebResponse response) {
                if (response != null && response.uri != null) {
                    safeUi(() -> triggerSafeDownload(response.uri));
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

        // COMPLETE PromptDelegate -> FIXES X Birthday Month/Day/Year <select> dropdowns, alerts, confirms & date pickers!
        s.setPromptDelegate(new GeckoSession.PromptDelegate() {
            @Override
            public GeckoResult<PromptResponse> onChoicePrompt(GeckoSession session, final ChoicePrompt prompt) {
                final GeckoResult<PromptResponse> res = new GeckoResult<>();
                safeUi(() -> {
                    final List<ChoicePrompt.Choice> flat = new ArrayList<>();
                    if (prompt.choices != null) {
                        for (ChoicePrompt.Choice c : prompt.choices) {
                            if (c.items != null && c.items.length > 0) {
                                for (ChoicePrompt.Choice sub : c.items) flat.add(sub);
                            } else {
                                flat.add(c);
                            }
                        }
                    }
                    String[] labels = new String[flat.size()];
                    int checkedIdx = -1;
                    for (int i = 0; i < flat.size(); i++) {
                        labels[i] = flat.get(i).label != null ? flat.get(i).label : "";
                        if (flat.get(i).selected) checkedIdx = i;
                    }
                    AlertDialog.Builder ab = new AlertDialog.Builder(BrowserActivity.this);
                    if (prompt.title != null && !prompt.title.isEmpty()) ab.setTitle(prompt.title);
                    ab.setSingleChoiceItems(labels, checkedIdx, (dialog, which) -> {
                        res.complete(prompt.confirm(flat.get(which)));
                        dialog.dismiss();
                    });
                    ab.setOnCancelListener(dialog -> res.complete(prompt.dismiss()));
                    ab.setNegativeButton("Cancel", (dialog, which) -> res.complete(prompt.dismiss()));
                    ab.show();
                });
                return res;
            }

            @Override
            public GeckoResult<PromptResponse> onAlertPrompt(GeckoSession session, final AlertPrompt prompt) {
                final GeckoResult<PromptResponse> res = new GeckoResult<>();
                safeUi(() -> new AlertDialog.Builder(BrowserActivity.this)
                    .setTitle(prompt.title != null ? prompt.title : "Alert")
                    .setMessage(prompt.message != null ? prompt.message : "")
                    .setPositiveButton("OK", (d, w) -> res.complete(prompt.dismiss()))
                    .setOnCancelListener(d -> res.complete(prompt.dismiss()))
                    .show());
                return res;
            }

            @Override
            public GeckoResult<PromptResponse> onButtonPrompt(GeckoSession session, final ButtonPrompt prompt) {
                final GeckoResult<PromptResponse> res = new GeckoResult<>();
                safeUi(() -> new AlertDialog.Builder(BrowserActivity.this)
                    .setTitle(prompt.title != null ? prompt.title : "Confirm")
                    .setMessage(prompt.message != null ? prompt.message : "")
                    .setPositiveButton("OK", (d, w) -> res.complete(prompt.confirm(ButtonPrompt.Type.POSITIVE)))
                    .setNegativeButton("Cancel", (d, w) -> res.complete(prompt.confirm(ButtonPrompt.Type.NEGATIVE)))
                    .setOnCancelListener(d -> res.complete(prompt.dismiss()))
                    .show());
                return res;
            }

            @Override
            public GeckoResult<PromptResponse> onTextPrompt(GeckoSession session, final TextPrompt prompt) {
                final GeckoResult<PromptResponse> res = new GeckoResult<>();
                safeUi(() -> {
                    final EditText et = new EditText(BrowserActivity.this);
                    if (prompt.defaultValue != null) et.setText(prompt.defaultValue);
                    new AlertDialog.Builder(BrowserActivity.this)
                        .setTitle(prompt.title != null ? prompt.title : "Input")
                        .setMessage(prompt.message != null ? prompt.message : "")
                        .setView(et)
                        .setPositiveButton("OK", (d, w) -> res.complete(prompt.confirm(et.getText().toString())))
                        .setNegativeButton("Cancel", (d, w) -> res.complete(prompt.dismiss()))
                        .setOnCancelListener(d -> res.complete(prompt.dismiss()))
                        .show();
                });
                return res;
            }

            @Override
            public GeckoResult<PromptResponse> onDateTimePrompt(GeckoSession session, final DateTimePrompt prompt) {
                final GeckoResult<PromptResponse> res = new GeckoResult<>();
                safeUi(() -> {
                    Calendar cal = Calendar.getInstance();
                    DatePickerDialog dp = new DatePickerDialog(BrowserActivity.this, (view, y, m, d) -> {
                        String val = String.format("%04d-%02d-%02d", y, m + 1, d);
                        res.complete(prompt.confirm(val));
                    }, cal.get(Calendar.YEAR) - 22, cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
                    dp.setOnCancelListener(dialog -> res.complete(prompt.dismiss()));
                    dp.show();
                });
                return res;
            }

            @Override
            public GeckoResult<PromptResponse> onFilePrompt(GeckoSession session, FilePrompt prompt) {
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
            pill.setBackground(rippleBox(act ? "#1E293B" : "#0B0F17", act ? "#00E676" : "#243247", 9));
            pill.setPadding(dp(9), dp(5), dp(7), dp(5));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, dp(6), 0); pill.setLayoutParams(lp);

            TextView t = new TextView(this);
            t.setText(tabTitles.get(i)); t.setTextColor(act ? Color.WHITE : Color.parseColor("#94A3B8")); t.setTextSize(11);
            t.setOnClickListener(v -> switchTab(ti));

            TextView x = new TextView(this);
            x.setText("  ✕"); x.setTextColor(Color.parseColor("#EF4444")); x.setTextSize(11);
            x.setOnClickListener(v -> closeTab(ti));

            pill.addView(t); pill.addView(x);
            tabStrip.addView(pill);
        }
        Button add = new Button(this);
        add.setText("+"); add.setTextColor(Color.BLACK); add.setTextSize(13); add.setTypeface(null, Typeface.BOLD);
        add.setMinHeight(0); add.setMinimumHeight(0); add.setPadding(dp(11), dp(4), dp(11), dp(4));
        add.setBackground(rippleBox("#00E676", null, 9));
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
            "🏠 Back to Profiles Dashboard",
            "🎭 Change / Rotate User-Agent",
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
                Intent i = new Intent(this, MainActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                startActivity(i);
            } else if (w == 1) showQuickUaSwitcher();
            else if (w == 2) {
                desktopMode = !desktopMode;
                s.getSettings().setUserAgentMode(desktopMode ? GeckoSessionSettings.USER_AGENT_MODE_DESKTOP : GeckoSessionSettings.USER_AGENT_MODE_MOBILE);
                s.reload();
            } else if (w == 3) showXpiDialog();
            else if (w == 4) s.loadUri("https://www.browserscan.net/");
            else if (w == 5) s.loadUri("https://whoer.net");
            else if (w == 6) s.loadUri("about:config");
            else if (w == 7) {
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
                    ext -> safeUi(() -> Toast.makeText(this, "Installed ✅", Toast.LENGTH_LONG).show()),
                    err -> safeUi(() -> Toast.makeText(this, "Err: " + err, Toast.LENGTH_LONG).show())
                );
            } else if (w == 3) {
                final EditText et = new EditText(this); et.setHint("https://.../addon.xpi");
                new AlertDialog.Builder(this).setTitle("Custom .xpi URL").setView(et)
                    .setPositiveButton("Install", (d2, w2) -> {
                        String u = et.getText().toString().trim();
                        if (!u.isEmpty()) sRuntime.getWebExtensionController().install(u).accept(
                            ext -> safeUi(() -> Toast.makeText(this, "Installed ✅", Toast.LENGTH_LONG).show()),
                            err -> safeUi(() -> Toast.makeText(this, "Err: " + err, Toast.LENGTH_LONG).show())
                        );
                    }).setNegativeButton("Cancel", null).show();
            } else createTab("Add-ons", "https://addons.mozilla.org/en-US/android/");
        }).show();
    }

    @Override
    public void onBackPressed() {
        if (!exitRecorded && profile != null) {
            exitRecorded = true;
            ProfileStore.recordProfileExit(getApplicationContext(), profile.optString("id"));
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (!exitRecorded && profile != null) {
            exitRecorded = true;
            ProfileStore.recordProfileExit(getApplicationContext(), profile.optString("id"));
        }
        try {
            if (geckoView != null && geckoView.getSession() != null) geckoView.releaseSession();
            for (GeckoSession s : sessions) s.close();
        } catch (Exception ignored) {}
        super.onDestroy();
    }
}
