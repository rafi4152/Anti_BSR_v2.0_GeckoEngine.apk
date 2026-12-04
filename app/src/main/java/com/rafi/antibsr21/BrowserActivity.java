package com.rafi.antibsr21;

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
import android.view.SoundEffectConstants;
import android.view.View;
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
import org.mozilla.geckoview.GeckoSession;
import org.mozilla.geckoview.GeckoSessionSettings;
import org.mozilla.geckoview.GeckoView;
import org.mozilla.geckoview.WebResponse;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class BrowserActivity extends Activity {

    private GeckoRuntime runtime;
    private GeckoView geckoView;
    private LinearLayout tabStrip, shortcutStrip;
    private ProgressBar progressBar;
    private EditText etUrl;
    private JSONObject profile;
    private SharedPreferences sp;
    private SessionManager.ActiveProfileSession activeSession;

    private GeckoSession.PromptDelegate.FilePrompt pendingFilePrompt;
    private GeckoResult<GeckoSession.PromptDelegate.PromptResponse> pendingFileResult;
    private GeckoSession.PermissionDelegate.Callback pendingPermCallback;
    private String pendingDownloadUrl;

    private static final int REQ_FILE_UPLOAD = 707;
    private static final int REQ_RUNTIME_PERM = 708;
    private static final int REQ_DL_PERM = 709;

    private String lastHeaderCookies = "";
    private String lastJsonCookies = "[]";
    private EditText activeCookieEditText = null;
    private boolean forceDarkLocal = false;
    private long lastBackPressMs = 0L;

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private void playClick(View v) {
        if (sp != null && sp.getBoolean("ui_sound", true) && v != null) {
            try { v.playSoundEffect(SoundEffectConstants.CLICK); } catch (Exception ignored) {}
        }
    }

    private Drawable btn3DBox(String topHex, String botHex, String stroke, int rad) {
        GradientDrawable g = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{ Color.parseColor(topHex), Color.parseColor(botHex) }
        );
        g.setCornerRadius(dp(rad));
        if (stroke != null) g.setStroke(dp(1), Color.parseColor(stroke));
        if (Build.VERSION.SDK_INT >= 21) {
            return new RippleDrawable(ColorStateList.valueOf(Color.parseColor("#55FFFFFF")), g, null);
        }
        return g;
    }

    private void copyClip(String label, String val) {
        if (val == null || val.trim().isEmpty()) { Toast.makeText(this, label + " খালি!", Toast.LENGTH_SHORT).show(); return; }
        ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText(label, val));
        Toast.makeText(this, "📋 " + label + " কপি হয়েছে ✅", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(null);
        sp = getSharedPreferences("ABSR_V21", MODE_PRIVATE);
        forceDarkLocal = sp.getBoolean("global_force_dark", false);
        runtime = SessionManager.getOrInitRuntime(this);
        buildBrowserUI();
        attachProfileFromIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        attachProfileFromIntent(intent);
    }

    private void attachProfileFromIntent(Intent intent) {
        try {
            String raw = intent != null ? intent.getStringExtra("profile_json") : null;
            profile = (raw != null && !raw.isEmpty()) ? new JSONObject(raw) : new JSONObject().put("id", "def").put("name", "X-ID-#1");
            lastHeaderCookies = profile.optString("cookies_header", "");
            lastJsonCookies = profile.optString("cookies_json", "[]");
        } catch (Exception e) { profile = new JSONObject(); }

        setTaskDescription(new ActivityManager.TaskDescription(profile.optString("name", "Profile") + " • 2.1"));
        SessionManager.setPortMessageHandler(this::handleExtMessage);
        pushConfigToExt();

        activeSession = SessionManager.startOrGetSession(profile);
        if (activeSession.tabs.isEmpty()) {
            String startUrl = profile.optString("start_url", "https://x.com");
            if (startUrl.isEmpty()) startUrl = "https://x.com";
            createTab("Home", startUrl, true);
        } else {
            for (GeckoSession s : activeSession.tabs) bindDelegates(s);
            switchTab(activeSession.activeTabIdx);
        }
        renderShortcuts();
    }

    private void pushConfigToExt() {
        if (profile == null) return;
        try {
            JSONObject cfg = new JSONObject();
            cfg.put("cmd", "SET_CONFIG");
            cfg.put("profileId", profile.optString("id"));
            cfg.put("proxy", profile.optString("proxy", ""));
            cfg.put("dockEnabled", profile.optBoolean("dock_on", true));
            cfg.put("adBlock", sp.getBoolean("global_adblock", true));
            cfg.put("forceDark", forceDarkLocal);
            cfg.put("bookmarklets", ProfileStore.loadBookmarklets(getApplicationContext()));
            cfg.put("hotPatchCode", AppPaths.readHotPatchCode(getApplicationContext()));
            SessionManager.setAndPostConfig(cfg);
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

        if ("LAUNCH_V2_NATIVE".equals(type)) {
            safeUi(this::launchExactV2Bookmarklet);
        } else if ("USER_DETECTED".equals(type)) {
            String u = m.optString("user", "").trim();
            if (!u.isEmpty()) {
                try { profile.put("x_user", u); profile.put("x_status", "LIVE"); } catch (Exception ignored) {}
                ProfileStore.updateProfileById(getApplicationContext(), pid, "x_user", u, "LIVE");
            }
        } else if ("CREDS_CAPTURED".equals(type)) {
            try {
                JSONObject upd = new JSONObject();
                if (!m.optString("user").isEmpty()) { profile.put("x_user", m.optString("user")); upd.put("x_user", m.optString("user")); }
                if (!m.optString("email").isEmpty()) { profile.put("x_email", m.optString("email")); upd.put("x_email", m.optString("email")); }
                if (!m.optString("pass").isEmpty()) { profile.put("x_pass", m.optString("pass")); upd.put("x_pass", m.optString("pass")); }
                ProfileStore.updateProfileFields(getApplicationContext(), pid, upd);
            } catch (Exception ignored) {}
        } else if ("COOKIES_EXPORTED".equals(type)) {
            lastHeaderCookies = m.optString("header", "");
            lastJsonCookies = m.optString("json", "[]");
            String tok = m.optString("authToken", ProfileStore.extractAuthTokenFromHeader(lastHeaderCookies));
            if (!tok.isEmpty()) {
                try {
                    profile.put("auth_token", tok);
                    profile.put("cookies_header", lastHeaderCookies);
                    profile.put("cookies_json", lastJsonCookies);
                    JSONObject upd = new JSONObject().put("auth_token", tok).put("cookies_header", lastHeaderCookies).put("cookies_json", lastJsonCookies);
                    ProfileStore.updateProfileFields(getApplicationContext(), pid, upd);
                } catch (Exception ignored) {}
            }
            final int cnt = m.optInt("count", 0);
            safeUi(() -> {
                if (activeCookieEditText != null) {
                    activeCookieEditText.setText(lastHeaderCookies.isEmpty() ? lastJsonCookies : lastHeaderCookies);
                }
                Toast.makeText(this, cnt > 0 ? ("🍪 " + cnt + "টি কুকি বের হয়েছে ✅") : "⚠️ কোনো কুকি পাওয়া যায়নি!", Toast.LENGTH_SHORT).show();
            });
        } else if ("COOKIES_IMPORTED".equals(type)) {
            final int cnt = m.optInt("count", 0);
            safeUi(() -> {
                if (cnt > 0) {
                    Toast.makeText(this, "🍪 " + cnt + "টি কুকি ইমপোর্ট সফল! X খুলছে... ✅", Toast.LENGTH_SHORT).show();
                    if (activeSession != null && !activeSession.tabs.isEmpty()) {
                        activeSession.tabs.get(activeSession.activeTabIdx).loadUri("https://x.com/home");
                    }
                } else {
                    Toast.makeText(this, "⚠️ কুকি ইমপোর্ট হয়নি! ফরম্যাট চেক করো।", Toast.LENGTH_LONG).show();
                }
            });
        } else if ("DOWNLOAD_URL".equals(type)) {
            final String u = m.optString("url", "");
            if (!u.isEmpty()) safeUi(() -> triggerSafeDownload(u));
        } else if ("HOTPATCH_ERR".equals(type)) {
            ProfileStore.logBug(getApplicationContext(), "HOTPATCH_ERR", m.optString("error"));
        } else if ("BUG_SNAPSHOT".equals(type)) {
            ProfileStore.logBug(getApplicationContext(), "SNAPSHOT", profile.optString("name") + " | " + m.optString("url") + " | " + m.optString("note"));
        }
    }

    // Runs user's EXACT V2 X-Card Poster directly in page context (bypasses X.com CSP & WebExtension sandbox!)
    private void launchExactV2Bookmarklet() {
        if (activeSession == null || activeSession.tabs.isEmpty()) return;
        GeckoSession s = activeSession.tabs.get(activeSession.activeTabIdx);
        s.loadUri(ProfileStore.BUILTIN_V2_BOOKMARKLET);
        Toast.makeText(this, "🚀 V2 X-Card Poster চালু হয়েছে!", Toast.LENGTH_SHORT).show();
    }

    private void runBookmarkletDirect(String code) {
        if (activeSession == null || activeSession.tabs.isEmpty() || code == null) return;
        String trimmed = code.trim();
        if (trimmed.isEmpty()) return;
        String jsUri = trimmed.startsWith("javascript:") ? trimmed : ("javascript:" + trimmed);
        activeSession.tabs.get(activeSession.activeTabIdx).loadUri(jsUri);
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
            boolean isMp4 = url.toLowerCase().contains(".mp4") || url.toLowerCase().contains("video.twimg.com");
            String fname = URLUtil.guessFileName(url, null, isMp4 ? "video/mp4" : null);
            if (isMp4 && !fname.toLowerCase().endsWith(".mp4")) fname = "AntiBSR21_" + System.currentTimeMillis() + ".mp4";
            req.setTitle(fname);
            req.setDescription("Anti BSR 2.1 Download");
            if (isMp4) req.setMimeType("video/mp4");
            String ua = profile != null ? profile.optString("ua", ProfileStore.generateAuthenticNativeUA()) : ProfileStore.generateAuthenticNativeUA();
            req.addRequestHeader("User-Agent", ua);
            if (lastHeaderCookies != null && !lastHeaderCookies.isEmpty()) req.addRequestHeader("Cookie", lastHeaderCookies);
            req.allowScanningByMediaScanner();
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, AppPaths.getDownloadSubDir(this) + "/" + fname);
            DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            if (dm != null) { dm.enqueue(req); Toast.makeText(this, "📥 Downloading: " + fname, Toast.LENGTH_LONG).show(); }
        } catch (Exception e) { Toast.makeText(this, "Download Err: " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
    }

    private void buildBrowserUI() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#070D19"));
        root.setFitsSystemWindows(true);
        if (Build.VERSION.SDK_INT >= 20) {
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                v.setPadding(0, insets.getSystemWindowInsetTop(), 0, insets.getSystemWindowInsetBottom());
                return insets;
            });
        }

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.VERTICAL);
        top.setBackgroundColor(Color.parseColor("#0B1324"));
        top.setPadding(dp(8), dp(7), dp(8), dp(4));

        LinearLayout urlRow = new LinearLayout(this);
        urlRow.setOrientation(LinearLayout.HORIZONTAL);
        urlRow.setGravity(Gravity.CENTER_VERTICAL);

        etUrl = new EditText(this);
        etUrl.setHint("Search or enter URL...");
        etUrl.setTextColor(Color.WHITE);
        etUrl.setHintTextColor(Color.parseColor("#94A3B8"));
        etUrl.setTextSize(13); etUrl.setSingleLine(true);
        etUrl.setImeOptions(EditorInfo.IME_ACTION_GO);
        etUrl.setBackground(btn3DBox("#0A101E", "#060A14", "#23324A", 11));
        etUrl.setPadding(dp(10), dp(7), dp(10), dp(7));
        etUrl.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button bGo = new Button(this);
        bGo.setText("Go"); bGo.setTextColor(Color.BLACK); bGo.setTextSize(12); bGo.setTypeface(null, Typeface.BOLD);
        bGo.setAllCaps(false); bGo.setMinHeight(0); bGo.setMinimumHeight(0); bGo.setPadding(dp(12), dp(7), dp(12), dp(7));
        bGo.setBackground(btn3DBox("#00E5FF", "#0284C7", null, 11));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        glp.setMargins(dp(5), 0, dp(4), 0); bGo.setLayoutParams(glp);

        Button bMenu = new Button(this);
        bMenu.setText("⋮"); bMenu.setTextColor(Color.WHITE); bMenu.setTextSize(17);
        bMenu.setMinHeight(0); bMenu.setMinimumHeight(0); bMenu.setPadding(dp(9), dp(5), dp(9), dp(5));
        bMenu.setBackground(btn3DBox("#24344D", "#152033", "#334155", 11));

        urlRow.addView(etUrl); urlRow.addView(bGo); urlRow.addView(bMenu);

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(3)));

        // Global Top Bookmarks & Shortcuts Strip (Ads Manager, X Home, V2, etc.)
        HorizontalScrollView sScr = new HorizontalScrollView(this);
        sScr.setHorizontalScrollBarEnabled(false);
        sScr.setPadding(0, dp(4), 0, dp(2));
        shortcutStrip = new LinearLayout(this);
        shortcutStrip.setOrientation(LinearLayout.HORIZONTAL);
        sScr.addView(shortcutStrip);

        HorizontalScrollView tScr = new HorizontalScrollView(this);
        tScr.setHorizontalScrollBarEnabled(false);
        tScr.setPadding(0, dp(3), 0, 0);
        tabStrip = new LinearLayout(this);
        tabStrip.setOrientation(LinearLayout.HORIZONTAL);
        tScr.addView(tabStrip);

        top.addView(urlRow); top.addView(progressBar); top.addView(sScr); top.addView(tScr);

        geckoView = new GeckoView(this);
        geckoView.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // 3D Glossy Bottom Bar with Dedicated 🚀V2 & 🍪Vault
        LinearLayout bot = new LinearLayout(this);
        bot.setOrientation(LinearLayout.HORIZONTAL);
        bot.setBackgroundColor(Color.parseColor("#0B1324"));
        bot.setPadding(dp(5), dp(6), dp(5), dp(7));

        bot.addView(botBtn("◀", "#23324A", "#141E30", Color.WHITE, v -> {
            if (activeSession != null && !activeSession.tabs.isEmpty()) activeSession.tabs.get(activeSession.activeTabIdx).goBack();
        }));
        bot.addView(botBtn("↻", "#23324A", "#141E30", Color.WHITE, v -> {
            pushConfigToExt();
            if (activeSession != null && !activeSession.tabs.isEmpty()) activeSession.tabs.get(activeSession.activeTabIdx).reload();
        }));
        bot.addView(botBtn("🏠", "#1A332B", "#0E201A", Color.parseColor("#00E676"), v -> minimizeToHomeKeepingRunning()));
        bot.addView(botBtn("🚀V2", "#0284C7", "#0369A1", Color.WHITE, v -> launchExactV2Bookmarklet()));
        bot.addView(botBtn("🍪Vault", "#23324A", "#141E30", Color.parseColor("#FDE047"), v -> openIsolatedCookieVault("x")));
        bot.addView(botBtn("■Stop", "#E11D48", "#9F1239", Color.WHITE, v -> stopAndExitProfile()));

        root.addView(top); root.addView(geckoView); root.addView(bot);
        setContentView(root);

        bGo.setOnClickListener(v -> { playClick(v); navigateSmart(etUrl.getText().toString().trim()); });
        etUrl.setOnEditorActionListener((v, a, e) -> { bGo.performClick(); return true; });
        bMenu.setOnClickListener(v -> { playClick(v); showFullBrowserMenu(); });
    }

    private void renderShortcuts() {
        if (shortcutStrip == null) return;
        shortcutStrip.removeAllViews();
        JSONArray bms = ProfileStore.loadBookmarks(this);
        for (int i = 0; i < bms.length(); i++) {
            final JSONObject o = bms.optJSONObject(i);
            if (o == null) continue;
            Button b = new Button(this);
            b.setText(o.optString("title"));
            b.setTextColor(Color.WHITE); b.setTextSize(10f); b.setAllCaps(false); b.setTypeface(null, Typeface.BOLD);
            b.setMinHeight(0); b.setMinimumHeight(0); b.setPadding(dp(8), dp(4), dp(8), dp(4));
            b.setBackground(btn3DBox("#19263D", "#0E1626", "#2B3D5B", 12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, dp(5), 0); b.setLayoutParams(lp);
            b.setOnClickListener(v -> { playClick(v); navigateSmart(o.optString("url")); });
            shortcutStrip.addView(b);
        }
        Button add = new Button(this);
        add.setText("＋Save"); add.setTextColor(Color.BLACK); add.setTextSize(10f); add.setAllCaps(false); add.setTypeface(null, Typeface.BOLD);
        add.setMinHeight(0); add.setMinimumHeight(0); add.setPadding(dp(8), dp(4), dp(8), dp(4));
        add.setBackground(btn3DBox("#34FA92", "#00C853", null, 12));
        add.setOnClickListener(v -> {
            playClick(v);
            if (activeSession == null || activeSession.tabs.isEmpty()) return;
            String u = activeSession.tabUrls.get(activeSession.activeTabIdx);
            String t = activeSession.tabTitles.get(activeSession.activeTabIdx);
            try {
                JSONArray arr = ProfileStore.loadBookmarks(this);
                arr.put(new JSONObject().put("title", "⭐ " + t).put("url", u));
                ProfileStore.saveBookmarks(this, arr);
                renderShortcuts();
                Toast.makeText(this, "⭐ সব প্রোফাইলে বুকমার্ক সেভ হয়েছে ✅", Toast.LENGTH_SHORT).show();
            } catch (Exception ignored) {}
        });
        shortcutStrip.addView(add);
    }

    private void minimizeToHomeKeepingRunning() {
        try { if (geckoView != null && geckoView.getSession() != null) geckoView.releaseSession(); } catch (Exception ignored) {}
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        startActivity(i);
        finish();
    }

    private void stopAndExitProfile() {
        try { if (geckoView != null && geckoView.getSession() != null) geckoView.releaseSession(); } catch (Exception ignored) {}
        if (profile != null) SessionManager.stopProfile(this, profile.optString("id"));
        finish();
    }

    private Button botBtn(String t, String topHex, String botHex, int txtColor, android.view.View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(t); b.setTextColor(txtColor); b.setTextSize(10.5f); b.setTypeface(null, Typeface.BOLD);
        b.setAllCaps(false); b.setMinHeight(0); b.setMinimumHeight(0);
        b.setPadding(dp(2), dp(9), dp(2), dp(9));
        b.setBackground(btn3DBox(topHex, botHex, "#2D3F5E", 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(2), 0, dp(2), 0); b.setLayoutParams(lp);
        b.setOnClickListener(v -> { playClick(v); click.onClick(v); });
        return b;
    }

    private void openIsolatedCookieVault(String scope) {
        pushConfigToExt();
        if (!SessionManager.isPortReady()) {
            Toast.makeText(this, "⏳ Cookie Engine কানেক্ট হচ্ছে...", Toast.LENGTH_SHORT).show();
            SessionManager.getOrInitRuntime(this);
        } else {
            try { SessionManager.postToExt(new JSONObject().put("cmd", "EXPORT_COOKIES").put("scope", scope).put("profileId", profile.optString("id"))); } catch (Exception ignored) {}
        }

        ScrollView sv = new ScrollView(this);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(14), dp(10), dp(14), dp(10));

        String u = profile.optString("x_user", "");
        String pw = profile.optString("x_pass", "");
        String em = profile.optString("x_email", "");
        String tok = profile.optString("auth_token", ProfileStore.extractAuthTokenFromHeader(lastHeaderCookies));

        lay.addView(miniCopyStrip("👤 User", u.isEmpty() ? "(খালি)" : "@" + u, u));
        lay.addView(miniCopyStrip("🔒 Pass", pw.isEmpty() ? "(খালি)" : pw, pw));
        lay.addView(miniCopyStrip("📧 Mail", em.isEmpty() ? "(খালি)" : em, em));
        lay.addView(miniCopyStrip("🔑 Token", tok.isEmpty() ? "(খালি)" : tok, tok));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL); row.setPadding(0, dp(6), 0, dp(4));
        Button bHdr = new Button(this); bHdr.setText("📋 Header"); bHdr.setAllCaps(false);
        Button bJsn = new Button(this); bJsn.setText("🍪 JSON"); bJsn.setAllCaps(false);
        Button bCur = new Button(this); bCur.setText("🔄 Fetch"); bCur.setAllCaps(false);
        row.addView(bHdr); row.addView(bJsn); row.addView(bCur);

        final EditText et = new EditText(this);
        activeCookieEditText = et;
        et.setHint("Paste auth_token / Header / JSON / Netscape...");
        et.setText(lastHeaderCookies.isEmpty() ? lastJsonCookies : lastHeaderCookies);
        et.setMinLines(4); et.setTextSize(11f);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        bHdr.setOnClickListener(v -> { playClick(v); et.setText(lastHeaderCookies); copyClip("Header Cookies", lastHeaderCookies); });
        bJsn.setOnClickListener(v -> { playClick(v); et.setText(lastJsonCookies); copyClip("JSON Cookies", lastJsonCookies); });
        bCur.setOnClickListener(v -> {
            playClick(v);
            try { SessionManager.postToExt(new JSONObject().put("cmd", "EXPORT_COOKIES").put("scope", "x").put("profileId", profile.optString("id"))); } catch (Exception ignored) {}
        });

        lay.addView(row); lay.addView(et);
        sv.addView(lay);

        new AlertDialog.Builder(this)
            .setTitle("🍪 Cookie Vault 2.1 (" + profile.optString("name") + ")")
            .setView(sv)
            .setPositiveButton("Import & Login X", (d, w) -> {
                String raw = et.getText().toString().trim();
                activeCookieEditText = null;
                if (raw.isEmpty()) return;
                try { SessionManager.postToExt(new JSONObject().put("cmd", "IMPORT_COOKIES").put("data", raw).put("profileId", profile.optString("id"))); } catch (Exception ignored) {}
            })
            .setNegativeButton("Close", (d, w) -> activeCookieEditText = null)
            .setOnDismissListener(d -> activeCookieEditText = null)
            .show();
    }

    private LinearLayout miniCopyStrip(final String lbl, String disp, final String val) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL); r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(7), dp(4), dp(5), dp(4));
        r.setBackground(btn3DBox("#1B2840", "#111A2B", "#23324A", 8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(4)); r.setLayoutParams(lp);
        TextView tv = new TextView(this);
        tv.setText(lbl + ": " + disp); tv.setTextColor(Color.WHITE); tv.setTextSize(11); tv.setSingleLine(true);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Button b = new Button(this);
        b.setText("📋"); b.setTextSize(11); b.setMinHeight(0); b.setMinimumHeight(0); b.setPadding(dp(8), dp(3), dp(8), dp(3));
        b.setBackground(btn3DBox("#34FA92", "#00C853", null, 7));
        b.setOnClickListener(v -> { playClick(v); copyClip(lbl, val); });
        r.addView(tv); r.addView(b);
        return r;
    }

    private void showQuickUaSwitcher() {
        String[] opts = {
            "🎲 Rotate Updated Firefox UA (Instant Reload)",
            "🟢 Authentic Native (0-Masking Default)",
            "🖥️ Toggle Desktop Mode (" + (activeSession.desktopMode ? "ON" : "OFF") + ")",
            "✏️ Enter Custom User-Agent"
        };
        new AlertDialog.Builder(this).setTitle("🎭 UA Switcher").setItems(opts, (d, w) -> {
            if (activeSession == null || activeSession.tabs.isEmpty()) return;
            GeckoSession s = activeSession.tabs.get(activeSession.activeTabIdx);
            try {
                if (w == 0) {
                    String ua = ProfileStore.generateRandomFirefoxUA();
                    profile.put("fp_mode", "custom"); profile.put("ua", ua);
                    ProfileStore.updateProfileFields(getApplicationContext(), profile.optString("id"), new JSONObject().put("fp_mode", "custom").put("ua", ua));
                    s.getSettings().setUserAgentOverride(ua); s.reload();
                    Toast.makeText(this, "🎲 UA Changed ✅", Toast.LENGTH_SHORT).show();
                } else if (w == 1) {
                    profile.put("fp_mode", "native");
                    ProfileStore.updateProfileById(getApplicationContext(), profile.optString("id"), "fp_mode", "native", null);
                    s.getSettings().setUserAgentOverride(null); s.reload();
                } else if (w == 2) {
                    activeSession.desktopMode = !activeSession.desktopMode;
                    s.getSettings().setUserAgentMode(activeSession.desktopMode ? GeckoSessionSettings.USER_AGENT_MODE_DESKTOP : GeckoSessionSettings.USER_AGENT_MODE_MOBILE);
                    s.reload();
                } else if (w == 3) {
                    final EditText et = new EditText(this); et.setText(profile.optString("ua", ProfileStore.generateRandomFirefoxUA()));
                    new AlertDialog.Builder(this).setTitle("Custom UA").setView(et)
                        .setPositiveButton("Apply", (d2, w2) -> {
                            String u = et.getText().toString().trim();
                            if (!u.isEmpty()) {
                                try {
                                    profile.put("fp_mode", "custom"); profile.put("ua", u);
                                    ProfileStore.updateProfileFields(getApplicationContext(), profile.optString("id"), new JSONObject().put("fp_mode", "custom").put("ua", u));
                                    s.getSettings().setUserAgentOverride(u); s.reload();
                                } catch (Exception ignored) {}
                            }
                        }).setNegativeButton("Cancel", null).show();
                }
            } catch (Exception ignored) {}
        }).show();
    }

    private void showFullBrowserMenu() {
        String[] items = {
            "▶ Forward",
            "🚀 Launch V2 X-Card Poster",
            "🔖 Run Saved Bookmarklet (Page Context)",
            "🎭 Change / Rotate User-Agent",
            "🕒 Browsing History",
            "🔎 Find in Page",
            forceDarkLocal ? "☀️ Disable Night Mode" : "🌙 Enable Night Mode",
            "🔍 Page Zoom (85% / 100% / 120%)",
            "📤 Copy Current URL",
            "🛡️ BrowserScan Check",
            "⚙️ Firefox about:config",
            "🧹 Clear ONLY This Profile Data"
        };
        new AlertDialog.Builder(this).setTitle("Tools 2.1 • " + profile.optString("name")).setItems(items, (d, w) -> {
            if (activeSession == null || activeSession.tabs.isEmpty()) return;
            GeckoSession s = activeSession.tabs.get(activeSession.activeTabIdx);
            String curUrl = activeSession.tabUrls.get(activeSession.activeTabIdx);
            if (w == 0) s.goForward();
            else if (w == 1) launchExactV2Bookmarklet();
            else if (w == 2) openQuickBookmarkletRunner();
            else if (w == 3) showQuickUaSwitcher();
            else if (w == 4) showHistoryDialog();
            else if (w == 5) {
                final EditText et = new EditText(this); et.setHint("Text to find...");
                new AlertDialog.Builder(this).setTitle("🔎 Find in Page").setView(et)
                    .setPositiveButton("Find", (d2, w2) -> {
                        String q = et.getText().toString().trim().replace("'", "");
                        if (!q.isEmpty()) runBookmarkletDirect("javascript:window.find('" + q + "');");
                    }).setNegativeButton("Cancel", null).show();
            } else if (w == 6) { forceDarkLocal = !forceDarkLocal; pushConfigToExt(); s.reload(); }
            else if (w == 7) {
                String[] zs = {"85%", "100%", "115%", "130%"};
                final String[] zv = {"0.85", "1", "1.15", "1.3"};
                new AlertDialog.Builder(this).setTitle("🔍 Zoom").setItems(zs, (d2, w2) ->
                    runBookmarkletDirect("javascript:document.documentElement.style.zoom='" + zv[w2] + "';")
                ).show();
            } else if (w == 8) copyClip("URL", curUrl);
            else if (w == 9) s.loadUri("https://www.browserscan.net/");
            else if (w == 10) s.loadUri("about:config");
            else if (w == 11) {
                runtime.getStorageController().clearDataForSessionContext("absr_" + profile.optString("id"));
                Toast.makeText(this, "Profile cleared 🧹", Toast.LENGTH_SHORT).show();
                s.loadUri("https://x.com");
            }
        }).show();
    }

    private void showHistoryDialog() {
        final JSONArray hist = ProfileStore.loadHistory(this);
        if (hist.length() == 0) { Toast.makeText(this, "No history yet", Toast.LENGTH_SHORT).show(); return; }
        String[] labels = new String[hist.length()];
        for (int i = 0; i < hist.length(); i++) {
            JSONObject o = hist.optJSONObject(i);
            labels[i] = o.optString("time") + " • " + o.optString("title");
        }
        new AlertDialog.Builder(this).setTitle("🕒 History").setItems(labels, (d, w) -> {
            if (activeSession != null && !activeSession.tabs.isEmpty()) {
                activeSession.tabs.get(activeSession.activeTabIdx).loadUri(hist.optJSONObject(w).optString("url"));
            }
        }).setNegativeButton("Close", null).show();
    }

    private void openQuickBookmarkletRunner() {
        final JSONArray bms = ProfileStore.loadBookmarklets(getApplicationContext());
        String[] names = new String[bms.length()];
        for (int i = 0; i < bms.length(); i++) names[i] = "▶ " + bms.optJSONObject(i).optString("name");
        new AlertDialog.Builder(this).setTitle("🔖 Run Bookmarklet").setItems(names, (d, w) ->
            runBookmarkletDirect(bms.optJSONObject(w).optString("code"))
        ).setNegativeButton("Close", null).show();
    }

    private GeckoSession createTab(String title, String url, boolean loadNow) {
        GeckoSessionSettings.Builder b = new GeckoSessionSettings.Builder()
            .contextId("absr_" + profile.optString("id", "default"))
            .userAgentMode(activeSession.desktopMode ? GeckoSessionSettings.USER_AGENT_MODE_DESKTOP : GeckoSessionSettings.USER_AGENT_MODE_MOBILE);
        if ("custom".equals(profile.optString("fp_mode", "custom"))) {
            String customUa = profile.optString("ua", "").trim();
            if (!customUa.isEmpty()) b.userAgentOverride(customUa);
        }
        final GeckoSession s = new GeckoSession(b.build());
        bindDelegates(s);
        if (loadNow) s.open(runtime);
        activeSession.tabs.add(s);
        activeSession.tabTitles.add(title);
        activeSession.tabUrls.add(url != null ? url : "about:blank");
        activeSession.tabCanGoBack.add(false);
        switchTab(activeSession.tabs.size() - 1);
        if (loadNow && url != null && !url.isEmpty()) s.loadUri(url);
        return s;
    }

    private void bindDelegates(final GeckoSession s) {
        s.setProgressDelegate(new GeckoSession.ProgressDelegate() {
            @Override public void onPageStart(GeckoSession session, String u) {
                int i = activeSession.tabs.indexOf(session);
                if (i >= 0) activeSession.tabUrls.set(i, u);
                if (i == activeSession.activeTabIdx) safeUi(() -> { etUrl.setText(u); progressBar.setProgress(15); });
            }
            @Override public void onProgressChange(GeckoSession session, int progress) {
                if (activeSession.tabs.indexOf(session) == activeSession.activeTabIdx) {
                    safeUi(() -> progressBar.setProgress(progress >= 100 ? 0 : progress));
                }
            }
        });
        s.setContentDelegate(new GeckoSession.ContentDelegate() {
            @Override public void onTitleChange(GeckoSession session, String t) {
                int i = activeSession.tabs.indexOf(session);
                if (i >= 0 && t != null && !t.isEmpty()) {
                    activeSession.tabTitles.set(i, t.length() > 11 ? t.substring(0, 11) + ".." : t);
                    ProfileStore.addHistory(getApplicationContext(), t, activeSession.tabUrls.get(i));
                    safeUi(BrowserActivity.this::renderTabs);
                }
            }
            @Override public void onExternalResponse(GeckoSession session, WebResponse response) {
                if (response != null && response.uri != null) safeUi(() -> triggerSafeDownload(response.uri));
            }
        });
        // NATIVE POPUP / NEW TAB SUPPORT -> 100% FIXES X Ads "View post ↗" & ALL target="_blank" LINKS!
        s.setNavigationDelegate(new GeckoSession.NavigationDelegate() {
            @Override public void onCanGoBack(GeckoSession session, boolean canGoBack) {
                int i = activeSession.tabs.indexOf(session);
                if (i >= 0 && i < activeSession.tabCanGoBack.size()) activeSession.tabCanGoBack.set(i, canGoBack);
            }
            @Override public GeckoResult<GeckoSession> onNewSession(GeckoSession session, final String uri) {
                final GeckoResult<GeckoSession> res = new GeckoResult<>();
                safeUi(() -> {
                    GeckoSession newTab = createTab("New Tab", uri, false);
                    res.complete(newTab);
                });
                return res;
            }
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
            @Override
            public GeckoResult<PromptResponse> onChoicePrompt(GeckoSession session, final ChoicePrompt prompt) {
                final GeckoResult<PromptResponse> res = new GeckoResult<>();
                safeUi(() -> {
                    final List<ChoicePrompt.Choice> flat = new ArrayList<>();
                    if (prompt.choices != null) {
                        for (ChoicePrompt.Choice c : prompt.choices) {
                            if (c.items != null && c.items.length > 0) { for (ChoicePrompt.Choice sub : c.items) flat.add(sub); }
                            else flat.add(c);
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
                        res.complete(prompt.confirm(flat.get(which))); dialog.dismiss();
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
                    .setOnCancelListener(d -> res.complete(prompt.dismiss())).show());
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
                    .setOnCancelListener(d -> res.complete(prompt.dismiss())).show());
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
                        .setOnCancelListener(d -> res.complete(prompt.dismiss())).show();
                });
                return res;
            }
            @Override
            public GeckoResult<PromptResponse> onDateTimePrompt(GeckoSession session, final DateTimePrompt prompt) {
                final GeckoResult<PromptResponse> res = new GeckoResult<>();
                safeUi(() -> {
                    Calendar cal = Calendar.getInstance();
                    DatePickerDialog dp = new DatePickerDialog(BrowserActivity.this, (view, y, m, d) ->
                        res.complete(prompt.confirm(String.format("%04d-%02d-%02d", y, m + 1, d))),
                        cal.get(Calendar.YEAR) - 22, cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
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
            String u = pendingDownloadUrl; pendingDownloadUrl = null; triggerSafeDownload(u);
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
        if (activeSession == null || idx < 0 || idx >= activeSession.tabs.size()) return;
        activeSession.activeTabIdx = idx;
        if (geckoView.getSession() != null) geckoView.releaseSession();
        geckoView.setSession(activeSession.tabs.get(idx));
        etUrl.setText(activeSession.tabUrls.get(idx));
        renderTabs();
    }

    private void closeTab(int idx) {
        if (activeSession == null || activeSession.tabs.size() <= 1) return;
        if (idx == activeSession.activeTabIdx && geckoView.getSession() != null) geckoView.releaseSession();
        activeSession.tabs.get(idx).close();
        activeSession.tabs.remove(idx); activeSession.tabTitles.remove(idx); activeSession.tabUrls.remove(idx);
        if (idx < activeSession.tabCanGoBack.size()) activeSession.tabCanGoBack.remove(idx);
        if (activeSession.activeTabIdx >= activeSession.tabs.size()) activeSession.activeTabIdx = activeSession.tabs.size() - 1;
        switchTab(activeSession.activeTabIdx);
    }

    private void renderTabs() {
        tabStrip.removeAllViews();
        if (activeSession == null) return;
        for (int i = 0; i < activeSession.tabs.size(); i++) {
            final int ti = i;
            boolean act = (i == activeSession.activeTabIdx);
            LinearLayout pill = new LinearLayout(this);
            pill.setOrientation(LinearLayout.HORIZONTAL);
            pill.setBackground(btn3DBox(act ? "#24344D" : "#0D1524", act ? "#152033" : "#070D19", act ? "#00E5FF" : "#23324A", 9));
            pill.setPadding(dp(9), dp(4), dp(7), dp(4));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, dp(5), 0); pill.setLayoutParams(lp);

            TextView t = new TextView(this);
            t.setText(activeSession.tabTitles.get(i)); t.setTextColor(act ? Color.WHITE : Color.parseColor("#94A3B8")); t.setTextSize(10.5f);
            t.setOnClickListener(v -> { playClick(v); switchTab(ti); });

            TextView x = new TextView(this);
            x.setText("  ✕"); x.setTextColor(Color.parseColor("#EF4444")); x.setTextSize(10.5f);
            x.setOnClickListener(v -> { playClick(v); closeTab(ti); });

            pill.addView(t); pill.addView(x);
            tabStrip.addView(pill);
        }
        Button add = new Button(this);
        add.setText("+"); add.setTextColor(Color.BLACK); add.setTextSize(12); add.setTypeface(null, Typeface.BOLD);
        add.setMinHeight(0); add.setMinimumHeight(0); add.setPadding(dp(10), dp(3), dp(10), dp(3));
        add.setBackground(btn3DBox("#00E5FF", "#0284C7", null, 9));
        add.setOnClickListener(v -> { playClick(v); createTab("Google", "https://www.google.com", true); });
        tabStrip.addView(add);
    }

    private void navigateSmart(String in) {
        if (in.isEmpty() || activeSession == null || activeSession.tabs.isEmpty()) return;
        GeckoSession s = activeSession.tabs.get(activeSession.activeTabIdx);
        if (in.startsWith("http://") || in.startsWith("https://") || in.startsWith("about:") || in.startsWith("javascript:")) s.loadUri(in);
        else if (!in.contains(" ") && in.contains(".")) s.loadUri("https://" + in);
        else {
            try { s.loadUri("https://www.google.com/search?q=" + URLEncoder.encode(in, "UTF-8")); }
            catch (Exception e) { s.loadUri("https://www.google.com/search?q=" + in); }
        }
    }

    @Override
    public void onBackPressed() {
        if (activeSession != null && !activeSession.tabs.isEmpty()) {
            int idx = activeSession.activeTabIdx;
            boolean canBack = idx < activeSession.tabCanGoBack.size() && activeSession.tabCanGoBack.get(idx);
            if (canBack) { activeSession.tabs.get(idx).goBack(); return; }
        }
        long now = System.currentTimeMillis();
        if (now - lastBackPressMs < 2000) minimizeToHomeKeepingRunning();
        else { lastBackPressMs = now; Toast.makeText(this, "◀ আবার Back চাপলে Home-এ যাবে (প্রোফাইল চালু থাকবে)", Toast.LENGTH_SHORT).show(); }
    }

    @Override
    protected void onDestroy() {
        try { if (geckoView != null && geckoView.getSession() != null) geckoView.releaseSession(); } catch (Exception ignored) {}
        super.onDestroy();
    }
}
