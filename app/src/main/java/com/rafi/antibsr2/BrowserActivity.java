package com.rafi.antibsr2;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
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

import java.io.File;
import java.io.FileOutputStream;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

public class BrowserActivity extends Activity {

    private static GeckoRuntime sRuntime;
    private static WebExtension.Port sPort;

    private GeckoView geckoView;
    private LinearLayout tabStrip;
    private EditText etUrl;
    private TextView tvEng;
    private JSONObject profile;
    private SharedPreferences sp;

    private List<GeckoSession> sessions = new ArrayList<>();
    private List<String> tabTitles = new ArrayList<>();
    private List<String> tabUrls = new ArrayList<>();
    private int activeIdx = 0;

    private boolean desktopMode = false;
    private boolean redirectBlock = true;
    private boolean backGuard = true;
    private long lastBackMs = 0;

    // File Upload Prompt state
    private GeckoSession.PromptDelegate.FilePrompt pendingFilePrompt;
    private GeckoResult<GeckoSession.PromptDelegate.PromptResponse> pendingFileResult;
    private static final int REQ_FILE_UPLOAD = 707;

    // Cookie Vault live cache from native WebExtension
    private String lastHeaderCookies = "";
    private String lastJsonCookies = "[]";
    private String lastNetscapeCookies = "";

    private static final String[] ENGINES = {"Google", "DuckDuckGo", "Bing", "Brave", "Yandex"};
    private static final String[] ENG_URLS = {
        "https://www.google.com/search?q=", "https://duckduckgo.com/?q=",
        "https://www.bing.com/search?q=", "https://search.brave.com/search?q=",
        "https://yandex.com/search/?text="
    };

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private GradientDrawable box(String c1, String c2, String brd, int rad) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{Color.parseColor(c1), Color.parseColor(c2)});
        g.setCornerRadius(dp(rad));
        if (brd != null) g.setStroke(dp(1), Color.parseColor(brd));
        return g;
    }

    private Button toolBtn(String t, String c1, String c2, String brd) {
        Button b = new Button(this);
        b.setText(t); b.setTextColor(Color.WHITE); b.setTextSize(10);
        b.setTypeface(null, Typeface.BOLD); b.setAllCaps(false); b.setSingleLine(true);
        b.setMinHeight(0); b.setMinimumHeight(0);
        b.setPadding(dp(4), dp(6), dp(4), dp(6));
        b.setBackground(box(c1, c2, brd, 8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(2), dp(2), dp(2), dp(2));
        b.setLayoutParams(lp);
        return b;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(null);
        sp = getSharedPreferences("ABSR_V2", MODE_PRIVATE);
        try {
            String raw = getIntent().getStringExtra("profile_json");
            profile = (raw != null && !raw.isEmpty()) ? new JSONObject(raw) : new JSONObject().put("id", "def").put("name", "X-ID-#1");
        } catch (Exception e) {
            profile = new JSONObject();
        }

        String pName = profile.optString("name", "X-ID-#1");
        String xU = profile.optString("x_user", "");
        setTaskDescription(new ActivityManager.TaskDescription(pName + (xU.isEmpty() ? "" : " (@" + xU + ")") + " • Gecko"));

        initGeckoRuntimeSingleton();
        buildBrowserUI();

        String startUrl = profile.optString("start_url", "https://x.com");
        if (startUrl.isEmpty()) startUrl = "https://x.com";
        createTab("X Home", startUrl);
    }

    private void initGeckoRuntimeSingleton() {
        if (sRuntime == null) {
            try {
                File cfg = new File(getFilesDir(), "geckoview-config.yaml");
                boolean redMotion = sp.getBoolean("reduce_motion", true);
                boolean ultra = sp.getBoolean("ultra_speed", false);
                String yaml = "prefs:\n"
                    + "  dom.webdriver.enabled: false\n"
                    + "  media.peerconnection.enabled: false\n"
                    + "  ui.prefersReducedMotion: " + (redMotion ? "1" : "0") + "\n"
                    + "  general.smoothScroll: false\n"
                    + "  permissions.default.image: " + (ultra ? "2" : "1") + "\n";
                FileOutputStream fos = new FileOutputStream(cfg);
                fos.write(yaml.getBytes("UTF-8"));
                fos.close();

                GeckoRuntimeSettings settings = new GeckoRuntimeSettings.Builder()
                    .javaScriptEnabled(true)
                    .aboutConfigEnabled(true)
                    .consoleOutput(true)
                    .configFilePath(cfg.getAbsolutePath())
                    .build();
                sRuntime = GeckoRuntime.create(getApplicationContext(), settings);
            } catch (Exception e) {
                ProfileStore.logBug(this, "RUNTIME_ERR", e.toString());
                sRuntime = GeckoRuntime.create(getApplicationContext());
            }
        }

        // Load our Built-in Pro X WebExtension (HttpOnly cookies + Proxy + Floating V2 + AI + Video Sniffer)
        sRuntime.getWebExtensionController()
            .ensureBuiltIn("resource://android/assets/antibsr_ext/", "antibsr@rafi.pro")
            .accept(ext -> {
                if (ext == null) return;
                ext.setMessageDelegate(new WebExtension.MessageDelegate() {
                    @Override
                    public void onConnect(WebExtension.Port port) {
                        sPort = port;
                        port.setDelegate(new WebExtension.PortDelegate() {
                            @Override
                            public void onPortMessage(Object message, WebExtension.Port p) {
                                if (message instanceof JSONObject) handleExtMessage((JSONObject) message);
                            }
                            @Override
                            public void onDisconnect(WebExtension.Port p) {
                                if (sPort == p) sPort = null;
                            }
                        });
                        pushConfigToExt();
                    }
                }, "antibsr_native");
            }, err -> ProfileStore.logBug(this, "EXT_LOAD_ERR", String.valueOf(err)));

        pushConfigToExt();
    }

    private void pushConfigToExt() {
        if (sPort == null) return;
        try {
            JSONObject cfg = new JSONObject();
            cfg.put("cmd", "SET_CONFIG");
            cfg.put("proxy", profile.optString("proxy", ""));
            cfg.put("redirectBlock", redirectBlock);
            cfg.put("geminiKey", sp.getString("gemini_key", ""));
            sPort.postMessage(cfg);

            // Auto-import saved cookies if profile already has cookies
            String savedHdr = profile.optString("cookies_header", "").trim();
            String savedJsn = profile.optString("cookies_json", "").trim();
            if (savedHdr.contains("auth_token") || savedJsn.contains("auth_token")) {
                JSONObject imp = new JSONObject();
                imp.put("cmd", "IMPORT_COOKIES");
                imp.put("data", savedHdr.contains("auth_token") ? savedHdr : savedJsn);
                sPort.postMessage(imp);
            }
        } catch (Exception ignored) {}
    }

    private void handleExtMessage(final JSONObject m) {
        String type = m.optString("type");
        String pid = profile.optString("id");
        if ("USER_DETECTED".equals(type)) {
            String u = m.optString("user", "").trim();
            if (!u.isEmpty() && !u.equals(profile.optString("x_user"))) {
                try { profile.put("x_user", u); } catch (Exception ignored) {}
                ProfileStore.updateProfileById(this, pid, "x_user", u, "LIVE");
                runOnUiThread(() -> setTaskDescription(new ActivityManager.TaskDescription(profile.optString("name") + " (@" + u + ") • Gecko")));
            }
        } else if ("CREDS_CAPTURED".equals(type)) {
            String u = m.optString("user", "");
            String em = m.optString("email", "");
            String pw = m.optString("pass", "");
            if (!u.isEmpty()) ProfileStore.updateProfileById(this, pid, "x_user", u, null);
            if (!em.isEmpty()) ProfileStore.updateProfileById(this, pid, "x_email", em, null);
            if (!pw.isEmpty()) ProfileStore.updateProfileById(this, pid, "x_pass", pw, null);
        } else if ("COOKIES_EXPORTED".equals(type)) {
            lastHeaderCookies = m.optString("header", "");
            lastJsonCookies = m.optString("json", "[]");
            lastNetscapeCookies = m.optString("netscape", "");
            if (lastHeaderCookies.contains("auth_token")) {
                ProfileStore.updateProfileById(this, pid, "cookies_header", lastHeaderCookies, null);
                ProfileStore.updateProfileById(this, pid, "cookies_json", lastJsonCookies, null);
            }
            runOnUiThread(this::showCookieVaultModal);
        } else if ("COOKIES_IMPORTED".equals(type)) {
            final int cnt = m.optInt("count", 0);
            runOnUiThread(() -> {
                Toast.makeText(this, cnt + "টি কুকি লোড হয়েছে! X Home খুলছে... ✅", Toast.LENGTH_SHORT).show();
                if (!sessions.isEmpty()) sessions.get(activeIdx).loadUri("https://x.com/home");
            });
        } else if ("BUG_SNAPSHOT".equals(type)) {
            ProfileStore.logBug(this, "USER_SNAPSHOT",
                "Profile=" + profile.optString("name") + " | URL=" + m.optString("url") + " | Note=" + m.optString("note") + " | Err=" + m.optString("errors"));
        }
    }

    private void buildBrowserUI() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#030712"));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.VERTICAL);
        top.setBackground(box("#081229", "#0F2557", "#00E5FF", 0));
        top.setPadding(dp(6), dp(5), dp(6), dp(5));

        LinearLayout urlRow = new LinearLayout(this);
        urlRow.setOrientation(LinearLayout.HORIZONTAL);
        urlRow.setGravity(Gravity.CENTER_VERTICAL);

        int eIdx = sp.getInt("eng_idx", 0);
        tvEng = new TextView(this);
        tvEng.setText("🔍" + ENGINES[eIdx].substring(0, 1));
        tvEng.setTextColor(Color.parseColor("#FDE047"));
        tvEng.setTextSize(10); tvEng.setTypeface(null, Typeface.BOLD);
        tvEng.setBackground(box("#713F12", "#B45309", "#FACC15", 7));
        tvEng.setPadding(dp(7), dp(6), dp(7), dp(6));
        tvEng.setOnClickListener(v -> showEnginePicker());

        etUrl = new EditText(this);
        etUrl.setHint("সার্চ বা লিংক...");
        etUrl.setTextColor(Color.WHITE);
        etUrl.setHintTextColor(Color.parseColor("#94A3B8"));
        etUrl.setTextSize(12); etUrl.setSingleLine(true);
        etUrl.setImeOptions(EditorInfo.IME_ACTION_GO);
        etUrl.setBackground(box("#0D1F45", "#0D1F45", "#38BDF8", 8));
        etUrl.setPadding(dp(8), dp(5), dp(8), dp(5));
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        ulp.setMargins(dp(4), 0, dp(4), 0);
        etUrl.setLayoutParams(ulp);

        final Button bGo = new Button(this);
        bGo.setText("যান"); bGo.setTextColor(Color.BLACK); bGo.setTextSize(10); bGo.setTypeface(null, Typeface.BOLD);
        bGo.setMinHeight(0); bGo.setMinimumHeight(0); bGo.setPadding(dp(7), dp(5), dp(7), dp(5));
        bGo.setBackground(box("#00E5FF", "#38BDF8", "#FFFFFF", 7));

        Button bTools = new Button(this);
        bTools.setText("🧰"); bTools.setTextSize(11);
        bTools.setMinHeight(0); bTools.setMinimumHeight(0); bTools.setPadding(dp(6), dp(4), dp(6), dp(4));
        bTools.setBackground(box("#0E7490", "#06B6D4", "#67E8F9", 7));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.setMargins(dp(3), 0, 0, 0); bTools.setLayoutParams(tlp);

        Button bHome = new Button(this);
        bHome.setText("🏠"); bHome.setTextSize(11);
        bHome.setMinHeight(0); bHome.setMinimumHeight(0); bHome.setPadding(dp(6), dp(4), dp(6), dp(4));
        bHome.setBackground(box("#6D28D9", "#8B5CF6", "#C4B5FD", 7));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hlp.setMargins(dp(3), 0, 0, 0); bHome.setLayoutParams(hlp);

        urlRow.addView(tvEng); urlRow.addView(etUrl); urlRow.addView(bGo); urlRow.addView(bTools); urlRow.addView(bHome);

        HorizontalScrollView tScr = new HorizontalScrollView(this);
        tScr.setHorizontalScrollBarEnabled(false);
        tScr.setPadding(0, dp(3), 0, dp(2));
        tabStrip = new LinearLayout(this);
        tabStrip.setOrientation(LinearLayout.HORIZONTAL);
        tScr.addView(tabStrip);

        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        Button bBack = toolBtn("◀ ব্যাক", "#1D4ED8", "#3B82F6", "#93C5FD");
        Button bShort = toolBtn("⭐ শর্টকাট", "#B45309", "#D97706", "#FCD34D");
        Button bCookie = toolBtn("🍪 কুকি", "#047857", "#10B981", "#6EE7B7");
        Button bExt = toolBtn("🧩 .xpi এক্সটেনশন", "#6D28D9", "#8B5CF6", "#C4B5FD");
        Button bClose = toolBtn("✖ বন্ধ", "#9F1239", "#E11D48", "#FDA4AF");
        nav.addView(bBack); nav.addView(bShort); nav.addView(bCookie); nav.addView(bExt); nav.addView(bClose);

        top.addView(urlRow); top.addView(tScr); top.addView(nav);

        geckoView = new GeckoView(this);
        geckoView.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        root.addView(top); root.addView(geckoView);
        setContentView(root);

        bGo.setOnClickListener(v -> navigateSmart(etUrl.getText().toString().trim()));
        etUrl.setOnEditorActionListener((v, a, e) -> { bGo.performClick(); return true; });
        bTools.setOnClickListener(v -> showViaAndGeckoTools());
        bHome.setOnClickListener(v -> {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            startActivity(i);
        });
        bBack.setOnClickListener(v -> { if (!sessions.isEmpty()) sessions.get(activeIdx).goBack(); });
        bShort.setOnClickListener(v -> showShortcutsDialog());
        bCookie.setOnClickListener(v -> {
            if (sPort != null) {
                try { sPort.postMessage(new JSONObject().put("cmd", "EXPORT_COOKIES")); } catch (Exception e) { showCookieVaultModal(); }
            } else showCookieVaultModal();
        });
        bExt.setOnClickListener(v -> showXpiExtensionManager());
        bClose.setOnClickListener(v -> finish());
    }

    private void createTab(String title, String url) {
        GeckoSessionSettings ss = new GeckoSessionSettings.Builder()
            .contextId("absr_" + profile.optString("id", "default"))
            .userAgentOverride(profile.optString("ua", ProfileStore.generateRealFirefoxUA()))
            .userAgentMode(desktopMode ? GeckoSessionSettings.USER_AGENT_MODE_DESKTOP : GeckoSessionSettings.USER_AGENT_MODE_MOBILE)
            .build();

        final GeckoSession s = new GeckoSession(ss);
        s.setProgressDelegate(new GeckoSession.ProgressDelegate() {
            @Override public void onPageStart(GeckoSession session, String u) {
                int i = sessions.indexOf(session);
                if (i >= 0) tabUrls.set(i, u);
                if (i == activeIdx) runOnUiThread(() -> etUrl.setText(u));
            }
            @Override public void onPageStop(GeckoSession session, boolean success) {}
        });
        s.setContentDelegate(new GeckoSession.ContentDelegate() {
            @Override public void onTitleChange(GeckoSession session, String t) {
                int i = sessions.indexOf(session);
                if (i >= 0 && t != null && !t.isEmpty()) {
                    tabTitles.set(i, t.length() > 11 ? t.substring(0, 11) + ".." : t);
                    runOnUiThread(BrowserActivity.this::renderTabs);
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
        // Auto-grant Camera, Mic & Content Permissions (X Face/Hand Verification Ready!)
        s.setPermissionDelegate(new GeckoSession.PermissionDelegate() {
            @Override public void onAndroidPermissionsRequest(GeckoSession session, String[] permissions, Callback callback) {
                callback.grant();
            }
            @Override public GeckoResult<Integer> onContentPermissionRequest(GeckoSession session, ContentPermission perm) {
                return GeckoResult.fromValue(ContentPermission.VALUE_ALLOW);
            }
            @Override public void onMediaPermissionRequest(GeckoSession session, String uri, MediaSource[] video, MediaSource[] audio, MediaCallback callback) {
                callback.grant(video != null && video.length > 0 ? video[0] : null, audio != null && audio.length > 0 ? audio[0] : null);
            }
        });
        // Native Android File Manager Upload for X Ads / Posts!
        s.setPromptDelegate(new GeckoSession.PromptDelegate() {
            @Override public GeckoResult<PromptResponse> onFilePrompt(GeckoSession session, FilePrompt prompt) {
                pendingFilePrompt = prompt;
                pendingFileResult = new GeckoResult<>();
                Intent in = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                in.addCategory(Intent.CATEGORY_OPENABLE);
                in.setType("*/*");
                in.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                startActivityForResult(Intent.createChooser(in, "ফাইল সিলেক্ট করুন"), REQ_FILE_UPLOAD);
                return pendingFileResult;
            }
        });

        s.open(sRuntime);
        sessions.add(s);
        tabTitles.add(title);
        tabUrls.add(url);
        switchTab(sessions.size() - 1);
        s.loadUri(url);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_FILE_UPLOAD && pendingFileResult != null && pendingFilePrompt != null) {
            if (res == RESULT_OK && data != null) {
                if (data.getClipData() != null) {
                    int n = data.getClipData().getItemCount();
                    Uri[] uris = new Uri[n];
                    for (int i = 0; i < n; i++) uris[i] = data.getClipData().getItemAt(i).getUri();
                    pendingFileResult.complete(pendingFilePrompt.confirm(this, uris));
                } else if (data.getData() != null) {
                    pendingFileResult.complete(pendingFilePrompt.confirm(this, data.getData()));
                } else pendingFileResult.complete(pendingFilePrompt.dismiss());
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
            pill.setBackground(box(act ? "#185ADB" : "#0A1931", act ? "#1D4ED8" : "#0A1931", act ? "#00E5FF" : "#1E3A8A", 8));
            pill.setPadding(dp(8), dp(4), dp(6), dp(4));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, dp(5), 0); pill.setLayoutParams(lp);

            TextView t = new TextView(this);
            t.setText((i + 1) + ". " + tabTitles.get(i));
            t.setTextColor(act ? Color.WHITE : Color.parseColor("#93C5FD"));
            t.setTextSize(10); t.setOnClickListener(v -> switchTab(ti));

            TextView x = new TextView(this);
            x.setText("  ✕"); x.setTextColor(Color.parseColor("#FB7185")); x.setTextSize(10);
            x.setOnClickListener(v -> closeTab(ti));

            pill.addView(t); pill.addView(x);
            tabStrip.addView(pill);
        }
        Button add = new Button(this);
        add.setText("+ Google ট্যাব"); add.setTextColor(Color.BLACK); add.setTextSize(10);
        add.setTypeface(null, Typeface.BOLD); add.setAllCaps(false);
        add.setMinHeight(0); add.setMinimumHeight(0); add.setPadding(dp(8), dp(4), dp(8), dp(4));
        add.setBackground(box("#00E5FF", "#38BDF8", "#FFFFFF", 8));
        add.setOnClickListener(v -> createTab("Google", "https://www.google.com"));
        tabStrip.addView(add);
    }

    private void navigateSmart(String in) {
        if (in.isEmpty() || sessions.isEmpty()) return;
        GeckoSession s = sessions.get(activeIdx);
        if (in.startsWith("http://") || in.startsWith("https://") || in.startsWith("about:")) s.loadUri(in);
        else if (!in.contains(" ") && in.contains(".")) s.loadUri("https://" + in);
        else {
            try { s.loadUri(ENG_URLS[sp.getInt("eng_idx", 0)] + URLEncoder.encode(in, "UTF-8")); }
            catch (Exception e) { s.loadUri("https://www.google.com/search?q=" + in); }
        }
    }

    private void showEnginePicker() {
        new AlertDialog.Builder(this).setTitle("🔍 সার্চ ইঞ্জিন")
            .setSingleChoiceItems(ENGINES, sp.getInt("eng_idx", 0), (d, w) -> {
                sp.edit().putInt("eng_idx", w).apply();
                tvEng.setText("🔍" + ENGINES[w].substring(0, 1));
                d.dismiss();
            }).show();
    }

    private void showViaAndGeckoTools() {
        String[] items = {
            (desktopMode ? "✅ Desktop Mode: ON" : "🖥️ Desktop Mode: OFF"),
            (redirectBlock ? "✅ Redirect Blocker: ON" : "🛡️ Redirect Blocker: OFF"),
            (backGuard ? "✅ Back-Exit Guard: ON" : "🔒 Back-Exit Guard: OFF"),
            "⚙️ Open Firefox about:config (Deep Engine Tuning)",
            "↻ Reload Page",
            "🧹 Clear This Profile Container Data"
        };
        new AlertDialog.Builder(this).setTitle("🧰 GeckoView + Via প্রো টুলস")
            .setItems(items, (d, w) -> {
                if (sessions.isEmpty()) return;
                GeckoSession s = sessions.get(activeIdx);
                if (w == 0) {
                    desktopMode = !desktopMode;
                    s.getSettings().setUserAgentMode(desktopMode ? GeckoSessionSettings.USER_AGENT_MODE_DESKTOP : GeckoSessionSettings.USER_AGENT_MODE_MOBILE);
                    s.reload();
                } else if (w == 1) { redirectBlock = !redirectBlock; pushConfigToExt(); }
                else if (w == 2) { backGuard = !backGuard; }
                else if (w == 3) { s.loadUri("about:config"); }
                else if (w == 4) { s.reload(); }
                else if (w == 5) {
                    sRuntime.getStorageController().clearDataForSessionContext("absr_" + profile.optString("id"));
                    Toast.makeText(this, "এই প্রোফাইলের ক্যাশ ও ডাটা ক্লিয়ার হয়েছে 🧹", Toast.LENGTH_SHORT).show();
                    s.loadUri("https://x.com");
                }
            }).show();
    }

    private void showXpiExtensionManager() {
        ScrollView sv = new ScrollView(this);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(dp(16), dp(12), dp(16), dp(12));

        final EditText etXpi = new EditText(this);
        etXpi.setHint("যেকোনো Firefox .xpi এক্সটেনশন লিংক পেস্ট করুন...");

        Button bInstall = new Button(this);
        bInstall.setText("⬇️ এই .xpi এক্সটেনশন ইনস্টল করুন");
        bInstall.setOnClickListener(v -> {
            String u = etXpi.getText().toString().trim();
            if (u.isEmpty()) return;
            Toast.makeText(this, "ইনস্টল হচ্ছে... ⏳", Toast.LENGTH_SHORT).show();
            sRuntime.getWebExtensionController().install(u).accept(
                ext -> runOnUiThread(() -> Toast.makeText(this, "ইনস্টল সফল: " + (ext != null ? ext.metaData.name : "Done") + " ✅", Toast.LENGTH_LONG).show()),
                err -> runOnUiThread(() -> Toast.makeText(this, "Install Err: " + err, Toast.LENGTH_LONG).show())
            );
        });

        Button bAmo = new Button(this);
        bAmo.setText("🌐 Firefox Add-ons Store (addons.mozilla.org) খুলুন");
        bAmo.setOnClickListener(v -> createTab("Add-ons", "https://addons.mozilla.org/en-US/android/"));

        final EditText etJs = new EditText(this);
        etJs.setHint("\nঅথবা কাস্টম JS / Bookmarklet রান করুন...");
        etJs.setMinLines(3);

        Button bRunJs = new Button(this);
        bRunJs.setText("⚡ কাস্টম JS রান করুন");
        bRunJs.setOnClickListener(v -> {
            String c = etJs.getText().toString().trim();
            if (c.startsWith("javascript:")) c = c.substring(11);
            if (sPort != null && !c.isEmpty()) {
                try { sPort.postMessage(new JSONObject().put("cmd", "RUN_CUSTOM_JS").put("code", c)); } catch (Exception ignored) {}
            }
        });

        lay.addView(etXpi); lay.addView(bInstall); lay.addView(bAmo); lay.addView(etJs); lay.addView(bRunJs);
        sv.addView(lay);

        new AlertDialog.Builder(this)
            .setTitle("🧩 Firefox .xpi এক্সটেনশন ও স্ক্রিপ্ট ইঞ্জিন")
            .setView(sv)
            .setNegativeButton("বন্ধ করুন", null)
            .show();
    }

    private void showCookieVaultModal() {
        ScrollView sv = new ScrollView(this);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(dp(16), dp(12), dp(16), dp(12));

        LinearLayout top1 = new LinearLayout(this);
        top1.setOrientation(LinearLayout.HORIZONTAL);
        Button bHdr = toolBtn("📋 Header (Sheets)", "#047857", "#10B981", "#6EE7B7");
        Button bJsn = toolBtn("🍪 Pure JSON", "#1D4ED8", "#3B82F6", "#93C5FD");
        Button bNet = toolBtn("📄 Netscape", "#6D28D9", "#8B5CF6", "#C4B5FD");
        top1.addView(bHdr); top1.addView(bJsn); top1.addView(bNet);

        final EditText etCk = new EditText(this);
        etCk.setText(lastHeaderCookies);
        etCk.setMinLines(5); etCk.setTextSize(11);
        etCk.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        bHdr.setOnClickListener(v -> {
            etCk.setText(lastHeaderCookies);
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("hdr", lastHeaderCookies));
            Toast.makeText(this, "Header String কপি হয়েছে ✅", Toast.LENGTH_SHORT).show();
        });
        bJsn.setOnClickListener(v -> {
            etCk.setText(lastJsonCookies);
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("json", lastJsonCookies));
            Toast.makeText(this, "Pure JSON কপি হয়েছে ✅", Toast.LENGTH_SHORT).show();
        });
        bNet.setOnClickListener(v -> {
            etCk.setText(lastNetscapeCookies);
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("net", lastNetscapeCookies));
            Toast.makeText(this, "Netscape কপি হয়েছে ✅", Toast.LENGTH_SHORT).show();
        });

        lay.addView(top1); lay.addView(etCk);
        sv.addView(lay);

        new AlertDialog.Builder(this)
            .setTitle("🍪 ফুল HttpOnly কুকি ভল্ট (GeckoView)")
            .setView(sv)
            .setPositiveButton("ইম্পোর্ট ও লগইন", (d, w) -> {
                if (sPort != null) {
                    try { sPort.postMessage(new JSONObject().put("cmd", "IMPORT_COOKIES").put("data", etCk.getText().toString().trim())); }
                    catch (Exception ignored) {}
                }
            })
            .setNegativeButton("বন্ধ করুন", null)
            .show();
    }

    private void showShortcutsDialog() {
        final String[][] list = {
            {"𝕏 X Home", "https://x.com"},
            {"🆕 X Signup", "https://x.com/i/flow/signup"},
            {"📢 X Ads Manager", "https://ads.x.com"},
            {"🔍 Google", "https://www.google.com"},
            {"🛡️ Pixelscan Check", "https://pixelscan.net"},
            {"🌐 Whoer IP Check", "https://whoer.net"},
            {"🧩 Firefox Add-ons", "https://addons.mozilla.org/en-US/android/"}
        };
        String[] labels = new String[list.length];
        for (int i = 0; i < list.length; i++) labels[i] = list[i][0] + " (" + list[i][1] + ")";
        new AlertDialog.Builder(this).setTitle("⭐ কুইক শর্টকাট")
            .setItems(labels, (d, w) -> { if (!sessions.isEmpty()) sessions.get(activeIdx).loadUri(list[w][1]); })
            .show();
    }

    @Override
    public void onBackPressed() {
        if (backGuard) {
            long now = System.currentTimeMillis();
            if (now - lastBackMs > 2000) {
                lastBackMs = now;
                if (!sessions.isEmpty()) sessions.get(activeIdx).goBack();
                Toast.makeText(this, "বের হতে আবার Back চাপুন 🔒", Toast.LENGTH_SHORT).show();
                return;
            }
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (geckoView != null && geckoView.getSession() != null) geckoView.releaseSession();
        for (GeckoSession s : sessions) s.close();
        super.onDestroy();
    }
}
