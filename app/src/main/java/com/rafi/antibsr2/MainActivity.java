package com.rafi.antibsr2;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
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
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.SoundEffectConstants;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class MainActivity extends Activity {

    private static final String[] MOTIVATIONS = {
        "🔥 আজকের পরিশ্রমই আগামীকালের জবাব! থামিস না, লক্ষ্য ১,০০,০০০+ টাকা!",
        "🚀 যার টাকা আছে দুনিয়া তার! প্রতিটা X আইডি তোর একেকটা টাকার মেশিন!",
        "💪 অপমানের জবাব মুখে না, ব্যাংক ব্যালেন্স আর নিজের পিসি কিনে দিবি!",
        "⚡ বিছমিল্লাহ বলে শুরু কর—একটা ভাইরাল পোস্টই পুরো গেম ঘুরিয়ে দেবে!",
        "🏆 দুর্বলরা অজুহাত খোঁজে, আর তুই ২টা ফোন দিয়েই ইতিহাস গড়বি ইনশাআল্লাহ!"
    };

    private SharedPreferences sp;
    private LinearLayout rootLayout, contentContainer, bottomBar, bulkBar;
    private ScrollView mainScroll;
    private JSONArray profiles = new JSONArray();
    private JSONArray proxies = new JSONArray();
    private JSONArray bookmarklets = new JSONArray();
    private JSONArray trash = new JSONArray();
    private List<String> folders = new ArrayList<>();
    private Set<String> selectedIds = new HashSet<>();

    private String currentFolder = "All Profiles";
    private String searchQ = "";
    private boolean selectMode = false;
    private int activeTab = 0;
    private int quoteIdx = 0;
    private Handler handler = new Handler(Looper.getMainLooper());
    private static final int REQ_RESTORE_ZIP = 401;

    private float pullStartY = 0f;
    private boolean pulling = false;

    private int themeIdx = 0;
    private String customAccent = "#00E676";
    private int cardDensity = 1;
    private int cardRadius = 16;
    private float fontScale = 1.0f;

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private float spf(float base) { return base * fontScale; }

    private void playClickAnim(View v) {
        if (v == null) return;
        if (sp != null && sp.getBoolean("ui_sound", true)) {
            try { v.playSoundEffect(SoundEffectConstants.CLICK); } catch (Exception ignored) {}
        }
        v.animate().scaleX(0.95f).scaleY(0.95f).setDuration(65).withEndAction(() ->
            v.animate().scaleX(1f).scaleY(1f).setDuration(90).start()
        ).start();
    }

    private String bgMain() {
        if (themeIdx == 1) return "#000000";
        if (themeIdx == 2) return "#07101F";
        if (themeIdx == 3) return "#12091F";
        if (themeIdx == 4) return "#061714";
        if (themeIdx == 5) return "#EEF2F6";
        return "#070B14";
    }
    private String bgCard() {
        if (themeIdx == 1) return "#0E0E0E";
        if (themeIdx == 2) return "#0F1D36";
        if (themeIdx == 3) return "#1B102E";
        if (themeIdx == 4) return "#0C2621";
        if (themeIdx == 5) return "#FFFFFF";
        return "#101827";
    }
    private String bgCardTop() {
        if (themeIdx == 5) return "#F8FAFC";
        if (themeIdx == 1) return "#1A1A1A";
        return "#182640";
    }
    private String borderCard() {
        if (themeIdx == 5) return "#CBD5E1";
        if (themeIdx == 3) return "#4C1D95";
        if (themeIdx == 4) return "#115E59";
        return "#263854";
    }
    private String txtPrimary() { return themeIdx == 5 ? "#0F172A" : "#F8FAFC"; }
    private String txtSub() { return themeIdx == 5 ? "#475569" : "#94A3B8"; }
    private String accent() { return customAccent; }

    private Drawable card3DBox(String strokeHex, int rad) {
        GradientDrawable g = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{ Color.parseColor(bgCardTop()), Color.parseColor(bgCard()) }
        );
        g.setCornerRadius(dp(rad));
        if (strokeHex != null) g.setStroke(dp(1), Color.parseColor(strokeHex));
        if (Build.VERSION.SDK_INT >= 21) {
            return new RippleDrawable(ColorStateList.valueOf(Color.parseColor("#38FFFFFF")), g, null);
        }
        return g;
    }

    private Drawable btn3DBox(String topHex, String botHex, String strokeHex, int rad) {
        GradientDrawable g = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{ Color.parseColor(topHex), Color.parseColor(botHex) }
        );
        g.setCornerRadius(dp(rad));
        if (strokeHex != null) g.setStroke(dp(1), Color.parseColor(strokeHex));
        if (Build.VERSION.SDK_INT >= 21) {
            return new RippleDrawable(ColorStateList.valueOf(Color.parseColor("#55FFFFFF")), g, null);
        }
        return g;
    }

    private void copyClip(String label, String val) {
        if (val == null || val.trim().isEmpty()) {
            Toast.makeText(this, label + " খালি আছে!", Toast.LENGTH_SHORT).show();
            return;
        }
        ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText(label, val));
        Toast.makeText(this, "📋 " + label + " কপি হয়েছে ✅", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        installGlobalCrashGuard();
        setTaskDescription(new ActivityManager.TaskDescription("Anti BSR v2.0 Pro"));
        sp = getSharedPreferences("ABSR_V2", MODE_PRIVATE);
        quoteIdx = new Random().nextInt(MOTIVATIONS.length);
        loadUiPrefs();
        loadFolders();
        buildRootShell();
        askEssentialPerms();
        AppPaths.getHotPatchFile(this);
    }

    private void installGlobalCrashGuard() {
        final Thread.UncaughtExceptionHandler def = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            ProfileStore.logBug(getApplicationContext(), "CRASH_GUARD", e.toString());
            if (def != null) def.uncaughtException(t, e);
        });
    }

    private void loadUiPrefs() {
        themeIdx = sp.getInt("ui_theme", 0);
        customAccent = sp.getString("ui_accent", "#00E676");
        cardDensity = sp.getInt("ui_density", 1);
        cardRadius = sp.getInt("ui_radius", 16);
        fontScale = sp.getFloat("ui_font", 1.0f);
    }

    @Override
    protected void onResume() {
        super.onResume();
        profiles = ProfileStore.loadProfiles(this);
        proxies = ProfileStore.loadProxies(this);
        bookmarklets = ProfileStore.loadBookmarklets(this);
        trash = ProfileStore.loadTrash(this);
        if (profiles.length() == 0) bulkCreate(3, "Twitter All Account", "", true);
        renderActiveTab();
    }

    private void askEssentialPerms() {
        if (Build.VERSION.SDK_INT >= 23) {
            List<String> req = new ArrayList<>();
            req.add("android.permission.CAMERA");
            req.add("android.permission.RECORD_AUDIO");
            if (Build.VERSION.SDK_INT >= 33) {
                req.add("android.permission.READ_MEDIA_IMAGES");
                req.add("android.permission.READ_MEDIA_VIDEO");
            } else {
                req.add("android.permission.WRITE_EXTERNAL_STORAGE");
                req.add("android.permission.READ_EXTERNAL_STORAGE");
            }
            List<String> need = new ArrayList<>();
            for (String p : req) {
                if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) need.add(p);
            }
            if (!need.isEmpty()) requestPermissions(need.toArray(new String[0]), 101);
        }
    }

    private void requestAllFilesPermission() {
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                Intent i = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                i.setData(Uri.parse("package:" + getPackageName()));
                startActivity(i);
            } catch (Exception e) {
                startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
            }
        } else {
            Toast.makeText(this, "Storage permission already active ✅", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadFolders() {
        folders.clear();
        try {
            JSONArray a = new JSONArray(sp.getString("folders", "[\"All Profiles\",\"Twitter All Account\",\"Facebook Profiles\",\"VIP Warmup\"]"));
            for (int i = 0; i < a.length(); i++) folders.add(a.getString(i));
        } catch (Exception e) {
            folders.add("All Profiles");
            folders.add("Twitter All Account");
        }
    }

    private void saveFolders() {
        JSONArray a = new JSONArray();
        for (String f : folders) a.put(f);
        sp.edit().putString("folders", a.toString()).apply();
    }

    private void buildRootShell() {
        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setBackgroundColor(Color.parseColor(bgMain()));
        rootLayout.setFitsSystemWindows(true);
        if (Build.VERSION.SDK_INT >= 20) {
            rootLayout.setOnApplyWindowInsetsListener((v, insets) -> {
                v.setPadding(0, insets.getSystemWindowInsetTop(), 0, insets.getSystemWindowInsetBottom());
                return insets;
            });
        }

        // Clean Non-Squished Top Bar!
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setBackgroundColor(Color.parseColor(bgCard()));
        topBar.setPadding(dp(12), dp(10), dp(12), dp(10));
        if (Build.VERSION.SDK_INT >= 21) topBar.setElevation(dp(6));

        TextView badge = new TextView(this);
        badge.setText("🦊");
        badge.setTextSize(19);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(btn3DBox("#1B2840", "#0C1322", accent(), 13));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(38), dp(38));
        blp.setMargins(0, 0, dp(9), 0);
        badge.setLayoutParams(blp);

        TextView title = new TextView(this);
        title.setText("ANTI BSR v2.0");
        title.setSingleLine(true);
        title.setTextColor(Color.parseColor(accent()));
        title.setTextSize(spf(14f));
        title.setTypeface(null, Typeface.BOLD);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button bRun = new Button(this);
        bRun.setTag("RUN_PILL");
        int runCnt = SessionManager.getRunningCount();
        bRun.setText("🟢 " + runCnt);
        bRun.setTextColor(runCnt > 0 ? Color.BLACK : Color.parseColor(txtSub()));
        bRun.setTextSize(11f); bRun.setAllCaps(false); bRun.setTypeface(null, Typeface.BOLD);
        bRun.setMinHeight(0); bRun.setMinimumHeight(0);
        bRun.setPadding(dp(10), dp(7), dp(10), dp(7));
        bRun.setBackground(runCnt > 0 ? btn3DBox("#34FA92", "#00C853", null, 14) : btn3DBox("#1B2840", "#0F172A", borderCard(), 14));
        bRun.setOnClickListener(v -> { playClickAnim(v); showRunningManagerDialog(); });

        Button bSel = new Button(this);
        bSel.setText(selectMode ? "✕" : "☑️");
        bSel.setTextColor(Color.WHITE);
        bSel.setTextSize(12f); bSel.setAllCaps(false); bSel.setTypeface(null, Typeface.BOLD);
        bSel.setMinHeight(0); bSel.setMinimumHeight(0);
        bSel.setPadding(dp(10), dp(7), dp(10), dp(7));
        bSel.setBackground(selectMode ? btn3DBox("#F43F5E", "#BE123C", null, 14) : btn3DBox("#1B2840", "#0F172A", accent(), 14));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.setMargins(dp(6), 0, 0, 0); bSel.setLayoutParams(slp);
        bSel.setOnClickListener(v -> {
            playClickAnim(v);
            selectMode = !selectMode;
            if (!selectMode) selectedIds.clear();
            buildRootShell(); renderActiveTab();
        });

        Button bUi = new Button(this);
        bUi.setText("🎨");
        bUi.setTextSize(14);
        bUi.setMinHeight(0); bUi.setMinimumHeight(0);
        bUi.setPadding(dp(9), dp(6), dp(9), dp(6));
        bUi.setBackground(btn3DBox("#1B2840", "#0F172A", borderCard(), 14));
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ulp.setMargins(dp(6), 0, 0, 0); bUi.setLayoutParams(ulp);
        bUi.setOnClickListener(v -> { playClickAnim(v); showUiCustomizerDialog(); });

        topBar.addView(badge); topBar.addView(title); topBar.addView(bRun); topBar.addView(bSel); topBar.addView(bUi);

        bulkBar = new LinearLayout(this);
        bulkBar.setOrientation(LinearLayout.HORIZONTAL);
        bulkBar.setGravity(Gravity.CENTER_VERTICAL);
        bulkBar.setBackgroundColor(Color.parseColor("#1E293B"));
        bulkBar.setPadding(dp(10), dp(8), dp(10), dp(8));
        bulkBar.setVisibility(selectMode ? View.VISIBLE : View.GONE);

        Button bAll = miniBtn("All", "#0284C7", "#0369A1", v -> {
            for (int i = 0; i < profiles.length(); i++) {
                JSONObject o = profiles.optJSONObject(i);
                if (o != null && ("All Profiles".equals(currentFolder) || currentFolder.equals(o.optString("folder")))) {
                    selectedIds.add(o.optString("id"));
                }
            }
            renderActiveTab();
        });
        Button bNone = miniBtn("None", "#475569", "#334155", v -> { selectedIds.clear(); renderActiveTab(); });
        Button bEditBulk = miniBtn("⚡ Bulk Edit (" + selectedIds.size() + ")", "#34FA92", "#00C853", v -> showBulkEditSelectedDialog());
        bEditBulk.setTextColor(Color.BLACK);
        bEditBulk.setTag("BULK_BTN");
        bulkBar.addView(bAll); bulkBar.addView(bNone); bulkBar.addView(bEditBulk);

        mainScroll = new ScrollView(this);
        mainScroll.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        mainScroll.setOnTouchListener((v, ev) -> {
            if (ev.getAction() == MotionEvent.ACTION_DOWN) {
                if (mainScroll.getScrollY() == 0) { pullStartY = ev.getY(); pulling = true; }
                else pulling = false;
            } else if (ev.getAction() == MotionEvent.ACTION_UP && pulling) {
                pulling = false;
                if (ev.getY() - pullStartY > dp(85) && mainScroll.getScrollY() == 0) {
                    profiles = ProfileStore.loadProfiles(this);
                    renderActiveTab();
                    Toast.makeText(this, "↻ রিফ্রেশ হয়েছে ✅", Toast.LENGTH_SHORT).show();
                }
            }
            return false;
        });

        contentContainer = new LinearLayout(this);
        contentContainer.setOrientation(LinearLayout.VERTICAL);
        contentContainer.setPadding(dp(12), dp(10), dp(12), dp(22));
        mainScroll.addView(contentContainer);

        // 3D Glossy Bottom Navigation Bar
        bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setGravity(Gravity.CENTER_VERTICAL);
        bottomBar.setBackgroundColor(Color.parseColor(bgCard()));
        bottomBar.setPadding(dp(8), dp(8), dp(8), dp(10));
        if (Build.VERSION.SDK_INT >= 21) bottomBar.setElevation(dp(8));

        bottomBar.addView(navItem("📚\nProfiles", 0));
        bottomBar.addView(navItem("🌐\nProxies", 1));

        Button fabPlus = new Button(this);
        fabPlus.setText("+");
        fabPlus.setTextColor(Color.BLACK);
        fabPlus.setTextSize(24); fabPlus.setTypeface(null, Typeface.BOLD);
        fabPlus.setMinHeight(0); fabPlus.setMinimumHeight(0);
        fabPlus.setBackground(btn3DBox("#34FA92", "#00C853", "#86EFAC", 26));
        if (Build.VERSION.SDK_INT >= 21) fabPlus.setElevation(dp(8));
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(dp(52), dp(52));
        flp.setMargins(dp(6), 0, dp(6), 0);
        fabPlus.setLayoutParams(flp);
        fabPlus.setOnClickListener(v -> { playClickAnim(v); showCreateMenuDialog(); });
        bottomBar.addView(fabPlus);

        bottomBar.addView(navItem("⚙️\nSettings", 2));
        bottomBar.addView(navItem("🛠️\nTools", 3));

        rootLayout.addView(topBar);
        rootLayout.addView(bulkBar);
        rootLayout.addView(mainScroll);
        rootLayout.addView(bottomBar);
        setContentView(rootLayout);
    }

    private Button miniBtn(String txt, String topHex, String botHex, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(txt); b.setTextColor(Color.WHITE); b.setTextSize(11f); b.setAllCaps(false); b.setTypeface(null, Typeface.BOLD);
        b.setMinHeight(0); b.setMinimumHeight(0); b.setPadding(dp(11), dp(7), dp(11), dp(7));
        b.setBackground(btn3DBox(topHex, botHex, null, 10));
        if (Build.VERSION.SDK_INT >= 21) b.setElevation(dp(4));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, dp(6), 0); b.setLayoutParams(lp);
        b.setOnClickListener(v -> { playClickAnim(v); click.onClick(v); });
        return b;
    }

    private LinearLayout navItem(String label, final int tabIdx) {
        boolean act = (activeTab == tabIdx);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackground(act ? btn3DBox("#1E2E4A", "#0F1829", accent(), 13) : btn3DBox(bgCardTop(), bgCard(), borderCard(), 13));
        if (Build.VERSION.SDK_INT >= 21) box.setElevation(dp(act ? 5 : 2));
        box.setPadding(dp(4), dp(7), dp(4), dp(7));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(3), 0, dp(3), 0);
        box.setLayoutParams(lp);
        TextView tv = new TextView(this);
        tv.setText(label); tv.setGravity(Gravity.CENTER); tv.setTextSize(10.8f);
        tv.setTypeface(null, act ? Typeface.BOLD : Typeface.NORMAL);
        tv.setTextColor(Color.parseColor(act ? accent() : txtPrimary()));
        box.addView(tv);
        box.setOnClickListener(v -> { playClickAnim(v); activeTab = tabIdx; buildRootShell(); renderActiveTab(); });
        return box;
    }

    private void renderActiveTab() {
        if (isFinishing() || isDestroyed()) return;
        Button bb = bulkBar.findViewWithTag("BULK_BTN");
        if (bb != null) bb.setText("⚡ Bulk Edit (" + selectedIds.size() + ")");
        Button rp = rootLayout.findViewWithTag("RUN_PILL");
        if (rp != null) {
            int runCnt = SessionManager.getRunningCount();
            rp.setText("🟢 " + runCnt);
            rp.setTextColor(runCnt > 0 ? Color.BLACK : Color.parseColor(txtSub()));
            rp.setBackground(runCnt > 0 ? btn3DBox("#34FA92", "#00C853", null, 14) : btn3DBox("#1B2840", "#0F172A", borderCard(), 14));
        }
        contentContainer.removeAllViews();
        if (activeTab == 0) renderProfilesTab();
        else if (activeTab == 1) renderProxiesTab();
        else if (activeTab == 2) renderSettingsTab();
        else renderToolsTab();
    }

    private void renderProfilesTab() {
        // 🔥 POWER MOTIVATION PANEL (Big, Bold, Animated, Tappable!)
        if (sp.getBoolean("show_motivation", true)) {
            LinearLayout mot = new LinearLayout(this);
            mot.setOrientation(LinearLayout.VERTICAL);
            mot.setBackground(btn3DBox("#1A103D", "#0B162C", "#F59E0B", 16));
            if (Build.VERSION.SDK_INT >= 21) mot.setElevation(dp(6));
            mot.setPadding(dp(13), dp(11), dp(13), dp(11));
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            mlp.setMargins(0, 0, 0, dp(10)); mot.setLayoutParams(mlp);

            TextView mHdr = new TextView(this);
            mHdr.setText("🏆 MISSION 100,000+ BDT • POWER MODE 🔥");
            mHdr.setTextColor(Color.parseColor("#FDE047"));
            mHdr.setTextSize(spf(11.5f));
            mHdr.setTypeface(null, Typeface.BOLD);

            TextView mQuote = new TextView(this);
            mQuote.setText(MOTIVATIONS[quoteIdx % MOTIVATIONS.length]);
            mQuote.setTextColor(Color.WHITE);
            mQuote.setTextSize(spf(13f));
            mQuote.setTypeface(null, Typeface.BOLD);
            mQuote.setPadding(0, dp(3), 0, 0);

            mot.addView(mHdr); mot.addView(mQuote);
            mot.setOnClickListener(v -> {
                playClickAnim(v);
                quoteIdx = (quoteIdx + 1) % MOTIVATIONS.length;
                mQuote.setText(MOTIVATIONS[quoteIdx]);
            });
            contentContainer.addView(mot);
        }

        if (!AppPaths.hasAllFilesAccess()) {
            LinearLayout permBox = new LinearLayout(this);
            permBox.setOrientation(LinearLayout.HORIZONTAL);
            permBox.setGravity(Gravity.CENTER_VERTICAL);
            permBox.setBackground(btn3DBox("#3B1623", "#240C15", "#F43F5E", 12));
            permBox.setPadding(dp(12), dp(9), dp(12), dp(9));
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            plp.setMargins(0, 0, 0, dp(9)); permBox.setLayoutParams(plp);
            TextView tv = new TextView(this);
            tv.setText("📂 তোমার ফোল্ডারে hotpatch.js সেভ করতে ট্যাপ করে All Files Access দাও!");
            tv.setTextColor(Color.parseColor("#FDA4AF")); tv.setTextSize(11.5f); tv.setTypeface(null, Typeface.BOLD);
            permBox.addView(tv);
            permBox.setOnClickListener(v -> { playClickAnim(v); requestAllFilesPermission(); });
            contentContainer.addView(permBox);
        }

        int unsynced = ProfileStore.getUnsyncedExits(this);
        int limit = ProfileStore.getBackupGuardLimit(this);
        LinearLayout prot = new LinearLayout(this);
        prot.setOrientation(LinearLayout.HORIZONTAL);
        prot.setGravity(Gravity.CENTER_VERTICAL);
        prot.setBackground(card3DBox(unsynced >= limit ? "#F43F5E" : accent(), cardRadius));
        if (Build.VERSION.SDK_INT >= 21) prot.setElevation(dp(4));
        prot.setPadding(dp(12), dp(9), dp(12), dp(9));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        plp.setMargins(0, 0, 0, dp(9)); prot.setLayoutParams(plp);

        TextView pTxt = new TextView(this);
        pTxt.setText("🛡️ Gecko 134 • Arkose-Safe • Running: " + SessionManager.getRunningCount() +
            "\n💾 Unsynced Exits: " + unsynced + "/" + limit + (unsynced >= limit ? " (ব্যাকআপ ওয়ার্নিং!)" : " • ↓ Pull to Refresh"));
        pTxt.setTextColor(Color.parseColor(unsynced >= limit ? "#FB7185" : txtPrimary()));
        pTxt.setTextSize(spf(11.2f));
        pTxt.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        prot.addView(pTxt);
        prot.setOnClickListener(v -> { playClickAnim(v); showBackupChoiceDialog(null); });
        contentContainer.addView(prot);

        int liveCnt = 0, deadCnt = 0, ckCnt = 0;
        for (int i = 0; i < profiles.length(); i++) {
            JSONObject o = profiles.optJSONObject(i);
            if (o != null) {
                String st = o.optString("x_status");
                if ("LIVE".equals(st)) liveCnt++;
                else if ("SUSPENDED".equals(st)) deadCnt++;
                if (o.optString("cookies_header").contains("auth_token") || !o.optString("auth_token").isEmpty()) ckCnt++;
            }
        }
        LinearLayout statsRow = new LinearLayout(this);
        statsRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.setMargins(0, 0, 0, dp(9)); statsRow.setLayoutParams(slp);
        statsRow.addView(statCard(String.valueOf(profiles.length()), "Total", accent()));
        statsRow.addView(statCard(String.valueOf(liveCnt), "X Live", "#10B981"));
        statsRow.addView(statCard(String.valueOf(deadCnt), "Dead", "#F43F5E"));
        statsRow.addView(statCard(String.valueOf(ckCnt), "Tokens", "#F59E0B"));
        contentContainer.addView(statsRow);

        LinearLayout sRow = new LinearLayout(this);
        sRow.setOrientation(LinearLayout.HORIZONTAL);
        sRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams srlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        srlp.setMargins(0, 0, 0, dp(9)); sRow.setLayoutParams(srlp);

        EditText etS = new EditText(this);
        etS.setHint("Search name, @user, tag, proxy, note...");
        etS.setText(searchQ);
        etS.setTextColor(Color.parseColor(txtPrimary()));
        etS.setHintTextColor(Color.parseColor(txtSub()));
        etS.setTextSize(spf(12.5f)); etS.setSingleLine(true);
        etS.setBackground(btn3DBox(bgCardTop(), bgCard(), borderCard(), 12));
        etS.setPadding(dp(12), dp(10), dp(12), dp(10));
        etS.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        etS.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { searchQ = s.toString().trim().toLowerCase(); renderProfileCardsOnly(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        Button bBolt = new Button(this);
        bBolt.setText("⚡");
        bBolt.setTextColor(Color.BLACK);
        bBolt.setTextSize(17);
        bBolt.setMinHeight(0); bBolt.setMinimumHeight(0);
        bBolt.setBackground(btn3DBox("#FDE047", "#D97706", null, 12));
        if (Build.VERSION.SDK_INT >= 21) bBolt.setElevation(dp(4));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(44), dp(42));
        blp.setMargins(dp(7), 0, 0, 0); bBolt.setLayoutParams(blp);
        bBolt.setOnClickListener(v -> { playClickAnim(v); showQuickPowerMenu(); });

        sRow.addView(etS); sRow.addView(bBolt);
        contentContainer.addView(sRow);

        HorizontalScrollView fScr = new HorizontalScrollView(this);
        fScr.setHorizontalScrollBarEnabled(false);
        LinearLayout fStrip = new LinearLayout(this);
        fStrip.setOrientation(LinearLayout.HORIZONTAL);
        fStrip.setPadding(0, 0, 0, dp(10));
        for (final String f : folders) {
            boolean act = f.equals(currentFolder);
            Button pb = new Button(this);
            pb.setText(f);
            pb.setTextColor(act ? Color.BLACK : Color.parseColor(txtPrimary()));
            pb.setTextSize(11.5f); pb.setAllCaps(false); pb.setTypeface(null, Typeface.BOLD);
            pb.setMinHeight(0); pb.setMinimumHeight(0);
            pb.setPadding(dp(14), dp(7), dp(14), dp(7));
            pb.setBackground(act ? btn3DBox("#34FA92", "#00C853", null, 20) : btn3DBox(bgCardTop(), bgCard(), borderCard(), 20));
            if (Build.VERSION.SDK_INT >= 21) pb.setElevation(dp(act ? 4 : 2));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, dp(7), 0); pb.setLayoutParams(lp);
            pb.setOnClickListener(v -> { playClickAnim(v); currentFolder = f; renderActiveTab(); });
            fStrip.addView(pb);
        }
        Button addF = new Button(this);
        addF.setText("+ Folder"); addF.setTextColor(Color.parseColor(accent())); addF.setTextSize(11.5f); addF.setAllCaps(false);
        addF.setMinHeight(0); addF.setMinimumHeight(0); addF.setPadding(dp(12), dp(7), dp(12), dp(7));
        addF.setBackground(btn3DBox(bgCardTop(), bgCard(), accent(), 20));
        addF.setOnClickListener(v -> { playClickAnim(v); showAddFolderDialog(); });
        fStrip.addView(addF);
        fScr.addView(fStrip);
        contentContainer.addView(fScr);

        LinearLayout cardsHost = new LinearLayout(this);
        cardsHost.setTag("CARDS_HOST");
        cardsHost.setOrientation(LinearLayout.VERTICAL);
        contentContainer.addView(cardsHost);
        renderProfileCardsOnly();
    }

    private void renderProfileCardsOnly() {
        LinearLayout host = contentContainer.findViewWithTag("CARDS_HOST");
        if (host == null) return;
        host.removeAllViews();

        int padV = cardDensity == 0 ? 8 : (cardDensity == 2 ? 14 : 11);

        for (int i = 0; i < profiles.length(); i++) {
            final int idx = i;
            final JSONObject p = profiles.optJSONObject(i);
            if (p == null) continue;
            final String pid = p.optString("id");
            String f = p.optString("folder", "Twitter All Account");
            if (!"All Profiles".equals(currentFolder) && !currentFolder.equals(f)) continue;

            final String name = p.optString("name", "Profile " + (i + 1));
            final String u = p.optString("x_user", "");
            final String tag = p.optString("tag", "");
            final String note = p.optString("note", "");
            final String px = p.optString("proxy", "");
            final String tok = p.optString("auth_token", ProfileStore.extractAuthTokenFromHeader(p.optString("cookies_header")));
            if (!searchQ.isEmpty() && !name.toLowerCase().contains(searchQ) && !u.toLowerCase().contains(searchQ)
                && !note.toLowerCase().contains(searchQ) && !tag.toLowerCase().contains(searchQ) && !px.toLowerCase().contains(searchQ)) continue;

            boolean running = SessionManager.isRunning(pid);
            SessionManager.ActiveProfileSession runSes = SessionManager.getRunning(pid);
            String st = p.optString("x_status", "NEW");
            String statusColor = "LIVE".equals(st) ? "#10B981" : ("SUSPENDED".equals(st) ? "#EF4444" : "#38BDF8");
            boolean isSel = selectedIds.contains(pid);

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(card3DBox(isSel ? accent() : (running ? "#00E676" : borderCard()), cardRadius));
            if (Build.VERSION.SDK_INT >= 21) card.setElevation(dp(running ? 8 : 4));
            card.setPadding(dp(11), dp(padV), dp(10), dp(padV));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.setMargins(0, 0, 0, dp(10));
            card.setLayoutParams(clp);

            LinearLayout topRow = new LinearLayout(this);
            topRow.setOrientation(LinearLayout.HORIZONTAL);
            topRow.setGravity(Gravity.CENTER_VERTICAL);

            if (selectMode) {
                CheckBox cb = new CheckBox(this);
                cb.setChecked(isSel);
                cb.setOnCheckedChangeListener((b, ch) -> {
                    if (ch) selectedIds.add(pid); else selectedIds.remove(pid);
                    Button bb = bulkBar.findViewWithTag("BULK_BTN");
                    if (bb != null) bb.setText("⚡ Bulk Edit (" + selectedIds.size() + ")");
                    card.setBackground(card3DBox(ch ? accent() : borderCard(), cardRadius));
                });
                topRow.addView(cb);
            } else {
                TextView icon = new TextView(this);
                icon.setText(running ? "🟢" : (p.optBoolean("pinned", false) ? "📌" : "🦊"));
                icon.setTextSize(19);
                icon.setGravity(Gravity.CENTER);
                icon.setBackground(btn3DBox("#1B2840", "#0C1322", statusColor, 13));
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(42), dp(42));
                ilp.setMargins(0, 0, dp(10), 0);
                icon.setLayoutParams(ilp);
                topRow.addView(icon);
            }

            LinearLayout mid = new LinearLayout(this);
            mid.setOrientation(LinearLayout.VERTICAL);
            mid.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvTitle = new TextView(this);
            tvTitle.setText(name + (tag.isEmpty() ? "" : " [" + tag + "]"));
            tvTitle.setTextColor(Color.parseColor(txtPrimary()));
            tvTitle.setTextSize(spf(13.5f));
            tvTitle.setTypeface(null, Typeface.BOLD);
            tvTitle.setSingleLine(true);
            mid.addView(tvTitle);

            TextView tvMeta = new TextView(this);
            if (running && runSes != null) {
                tvMeta.setText("● RUNNING • On: " + runSes.startedAt + " • " + runSes.launchedVia);
                tvMeta.setTextColor(Color.parseColor("#00E676"));
            } else {
                String stIcon = "LIVE".equals(st) ? "🟢 LIVE" : ("SUSPENDED".equals(st) ? "🔴 DEAD" : "🔵 " + st);
                tvMeta.setText(stIcon + " • 🌐 " + (px.isEmpty() ? "Direct" : px));
                tvMeta.setTextColor(Color.parseColor(txtSub()));
            }
            tvMeta.setTextSize(spf(10.8f));
            tvMeta.setSingleLine(true);
            mid.addView(tvMeta);

            topRow.addView(mid);

            if (running) {
                Button bOpen = new Button(this);
                bOpen.setText("OPEN");
                bOpen.setTextColor(Color.parseColor("#0B0F17"));
                bOpen.setTextSize(11); bOpen.setTypeface(null, Typeface.BOLD); bOpen.setAllCaps(false);
                bOpen.setMinHeight(0); bOpen.setMinimumHeight(0);
                bOpen.setPadding(dp(12), dp(9), dp(12), dp(9));
                bOpen.setBackground(btn3DBox("#FFFFFF", "#DCE6F2", "#00E676", 12));
                if (Build.VERSION.SDK_INT >= 21) bOpen.setElevation(dp(5));
                LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(38));
                olp.setMargins(dp(5), 0, dp(5), 0);
                bOpen.setLayoutParams(olp);
                bOpen.setOnClickListener(v -> { playClickAnim(v); launchProfileDirect(idx); });

                Button bStop = new Button(this);
                bStop.setText("■");
                bStop.setTextColor(Color.WHITE);
                bStop.setTextSize(15); bStop.setTypeface(null, Typeface.BOLD);
                bStop.setMinHeight(0); bStop.setMinimumHeight(0);
                bStop.setBackground(btn3DBox("#F43F5E", "#BE123C", null, 10));
                if (Build.VERSION.SDK_INT >= 21) bStop.setElevation(dp(5));
                LinearLayout.LayoutParams stlp = new LinearLayout.LayoutParams(dp(38), dp(38));
                stlp.setMargins(0, 0, dp(4), 0);
                bStop.setLayoutParams(stlp);
                bStop.setOnClickListener(v -> {
                    playClickAnim(v);
                    SessionManager.stopProfile(this, pid);
                    renderActiveTab();
                    Toast.makeText(this, "■ " + name + " বন্ধ করা হয়েছে", Toast.LENGTH_SHORT).show();
                });
                topRow.addView(bOpen); topRow.addView(bStop);
            } else {
                Button bPlay = new Button(this);
                bPlay.setText("▶");
                bPlay.setTextColor(Color.BLACK);
                bPlay.setTextSize(14);
                bPlay.setMinHeight(0); bPlay.setMinimumHeight(0);
                bPlay.setBackground(btn3DBox("#34FA92", "#00C853", "#86EFAC", 20));
                if (Build.VERSION.SDK_INT >= 21) bPlay.setElevation(dp(5));
                LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(dp(40), dp(40));
                plp.setMargins(dp(6), 0, dp(4), 0);
                bPlay.setLayoutParams(plp);
                bPlay.setOnClickListener(v -> { playClickAnim(v); launchProfileWithBackupGuard(idx); });
                topRow.addView(bPlay);
            }

            Button bMenu = new Button(this);
            bMenu.setText("⋮");
            bMenu.setTextColor(Color.parseColor(txtPrimary()));
            bMenu.setTextSize(17);
            bMenu.setMinHeight(0); bMenu.setMinimumHeight(0);
            bMenu.setBackground(btn3DBox("#1B2840", "#0F172A", borderCard(), 10));
            bMenu.setLayoutParams(new LinearLayout.LayoutParams(dp(32), dp(38)));
            bMenu.setOnClickListener(v -> { playClickAnim(v); showProfileMenu(idx); });
            topRow.addView(bMenu);

            card.addView(topRow);

            LinearLayout chips = new LinearLayout(this);
            chips.setOrientation(LinearLayout.HORIZONTAL);
            chips.setPadding(0, dp(7), 0, 0);

            String uLabel = u.isEmpty() ? "@No-User" : ("@" + u + " 📋");
            chips.addView(quickChip(uLabel, u.isEmpty() ? txtSub() : "#38BDF8", v -> copyClip("Username", u)));

            String tokShort = tok.isEmpty() ? "🔑 No Auth" : ("🔑 " + (tok.length() > 8 ? tok.substring(0, 8) + ".. 📋" : tok + " 📋"));
            chips.addView(quickChip(tokShort, tok.isEmpty() ? txtSub() : "#F59E0B", v -> copyClip("auth_token", tok)));

            chips.addView(quickChip("📋 Info & Vault", accent(), v -> showProfileVaultDialog(idx)));
            card.addView(chips);

            if (cardDensity == 2 && !note.isEmpty()) {
                TextView tvNote = new TextView(this);
                tvNote.setText("📝 " + note);
                tvNote.setTextColor(Color.parseColor(txtSub()));
                tvNote.setTextSize(10.5f);
                tvNote.setPadding(0, dp(4), 0, 0);
                card.addView(tvNote);
            }

            card.setOnLongClickListener(v -> {
                selectMode = true; selectedIds.add(pid);
                buildRootShell(); renderActiveTab();
                return true;
            });

            host.addView(card);
        }
    }

    private TextView quickChip(String label, String txtColor, View.OnClickListener click) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(Color.parseColor(txtColor));
        tv.setTextSize(10.2f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setSingleLine(true);
        tv.setBackground(btn3DBox("#19263D", "#0E1626", borderCard(), 8));
        tv.setPadding(dp(8), dp(5), dp(8), dp(5));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, dp(6), 0);
        tv.setLayoutParams(lp);
        tv.setOnClickListener(v -> { playClickAnim(v); click.onClick(v); });
        return tv;
    }

    private void showRunningManagerDialog() {
        int cnt = SessionManager.getRunningCount();
        if (cnt == 0) { Toast.makeText(this, "কোনো প্রোফাইল বর্তমানে চালু নেই!", Toast.LENGTH_SHORT).show(); return; }
        new AlertDialog.Builder(this)
            .setTitle("🟢 Running Profiles (" + cnt + " Active)")
            .setMessage("সব চালু প্রোফাইল ব্যাকগ্রাউন্ডে সেফ আছে। সবগুলো একসাথে বন্ধ করতে চাও?")
            .setPositiveButton("■ Stop ALL Profiles", (d, w) -> {
                SessionManager.stopAll(this); renderActiveTab();
                Toast.makeText(this, "সব প্রোফাইল বন্ধ করা হয়েছে ✅", Toast.LENGTH_SHORT).show();
            }).setNegativeButton("থাকুক", null).show();
    }

    private void launchProfileWithBackupGuard(final int idx) {
        int unsynced = ProfileStore.getUnsyncedExits(this);
        int limit = ProfileStore.getBackupGuardLimit(this);
        if (unsynced >= limit) showBackupChoiceDialog(() -> launchProfileDirect(idx));
        else launchProfileDirect(idx);
    }

    private void showBackupChoiceDialog(final Runnable continueAction) {
        int unsynced = ProfileStore.getUnsyncedExits(this);
        String msg = "তুমি ইতিমধ্যে " + unsynced + "টি অ্যাকাউন্ট বন্ধ করে বের হয়েছো!\nনতুন অ্যাকাউন্টে ঢোকার আগে কি ডাটাবেজে ব্যাকআপ সেভ করতে চাও?";
        AlertDialog.Builder b = new AlertDialog.Builder(this)
            .setTitle("💾 ডাটাবেজ ব্যাকআপ ওয়ার্নিং")
            .setMessage(msg)
            .setPositiveButton("☁️ Firebase ব্যাকআপ", (d, w) -> {
                new Thread(() -> {
                    try {
                        final String r = ProfileStore.syncToFirebase(this, true);
                        handler.post(() -> { Toast.makeText(this, r, Toast.LENGTH_LONG).show(); renderActiveTab(); if (continueAction != null) continueAction.run(); });
                    } catch (Exception e) { handler.post(() -> Toast.makeText(this, "Err: " + e.getMessage(), Toast.LENGTH_LONG).show()); }
                }).start();
            })
            .setNeutralButton("🗜️ ZIP ব্যাকআপ", (d, w) -> {
                try {
                    File f = ProfileStore.createFullZipBackup(this);
                    Toast.makeText(this, "ZIP Saved: " + f.getName() + " ✅", Toast.LENGTH_LONG).show();
                    renderActiveTab(); if (continueAction != null) continueAction.run();
                } catch (Exception e) { Toast.makeText(this, "ZIP Err: " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
            });
        if (continueAction != null) {
            b.setNegativeButton("⏭️ পরে করবো (চালু করো)", (d, w) -> { ProfileStore.resetUnsyncedExits(this); continueAction.run(); });
        } else b.setNegativeButton("বন্ধ করো", null);
        b.show();
    }

    private void launchProfileDirect(int idx) {
        try {
            if (SessionManager.getRunningCount() >= 5 && !SessionManager.isRunning(profiles.getJSONObject(idx).optString("id"))) {
                Toast.makeText(this, "⚠️ ৫+ প্রোফাইল চালু আছে—অপ্রয়োজনীয়গুলো ■ দিয়ে বন্ধ করো!", Toast.LENGTH_LONG).show();
            }
            JSONObject p = profiles.getJSONObject(idx);
            p.put("last_open", ProfileStore.bdTime());
            profiles.put(idx, p);
            ProfileStore.saveProfiles(this, profiles);
            Intent in = new Intent(this, BrowserActivity.class);
            in.putExtra("profile_json", p.toString());
            startActivity(in);
        } catch (Exception e) { ProfileStore.logBug(this, "OPEN_ERR", e.toString()); }
    }

    private LinearLayout statCard(String big, String lbl, String color) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(card3DBox(borderCard(), 12));
        if (Build.VERSION.SDK_INT >= 21) c.setElevation(dp(3));
        c.setPadding(dp(9), dp(8), dp(9), dp(8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(2), 0, dp(2), 0); c.setLayoutParams(lp);
        TextView t1 = new TextView(this);
        t1.setText(big); t1.setTextColor(Color.parseColor(color)); t1.setTextSize(17); t1.setTypeface(null, Typeface.BOLD);
        TextView t2 = new TextView(this);
        t2.setText(lbl); t2.setTextColor(Color.parseColor(txtSub())); t2.setTextSize(10f);
        c.addView(t1); c.addView(t2);
        return c;
    }

    private void renderProxiesTab() {
        TextView h = new TextView(this);
        h.setText("🌐 Proxy Vault & SIM IP Rotator (" + proxies.length() + ")");
        h.setTextColor(Color.parseColor(txtPrimary())); h.setTextSize(15.5f); h.setTypeface(null, Typeface.BOLD);
        h.setPadding(0, 0, 0, dp(8));
        contentContainer.addView(h);

        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        Button bAdd = miniBtn("+ Add Proxies", "#34FA92", "#00C853", v -> {
            final EditText et = new EditText(this);
            et.setHint("ip:port:user:pass বা socks5://ip:port (প্রতি লাইনে ১টা)");
            et.setMinLines(4);
            new AlertDialog.Builder(this).setTitle("Add Bulk Proxies").setView(et)
                .setPositiveButton("Save", (d, w) -> {
                    for (String line : et.getText().toString().split("\n")) {
                        String s = line.trim();
                        if (!s.isEmpty()) proxies.put(s);
                    }
                    ProfileStore.saveProxies(this, proxies); renderActiveTab();
                }).setNegativeButton("Cancel", null).show();
        });
        bAdd.setTextColor(Color.BLACK);
        Button bMyIp = miniBtn("📡 Check SIM IP Diff", "#38BDF8", "#0284C7", v -> runIpDiffChecker(""));
        btns.addView(bAdd); btns.addView(bMyIp);
        contentContainer.addView(btns);

        for (int i = 0; i < proxies.length(); i++) {
            final int pi = i;
            final String px = proxies.optString(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(card3DBox(borderCard(), 12));
            row.setPadding(dp(10), dp(9), dp(8), dp(9));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, dp(7), 0, 0); row.setLayoutParams(lp);

            TextView t = new TextView(this);
            t.setText((i + 1) + ". " + px);
            t.setTextColor(Color.parseColor(txtPrimary())); t.setTextSize(11.5f);
            t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            Button bTst = miniBtn("Ping", "#10B981", "#059669", v -> runIpDiffChecker(px));
            Button del = miniBtn("🗑️", "#F43F5E", "#BE123C", v -> { proxies.remove(pi); ProfileStore.saveProxies(this, proxies); renderActiveTab(); });
            row.addView(t); row.addView(bTst); row.addView(del);
            contentContainer.addView(row);
        }
    }

    private void runIpDiffChecker(final String px) {
        Toast.makeText(this, "Checking IP & Ping...", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            final JSONObject res = IdentityGenerator.fetchIpDetails(px);
            handler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (!res.optBoolean("ok")) {
                    new AlertDialog.Builder(this).setTitle("🔴 Connection Failed").setMessage(res.optString("err")).setPositiveButton("OK", null).show();
                    return;
                }
                String curIp = res.optString("ip");
                String prevIp = sp.getString("last_checked_ip", "");
                String diffNote = "";
                if (px.isEmpty()) {
                    if (prevIp.isEmpty()) diffNote = "\n🆕 প্রথম IP সেভ হয়েছে!";
                    else if (prevIp.equals(curIp)) diffNote = "\n⚠️ সতর্কতা: আগের IP (" + prevIp + ") বদলায়নি! Airplane Mode ON/OFF করো।";
                    else diffNote = "\n✅ দারুণ! IP বদলেছে (" + prevIp + " → " + curIp + ")";
                    sp.edit().putString("last_checked_ip", curIp).apply();
                }
                String msg = "🟢 LIVE (" + res.optLong("ms") + "ms)\nIP: " + curIp + "\nLocation: " + res.optString("city") + ", " + res.optString("country") + "\nISP: " + res.optString("isp") + diffNote;
                new AlertDialog.Builder(this).setTitle(px.isEmpty() ? "📡 SIM / WiFi IP Diff Checker" : "📡 Proxy Ping Result")
                    .setMessage(msg).setPositiveButton("OK", null).show();
            });
        }).start();
    }

    private void renderSettingsTab() {
        contentContainer.addView(actionCard("🌐 Master Global Stealth & Arkose-Safe Fingerprint", "১ ক্লিকে সব প্রোফাইলের Unique Real Firefox UA, WebRTC, AdBlock ও Start URL সেট করো", v -> showMasterGlobalDialog()));
        contentContainer.addView(actionCard("📂 Folder, Hot-Patch (hotpatch.js) & Storage Paths", "ফোল্ডার: " + AppPaths.getWorkspaceDir(this).getAbsolutePath(), v -> showPathsDialog()));
        contentContainer.addView(actionCard("🎨 3D UI, Sound Effects & Motivation Studio", "থিম, Accent কালার, বাটন সাউন্ড ও মোটিভেশনাল প্যানেল কাস্টমাইজ করো", v -> showUiCustomizerDialog()));
        contentContainer.addView(actionCard("⚡ Backup Guard (5-Limit), Firebase & Gemini AI", "৫ অ্যাকাউন্ট ব্যাকআপ ওয়ার্নিং লিমিট, Firebase DB ও Gemini API Key", v -> showEngineSettings()));
        contentContainer.addView(actionCard("☁️ Firebase Cloud Sync", "সব প্রোফাইল ক্লাউডে আপলোড বা অন্য ফোনে রিস্টোর করো", v -> showFirebaseSyncDialog()));
        contentContainer.addView(actionCard("🗜️ Full ZIP Backup & Restore", "তোমার ফোল্ডারে ফুল ZIP ব্যাকআপ নাও বা রিস্টোর করো", v -> showZipBackupDialog()));
    }

    private void renderToolsTab() {
        contentContainer.addView(actionCard("📥 Bulk Import Cookies / Accounts (100+ Lines)", "একসাথে অনেকগুলো auth_token বা user:pass:email:token পেস্ট করে অটো প্রোফাইল বানাও", v -> showBulkCookieImportDialog()));
        contentContainer.addView(actionCard("🔖 Bookmarklet & Custom JS Vault (" + bookmarklets.length() + ")", "নিজের সব বুকমার্কলেট সেভ, এডিট ও ডিলিট করো", v -> showBookmarkletsManager()));
        contentContainer.addView(actionCard("🔍 4-API X Live Checker (Multi-Fallback)", "সব প্রোফাইলের X স্ট্যাটাস LIVE নাকি DEAD চেক করো", v -> run4ApiXChecker(null)));
        contentContainer.addView(actionCard("📄 Export All to Google Sheets (CSV)", "সব প্রোফাইল, ইউজারনেম, পাসওয়ার্ড, Auth Token ও কুকি CSV ফাইলে এক্সপোর্ট করো", v -> exportCsvList(null)));
        contentContainer.addView(actionCard("🩺 Self-Healing Doctor & Manual Bug Note", "ডাটাবেজ অটো-রিপেয়ার, bug_report.txt-এ নোট লেখা", v -> showDoctorPanel()));
        contentContainer.addView(actionCard("🗑️ Trash Bin (" + trash.length() + ")", "ডিলিট করা প্রোফাইল রিস্টোর করো বা স্থায়ীভাবে মুছো", v -> showTrashDialog()));
        contentContainer.addView(actionCard("🔋 Background Power Mode", "ফোন যেন ব্যাকগ্রাউন্ডে চালু প্রোফাইল কিল না করে", v -> requestBatteryIgnore()));
    }

    private LinearLayout actionCard(String title, String sub, View.OnClickListener click) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(card3DBox(borderCard(), cardRadius));
        if (Build.VERSION.SDK_INT >= 21) c.setElevation(dp(4));
        c.setPadding(dp(14), dp(13), dp(14), dp(13));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(9)); c.setLayoutParams(lp);
        TextView t1 = new TextView(this);
        t1.setText(title); t1.setTextColor(Color.parseColor(txtPrimary())); t1.setTextSize(spf(13.5f)); t1.setTypeface(null, Typeface.BOLD);
        TextView t2 = new TextView(this);
        t2.setText(sub); t2.setTextColor(Color.parseColor(txtSub())); t2.setTextSize(spf(11f));
        c.addView(t1); c.addView(t2);
        c.setOnClickListener(v -> { playClickAnim(v); click.onClick(v); });
        return c;
    }

    private void showMasterGlobalDialog() {
        ScrollView sv = new ScrollView(this);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(16), dp(12), dp(16), dp(12));

        final Spinner spPre = new Spinner(this);
        spPre.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, new String[]{
            "🎲 Unique Updated Firefox UA per Profile (Arkose-Safe Recommended)",
            "🟢 100% Pure Native Device UA (0 Masking)"
        }));
        final EditText etUrl = mkEdit("Default Start URL", sp.getString("global_start_url", "https://x.com"));
        final CheckBox cbWrtc = new CheckBox(this); cbWrtc.setText("Block WebRTC IP Leak (Recommended)"); cbWrtc.setChecked(sp.getBoolean("global_webrtc_off", true));
        final CheckBox cbAd = new CheckBox(this); cbAd.setText("Built-in Ad & Tracker Blocker"); cbAd.setChecked(sp.getBoolean("global_adblock", true));
        final CheckBox cbDk = new CheckBox(this); cbDk.setText("Enable Floating PRO Dock on All Profiles"); cbDk.setChecked(sp.getBoolean("global_dock_on", true));
        final CheckBox cbRed = new CheckBox(this); cbRed.setText("Reduce X Animations (Smooth Low-RAM)"); cbRed.setChecked(sp.getBoolean("reduce_motion", true));
        final CheckBox cbDark = new CheckBox(this); cbDark.setText("Force Dark Mode on Websites"); cbDark.setChecked(sp.getBoolean("global_force_dark", false));
        final CheckBox cbDesk = new CheckBox(this); cbDesk.setText("Default Desktop Mode on All Profiles"); cbDesk.setChecked(sp.getBoolean("global_desktop", false));

        lay.addView(spPre); lay.addView(etUrl); lay.addView(cbWrtc); lay.addView(cbAd); lay.addView(cbDk); lay.addView(cbRed); lay.addView(cbDark); lay.addView(cbDesk);
        sv.addView(lay);

        new AlertDialog.Builder(this).setTitle("🌐 Master Global Control (All Profiles)").setView(sv)
            .setPositiveButton("Apply to ALL Profiles", (d, w) -> {
                String mode = spPre.getSelectedItemPosition() == 0 ? "custom" : "native";
                String url = etUrl.getText().toString().trim();
                sp.edit().putString("global_start_url", url)
                    .putBoolean("global_webrtc_off", cbWrtc.isChecked())
                    .putBoolean("global_adblock", cbAd.isChecked())
                    .putBoolean("global_dock_on", cbDk.isChecked())
                    .putBoolean("reduce_motion", cbRed.isChecked())
                    .putBoolean("global_force_dark", cbDark.isChecked())
                    .putBoolean("global_desktop", cbDesk.isChecked()).apply();
                int cnt = ProfileStore.applyMasterGlobalToAll(this, mode, cbDk.isChecked(), url, cbDesk.isChecked());
                profiles = ProfileStore.loadProfiles(this); renderActiveTab();
                Toast.makeText(this, cnt + "টি প্রোফাইল আপডেট হয়েছে ✅", Toast.LENGTH_LONG).show();
            }).setNegativeButton("Cancel", null).show();
    }

    private void showPathsDialog() {
        ScrollView sv = new ScrollView(this);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(16), dp(12), dp(16), dp(12));

        TextView info = new TextView(this);
        info.setText("All Files Access: " + (AppPaths.hasAllFilesAccess() ? "✅ GRANTED" : "⚠️ NOT GRANTED") +
            "\nActive Workspace:\n" + AppPaths.getWorkspaceDir(this).getAbsolutePath());
        info.setTextSize(11.5f); info.setPadding(0, 0, 0, dp(8));

        Button bPerm = new Button(this); bPerm.setText("📂 Grant All Files Access (Android 11+)");
        bPerm.setOnClickListener(v -> requestAllFilesPermission());

        final EditText etWs = mkEdit("Workspace Folder Path", sp.getString("path_workspace", AppPaths.DEFAULT_FOLDER));
        final EditText etHp = mkEdit("Custom hotpatch.js Path (blank = inside workspace)", sp.getString("path_hotpatch", ""));
        final EditText etBk = mkEdit("Custom Backup Folder (blank = workspace/Backups)", sp.getString("path_backup", ""));
        final EditText etDl = mkEdit("Downloads Subfolder Name", sp.getString("path_download_sub", "AntiBSR_Downloads"));

        lay.addView(info); lay.addView(bPerm); lay.addView(etWs); lay.addView(etHp); lay.addView(etBk); lay.addView(etDl);
        sv.addView(lay);

        new AlertDialog.Builder(this).setTitle("📂 Storage & Hot-Patch Paths").setView(sv)
            .setPositiveButton("Save Paths", (d, w) -> {
                sp.edit().putString("path_workspace", etWs.getText().toString().trim())
                    .putString("path_hotpatch", etHp.getText().toString().trim())
                    .putString("path_backup", etBk.getText().toString().trim())
                    .putString("path_download_sub", etDl.getText().toString().trim()).apply();
                File hp = AppPaths.getHotPatchFile(this);
                renderActiveTab();
                Toast.makeText(this, "Saved ✅\nhotpatch.js: " + hp.getAbsolutePath(), Toast.LENGTH_LONG).show();
            }).setNegativeButton("Cancel", null).show();
    }

    private void showProfileVaultDialog(final int idx) {
        try {
            final JSONObject p = profiles.getJSONObject(idx);
            ScrollView sv = new ScrollView(this);
            LinearLayout lay = new LinearLayout(this);
            lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(14), dp(10), dp(14), dp(10));

            final String u = p.optString("x_user", "");
            final String pw = p.optString("x_pass", "");
            final String em = p.optString("x_email", "");
            final String dob = p.optString("dob", "");
            final String hdr = p.optString("cookies_header", "");
            final String jsn = p.optString("cookies_json", "[]");
            final String tok = p.optString("auth_token", ProfileStore.extractAuthTokenFromHeader(hdr));

            lay.addView(copyRowView("👤 Username", u.isEmpty() ? "(খালি)" : "@" + u, u));
            lay.addView(copyRowView("🔒 Password", pw.isEmpty() ? "(খালি)" : pw, pw));
            lay.addView(copyRowView("📧 Email", em.isEmpty() ? "(খালি)" : em, em));
            lay.addView(copyRowView("🎂 DOB", dob.isEmpty() ? "(খালি)" : dob, dob));
            lay.addView(copyRowView("🔑 auth_token", tok.isEmpty() ? "(খালি)" : tok, tok));

            LinearLayout btnRow = new LinearLayout(this);
            btnRow.setOrientation(LinearLayout.HORIZONTAL);
            btnRow.setPadding(0, dp(8), 0, dp(6));
            Button b1 = miniBtn("📋 Copy Header", "#10B981", "#059669", v -> copyClip("Cookie Header", hdr));
            Button b2 = miniBtn("🍪 Copy JSON", "#38BDF8", "#0284C7", v -> copyClip("Cookie JSON", jsn));
            btnRow.addView(b1); btnRow.addView(b2);
            lay.addView(btnRow);

            final EditText etCk = mkEdit("Edit / Paste Cookies (Header, JSON, or auth_token)", hdr.isEmpty() ? jsn : hdr);
            etCk.setMinLines(4);
            lay.addView(etCk);
            sv.addView(lay);

            new AlertDialog.Builder(this).setTitle("📋 Account & Cookie Vault: " + p.optString("name")).setView(sv)
                .setPositiveButton("Save Cookies", (d, w) -> {
                    try {
                        String val = etCk.getText().toString().trim();
                        if (val.startsWith("[")) p.put("cookies_json", val);
                        else if (!val.contains("=") && val.length() >= 28) {
                            p.put("auth_token", val); p.put("cookies_header", "auth_token=" + val);
                        } else {
                            p.put("cookies_header", val);
                            String extracted = ProfileStore.extractAuthTokenFromHeader(val);
                            if (!extracted.isEmpty()) p.put("auth_token", extracted);
                        }
                        profiles.put(idx, p); ProfileStore.saveProfiles(this, profiles); renderActiveTab();
                        Toast.makeText(this, "Saved ✅", Toast.LENGTH_SHORT).show();
                    } catch (Exception ignored) {}
                }).setNegativeButton("Close", null).show();
        } catch (Exception ignored) {}
    }

    private LinearLayout copyRowView(final String label, String display, final String rawVal) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(8), dp(6), dp(6), dp(6));
        row.setBackground(btn3DBox("#1B2840", "#111A2B", "#243247", 9));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(5)); row.setLayoutParams(lp);

        TextView tv = new TextView(this);
        tv.setText(label + ": " + display);
        tv.setTextColor(Color.WHITE); tv.setTextSize(11.5f); tv.setSingleLine(true);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button b = miniBtn("📋 Copy", "#34FA92", "#00C853", v -> copyClip(label, rawVal));
        b.setTextColor(Color.BLACK);
        row.addView(tv); row.addView(b);
        return row;
    }

    private void showProfileMenu(final int idx) {
        final JSONObject p = profiles.optJSONObject(idx);
        if (p == null) return;
        String[] opts = {
            SessionManager.isRunning(p.optString("id")) ? "🟢 Open Running Session" : "▶ Launch Browser",
            "📋 Account Info & Cookie Vault",
            "🎭 1-Tap Rotate Updated Firefox UA",
            "🛠️ Full GoLogin-Style Profile Editor",
            "🎲 Auto-Generate Identity (Free API + Offline)",
            "📌 " + (p.optBoolean("pinned", false) ? "Unpin Profile" : "Pin to Top"),
            "📄 Duplicate Profile",
            "🗑️ Move to Trash"
        };
        new AlertDialog.Builder(this).setTitle(p.optString("name")).setItems(opts, (d, w) -> {
            if (w == 0) launchProfileWithBackupGuard(idx);
            else if (w == 1) showProfileVaultDialog(idx);
            else if (w == 2) {
                try {
                    String newUa = ProfileStore.generateRandomFirefoxUA();
                    p.put("fp_mode", "custom"); p.put("ua", newUa);
                    profiles.put(idx, p); ProfileStore.saveProfiles(this, profiles); renderActiveTab();
                    Toast.makeText(this, "UA Changed ✅\n" + newUa, Toast.LENGTH_LONG).show();
                } catch (Exception ignored) {}
            } else if (w == 3) showDeepProfileEditor(idx);
            else if (w == 4) {
                Toast.makeText(this, "Generating Identity...", Toast.LENGTH_SHORT).show();
                new Thread(() -> {
                    final JSONObject id = IdentityGenerator.generateIdentityOnlineOrOffline();
                    handler.post(() -> {
                        try {
                            p.put("x_user", id.optString("x_user")); p.put("x_email", id.optString("x_email"));
                            p.put("x_pass", id.optString("x_pass")); p.put("dob", id.optString("dob"));
                            profiles.put(idx, p); ProfileStore.saveProfiles(this, profiles); renderActiveTab();
                            Toast.makeText(this, "Identity Saved (" + id.optString("source") + ") ✅", Toast.LENGTH_LONG).show();
                        } catch (Exception ignored) {}
                    });
                }).start();
            } else if (w == 5) {
                try {
                    p.put("pinned", !p.optBoolean("pinned", false)); profiles.put(idx, p);
                    profiles = ProfileStore.organizeFolder(profiles, "All Profiles", "X-ID-#");
                    ProfileStore.saveProfiles(this, profiles); renderActiveTab();
                } catch (Exception ignored) {}
            } else if (w == 6) {
                try {
                    JSONObject copy = new JSONObject(p.toString());
                    copy.put("id", "P" + System.currentTimeMillis() + "_" + new Random().nextInt(9999));
                    copy.put("name", copy.optString("name") + " Copy");
                    copy.put("ua", ProfileStore.generateRandomFirefoxUA());
                    profiles.put(copy); ProfileStore.saveProfiles(this, profiles); renderActiveTab();
                } catch (Exception ignored) {}
            } else if (w == 7) {
                SessionManager.stopProfile(this, p.optString("id"));
                trash.put(p); profiles.remove(idx);
                ProfileStore.saveTrash(this, trash); ProfileStore.saveProfiles(this, profiles); renderActiveTab();
            }
        }).show();
    }

    private void showDeepProfileEditor(final int idx) {
        try {
            final JSONObject p = profiles.getJSONObject(idx);
            ScrollView sv = new ScrollView(this);
            LinearLayout lay = new LinearLayout(this);
            lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(16), dp(12), dp(16), dp(12));

            final EditText etName = mkEdit("Profile Name", p.optString("name"));
            final EditText etFolder = mkEdit("Folder", p.optString("folder", "Twitter All Account"));
            final EditText etTag = mkEdit("Tag (VIP, Warmup, Sold)", p.optString("tag"));
            final EditText etStart = mkEdit("Start URL", p.optString("start_url", "https://x.com"));
            final EditText etU = mkEdit("X Username", p.optString("x_user"));
            final EditText etEm = mkEdit("Email", p.optString("x_email"));
            final EditText etPw = mkEdit("Password", p.optString("x_pass"));
            final EditText etDob = mkEdit("DOB", p.optString("dob"));
            final EditText etTok = mkEdit("auth_token", p.optString("auth_token"));
            final EditText etPx = mkEdit("Proxy (ip:port:user:pass or socks5://...)", p.optString("proxy"));
            final Spinner spFp = new Spinner(this);
            spFp.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"🎭 Unique Updated Firefox UA (Recommended)", "🟢 Pure Native Device UA (0 Masking)"}));
            spFp.setSelection("native".equals(p.optString("fp_mode", "custom")) ? 1 : 0);
            final EditText etUa = mkEdit("User-Agent", p.optString("ua", ProfileStore.generateRandomFirefoxUA()));
            Button bRotUa = new Button(this); bRotUa.setText("🎲 Generate Fresh Updated Firefox UA");
            bRotUa.setOnClickListener(v -> { spFp.setSelection(0); etUa.setText(ProfileStore.generateRandomFirefoxUA()); });
            final CheckBox cbDesk = new CheckBox(this); cbDesk.setText("Desktop Mode"); cbDesk.setChecked(p.optBoolean("desktop", false));
            final CheckBox cbDock = new CheckBox(this); cbDock.setText("Floating PRO Dock"); cbDock.setChecked(p.optBoolean("dock_on", true));
            final EditText etNote = mkEdit("Notes", p.optString("note"));

            lay.addView(etName); lay.addView(etFolder); lay.addView(etTag); lay.addView(etStart);
            lay.addView(etU); lay.addView(etEm); lay.addView(etPw); lay.addView(etDob); lay.addView(etTok);
            lay.addView(etPx); lay.addView(spFp); lay.addView(etUa); lay.addView(bRotUa); lay.addView(cbDesk); lay.addView(cbDock); lay.addView(etNote);
            sv.addView(lay);

            new AlertDialog.Builder(this).setTitle("🛠️ Pro Editor: " + p.optString("name")).setView(sv)
                .setPositiveButton("Save All", (d, w) -> {
                    try {
                        p.put("name", etName.getText().toString().trim());
                        p.put("folder", etFolder.getText().toString().trim());
                        p.put("tag", etTag.getText().toString().trim());
                        p.put("start_url", etStart.getText().toString().trim());
                        p.put("x_user", etU.getText().toString().trim().replace("@", ""));
                        p.put("x_email", etEm.getText().toString().trim());
                        p.put("x_pass", etPw.getText().toString().trim());
                        p.put("dob", etDob.getText().toString().trim());
                        String tok = etTok.getText().toString().trim();
                        p.put("auth_token", tok);
                        if (!tok.isEmpty() && !p.optString("cookies_header").contains("auth_token=")) p.put("cookies_header", "auth_token=" + tok);
                        p.put("proxy", etPx.getText().toString().trim());
                        p.put("fp_mode", spFp.getSelectedItemPosition() == 0 ? "custom" : "native");
                        p.put("ua", etUa.getText().toString().trim());
                        p.put("desktop", cbDesk.isChecked());
                        p.put("dock_on", cbDock.isChecked());
                        p.put("note", etNote.getText().toString().trim());
                        profiles.put(idx, p); ProfileStore.saveProfiles(this, profiles); renderActiveTab();
                        Toast.makeText(this, "Saved ✅", Toast.LENGTH_SHORT).show();
                    } catch (Exception ignored) {}
                }).setNegativeButton("Cancel", null).show();
        } catch (Exception ignored) {}
    }

    private EditText mkEdit(String hint, String val) {
        EditText et = new EditText(this);
        et.setHint(hint); et.setText(val); et.setTextSize(12.5f);
        return et;
    }

    private void showBulkEditSelectedDialog() {
        if (selectedIds.isEmpty()) { Toast.makeText(this, "আগে অন্তত ১টি প্রোফাইল সিলেক্ট করো!", Toast.LENGTH_SHORT).show(); return; }
        String[] actions = {
            "🌐 Bulk Assign Proxies (Line-by-Line)",
            "🎲 Bulk Rotate Unique Updated Firefox UA",
            "🟢 Bulk Set Fingerprint: Pure Native (0 Mask)",
            "📁 Bulk Move to Folder",
            "🏷️ Bulk Set Color Tag",
            "🔗 Bulk Change Start URL",
            "🔍 Bulk 4-API X Live Check",
            "📄 Bulk Export Selected to CSV",
            "🗑️ Bulk Move Selected to Trash"
        };
        new AlertDialog.Builder(this).setTitle("⚡ Bulk Edit (" + selectedIds.size() + " Selected)").setItems(actions, (d, w) -> {
            if (w == 0) {
                final EditText et = new EditText(this); et.setHint("Paste proxies (1 per line)..."); et.setMinLines(4);
                new AlertDialog.Builder(this).setTitle("Bulk Assign Proxies").setView(et)
                    .setPositiveButton("Apply", (d2, w2) -> {
                        String[] lines = et.getText().toString().trim().split("\n");
                        int k = 0;
                        for (int i = 0; i < profiles.length(); i++) {
                            JSONObject o = profiles.optJSONObject(i);
                            if (o != null && selectedIds.contains(o.optString("id"))) {
                                try { o.put("proxy", lines.length > 0 ? lines[k++ % lines.length].trim() : ""); } catch (Exception ignored) {}
                            }
                        }
                        ProfileStore.saveProfiles(this, profiles); renderActiveTab();
                    }).setNegativeButton("Cancel", null).show();
            } else if (w == 1 || w == 2) {
                for (int i = 0; i < profiles.length(); i++) {
                    JSONObject o = profiles.optJSONObject(i);
                    if (o != null && selectedIds.contains(o.optString("id"))) {
                        try {
                            o.put("fp_mode", w == 1 ? "custom" : "native");
                            o.put("ua", w == 1 ? ProfileStore.generateRandomFirefoxUA() : ProfileStore.generateAuthenticNativeUA());
                        } catch (Exception ignored) {}
                    }
                }
                ProfileStore.saveProfiles(this, profiles); renderActiveTab();
                Toast.makeText(this, "Updated ✅", Toast.LENGTH_SHORT).show();
            } else if (w == 3 || w == 4 || w == 5) {
                final EditText et = mkEdit(w == 3 ? "Folder" : (w == 4 ? "Tag" : "https://x.com"), "");
                new AlertDialog.Builder(this).setTitle(actions[w]).setView(et)
                    .setPositiveButton("Apply", (d2, w2) -> {
                        String val = et.getText().toString().trim();
                        String key = w == 3 ? "folder" : (w == 4 ? "tag" : "start_url");
                        for (int i = 0; i < profiles.length(); i++) {
                            JSONObject o = profiles.optJSONObject(i);
                            if (o != null && selectedIds.contains(o.optString("id"))) {
                                try { o.put(key, val); } catch (Exception ignored) {}
                            }
                        }
                        if (w == 3 && !val.isEmpty() && !folders.contains(val)) { folders.add(val); saveFolders(); }
                        ProfileStore.saveProfiles(this, profiles); renderActiveTab();
                    }).setNegativeButton("Cancel", null).show();
            } else if (w == 6) run4ApiXChecker(new HashSet<>(selectedIds));
            else if (w == 7) {
                List<JSONObject> picked = new ArrayList<>();
                for (int i = 0; i < profiles.length(); i++) {
                    JSONObject o = profiles.optJSONObject(i);
                    if (o != null && selectedIds.contains(o.optString("id"))) picked.add(o);
                }
                exportCsvList(picked);
            } else if (w == 8) {
                JSONArray keep = new JSONArray();
                for (int i = 0; i < profiles.length(); i++) {
                    JSONObject o = profiles.optJSONObject(i);
                    if (o != null && selectedIds.contains(o.optString("id"))) {
                        SessionManager.stopProfile(this, o.optString("id"));
                        trash.put(o);
                    } else if (o != null) keep.put(o);
                }
                profiles = keep; selectedIds.clear();
                ProfileStore.saveProfiles(this, profiles); ProfileStore.saveTrash(this, trash); renderActiveTab();
            }
        }).show();
    }

    private void showUiCustomizerDialog() {
        ScrollView sv = new ScrollView(this);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(16), dp(12), dp(16), dp(12));

        final Spinner spTh = new Spinner(this);
        spTh.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
            new String[]{"Hacker Neon Dark", "OLED Pitch Black", "Midnight Blue", "Cyber Purple", "Emerald Glass", "Clean Light"}));
        spTh.setSelection(themeIdx);

        final Spinner spAc = new Spinner(this);
        final String[] accNames = {"Neon Green", "Sky Blue", "Amber Gold", "Cyber Pink", "Electric Purple", "Cyan"};
        final String[] accHex = {"#00E676", "#38BDF8", "#F59E0B", "#F43F5E", "#A855F7", "#06B6D4"};
        spAc.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, accNames));
        for (int i = 0; i < accHex.length; i++) if (accHex[i].equalsIgnoreCase(customAccent)) spAc.setSelection(i);

        final Spinner spDen = new Spinner(this);
        spDen.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
            new String[]{"Compact Cards", "Standard Cards", "Detailed Cards (With Notes)"}));
        spDen.setSelection(cardDensity);

        final Spinner spFont = new Spinner(this);
        final String[] fLbls = {"Font: Compact (0.95x)", "Font: Normal (1.0x)", "Font: Large (1.1x)", "Font: Extra Large (1.2x)"};
        final float[] fVals = {0.95f, 1.0f, 1.1f, 1.2f};
        spFont.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, fLbls));
        for (int i = 0; i < fVals.length; i++) if (Math.abs(fVals[i] - fontScale) < 0.03f) spFont.setSelection(i);

        final CheckBox cbSnd = new CheckBox(this); cbSnd.setText("🔊 Enable Subtle Button Click Sound"); cbSnd.setChecked(sp.getBoolean("ui_sound", true));
        final CheckBox cbMot = new CheckBox(this); cbMot.setText("🔥 Show Power Motivation Panel on Home"); cbMot.setChecked(sp.getBoolean("show_motivation", true));

        lay.addView(spTh); lay.addView(spAc); lay.addView(spDen); lay.addView(spFont); lay.addView(cbSnd); lay.addView(cbMot);
        sv.addView(lay);

        new AlertDialog.Builder(this).setTitle("🎨 3D UI, Sound & Motivation Studio").setView(sv)
            .setPositiveButton("Apply", (d, w) -> {
                themeIdx = spTh.getSelectedItemPosition();
                customAccent = accHex[spAc.getSelectedItemPosition()];
                cardDensity = spDen.getSelectedItemPosition();
                fontScale = fVals[spFont.getSelectedItemPosition()];
                sp.edit().putInt("ui_theme", themeIdx).putString("ui_accent", customAccent)
                    .putInt("ui_density", cardDensity).putFloat("ui_font", fontScale)
                    .putBoolean("ui_sound", cbSnd.isChecked()).putBoolean("show_motivation", cbMot.isChecked()).apply();
                buildRootShell(); renderActiveTab();
                Toast.makeText(this, "UI Updated ✅", Toast.LENGTH_SHORT).show();
            }).setNegativeButton("Cancel", null).show();
    }

    private void showDoctorPanel() {
        String[] opts = {
            "🩺 Auto-Repair Database & Recreate hotpatch.js",
            "📝 Write Manual Bug Note to bug_report.txt",
            "🔄 Reset 5-Account Backup Counter",
            "📂 Show bug_report.txt Path"
        };
        new AlertDialog.Builder(this).setTitle("🩺 Self-Healing Doctor").setItems(opts, (d, w) -> {
            if (w == 0) {
                Toast.makeText(this, ProfileStore.autoRepairDatabase(this), Toast.LENGTH_LONG).show();
                profiles = ProfileStore.loadProfiles(this); renderActiveTab();
            } else if (w == 1) {
                final EditText et = mkEdit("কোথায় কী সমস্যা হয়েছে লিখো...", ""); et.setMinLines(3);
                new AlertDialog.Builder(this).setTitle("📝 Manual Bug Note").setView(et)
                    .setPositiveButton("Save", (d2, w2) -> {
                        ProfileStore.logBug(this, "USER_NOTE", et.getText().toString().trim());
                        Toast.makeText(this, "Saved ✅", Toast.LENGTH_SHORT).show();
                    }).setNegativeButton("Cancel", null).show();
            } else if (w == 2) {
                ProfileStore.resetUnsyncedExits(this); renderActiveTab();
                Toast.makeText(this, "Counter Reset ✅", Toast.LENGTH_SHORT).show();
            } else {
                File f = AppPaths.getBugReportFile(this);
                copyClip("Bug Report Path", f.getAbsolutePath());
                new AlertDialog.Builder(this).setTitle("🐛 Bug Report Location").setMessage(f.getAbsolutePath()).setPositiveButton("OK", null).show();
            }
        }).show();
    }

    private void showBookmarkletsManager() {
        String[] items = new String[bookmarklets.length() + 1];
        items[0] = "➕ Add New Bookmarklet / JS Script";
        for (int i = 0; i < bookmarklets.length(); i++) items[i + 1] = "🔖 " + bookmarklets.optJSONObject(i).optString("name");
        new AlertDialog.Builder(this).setTitle("🔖 Bookmarklet Vault").setItems(items, (d, w) -> {
            if (w == 0) editBookmarkletDialog(-1); else editBookmarkletDialog(w - 1);
        }).show();
    }

    private void editBookmarkletDialog(final int idx) {
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(16), dp(12), dp(16), dp(12));
        JSONObject cur = idx >= 0 ? bookmarklets.optJSONObject(idx) : null;
        final EditText etN = mkEdit("Name", cur != null ? cur.optString("name") : "");
        final EditText etC = mkEdit("javascript:(function(){...})();", cur != null ? cur.optString("code") : "");
        etC.setMinLines(4);
        lay.addView(etN); lay.addView(etC);

        AlertDialog.Builder b = new AlertDialog.Builder(this).setTitle(idx >= 0 ? "Edit Bookmarklet" : "New Bookmarklet").setView(lay)
            .setPositiveButton("Save", (d, w) -> {
                try {
                    JSONObject o = new JSONObject().put("name", etN.getText().toString().trim()).put("code", etC.getText().toString().trim());
                    if (idx >= 0) bookmarklets.put(idx, o); else bookmarklets.put(o);
                    ProfileStore.saveBookmarklets(this, bookmarklets); renderActiveTab();
                } catch (Exception ignored) {}
            }).setNegativeButton("Cancel", null);
        if (idx >= 0) b.setNeutralButton("Delete", (d, w) -> { bookmarklets.remove(idx); ProfileStore.saveBookmarklets(this, bookmarklets); renderActiveTab(); });
        b.show();
    }

    private void showBulkCookieImportDialog() {
        final EditText et = new EditText(this);
        et.setHint("প্রতি লাইনে auth_token অথবা user:pass:email:token পেস্ট করো...");
        et.setMinLines(6);
        new AlertDialog.Builder(this).setTitle("📥 Bulk Cookie/Account Importer").setView(et)
            .setPositiveButton("Import Now", (d, w) -> {
                String[] lines = et.getText().toString().trim().split("\n");
                int added = 0;
                int next = ProfileStore.getNextSerial(profiles, trash, "Twitter All Account");
                Random r = new Random();
                for (String raw : lines) {
                    String s = raw.trim();
                    if (s.isEmpty()) continue;
                    try {
                        JSONObject o = new JSONObject();
                        int ser = next + added;
                        o.put("id", "P" + System.currentTimeMillis() + "_" + ser + "_" + r.nextInt(99999));
                        o.put("serial", ser);
                        o.put("name", "X-IMP-#" + ser);
                        o.put("folder", "Twitter All Account");
                        o.put("fp_mode", "custom");
                        o.put("ua", ProfileStore.generateRandomFirefoxUA());
                        o.put("start_url", "https://x.com");
                        o.put("dock_on", true);
                        o.put("x_status", "NEW");
                        if (s.contains(":")) {
                            String[] p = s.split(":");
                            o.put("x_user", p.length > 0 ? p[0] : "");
                            o.put("x_pass", p.length > 1 ? p[1] : "");
                            o.put("x_email", p.length > 2 ? p[2] : "");
                            if (p.length > 3) { o.put("auth_token", p[3]); o.put("cookies_header", "auth_token=" + p[3]); }
                        } else if (s.contains("auth_token=")) {
                            o.put("cookies_header", s);
                            o.put("auth_token", ProfileStore.extractAuthTokenFromHeader(s));
                        } else {
                            o.put("auth_token", s);
                            o.put("cookies_header", "auth_token=" + s);
                        }
                        profiles.put(o); added++;
                    } catch (Exception ignored) {}
                }
                ProfileStore.saveProfiles(this, profiles); activeTab = 0; renderActiveTab();
                Toast.makeText(this, added + "টি প্রোফাইল ইমপোর্ট হয়েছে ✅", Toast.LENGTH_LONG).show();
            }).setNegativeButton("Cancel", null).show();
    }

    private void showQuickPowerMenu() {
        String[] opts = {"⚡ Bulk Create Profiles", "☑️ Enter Multi-Select Bulk Edit", "🔍 4-API X Live Check All", "✨ Organize Serials (Running First)"};
        new AlertDialog.Builder(this).setTitle("Quick Power Tools").setItems(opts, (d, w) -> {
            if (w == 0) showBulkCreateDialog(10);
            else if (w == 1) { selectMode = true; buildRootShell(); renderActiveTab(); }
            else if (w == 2) run4ApiXChecker(null);
            else {
                profiles = ProfileStore.organizeFolder(profiles, currentFolder, "X-ID-#");
                ProfileStore.saveProfiles(this, profiles); renderActiveTab();
            }
        }).show();
    }

    private void showCreateMenuDialog() {
        String[] opts = {"⚡ Bulk Create Profiles (1 - 10,000)", "➕ Single Profile Setup", "📥 Bulk Import Cookies / Accounts"};
        new AlertDialog.Builder(this).setTitle("Create Profile").setItems(opts, (d, w) -> {
            if (w == 0) showBulkCreateDialog(10);
            else if (w == 1) showBulkCreateDialog(1);
            else showBulkCookieImportDialog();
        }).show();
    }

    private void bulkCreate(int count, String folder, String proxiesText, boolean webrtcBlock) {
        try {
            int next = ProfileStore.getNextSerial(profiles, trash, folder);
            String[] proxyLines = proxiesText.trim().isEmpty() ? new String[0] : proxiesText.trim().split("\n");
            Random r = new Random();
            for (int i = 0; i < count; i++) {
                int ser = next + i;
                JSONObject o = new JSONObject();
                o.put("id", "P" + System.currentTimeMillis() + "_" + ser + "_" + r.nextInt(99999));
                o.put("serial", ser);
                o.put("name", (folder.toLowerCase().contains("face") ? "FB-" : "X-ID-#") + ser);
                o.put("folder", folder);
                o.put("fp_mode", "custom");
                o.put("ua", ProfileStore.generateRandomFirefoxUA());
                o.put("proxy", proxyLines.length > 0 ? proxyLines[i % proxyLines.length].trim() : "");
                o.put("dock_on", sp.getBoolean("global_dock_on", true));
                o.put("start_url", folder.toLowerCase().contains("face") ? "https://m.facebook.com" : sp.getString("global_start_url", "https://x.com"));
                o.put("x_user", ""); o.put("x_email", ""); o.put("x_pass", ""); o.put("dob", ""); o.put("auth_token", ""); o.put("note", ""); o.put("tag", "");
                o.put("cookies_header", ""); o.put("cookies_json", "[]"); o.put("x_status", "NEW");
                profiles.put(o);
            }
            ProfileStore.saveProfiles(this, profiles);
        } catch (Exception ignored) {}
    }

    private void showBulkCreateDialog(int defCount) {
        ScrollView sv = new ScrollView(this);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(16), dp(12), dp(16), dp(12));
        final EditText etCnt = mkEdit("Count (1-10000)", String.valueOf(defCount));
        etCnt.setInputType(InputType.TYPE_CLASS_NUMBER);
        final Spinner spF = new Spinner(this);
        final List<String> opts = new ArrayList<>();
        for (String f : folders) if (!"All Profiles".equals(f)) opts.add(f);
        if (opts.isEmpty()) opts.add("Twitter All Account");
        spF.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, opts));
        final EditText etPx = mkEdit("Optional Bulk Proxies (1 per line)", ""); etPx.setMinLines(3);
        lay.addView(etCnt); lay.addView(spF); lay.addView(etPx);
        sv.addView(lay);

        new AlertDialog.Builder(this).setTitle("Create Profiles").setView(sv)
            .setPositiveButton("Generate Now", (d, w) -> {
                int c = defCount;
                try { c = Math.max(1, Math.min(10000, Integer.parseInt(etCnt.getText().toString().trim()))); } catch (Exception ignored) {}
                bulkCreate(c, opts.get(spF.getSelectedItemPosition()), etPx.getText().toString(), true);
                activeTab = 0; renderActiveTab();
                Toast.makeText(this, c + " profiles created ✅", Toast.LENGTH_SHORT).show();
            }).setNegativeButton("Cancel", null).show();
    }

    private void showEngineSettings() {
        ScrollView sv = new ScrollView(this);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(16), dp(12), dp(16), dp(12));
        final EditText etLim = mkEdit("Backup Warning Limit (Default 5)", String.valueOf(sp.getInt("backup_guard_limit", 5)));
        etLim.setInputType(InputType.TYPE_CLASS_NUMBER);
        final EditText etFb = mkEdit("Firebase Realtime DB URL", sp.getString("fb_url", ""));
        final EditText etSec = mkEdit("Firebase Secret (Optional)", sp.getString("fb_secret", ""));
        final EditText etUsr = mkEdit("Workspace User ID", sp.getString("workspace_user", "rafi_admin"));
        final EditText etGem = mkEdit("Gemini API Key (Optional)", sp.getString("gemini_key", ""));
        lay.addView(etLim); lay.addView(etFb); lay.addView(etSec); lay.addView(etUsr); lay.addView(etGem);
        sv.addView(lay);

        new AlertDialog.Builder(this).setTitle("⚡ Backup Guard, Firebase & AI").setView(sv)
            .setPositiveButton("Save", (d, w) -> {
                int lim = 5;
                try { lim = Math.max(1, Math.min(50, Integer.parseInt(etLim.getText().toString().trim()))); } catch (Exception ignored) {}
                sp.edit().putInt("backup_guard_limit", lim)
                    .putString("fb_url", etFb.getText().toString().trim())
                    .putString("fb_secret", etSec.getText().toString().trim())
                    .putString("workspace_user", etUsr.getText().toString().trim())
                    .putString("gemini_key", etGem.getText().toString().trim()).apply();
                renderActiveTab();
                Toast.makeText(this, "Saved ✅", Toast.LENGTH_SHORT).show();
            }).setNegativeButton("Cancel", null).show();
    }

    private void showFirebaseSyncDialog() {
        String[] opts = {"☁️ Upload All Profiles to Firebase", "📥 Restore Profiles from Firebase"};
        new AlertDialog.Builder(this).setTitle("Firebase Cloud Sync").setItems(opts, (d, w) -> {
            final boolean up = (w == 0);
            new Thread(() -> {
                try {
                    final String res = ProfileStore.syncToFirebase(this, up);
                    handler.post(() -> { if (!up) profiles = ProfileStore.loadProfiles(this); renderActiveTab(); Toast.makeText(this, res, Toast.LENGTH_LONG).show(); });
                } catch (Exception e) { handler.post(() -> Toast.makeText(this, "Err: " + e.getMessage(), Toast.LENGTH_LONG).show()); }
            }).start();
        }).show();
    }

    private void showZipBackupDialog() {
        String[] opts = {"🗜️ Create Full ZIP Backup", "📥 Restore ZIP Backup"};
        new AlertDialog.Builder(this).setTitle("ZIP Backup").setItems(opts, (d, w) -> {
            if (w == 0) {
                try {
                    File f = ProfileStore.createFullZipBackup(this); renderActiveTab();
                    Toast.makeText(this, "Saved: " + f.getAbsolutePath(), Toast.LENGTH_LONG).show();
                } catch (Exception e) { Toast.makeText(this, "Err: " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
            } else {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("*/*");
                startActivityForResult(i, REQ_RESTORE_ZIP);
            }
        }).show();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_RESTORE_ZIP && res == RESULT_OK && data != null && data.getData() != null) {
            try {
                ProfileStore.restoreFullZip(this, getContentResolver().openInputStream(data.getData()));
                profiles = ProfileStore.loadProfiles(this); proxies = ProfileStore.loadProxies(this);
                renderActiveTab();
                Toast.makeText(this, "ZIP Restored ✅", Toast.LENGTH_LONG).show();
            } catch (Exception e) { Toast.makeText(this, "Restore Err: " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
        }
    }

    private void exportCsvList(List<JSONObject> custom) {
        try {
            List<JSONObject> list = custom;
            if (list == null) {
                list = new ArrayList<>();
                for (int i = 0; i < profiles.length(); i++) {
                    JSONObject o = profiles.optJSONObject(i);
                    if (o != null) list.add(o);
                }
            }
            File f = ProfileStore.exportProfilesCsv(this, list);
            Toast.makeText(this, "CSV Saved: " + f.getAbsolutePath(), Toast.LENGTH_LONG).show();
        } catch (Exception e) { Toast.makeText(this, "CSV Err: " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
    }

    private void run4ApiXChecker(final Set<String> onlyIds) {
        Toast.makeText(this, "Checking X accounts (4-API Fallback)...", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            int chk = 0, lv = 0, dd = 0;
            for (int i = 0; i < profiles.length(); i++) {
                try {
                    JSONObject p = profiles.getJSONObject(i);
                    if (onlyIds != null && !onlyIds.contains(p.optString("id"))) continue;
                    String u = p.optString("x_user", "").trim();
                    if (u.isEmpty()) continue;
                    chk++;
                    String st = IdentityGenerator.checkXStatus4Api(u);
                    p.put("x_status", st);
                    if ("LIVE".equals(st)) lv++; else if ("SUSPENDED".equals(st)) dd++;
                    profiles.put(i, p);
                } catch (Exception ignored) {}
            }
            ProfileStore.saveProfiles(this, profiles);
            final int fc = chk, fl = lv, fd = dd;
            handler.post(() -> { renderActiveTab(); Toast.makeText(this, "Checked:" + fc + " | Live:" + fl + " | Dead:" + fd, Toast.LENGTH_LONG).show(); });
        }).start();
    }

    private void showAddFolderDialog() {
        final EditText et = mkEdit("Folder Name", "");
        new AlertDialog.Builder(this).setTitle("New Folder").setView(et)
            .setPositiveButton("Add", (d, w) -> {
                String n = et.getText().toString().trim();
                if (!n.isEmpty() && !folders.contains(n)) { folders.add(n); saveFolders(); currentFolder = n; renderActiveTab(); }
            }).setNegativeButton("Cancel", null).show();
    }

    private void showTrashDialog() {
        if (trash.length() == 0) { Toast.makeText(this, "Trash is empty!", Toast.LENGTH_SHORT).show(); return; }
        String[] items = new String[trash.length()];
        for (int i = 0; i < trash.length(); i++) items[i] = "♻️ " + trash.optJSONObject(i).optString("name");
        new AlertDialog.Builder(this).setTitle("Trash").setItems(items, (d, w) -> {
            profiles.put(trash.optJSONObject(w)); trash.remove(w);
            ProfileStore.saveProfiles(this, profiles); ProfileStore.saveTrash(this, trash); renderActiveTab();
        }).setNegativeButton("Empty All", (d, w) -> { trash = new JSONArray(); ProfileStore.saveTrash(this, trash); renderActiveTab(); }).show();
    }

    private void requestBatteryIgnore() {
        if (Build.VERSION.SDK_INT >= 23) {
            try {
                PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
                if (pm != null && !pm.isIgnoringBatteryOptimizations(getPackageName())) {
                    Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                    i.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(i);
                } else Toast.makeText(this, "Full Power Mode already ON ⚡", Toast.LENGTH_SHORT).show();
            } catch (Exception ignored) {}
        }
    }
}
