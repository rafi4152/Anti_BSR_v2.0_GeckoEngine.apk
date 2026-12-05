package com.rafi.antibsr21;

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
        "🔥 আজকের পরিশ্রমই আগামীকালের জবাব! লক্ষ্য ১,০০,০০০+ টাকা!",
        "🚀 যার টাকা আছে দুনিয়া তার! প্রতিটা X আইডি তোর টাকার মেশিন!",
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
    private String customAccent = "#00E5FF";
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
        v.animate().scaleX(0.92f).scaleY(0.92f).rotation(-1.2f).setDuration(65).withEndAction(() ->
            v.animate().scaleX(1.03f).scaleY(1.03f).rotation(1.2f).setDuration(75).withEndAction(() ->
                v.animate().scaleX(1f).scaleY(1f).rotation(0f).setDuration(70).start()
            ).start()
        ).start();
    }

    private String bgMain() {
        if (themeIdx == 1) return "#000000";
        if (themeIdx == 2) return "#07101F";
        if (themeIdx == 3) return "#12091F";
        if (themeIdx == 4) return "#EEF2F6";
        return "#070D19";
    }
    private String bgCard() {
        if (themeIdx == 1) return "#0E0E0E";
        if (themeIdx == 2) return "#0F1D36";
        if (themeIdx == 3) return "#1B102E";
        if (themeIdx == 4) return "#FFFFFF";
        return "#0E172A";
    }
    private String bgCardTop() {
        if (themeIdx == 4) return "#F8FAFC";
        if (themeIdx == 1) return "#1A1A1A";
        return "#162442";
    }
    private String borderCard() {
        if (themeIdx == 4) return "#CBD5E1";
        if (themeIdx == 3) return "#4C1D95";
        return "#263854";
    }
    private String txtPrimary() { return themeIdx == 4 ? "#0F172A" : "#F8FAFC"; }
    private String txtSub() { return themeIdx == 4 ? "#475569" : "#94A3B8"; }
    private String accent() { return customAccent; }

    private Drawable card3DBox(String strokeHex, int rad) {
        GradientDrawable g = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{ Color.parseColor(bgCardTop()), Color.parseColor(bgCard()) }
        );
        g.setCornerRadius(dp(rad));
        if (strokeHex != null) g.setStroke(dp(1), Color.parseColor(strokeHex));
        if (Build.VERSION.SDK_INT >= 21) return new RippleDrawable(ColorStateList.valueOf(Color.parseColor("#38FFFFFF")), g, null);
        return g;
    }

    private Drawable btn3DBox(String topHex, String botHex, String strokeHex, int rad) {
        GradientDrawable g = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{ Color.parseColor(topHex), Color.parseColor(botHex) }
        );
        g.setCornerRadius(dp(rad));
        if (strokeHex != null) g.setStroke(dp(1), Color.parseColor(strokeHex));
        if (Build.VERSION.SDK_INT >= 21) return new RippleDrawable(ColorStateList.valueOf(Color.parseColor("#55FFFFFF")), g, null);
        return g;
    }

    private void copyClip(String label, String val) {
        if (val == null || val.trim().isEmpty()) { Toast.makeText(this, label + " খালি!", Toast.LENGTH_SHORT).show(); return; }
        ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText(label, val));
        Toast.makeText(this, "📋 " + label + " কপি হয়েছে ✅", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        installGlobalCrashGuard();
        setTaskDescription(new ActivityManager.TaskDescription("Anti BSR 2.1"));
        sp = getSharedPreferences("ABSR_V21", MODE_PRIVATE);
        quoteIdx = new Random().nextInt(MOTIVATIONS.length);
        loadUiPrefs();
        loadFolders();
        buildRootShell();
        askEssentialPerms();
        AppPaths.getHotPatchFile(this);
        if (!sp.getBoolean("asked_battery_once", false)) { sp.edit().putBoolean("asked_battery_once", true).apply(); requestBatteryIgnore(); }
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
        customAccent = sp.getString("ui_accent", "#00E5FF");
        cardDensity = sp.getInt("ui_density", 1);
        fontScale = sp.getFloat("ui_font", 1.0f);
    }

    @Override
    protected void onResume() {
        super.onResume();
        profiles = ProfileStore.loadProfiles(this);
        proxies = ProfileStore.loadProxies(this);
        bookmarklets = ProfileStore.loadBookmarklets(this);
        trash = ProfileStore.loadTrash(this);
        if (profiles.length() == 0) bulkCreate(3, "Twitter All Account", "");
        renderActiveTab();
    }

    private void askEssentialPerms() {
        if (Build.VERSION.SDK_INT >= 23) {
            List<String> req = new ArrayList<>();
            req.add("android.permission.CAMERA"); req.add("android.permission.RECORD_AUDIO");
            if (Build.VERSION.SDK_INT >= 33) { req.add("android.permission.READ_MEDIA_IMAGES"); req.add("android.permission.READ_MEDIA_VIDEO"); }
            else { req.add("android.permission.WRITE_EXTERNAL_STORAGE"); req.add("android.permission.READ_EXTERNAL_STORAGE"); }
            List<String> need = new ArrayList<>();
            for (String p : req) if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) need.add(p);
            if (!need.isEmpty()) requestPermissions(need.toArray(new String[0]), 101);
        }
    }

    private void requestAllFilesPermission() {
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                Intent i = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                i.setData(Uri.parse("package:" + getPackageName())); startActivity(i);
            } catch (Exception e) { startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)); }
        }
    }

    private void loadFolders() {
        folders.clear();
        try {
            JSONArray a = new JSONArray(sp.getString("folders", "[\"All Profiles\",\"Twitter All Account\",\"Facebook Profiles\",\"VIP Warmup\"]"));
            for (int i = 0; i < a.length(); i++) folders.add(a.getString(i));
        } catch (Exception e) { folders.add("All Profiles"); folders.add("Twitter All Account"); }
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

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setBackgroundColor(Color.parseColor(bgCard()));
        topBar.setPadding(dp(12), dp(10), dp(12), dp(10));
        if (Build.VERSION.SDK_INT >= 21) topBar.setElevation(dp(6));

        TextView badge = new TextView(this);
        badge.setText("🦊"); badge.setTextSize(19); badge.setGravity(Gravity.CENTER);
        badge.setBackground(btn3DBox("#FF6D00", "#E65100", "#00E5FF", 13));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(38), dp(38));
        blp.setMargins(0, 0, dp(9), 0); badge.setLayoutParams(blp);

        TextView title = new TextView(this);
        title.setText("ANTI BSR 2.1");
        title.setSingleLine(true); title.setTextColor(Color.parseColor(accent()));
        title.setTextSize(spf(13.5f)); title.setTypeface(null, Typeface.BOLD);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button bRun = new Button(this);
        bRun.setTag("RUN_PILL");
        int runCnt = SessionManager.getRunningCount();
        bRun.setText("🟢 " + runCnt); bRun.setTextColor(runCnt > 0 ? Color.BLACK : Color.parseColor(txtSub()));
        bRun.setTextSize(11f); bRun.setAllCaps(false); bRun.setTypeface(null, Typeface.BOLD);
        bRun.setMinHeight(0); bRun.setMinimumHeight(0); bRun.setPadding(dp(10), dp(7), dp(10), dp(7));
        bRun.setBackground(runCnt > 0 ? btn3DBox("#34FA92", "#00C853", null, 14) : btn3DBox("#1B2840", "#0F172A", borderCard(), 14));
        bRun.setOnClickListener(v -> { playClickAnim(v); showRunningManagerDialog(); });

        Button bSel = new Button(this);
        bSel.setText(selectMode ? "✕" : "☑️"); bSel.setTextColor(Color.WHITE); bSel.setTextSize(12f); bSel.setAllCaps(false);
        bSel.setMinHeight(0); bSel.setMinimumHeight(0); bSel.setPadding(dp(10), dp(7), dp(10), dp(7));
        bSel.setBackground(selectMode ? btn3DBox("#F43F5E", "#BE123C", null, 14) : btn3DBox("#1B2840", "#0F172A", accent(), 14));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.setMargins(dp(6), 0, 0, 0); bSel.setLayoutParams(slp);
        bSel.setOnClickListener(v -> { playClickAnim(v); selectMode = !selectMode; if (!selectMode) selectedIds.clear(); buildRootShell(); renderActiveTab(); });

        Button bUi = new Button(this);
        bUi.setText("🎨"); bUi.setTextSize(14); bUi.setMinHeight(0); bUi.setMinimumHeight(0); bUi.setPadding(dp(9), dp(6), dp(9), dp(6));
        bUi.setBackground(btn3DBox("#1B2840", "#0F172A", borderCard(), 14));
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ulp.setMargins(dp(6), 0, 0, 0); bUi.setLayoutParams(ulp);
        bUi.setOnClickListener(v -> { playClickAnim(v); showUiCustomizerDialog(); });

        topBar.addView(badge); topBar.addView(title); topBar.addView(bRun); topBar.addView(bSel); topBar.addView(bUi);

        bulkBar = new LinearLayout(this);
        bulkBar.setOrientation(LinearLayout.HORIZONTAL); bulkBar.setGravity(Gravity.CENTER_VERTICAL);
        bulkBar.setBackgroundColor(Color.parseColor("#1E293B")); bulkBar.setPadding(dp(10), dp(8), dp(10), dp(8));
        bulkBar.setVisibility(selectMode ? View.VISIBLE : View.GONE);
        Button bAll = miniBtn("All", "#0284C7", "#0369A1", v -> {
            for (int i = 0; i < profiles.length(); i++) {
                JSONObject o = profiles.optJSONObject(i);
                if (o != null && ("All Profiles".equals(currentFolder) || currentFolder.equals(o.optString("folder")))) selectedIds.add(o.optString("id"));
            }
            renderActiveTab();
        });
        Button bNone = miniBtn("None", "#475569", "#334155", v -> { selectedIds.clear(); renderActiveTab(); });
        Button bEditBulk = miniBtn("⚡ Bulk Edit (" + selectedIds.size() + ")", "#00E5FF", "#0284C7", v -> showBulkEditSelectedDialog());
        bEditBulk.setTextColor(Color.BLACK); bEditBulk.setTag("BULK_BTN");
        bulkBar.addView(bAll); bulkBar.addView(bNone); bulkBar.addView(bEditBulk);

        mainScroll = new ScrollView(this);
        mainScroll.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        mainScroll.setOnTouchListener((v, ev) -> {
            if (ev.getAction() == MotionEvent.ACTION_DOWN) {
                if (mainScroll.getScrollY() == 0) { pullStartY = ev.getY(); pulling = true; } else pulling = false;
            } else if (ev.getAction() == MotionEvent.ACTION_UP && pulling) {
                pulling = false;
                if (ev.getY() - pullStartY > dp(85) && mainScroll.getScrollY() == 0) {
                    profiles = ProfileStore.loadProfiles(this); renderActiveTab();
                    Toast.makeText(this, "↻ রিফ্রেশ হয়েছে ✅", Toast.LENGTH_SHORT).show();
                }
            }
            return false;
        });

        contentContainer = new LinearLayout(this);
        contentContainer.setOrientation(LinearLayout.VERTICAL);
        contentContainer.setPadding(dp(12), dp(10), dp(12), dp(22));
        mainScroll.addView(contentContainer);

        bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL); bottomBar.setGravity(Gravity.CENTER_VERTICAL);
        bottomBar.setBackgroundColor(Color.parseColor(bgCard())); bottomBar.setPadding(dp(8), dp(8), dp(8), dp(10));
        if (Build.VERSION.SDK_INT >= 21) bottomBar.setElevation(dp(8));

        bottomBar.addView(navItem("📚\nProfiles", 0));
        bottomBar.addView(navItem("🌐\nProxies", 1));

        Button fabPlus = new Button(this);
        fabPlus.setText("+"); fabPlus.setTextColor(Color.BLACK); fabPlus.setTextSize(24); fabPlus.setTypeface(null, Typeface.BOLD);
        fabPlus.setMinHeight(0); fabPlus.setMinimumHeight(0);
        fabPlus.setBackground(btn3DBox("#00E5FF", "#0284C7", "#7DD3FC", 26));
        if (Build.VERSION.SDK_INT >= 21) fabPlus.setElevation(dp(8));
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(dp(52), dp(52));
        flp.setMargins(dp(6), 0, dp(6), 0); fabPlus.setLayoutParams(flp);
        fabPlus.setOnClickListener(v -> { playClickAnim(v); showCreateMenuDialog(); });
        bottomBar.addView(fabPlus);

        bottomBar.addView(navItem("⚙️\nSettings", 2));
        bottomBar.addView(navItem("🛠️\nTools", 3));

        rootLayout.addView(topBar); rootLayout.addView(bulkBar); rootLayout.addView(mainScroll); rootLayout.addView(bottomBar);
        setContentView(rootLayout);
    }

    private Button miniBtn(String txt, String topHex, String botHex, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(txt); b.setTextColor(Color.WHITE); b.setTextSize(11f); b.setAllCaps(false); b.setTypeface(null, Typeface.BOLD);
        b.setMinHeight(0); b.setMinimumHeight(0); b.setPadding(dp(11), dp(7), dp(11), dp(7));
        b.setBackground(btn3DBox(topHex, botHex, null, 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, dp(6), 0); b.setLayoutParams(lp);
        b.setOnClickListener(v -> { playClickAnim(v); click.onClick(v); });
        return b;
    }

    private LinearLayout navItem(String label, final int tabIdx) {
        boolean act = (activeTab == tabIdx);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL); box.setGravity(Gravity.CENTER);
        box.setBackground(act ? btn3DBox("#1E2E4A", "#0F1829", accent(), 13) : btn3DBox(bgCardTop(), bgCard(), borderCard(), 13));
        box.setPadding(dp(4), dp(7), dp(4), dp(7));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(3), 0, dp(3), 0); box.setLayoutParams(lp);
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
        if (sp.getBoolean("show_motivation", true)) {
            LinearLayout mot = new LinearLayout(this);
            mot.setOrientation(LinearLayout.VERTICAL);
            mot.setBackground(btn3DBox("#1D1042", "#0A172E", "#FF6D00", 16));
            if (Build.VERSION.SDK_INT >= 21) mot.setElevation(dp(6));
            mot.setPadding(dp(13), dp(10), dp(13), dp(10));
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            mlp.setMargins(0, 0, 0, dp(9)); mot.setLayoutParams(mlp);
            TextView mHdr = new TextView(this);
            mHdr.setText("🏆 MISSION 100,000+ BDT • FIREFOX ENGINE 2.1 🔥");
            mHdr.setTextColor(Color.parseColor("#FDE047")); mHdr.setTextSize(spf(11f)); mHdr.setTypeface(null, Typeface.BOLD);
            TextView mQuote = new TextView(this);
            mQuote.setText(MOTIVATIONS[quoteIdx % MOTIVATIONS.length]);
            mQuote.setTextColor(Color.WHITE); mQuote.setTextSize(spf(12.5f)); mQuote.setTypeface(null, Typeface.BOLD);
            mot.addView(mHdr); mot.addView(mQuote);
            mot.setOnClickListener(v -> { playClickAnim(v); quoteIdx = (quoteIdx + 1) % MOTIVATIONS.length; mQuote.setText(MOTIVATIONS[quoteIdx]); });
            contentContainer.addView(mot);
        }

        if (!AppPaths.hasAllFilesAccess()) {
            LinearLayout permBox = new LinearLayout(this);
            permBox.setBackground(btn3DBox("#3B1623", "#240C15", "#F43F5E", 12));
            permBox.setPadding(dp(12), dp(9), dp(12), dp(9));
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            plp.setMargins(0, 0, 0, dp(9)); permBox.setLayoutParams(plp);
            TextView tv = new TextView(this);
            tv.setText("📂 তোমার ফোল্ডারে ব্যাকআপ ও hotpatch সেভ করতে ট্যাপ করে All Files Access দাও!");
            tv.setTextColor(Color.parseColor("#FDA4AF")); tv.setTextSize(11.5f); tv.setTypeface(null, Typeface.BOLD);
            permBox.addView(tv);
            permBox.setOnClickListener(v -> { playClickAnim(v); requestAllFilesPermission(); });
            contentContainer.addView(permBox);
        }

        int liveCnt = 0, deadCnt = 0, ckCnt = 0;
        for (int i = 0; i < profiles.length(); i++) {
            JSONObject o = profiles.optJSONObject(i);
            if (o != null) {
                String st = o.optString("x_status");
                if ("LIVE".equals(st)) liveCnt++; else if ("SUSPENDED".equals(st)) deadCnt++;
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
        sRow.setOrientation(LinearLayout.HORIZONTAL); sRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams srlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        srlp.setMargins(0, 0, 0, dp(9)); sRow.setLayoutParams(srlp);

        EditText etS = new EditText(this);
        etS.setHint("Search name, @user, tag, proxy..."); etS.setText(searchQ);
        etS.setTextColor(Color.parseColor(txtPrimary())); etS.setHintTextColor(Color.parseColor(txtSub()));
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
        bBolt.setText("⚡"); bBolt.setTextColor(Color.BLACK); bBolt.setTextSize(17);
        bBolt.setMinHeight(0); bBolt.setMinimumHeight(0);
        bBolt.setBackground(btn3DBox("#FDE047", "#D97706", null, 12));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(44), dp(42));
        blp.setMargins(dp(7), 0, 0, 0); bBolt.setLayoutParams(blp);
        bBolt.setOnClickListener(v -> { playClickAnim(v); showQuickPowerMenu(); });
        sRow.addView(etS); sRow.addView(bBolt);
        contentContainer.addView(sRow);

        HorizontalScrollView fScr = new HorizontalScrollView(this);
        fScr.setHorizontalScrollBarEnabled(false);
        LinearLayout fStrip = new LinearLayout(this);
        fStrip.setOrientation(LinearLayout.HORIZONTAL); fStrip.setPadding(0, 0, 0, dp(10));
        for (final String f : folders) {
            boolean act = f.equals(currentFolder);
            Button pb = new Button(this);
            pb.setText(f); pb.setTextColor(act ? Color.BLACK : Color.parseColor(txtPrimary()));
            pb.setTextSize(11.5f); pb.setAllCaps(false); pb.setTypeface(null, Typeface.BOLD);
            pb.setMinHeight(0); pb.setMinimumHeight(0); pb.setPadding(dp(14), dp(7), dp(14), dp(7));
            pb.setBackground(act ? btn3DBox("#00E5FF", "#0284C7", null, 20) : btn3DBox(bgCardTop(), bgCard(), borderCard(), 20));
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
        cardsHost.setTag("CARDS_HOST"); cardsHost.setOrientation(LinearLayout.VERTICAL);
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
            final String px = p.optString("proxy", "");
            final String tok = p.optString("auth_token", ProfileStore.extractAuthTokenFromHeader(p.optString("cookies_header")));
            if (!searchQ.isEmpty() && !name.toLowerCase().contains(searchQ) && !u.toLowerCase().contains(searchQ) && !tag.toLowerCase().contains(searchQ)) continue;

            boolean running = SessionManager.isRunning(pid);
            SessionManager.ActiveProfileSession runSes = SessionManager.getRunning(pid);
            String st = p.optString("x_status", "NEW");
            String statusColor = "LIVE".equals(st) ? "#10B981" : ("SUSPENDED".equals(st) ? "#EF4444" : "#00E5FF");
            boolean isSel = selectedIds.contains(pid);

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            String[] neonPalette = {"#00E5FF", "#A855F7", "#00E676", "#F59E0B", "#EC4899", "#38BDF8"};
            String neonStroke = isSel ? "#FACC15" : (running ? "#00E676" : neonPalette[i % neonPalette.length]);
            card.setBackground(card3DBox(neonStroke, cardRadius));
            if (Build.VERSION.SDK_INT >= 21) card.setElevation(dp(running ? 8 : 4));
            card.setPadding(dp(11), dp(padV), dp(10), dp(padV));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.setMargins(0, 0, 0, dp(10)); card.setLayoutParams(clp);

            LinearLayout topRow = new LinearLayout(this);
            topRow.setOrientation(LinearLayout.HORIZONTAL); topRow.setGravity(Gravity.CENTER_VERTICAL);

            if (selectMode) {
                CheckBox cb = new CheckBox(this); cb.setChecked(isSel);
                cb.setOnCheckedChangeListener((b, ch) -> {
                    if (ch) selectedIds.add(pid); else selectedIds.remove(pid);
                    Button bb = bulkBar.findViewWithTag("BULK_BTN");
                    if (bb != null) bb.setText("⚡ Bulk Edit (" + selectedIds.size() + ")");
                });
                topRow.addView(cb);
            } else {
                TextView icon = new TextView(this);
                icon.setText(running ? "🟢" : (p.optBoolean("pinned", false) ? "📌" : "🦊"));
                icon.setTextSize(19); icon.setGravity(Gravity.CENTER);
                icon.setBackground(btn3DBox("#1B2840", "#0C1322", statusColor, 13));
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(42), dp(42));
                ilp.setMargins(0, 0, dp(10), 0); icon.setLayoutParams(ilp);
                topRow.addView(icon);
            }

            LinearLayout mid = new LinearLayout(this);
            mid.setOrientation(LinearLayout.VERTICAL);
            mid.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvTitle = new TextView(this);
            tvTitle.setText(name + (tag.isEmpty() ? "" : " [" + tag + "]"));
            tvTitle.setTextColor(Color.parseColor(txtPrimary())); tvTitle.setTextSize(spf(13.5f)); tvTitle.setTypeface(null, Typeface.BOLD); tvTitle.setSingleLine(true);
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
            tvMeta.setTextSize(spf(10.8f)); tvMeta.setSingleLine(true);
            mid.addView(tvMeta);
            topRow.addView(mid);

            if (running) {
                Button bOpen = new Button(this);
                bOpen.setText("OPEN"); bOpen.setTextColor(Color.parseColor("#0B0F17"));
                bOpen.setTextSize(11); bOpen.setTypeface(null, Typeface.BOLD); bOpen.setAllCaps(false);
                bOpen.setMinHeight(0); bOpen.setMinimumHeight(0); bOpen.setPadding(dp(12), dp(9), dp(12), dp(9));
                bOpen.setBackground(btn3DBox("#FFFFFF", "#DCE6F2", "#00E676", 12));
                LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(38));
                olp.setMargins(dp(5), 0, dp(5), 0); bOpen.setLayoutParams(olp);
                bOpen.setOnClickListener(v -> { playClickAnim(v); launchProfileDirect(idx); });

                Button bStop = new Button(this);
                bStop.setText("■"); bStop.setTextColor(Color.WHITE); bStop.setTextSize(15); bStop.setTypeface(null, Typeface.BOLD);
                bStop.setMinHeight(0); bStop.setMinimumHeight(0); bStop.setBackground(btn3DBox("#F43F5E", "#BE123C", null, 10));
                LinearLayout.LayoutParams stlp = new LinearLayout.LayoutParams(dp(38), dp(38));
                stlp.setMargins(0, 0, dp(4), 0); bStop.setLayoutParams(stlp);
                bStop.setOnClickListener(v -> { playClickAnim(v); SessionManager.stopProfile(this, pid); renderActiveTab(); });
                topRow.addView(bOpen); topRow.addView(bStop);
            } else {
                Button bPlay = new Button(this);
                bPlay.setText("▶"); bPlay.setTextColor(Color.BLACK); bPlay.setTextSize(14);
                bPlay.setMinHeight(0); bPlay.setMinimumHeight(0);
                bPlay.setBackground(btn3DBox("#00E5FF", "#0284C7", "#7DD3FC", 20));
                LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(dp(40), dp(40));
                plp.setMargins(dp(6), 0, dp(4), 0); bPlay.setLayoutParams(plp);
                bPlay.setOnClickListener(v -> { playClickAnim(v); launchProfileWithBackupGuard(idx); });
                topRow.addView(bPlay);
            }

            Button bMenu = new Button(this);
            bMenu.setText("⋮"); bMenu.setTextColor(Color.parseColor(txtPrimary())); bMenu.setTextSize(17);
            bMenu.setMinHeight(0); bMenu.setMinimumHeight(0);
            bMenu.setBackground(btn3DBox("#1B2840", "#0F172A", borderCard(), 10));
            bMenu.setLayoutParams(new LinearLayout.LayoutParams(dp(32), dp(38)));
            bMenu.setOnClickListener(v -> { playClickAnim(v); showProfileMenu(idx); });
            topRow.addView(bMenu);
            card.addView(topRow);

            LinearLayout chips = new LinearLayout(this);
            chips.setOrientation(LinearLayout.HORIZONTAL); chips.setPadding(0, dp(7), 0, 0);
            chips.addView(quickChip(u.isEmpty() ? "@No-User" : ("@" + u + " 📋"), u.isEmpty() ? txtSub() : "#38BDF8", v -> copyClip("Username", u)));
            chips.addView(quickChip(tok.isEmpty() ? "🔑 No Auth" : ("🔑 " + (tok.length() > 8 ? tok.substring(0, 8) + ".. 📋" : tok + " 📋")), tok.isEmpty() ? txtSub() : "#F59E0B", v -> copyClip("auth_token", tok.isEmpty() ? "" : ("auth_token=" + tok + ";"))));
            chips.addView(quickChip("📋 Info & Vault", accent(), v -> showProfileVaultDialog(idx)));
            card.addView(chips);

            card.setOnLongClickListener(v -> { selectMode = true; selectedIds.add(pid); buildRootShell(); renderActiveTab(); return true; });
            host.addView(card);
        }
    }

    private TextView quickChip(String label, String txtColor, View.OnClickListener click) {
        TextView tv = new TextView(this);
        tv.setText(label); tv.setTextColor(Color.parseColor(txtColor)); tv.setTextSize(10.2f); tv.setTypeface(null, Typeface.BOLD); tv.setSingleLine(true);
        tv.setBackground(btn3DBox("#19263D", "#0E1626", borderCard(), 8)); tv.setPadding(dp(8), dp(5), dp(8), dp(5));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, dp(6), 0); tv.setLayoutParams(lp);
        tv.setOnClickListener(v -> { playClickAnim(v); click.onClick(v); });
        return tv;
    }

    private void showRunningManagerDialog() {
        int cnt = SessionManager.getRunningCount();
        if (cnt == 0) { Toast.makeText(this, "কোনো প্রোফাইল চালু নেই!", Toast.LENGTH_SHORT).show(); return; }
        new AlertDialog.Builder(this).setTitle("🟢 Running (" + cnt + ")")
            .setPositiveButton("■ Stop ALL", (d, w) -> { SessionManager.stopAll(this); renderActiveTab(); })
            .setNegativeButton("Close", null).show();
    }

    private void launchProfileWithBackupGuard(final int idx) {
        if (ProfileStore.getUnsyncedExits(this) >= ProfileStore.getBackupGuardLimit(this)) showBackupChoiceDialog(() -> launchProfileDirect(idx));
        else launchProfileDirect(idx);
    }

    private void showBackupChoiceDialog(final Runnable continueAction) {
        AlertDialog.Builder b = new AlertDialog.Builder(this)
            .setTitle("💾 ব্যাকআপ ওয়ার্নিং (" + ProfileStore.getUnsyncedExits(this) + " exits)")
            .setPositiveButton("☁️ Firebase", (d, w) -> new Thread(() -> {
                try { final String r = ProfileStore.syncToFirebase(this, true); handler.post(() -> { Toast.makeText(this, r, Toast.LENGTH_LONG).show(); if (continueAction != null) continueAction.run(); }); }
                catch (Exception e) { handler.post(() -> Toast.makeText(this, "Err: " + e.getMessage(), Toast.LENGTH_LONG).show()); }
            }).start())
            .setNeutralButton("🗜️ ZIP", (d, w) -> {
                try { File f = ProfileStore.createFullZipBackup(this); Toast.makeText(this, "Saved: " + f.getName(), Toast.LENGTH_LONG).show(); if (continueAction != null) continueAction.run(); }
                catch (Exception e) { Toast.makeText(this, "Err: " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
            });
        if (continueAction != null) b.setNegativeButton("⏭️ Skip", (d, w) -> { ProfileStore.resetUnsyncedExits(this); continueAction.run(); });
        else b.setNegativeButton("Close", null);
        b.show();
    }

    private void launchProfileDirect(int idx) {
        try {
            JSONObject p = profiles.getJSONObject(idx);
            p.put("last_open", ProfileStore.bdTime()); profiles.put(idx, p); ProfileStore.saveProfiles(this, profiles);
            int maxOpen = sp.getInt("max_open_profiles", 5);
            if (!SessionManager.isRunning(p.optString("id")) && SessionManager.getRunningCount() >= maxOpen) {
                Toast.makeText(this, "⚠️ Max " + maxOpen + "টি প্রোফাইল চালু লিমিট! আগে ১টা ■ দিয়ে বন্ধ করো (Settings-এ লিমিট বাড়াও)", Toast.LENGTH_LONG).show();
                return;
            }
            Intent in = new Intent(this, BrowserActivity.class);
            in.setData(Uri.parse("antibsr://profile/" + p.optString("id")));
            in.addFlags(Intent.FLAG_ACTIVITY_NEW_DOCUMENT | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            in.putExtra("profile_json", p.toString()); startActivity(in);
        } catch (Exception e) { ProfileStore.logBug(this, "OPEN_ERR", e.toString()); }
    }

    private LinearLayout statCard(String big, String lbl, String color) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL); c.setBackground(card3DBox(borderCard(), 12)); c.setPadding(dp(9), dp(8), dp(9), dp(8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(2), 0, dp(2), 0); c.setLayoutParams(lp);
        TextView t1 = new TextView(this); t1.setText(big); t1.setTextColor(Color.parseColor(color)); t1.setTextSize(17); t1.setTypeface(null, Typeface.BOLD);
        TextView t2 = new TextView(this); t2.setText(lbl); t2.setTextColor(Color.parseColor(txtSub())); t2.setTextSize(10f);
        c.addView(t1); c.addView(t2); return c;
    }

    private void renderProxiesTab() {
        LinearLayout btns = new LinearLayout(this); btns.setOrientation(LinearLayout.HORIZONTAL);
        Button bAdd = miniBtn("+ Add Proxies", "#00E5FF", "#0284C7", v -> {
            final EditText et = new EditText(this); et.setHint("ip:port:user:pass (1 per line)"); et.setMinLines(4);
            new AlertDialog.Builder(this).setTitle("Add Proxies").setView(et).setPositiveButton("Save", (d, w) -> {
                for (String line : et.getText().toString().split("\n")) { String s = line.trim(); if (!s.isEmpty()) proxies.put(s); }
                ProfileStore.saveProxies(this, proxies); renderActiveTab();
            }).setNegativeButton("Cancel", null).show();
        });
        bAdd.setTextColor(Color.BLACK);
        btns.addView(bAdd); btns.addView(miniBtn("📡 Check SIM IP Diff", "#10B981", "#059669", v -> runIpDiffChecker("")));
        contentContainer.addView(btns);

        for (int i = 0; i < proxies.length(); i++) {
            final int pi = i; final String px = proxies.optString(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(card3DBox(borderCard(), 12)); row.setPadding(dp(10), dp(9), dp(8), dp(9));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, dp(7), 0, 0); row.setLayoutParams(lp);
            TextView t = new TextView(this); t.setText((i + 1) + ". " + px); t.setTextColor(Color.parseColor(txtPrimary())); t.setTextSize(11.5f);
            t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(t); row.addView(miniBtn("Ping", "#10B981", "#059669", v -> runIpDiffChecker(px)));
            row.addView(miniBtn("🗑️", "#F43F5E", "#BE123C", v -> { proxies.remove(pi); ProfileStore.saveProxies(this, proxies); renderActiveTab(); }));
            contentContainer.addView(row);
        }
    }

    private void runIpDiffChecker(final String px) {
        Toast.makeText(this, "Checking IP...", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            final JSONObject res = IdentityGenerator.fetchIpDetails(px);
            handler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (!res.optBoolean("ok")) { new AlertDialog.Builder(this).setTitle("🔴 Failed").setMessage(res.optString("err")).setPositiveButton("OK", null).show(); return; }
                String curIp = res.optString("ip"), prevIp = sp.getString("last_checked_ip", ""), diff = "";
                if (px.isEmpty()) {
                    diff = prevIp.isEmpty() ? "\n🆕 Saved!" : (prevIp.equals(curIp) ? "\n⚠️ IP Same! Toggle Airplane Mode." : "\n✅ IP Changed (" + prevIp + " → " + curIp + ")");
                    sp.edit().putString("last_checked_ip", curIp).apply();
                }
                new AlertDialog.Builder(this).setTitle("📡 IP Status").setMessage("🟢 " + res.optLong("ms") + "ms\nIP: " + curIp + "\n" + res.optString("city") + ", " + res.optString("country") + "\nISP: " + res.optString("isp") + diff).setPositiveButton("OK", null).show();
            });
        }).start();
    }

    private void renderSettingsTab() {
        contentContainer.addView(actionCard("🌐 Master Global Stealth (Apply to ALL)", "Unique Updated Firefox UA, WebRTC, AdBlock & Start URL", v -> showMasterGlobalDialog()));
        contentContainer.addView(actionCard("📂 Folder & Hot-Patch Paths", AppPaths.getWorkspaceDir(this).getAbsolutePath(), v -> showPathsDialog()));
        contentContainer.addView(actionCard("🎨 3D UI, Sound & Motivation Studio", "Themes, Accent, Click Sound & Motivation Panel", v -> showUiCustomizerDialog()));
        contentContainer.addView(actionCard("📜 Unlimited Global Auto-Scripts (Card Manager)", "৫০/১০০/২০০+ কাস্টম স্ক্রিপ্ট কার্ড আকারে অ্যাড ও অন/অফ করো (সব প্রোফাইলে চলবে)", v -> showGlobalScriptsManager()));
        contentContainer.addView(actionCard("🤖 Online AI Setup (Gemini / OpenAI / Groq)", "একবার API Key সেট করলে সব প্রোফাইলের ডকে Online AI চলবে", v -> showAiApiSettings()));
        contentContainer.addView(actionCard("⚡ Backup Guard, Max Windows & Firebase", "৫ অ্যাকাউন্ট লিমিট, আলাদা উইন্ডো লিমিট ও Firebase Cloud", v -> showEngineSettings()));
        contentContainer.addView(actionCard("☁️ Firebase Cloud Sync", "Upload / Restore Profiles", v -> showFirebaseSyncDialog()));
        contentContainer.addView(actionCard("🗜️ Full ZIP Backup & Restore", "Export / Import ZIP", v -> showZipBackupDialog()));
    }

    private void renderToolsTab() {
        contentContainer.addView(actionCard("📥 Bulk Import Cookies / Accounts", "100+ lines auth_token or user:pass:email:token", v -> showBulkCookieImportDialog()));
        contentContainer.addView(actionCard("🔖 Bookmarklet Vault (" + bookmarklets.length() + ")", "Includes your exact 🚀V2 X-Card Poster", v -> showBookmarkletsManager()));
        contentContainer.addView(actionCard("🔍 4-API X Live Checker", "Check LIVE vs SUSPENDED", v -> run4ApiXChecker(null)));
        contentContainer.addView(actionCard("📄 Export All to CSV (Google Sheets)", "Export credentials & tokens", v -> exportCsvList(null)));
        contentContainer.addView(actionCard("🗑️ Trash Bin (" + trash.length() + ")", "Restore or Empty Trash", v -> showTrashDialog()));
        contentContainer.addView(actionCard("🩺 Auto Bug Solver (1-Tap Self-Heal)", "নষ্ট প্রোফাইল, ফাঁকা UA, আটকে যাওয়া সেশন ও ব্যাটারি অপ্টিমাইজেশন অটো ফিক্স করো", v -> runAutoBugSolver()));
        contentContainer.addView(actionCard("🔋 Background Power Mode (No Crash)", "ফোন যেন ব্যাকগ্রাউন্ডে ব্রাউজার কিল না করে (অন করা মাস্ট!)", v -> requestBatteryIgnore()));
    }

    private LinearLayout actionCard(String title, String sub, View.OnClickListener click) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL); c.setBackground(card3DBox(borderCard(), cardRadius)); c.setPadding(dp(14), dp(13), dp(14), dp(13));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(9)); c.setLayoutParams(lp);
        TextView t1 = new TextView(this); t1.setText(title); t1.setTextColor(Color.parseColor(txtPrimary())); t1.setTextSize(spf(13.5f)); t1.setTypeface(null, Typeface.BOLD);
        TextView t2 = new TextView(this); t2.setText(sub); t2.setTextColor(Color.parseColor(txtSub())); t2.setTextSize(spf(11f));
        c.addView(t1); c.addView(t2); c.setOnClickListener(v -> { playClickAnim(v); click.onClick(v); });
        return c;
    }

    private void showMasterGlobalDialog() {
        ScrollView sv = new ScrollView(this);
        LinearLayout lay = new LinearLayout(this); lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(16), dp(12), dp(16), dp(12));
        final Spinner spPre = new Spinner(this);
        spPre.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, new String[]{"🎲 Unique Updated Firefox UA (Recommended)", "🔄 Fresh Random Firefox UA Rotate"}));
        final EditText etUrl = mkEdit("Start URL", sp.getString("global_start_url", "https://x.com"));
        final CheckBox cbW = new CheckBox(this); cbW.setText("Block WebRTC Leak"); cbW.setChecked(sp.getBoolean("global_webrtc_off", true));
        final CheckBox cbA = new CheckBox(this); cbA.setText("Built-in AdBlock"); cbA.setChecked(sp.getBoolean("global_adblock", false));
        final CheckBox cbD = new CheckBox(this); cbD.setText("Floating 2.1 Dock"); cbD.setChecked(sp.getBoolean("global_dock_on", true));
        lay.addView(spPre); lay.addView(etUrl); lay.addView(cbW); lay.addView(cbA); lay.addView(cbD); sv.addView(lay);
        new AlertDialog.Builder(this).setTitle("🌐 Master Global Control").setView(sv).setPositiveButton("Apply All", (d, w) -> {
            String mode = "custom";
            sp.edit().putString("global_start_url", etUrl.getText().toString().trim()).putBoolean("global_webrtc_off", cbW.isChecked()).putBoolean("global_adblock", cbA.isChecked()).putBoolean("global_dock_on", cbD.isChecked()).apply();
            int c = ProfileStore.applyMasterGlobalToAll(this, mode, cbD.isChecked(), etUrl.getText().toString().trim(), false);
            profiles = ProfileStore.loadProfiles(this); renderActiveTab(); Toast.makeText(this, c + " profiles updated ✅", Toast.LENGTH_SHORT).show();
        }).setNegativeButton("Cancel", null).show();
    }

    private void showPathsDialog() {
        LinearLayout lay = new LinearLayout(this); lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(16), dp(12), dp(16), dp(12));
        final EditText etWs = mkEdit("Workspace Folder", sp.getString("path_workspace", AppPaths.DEFAULT_FOLDER));
        final EditText etDl = mkEdit("Downloads Subfolder", sp.getString("path_download_sub", "AntiBSR_Downloads"));
        Button bP = new Button(this); bP.setText("📂 Grant All Files Access"); bP.setOnClickListener(v -> requestAllFilesPermission());
        lay.addView(bP); lay.addView(etWs); lay.addView(etDl);
        new AlertDialog.Builder(this).setTitle("📂 Paths").setView(lay).setPositiveButton("Save", (d, w) -> {
            sp.edit().putString("path_workspace", etWs.getText().toString().trim()).putString("path_download_sub", etDl.getText().toString().trim()).apply();
            AppPaths.getHotPatchFile(this);
        if (!sp.getBoolean("asked_battery_once", false)) { sp.edit().putBoolean("asked_battery_once", true).apply(); requestBatteryIgnore(); } renderActiveTab();
        }).setNegativeButton("Cancel", null).show();
    }

    private void showProfileVaultDialog(final int idx) {
        try {
            final JSONObject p = profiles.getJSONObject(idx);
            ScrollView sv = new ScrollView(this);
            LinearLayout lay = new LinearLayout(this); lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(14), dp(10), dp(14), dp(10));
            String u = p.optString("x_user", ""), pw = p.optString("x_pass", ""), em = p.optString("x_email", ""), dob = p.optString("dob", "");
            String hdr = p.optString("cookies_header", ""), jsn = p.optString("cookies_json", "[]");
            String tok = p.optString("auth_token", ProfileStore.extractAuthTokenFromHeader(hdr));

            lay.addView(copyRowView("👤 User", u.isEmpty() ? "(খালি)" : "@" + u, u));
            lay.addView(copyRowView("🔒 Pass", pw.isEmpty() ? "(খালি)" : pw, pw));
            lay.addView(copyRowView("📧 Mail", em.isEmpty() ? "(খালি)" : em, em));
            lay.addView(copyRowView("🎂 DOB", dob.isEmpty() ? "(খালি)" : dob, dob));
            lay.addView(copyRowView("🔑 Token", tok.isEmpty() ? "(খালি)" : tok, tok));

            LinearLayout br = new LinearLayout(this); br.setOrientation(LinearLayout.HORIZONTAL); br.setPadding(0, dp(6), 0, dp(6));
            br.addView(miniBtn("📋 Header", "#10B981", "#059669", v -> copyClip("Header", hdr)));
            br.addView(miniBtn("🍪 JSON", "#38BDF8", "#0284C7", v -> copyClip("JSON", jsn)));
            lay.addView(br);

            final EditText etCk = mkEdit("Cookies", hdr.isEmpty() ? jsn : hdr); etCk.setMinLines(4); lay.addView(etCk);
            sv.addView(lay);
            new AlertDialog.Builder(this).setTitle("📋 Vault: " + p.optString("name")).setView(sv).setPositiveButton("Save", (d, w) -> {
                try {
                    String val = etCk.getText().toString().trim();
                    if (val.startsWith("[")) p.put("cookies_json", val);
                    else if (!val.contains("=") && val.length() >= 28) { p.put("auth_token", val); p.put("cookies_header", "auth_token=" + val); }
                    else { p.put("cookies_header", val); String ex = ProfileStore.extractAuthTokenFromHeader(val); if (!ex.isEmpty()) p.put("auth_token", ex); }
                    profiles.put(idx, p); ProfileStore.saveProfiles(this, profiles); renderActiveTab();
                } catch (Exception ignored) {}
            }).setNegativeButton("Close", null).show();
        } catch (Exception ignored) {}
    }

    private LinearLayout copyRowView(final String label, String display, final String rawVal) {
        LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(8), dp(6), dp(6), dp(6)); row.setBackground(btn3DBox("#1B2840", "#111A2B", "#243247", 9));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(5)); row.setLayoutParams(lp);
        TextView tv = new TextView(this); tv.setText(label + ": " + display); tv.setTextColor(Color.WHITE); tv.setTextSize(11.5f); tv.setSingleLine(true);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Button b = miniBtn("📋 Copy", "#34FA92", "#00C853", v -> copyClip(label, rawVal)); b.setTextColor(Color.BLACK);
        row.addView(tv); row.addView(b); return row;
    }

    private void showProfileMenu(final int idx) {
        final JSONObject p = profiles.optJSONObject(idx); if (p == null) return;
        String[] opts = {"▶ Launch / Open", "📋 Account & Cookie Vault", "🎭 Rotate Firefox UA", "🛠️ Edit Profile", "🎲 Offline AI Identity", "📌 Pin/Unpin", "🗑️ Trash"};
        new AlertDialog.Builder(this).setTitle(p.optString("name")).setItems(opts, (d, w) -> {
            if (w == 0) launchProfileWithBackupGuard(idx);
            else if (w == 1) showProfileVaultDialog(idx);
            else if (w == 2) {
                try { p.put("fp_mode", "custom"); p.put("ua", ProfileStore.generateRandomFirefoxUA()); profiles.put(idx, p); ProfileStore.saveProfiles(this, profiles); renderActiveTab(); Toast.makeText(this, "UA Rotated ✅", Toast.LENGTH_SHORT).show(); } catch (Exception ignored) {}
            } else if (w == 3) showDeepProfileEditor(idx);
            else if (w == 4) {
                try {
                    JSONObject id = IdentityGenerator.generateOfflineIdentity();
                    p.put("x_user", id.optString("x_user")); p.put("x_email", id.optString("x_email")); p.put("x_pass", id.optString("x_pass")); p.put("dob", id.optString("dob"));
                    profiles.put(idx, p); ProfileStore.saveProfiles(this, profiles); renderActiveTab(); Toast.makeText(this, "Offline AI Identity Saved ✅", Toast.LENGTH_SHORT).show();
                } catch (Exception ignored) {}
            } else if (w == 5) {
                try { p.put("pinned", !p.optBoolean("pinned", false)); profiles.put(idx, p); profiles = ProfileStore.organizeFolder(profiles, "All Profiles", "X-ID-#"); ProfileStore.saveProfiles(this, profiles); renderActiveTab(); } catch (Exception ignored) {}
            } else if (w == 6) { SessionManager.stopProfile(this, p.optString("id")); trash.put(p); profiles.remove(idx); ProfileStore.saveTrash(this, trash); ProfileStore.saveProfiles(this, profiles); renderActiveTab(); }
        }).show();
    }

    private void showDeepProfileEditor(final int idx) {
        try {
            final JSONObject p = profiles.getJSONObject(idx);
            ScrollView sv = new ScrollView(this);
            LinearLayout lay = new LinearLayout(this); lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(16), dp(12), dp(16), dp(12));
            final EditText etN = mkEdit("Name", p.optString("name")), etF = mkEdit("Folder", p.optString("folder", "Twitter All Account")), etT = mkEdit("Tag", p.optString("tag"));
            final EditText etU = mkEdit("Username", p.optString("x_user")), etE = mkEdit("Email", p.optString("x_email")), etP = mkEdit("Pass", p.optString("x_pass")), etD = mkEdit("DOB", p.optString("dob"));
            final EditText etPx = mkEdit("Proxy", p.optString("proxy")), etUa = mkEdit("UA", p.optString("ua", ProfileStore.generateRandomFirefoxUA()));
            lay.addView(etN); lay.addView(etF); lay.addView(etT); lay.addView(etU); lay.addView(etE); lay.addView(etP); lay.addView(etD); lay.addView(etPx); lay.addView(etUa); sv.addView(lay);
            new AlertDialog.Builder(this).setTitle("Edit Profile").setView(sv).setPositiveButton("Save", (d, w) -> {
                try {
                    p.put("name", etN.getText().toString().trim()); p.put("folder", etF.getText().toString().trim()); p.put("tag", etT.getText().toString().trim());
                    p.put("x_user", etU.getText().toString().trim().replace("@", "")); p.put("x_email", etE.getText().toString().trim());
                    p.put("x_pass", etP.getText().toString().trim()); p.put("dob", etD.getText().toString().trim());
                    p.put("proxy", etPx.getText().toString().trim()); p.put("ua", etUa.getText().toString().trim());
                    profiles.put(idx, p); ProfileStore.saveProfiles(this, profiles); renderActiveTab();
                } catch (Exception ignored) {}
            }).setNegativeButton("Cancel", null).show();
        } catch (Exception ignored) {}
    }

    private EditText mkEdit(String hint, String val) { EditText et = new EditText(this); et.setHint(hint); et.setText(val); et.setTextSize(12.5f); return et; }

    private void showBulkEditSelectedDialog() {
        if (selectedIds.isEmpty()) return;
        String[] actions = {"🌐 Assign Proxies", "🎲 Rotate Firefox UA", "📁 Move Folder", "🔍 4-API Check", "📄 Export CSV", "🗑️ Move to Trash", "🍪 Bulk Assign auth_token", "🔗 Bulk Start URL", "📌 Bulk Pin/Unpin", "🔄 Bulk Deep Clear & Rotate UA"};
        new AlertDialog.Builder(this).setTitle("⚡ Bulk Edit (" + selectedIds.size() + ")").setItems(actions, (d, w) -> {
            if (w == 0) {
                final EditText et = new EditText(this); et.setHint("1 proxy per line"); et.setMinLines(4);
                new AlertDialog.Builder(this).setTitle("Assign Proxies").setView(et).setPositiveButton("Apply", (d2, w2) -> {
                    String[] lines = et.getText().toString().trim().split("\n"); int k = 0;
                    for (int i = 0; i < profiles.length(); i++) { JSONObject o = profiles.optJSONObject(i); if (o != null && selectedIds.contains(o.optString("id"))) { try { o.put("proxy", lines.length > 0 ? lines[k++ % lines.length].trim() : ""); } catch (Exception ignored) {} } }
                    ProfileStore.saveProfiles(this, profiles); renderActiveTab();
                }).show();
            } else if (w == 1) {
                for (int i = 0; i < profiles.length(); i++) { JSONObject o = profiles.optJSONObject(i); if (o != null && selectedIds.contains(o.optString("id"))) { try { o.put("fp_mode", "custom"); o.put("ua", ProfileStore.generateRandomFirefoxUA()); } catch (Exception ignored) {} } }
                ProfileStore.saveProfiles(this, profiles); renderActiveTab(); Toast.makeText(this, "UAs Rotated ✅", Toast.LENGTH_SHORT).show();
            } else if (w == 2) {
                final EditText et = mkEdit("Folder", "");
                new AlertDialog.Builder(this).setTitle("Move Folder").setView(et).setPositiveButton("Apply", (d2, w2) -> {
                    String f = et.getText().toString().trim();
                    for (int i = 0; i < profiles.length(); i++) { JSONObject o = profiles.optJSONObject(i); if (o != null && selectedIds.contains(o.optString("id"))) { try { o.put("folder", f); } catch (Exception ignored) {} } }
                    if (!f.isEmpty() && !folders.contains(f)) { folders.add(f); saveFolders(); }
                    ProfileStore.saveProfiles(this, profiles); renderActiveTab();
                }).show();
            } else if (w == 3) run4ApiXChecker(new HashSet<>(selectedIds));
            else if (w == 4) {
                List<JSONObject> picked = new ArrayList<>();
                for (int i = 0; i < profiles.length(); i++) { JSONObject o = profiles.optJSONObject(i); if (o != null && selectedIds.contains(o.optString("id"))) picked.add(o); }
                exportCsvList(picked);
            } else if (w == 5) {
                JSONArray keep = new JSONArray();
                for (int i = 0; i < profiles.length(); i++) { JSONObject o = profiles.optJSONObject(i); if (o != null && selectedIds.contains(o.optString("id"))) { SessionManager.stopProfile(this, o.optString("id")); trash.put(o); } else if (o != null) keep.put(o); }
                profiles = keep; selectedIds.clear(); ProfileStore.saveProfiles(this, profiles); ProfileStore.saveTrash(this, trash); renderActiveTab();
            } else if (w == 6) {
                final EditText et = new EditText(this); et.setHint("Paste auth_token (1 per line)"); et.setMinLines(4);
                new AlertDialog.Builder(this).setTitle("🍪 Bulk Assign Cookies").setView(et).setPositiveButton("Apply", (d2, w2) -> {
                    String[] lines = et.getText().toString().trim().split("\n"); int k = 0;
                    for (int i = 0; i < profiles.length(); i++) { JSONObject o = profiles.optJSONObject(i); if (o != null && selectedIds.contains(o.optString("id")) && k < lines.length) { try { String t = lines[k++].trim().replace("auth_token=", "").replace(";", ""); o.put("auth_token", t); o.put("cookies_header", "auth_token=" + t + ";"); } catch (Exception ignored) {} } }
                    ProfileStore.saveProfiles(this, profiles); renderActiveTab(); Toast.makeText(this, "Bulk Cookies Saved ✅", Toast.LENGTH_SHORT).show();
                }).show();
            } else if (w == 7) {
                final EditText et = mkEdit("Start URL (e.g. https://x.com)", "https://x.com");
                new AlertDialog.Builder(this).setTitle("🔗 Bulk Start URL").setView(et).setPositiveButton("Apply", (d2, w2) -> {
                    String u = et.getText().toString().trim();
                    for (int i = 0; i < profiles.length(); i++) { JSONObject o = profiles.optJSONObject(i); if (o != null && selectedIds.contains(o.optString("id"))) { try { o.put("start_url", u); } catch (Exception ignored) {} } }
                    ProfileStore.saveProfiles(this, profiles); renderActiveTab();
                }).show();
            }
        }).show();
    }

    private void showUiCustomizerDialog() {
        LinearLayout lay = new LinearLayout(this); lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(16), dp(12), dp(16), dp(12));
        final Spinner spTh = new Spinner(this);
        spTh.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, new String[]{"Firefox Dark Cyan", "OLED Black", "Midnight Blue", "Cyber Purple", "Clean Light"}));
        spTh.setSelection(themeIdx);
        final CheckBox cbSnd = new CheckBox(this); cbSnd.setText("🔊 Button Click Sound"); cbSnd.setChecked(sp.getBoolean("ui_sound", true));
        final CheckBox cbVib = new CheckBox(this); cbVib.setText("📳 Haptic Vibration Feedback"); cbVib.setChecked(sp.getBoolean("ui_vibrate", true));
        final CheckBox cbMot = new CheckBox(this); cbMot.setText("🔥 Power Motivation Panel"); cbMot.setChecked(sp.getBoolean("show_motivation", true));
        final CheckBox cbFullCk = new CheckBox(this); cbFullCk.setText("🍪 Full Cookies Mode (OFF = auth_token=xxxx; only)"); cbFullCk.setChecked(sp.getBoolean("full_cookies_mode", false));
        lay.addView(spTh); lay.addView(cbSnd); lay.addView(cbVib); lay.addView(cbMot); lay.addView(cbFullCk);
        new AlertDialog.Builder(this).setTitle("🎨 UI Studio").setView(lay).setPositiveButton("Apply", (d, w) -> {
            themeIdx = spTh.getSelectedItemPosition();
            sp.edit().putInt("ui_theme", themeIdx).putBoolean("ui_sound", cbSnd.isChecked()).putBoolean("ui_vibrate", cbVib.isChecked()).putBoolean("show_motivation", cbMot.isChecked()).putBoolean("full_cookies_mode", cbFullCk.isChecked()).apply();
            buildRootShell(); renderActiveTab();
        }).setNegativeButton("Cancel", null).show();
    }

    private void showBookmarkletsManager() {
        String[] items = new String[bookmarklets.length() + 1]; items[0] = "➕ Add New Bookmarklet";
        for (int i = 0; i < bookmarklets.length(); i++) items[i + 1] = "🔖 " + bookmarklets.optJSONObject(i).optString("name");
        new AlertDialog.Builder(this).setTitle("🔖 Bookmarklets").setItems(items, (d, w) -> editBookmarkletDialog(w == 0 ? -1 : w - 1)).show();
    }

    private void editBookmarkletDialog(final int idx) {
        LinearLayout lay = new LinearLayout(this); lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(16), dp(12), dp(16), dp(12));
        JSONObject cur = idx >= 0 ? bookmarklets.optJSONObject(idx) : null;
        final EditText etN = mkEdit("Name", cur != null ? cur.optString("name") : ""), etC = mkEdit("javascript:...", cur != null ? cur.optString("code") : "");
        etC.setMinLines(4); lay.addView(etN); lay.addView(etC);
        AlertDialog.Builder b = new AlertDialog.Builder(this).setTitle("Bookmarklet").setView(lay).setPositiveButton("Save", (d, w) -> {
            try { JSONObject o = new JSONObject().put("name", etN.getText().toString().trim()).put("code", etC.getText().toString().trim()); if (idx >= 0) bookmarklets.put(idx, o); else bookmarklets.put(o); ProfileStore.saveBookmarklets(this, bookmarklets); renderActiveTab(); } catch (Exception ignored) {}
        }).setNegativeButton("Cancel", null);
        if (idx >= 0) b.setNeutralButton("Delete", (d, w) -> { bookmarklets.remove(idx); ProfileStore.saveBookmarklets(this, bookmarklets); renderActiveTab(); });
        b.show();
    }

    private void showBulkCookieImportDialog() {
        final EditText et = new EditText(this); et.setHint("auth_token or user:pass:email:token (1 per line)"); et.setMinLines(6);
        new AlertDialog.Builder(this).setTitle("📥 Bulk Import").setView(et).setPositiveButton("Import", (d, w) -> {
            int added = 0, next = ProfileStore.getNextSerial(profiles, trash, "Twitter All Account"); Random r = new Random();
            for (String raw : et.getText().toString().trim().split("\n")) {
                String s = raw.trim(); if (s.isEmpty()) continue;
                try {
                    JSONObject o = new JSONObject(); int ser = next + added;
                    o.put("id", "P" + System.currentTimeMillis() + "_" + ser + "_" + r.nextInt(99999)); o.put("serial", ser); o.put("name", "X-IMP-#" + ser);
                    o.put("folder", "Twitter All Account"); o.put("fp_mode", "custom"); o.put("ua", ProfileStore.generateRandomFirefoxUA()); o.put("start_url", "https://x.com"); o.put("dock_on", true); o.put("x_status", "NEW");
                    if (s.contains(":")) { String[] p = s.split(":"); o.put("x_user", p[0]); if (p.length > 1) o.put("x_pass", p[1]); if (p.length > 2) o.put("x_email", p[2]); if (p.length > 3) { o.put("auth_token", p[3]); o.put("cookies_header", "auth_token=" + p[3]); } }
                    else if (s.contains("auth_token=")) { o.put("cookies_header", s); o.put("auth_token", ProfileStore.extractAuthTokenFromHeader(s)); }
                    else { o.put("auth_token", s); o.put("cookies_header", "auth_token=" + s); }
                    profiles.put(o); added++;
                } catch (Exception ignored) {}
            }
            ProfileStore.saveProfiles(this, profiles); activeTab = 0; renderActiveTab(); Toast.makeText(this, added + " imported ✅", Toast.LENGTH_LONG).show();
        }).setNegativeButton("Cancel", null).show();
    }

    private void showQuickPowerMenu() {
        String[] opts = {"⚡ Bulk Create", "☑️ Multi-Select Bulk Edit", "🔍 4-API X Check All", "✨ Organize Serials"};
        new AlertDialog.Builder(this).setTitle("Power Tools").setItems(opts, (d, w) -> {
            if (w == 0) showBulkCreateDialog(10);
            else if (w == 1) { selectMode = true; buildRootShell(); renderActiveTab(); }
            else if (w == 2) run4ApiXChecker(null);
            else { profiles = ProfileStore.organizeFolder(profiles, currentFolder, "X-ID-#"); ProfileStore.saveProfiles(this, profiles); renderActiveTab(); }
        }).show();
    }

    private void showCreateMenuDialog() {
        String[] opts = {"⚡ Bulk Create Profiles", "➕ Single Profile", "📥 Bulk Import Cookies"};
        new AlertDialog.Builder(this).setTitle("Create").setItems(opts, (d, w) -> {
            if (w == 0) showBulkCreateDialog(10); else if (w == 1) showBulkCreateDialog(1); else showBulkCookieImportDialog();
        }).show();
    }

    private void bulkCreate(int count, String folder, String proxiesText) {
        try {
            int next = ProfileStore.getNextSerial(profiles, trash, folder);
            String[] pLines = proxiesText.trim().isEmpty() ? new String[0] : proxiesText.trim().split("\n");
            Random r = new Random();
            for (int i = 0; i < count; i++) {
                int ser = next + i; JSONObject o = new JSONObject();
                o.put("id", "P" + System.currentTimeMillis() + "_" + ser + "_" + r.nextInt(99999)); o.put("serial", ser);
                o.put("name", (folder.toLowerCase().contains("face") ? "FB-" : "X-ID-#") + ser); o.put("folder", folder);
                o.put("fp_mode", "custom"); o.put("ua", ProfileStore.generateRandomFirefoxUA());
                o.put("proxy", pLines.length > 0 ? pLines[i % pLines.length].trim() : ""); o.put("dock_on", true);
                o.put("start_url", folder.toLowerCase().contains("face") ? "https://m.facebook.com" : "https://x.com");
                o.put("x_user", ""); o.put("x_email", ""); o.put("x_pass", ""); o.put("dob", ""); o.put("auth_token", ""); o.put("note", ""); o.put("tag", "");
                o.put("cookies_header", ""); o.put("cookies_json", "[]"); o.put("x_status", "NEW");
                profiles.put(o);
            }
            ProfileStore.saveProfiles(this, profiles);
        } catch (Exception ignored) {}
    }

    private void showBulkCreateDialog(int defCount) {
        LinearLayout lay = new LinearLayout(this); lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(16), dp(12), dp(16), dp(12));
        final EditText etCnt = mkEdit("Count", String.valueOf(defCount)); etCnt.setInputType(InputType.TYPE_CLASS_NUMBER);
        final Spinner spF = new Spinner(this); final List<String> opts = new ArrayList<>();
        for (String f : folders) if (!"All Profiles".equals(f)) opts.add(f);
        if (opts.isEmpty()) opts.add("Twitter All Account");
        spF.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, opts));
        final EditText etPx = mkEdit("Proxies (optional)", ""); etPx.setMinLines(3);
        lay.addView(etCnt); lay.addView(spF); lay.addView(etPx);
        new AlertDialog.Builder(this).setTitle("Create Profiles").setView(lay).setPositiveButton("Generate", (d, w) -> {
            int c = defCount; try { c = Math.max(1, Math.min(10000, Integer.parseInt(etCnt.getText().toString().trim()))); } catch (Exception ignored) {}
            bulkCreate(c, opts.get(spF.getSelectedItemPosition()), etPx.getText().toString()); activeTab = 0; renderActiveTab();
        }).setNegativeButton("Cancel", null).show();
    }

    private void showEngineSettings() {
        LinearLayout lay = new LinearLayout(this); lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(16), dp(12), dp(16), dp(12));
        final EditText etLim = mkEdit("Backup Guard Limit (5)", String.valueOf(sp.getInt("backup_guard_limit", 5))); etLim.setInputType(InputType.TYPE_CLASS_NUMBER);
        final EditText etMax = mkEdit("Max Simultaneous Windows (Default 5)", String.valueOf(sp.getInt("max_open_profiles", 5))); etMax.setInputType(InputType.TYPE_CLASS_NUMBER);
        final EditText etScr = mkEdit("Global Auto-Inject JS Script (All Profiles)", sp.getString("global_auto_script", "")); etScr.setMinLines(3);
        final EditText etFb = mkEdit("Firebase URL", sp.getString("fb_url", "")), etSec = mkEdit("Firebase Secret", sp.getString("fb_secret", ""));
        lay.addView(etLim); lay.addView(etMax); lay.addView(etScr); lay.addView(etFb); lay.addView(etSec);
        new AlertDialog.Builder(this).setTitle("⚡ Backup & Cloud").setView(lay).setPositiveButton("Save", (d, w) -> {
            int lim = 5; try { lim = Math.max(1, Math.min(50, Integer.parseInt(etLim.getText().toString().trim()))); } catch (Exception ignored) {}
            sp.edit().putInt("backup_guard_limit", lim).putInt("max_open_profiles", Math.max(1, Math.min(20, Integer.parseInt(etMax.getText().toString().trim().isEmpty() ? "5" : etMax.getText().toString().trim())))).putString("global_auto_script", etScr.getText().toString().trim()).putString("fb_url", etFb.getText().toString().trim()).putString("fb_secret", etSec.getText().toString().trim()).apply();
            Toast.makeText(this, "Saved ✅", Toast.LENGTH_SHORT).show();
        }).setNegativeButton("Cancel", null).show();
    }

    private void showFirebaseSyncDialog() {
        new AlertDialog.Builder(this).setTitle("Firebase Sync").setItems(new String[]{"☁️ Upload", "📥 Restore"}, (d, w) -> {
            final boolean up = (w == 0);
            new Thread(() -> {
                try { final String r = ProfileStore.syncToFirebase(this, up); handler.post(() -> { if (!up) profiles = ProfileStore.loadProfiles(this); renderActiveTab(); Toast.makeText(this, r, Toast.LENGTH_LONG).show(); }); }
                catch (Exception e) { handler.post(() -> Toast.makeText(this, "Err: " + e.getMessage(), Toast.LENGTH_LONG).show()); }
            }).start();
        }).show();
    }

    private void showZipBackupDialog() {
        new AlertDialog.Builder(this).setTitle("ZIP Backup").setItems(new String[]{"🗜️ Create ZIP", "📥 Restore ZIP"}, (d, w) -> {
            if (w == 0) { try { File f = ProfileStore.createFullZipBackup(this); Toast.makeText(this, "Saved: " + f.getAbsolutePath(), Toast.LENGTH_LONG).show(); } catch (Exception e) { Toast.makeText(this, "Err: " + e.getMessage(), Toast.LENGTH_SHORT).show(); } }
            else { Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("*/*"); startActivityForResult(i, REQ_RESTORE_ZIP); }
        }).show();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_RESTORE_ZIP && res == RESULT_OK && data != null && data.getData() != null) {
            try { ProfileStore.restoreFullZip(this, getContentResolver().openInputStream(data.getData())); profiles = ProfileStore.loadProfiles(this); renderActiveTab(); Toast.makeText(this, "Restored ✅", Toast.LENGTH_SHORT).show(); }
            catch (Exception e) { Toast.makeText(this, "Err: " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
        }
    }

    private void exportCsvList(List<JSONObject> custom) {
        try {
            List<JSONObject> list = custom;
            if (list == null) { list = new ArrayList<>(); for (int i = 0; i < profiles.length(); i++) if (profiles.optJSONObject(i) != null) list.add(profiles.optJSONObject(i)); }
            File f = ProfileStore.exportProfilesCsv(this, list); Toast.makeText(this, "CSV: " + f.getAbsolutePath(), Toast.LENGTH_LONG).show();
        } catch (Exception e) { Toast.makeText(this, "Err: " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
    }

    private void run4ApiXChecker(final Set<String> onlyIds) {
        Toast.makeText(this, "Checking X accounts...", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            int chk = 0, lv = 0, dd = 0;
            for (int i = 0; i < profiles.length(); i++) {
                try {
                    JSONObject p = profiles.getJSONObject(i);
                    if (onlyIds != null && !onlyIds.contains(p.optString("id"))) continue;
                    String u = p.optString("x_user", "").trim(); if (u.isEmpty()) continue;
                    chk++; String st = IdentityGenerator.checkXStatus4Api(u); p.put("x_status", st);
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
        new AlertDialog.Builder(this).setTitle("New Folder").setView(et).setPositiveButton("Add", (d, w) -> {
            String n = et.getText().toString().trim();
            if (!n.isEmpty() && !folders.contains(n)) { folders.add(n); saveFolders(); currentFolder = n; renderActiveTab(); }
        }).setNegativeButton("Cancel", null).show();
    }

    private void showTrashDialog() {
        if (trash.length() == 0) { Toast.makeText(this, "Trash empty!", Toast.LENGTH_SHORT).show(); return; }
        String[] items = new String[trash.length()];
        for (int i = 0; i < trash.length(); i++) items[i] = "♻️ " + trash.optJSONObject(i).optString("name");
        new AlertDialog.Builder(this).setTitle("Trash").setItems(items, (d, w) -> {
            profiles.put(trash.optJSONObject(w)); trash.remove(w); ProfileStore.saveProfiles(this, profiles); ProfileStore.saveTrash(this, trash); renderActiveTab();
        }).setNegativeButton("Empty All", (d, w) -> { trash = new JSONArray(); ProfileStore.saveTrash(this, trash); renderActiveTab(); }).show();
    }

    private void requestBatteryIgnore() {
        if (Build.VERSION.SDK_INT >= 23) {
            try {
                PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
                if (pm != null && !pm.isIgnoringBatteryOptimizations(getPackageName())) {
                    Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                    i.setData(Uri.parse("package:" + getPackageName())); startActivity(i);
                } else Toast.makeText(this, "Power Mode ON ⚡", Toast.LENGTH_SHORT).show();
            } catch (Exception ignored) {}
        }
    }

    private void showGlobalScriptsManager() {
        final JSONArray scripts = ProfileStore.loadGlobalScripts(this);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Color.parseColor("#070D19"));
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(dp(12), dp(12), dp(12), dp(12));
        final AlertDialog dlg = new AlertDialog.Builder(this).setView(sv).create();

        Button bAdd = new Button(this);
        bAdd.setText("➕ ADD NEW GLOBAL SCRIPT (" + scripts.length() + " Saved)");
        bAdd.setTextColor(Color.BLACK); bAdd.setTextSize(12.5f); bAdd.setTypeface(null, Typeface.BOLD);
        bAdd.setBackground(btn3DBox("#34FA92", "#00C853", null, 12));
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(44));
        alp.setMargins(0, 0, 0, dp(10)); bAdd.setLayoutParams(alp);
        bAdd.setOnClickListener(v -> { dlg.dismiss(); editGlobalScriptCard(-1); });
        lay.addView(bAdd);

        String[][] colors = { {"#0EA5E9","#0369A1"}, {"#8B5CF6","#5B21B6"}, {"#10B981","#047857"}, {"#F59E0B","#B45309"}, {"#EC4899","#9D174D"} };
        for (int i = 0; i < scripts.length(); i++) {
            final int si = i;
            JSONObject s = scripts.optJSONObject(i); if (s == null) continue;
            boolean on = s.optBoolean("enabled", true);
            String[] col = on ? colors[i % colors.length] : new String[]{"#334155","#1E293B"};

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL); card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackground(btn3DBox(col[0], col[1], "#44FFFFFF", 13));
            card.setPadding(dp(10), dp(10), dp(8), dp(10));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.setMargins(0, 0, 0, dp(7)); card.setLayoutParams(clp);

            TextView tv = new TextView(this);
            tv.setText((on ? "🟢 " : "⚫ ") + (i + 1) + ". " + s.optString("name", "Script #" + (i+1)));
            tv.setTextColor(Color.WHITE); tv.setTextSize(12f); tv.setTypeface(null, Typeface.BOLD);
            tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            tv.setOnClickListener(v -> { dlg.dismiss(); editGlobalScriptCard(si); });

            Button bTog = miniBtn(on ? "ON" : "OFF", on ? "#00E676" : "#475569", on ? "#059669" : "#334155", v -> {
                try { s.put("enabled", !on); scripts.put(si, s); ProfileStore.saveGlobalScripts(this, scripts); dlg.dismiss(); showGlobalScriptsManager(); } catch (Exception ignored) {}
            });
            bTog.setTextColor(on ? Color.BLACK : Color.WHITE);
            card.addView(tv); card.addView(bTog);
            lay.addView(card);
        }

        Button bCls = miniBtn("✕ Close", "#E11D48", "#9F1239", v -> dlg.dismiss());
        lay.addView(bCls);
        sv.addView(lay);
        dlg.show();
    }

    private void editGlobalScriptCard(final int idx) {
        final JSONArray scripts = ProfileStore.loadGlobalScripts(this);
        JSONObject cur = idx >= 0 ? scripts.optJSONObject(idx) : null;
        ScrollView sv = new ScrollView(this);
        LinearLayout lay = new LinearLayout(this); lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(14), dp(12), dp(14), dp(12));
        final EditText etN = mkEdit("Script Name (e.g. Auto-Like / Custom Hook)", cur != null ? cur.optString("name") : "");
        final EditText etC = mkEdit("Paste JS Code here...", cur != null ? cur.optString("code") : "");
        etC.setMinLines(5);
        lay.addView(etN); lay.addView(etC); sv.addView(lay);
        AlertDialog.Builder b = new AlertDialog.Builder(this).setTitle(idx >= 0 ? "✏️ Edit Script" : "➕ New Global Script").setView(sv)
            .setPositiveButton("Save Script", (d, w) -> {
                try {
                    JSONObject o = new JSONObject().put("name", etN.getText().toString().trim()).put("code", etC.getText().toString().trim()).put("enabled", true);
                    if (idx >= 0) scripts.put(idx, o); else scripts.put(o);
                    ProfileStore.saveGlobalScripts(this, scripts);
                    Toast.makeText(this, "Global Script Saved (" + scripts.length() + ") ✅", Toast.LENGTH_SHORT).show();
                    showGlobalScriptsManager();
                } catch (Exception ignored) {}
            }).setNegativeButton("Cancel", null);
        if (idx >= 0) b.setNeutralButton("🗑️ Delete", (d, w) -> { scripts.remove(idx); ProfileStore.saveGlobalScripts(this, scripts); showGlobalScriptsManager(); });
        b.show();
    }

    private void showAiApiSettings() {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Color.parseColor("#070D19"));
        LinearLayout lay = new LinearLayout(this); lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(14), dp(12), dp(14), dp(12));

        final Spinner spProv = new Spinner(this);
        final String[] provs = {"gemini", "openai", "groq", "custom"};
        spProv.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, new String[]{"✨ Google Gemini API (Recommended)", "🤖 OpenAI API", "⚡ Groq Fast API", "🌐 Custom OpenAI-Compatible URL"}));
        String curP = sp.getString("ai_provider", "gemini");
        for (int i = 0; i < provs.length; i++) if (provs[i].equals(curP)) spProv.setSelection(i);

        final EditText etKey = mkEdit("Paste API Key (Applies to ALL Profiles)", sp.getString("ai_key", ""));
        final EditText etMod = mkEdit("Model (e.g. gemini-2.0-flash / gpt-4o-mini)", sp.getString("ai_model", "gemini-2.0-flash"));
        final EditText etUrl = mkEdit("Custom Endpoint URL (only if Custom)", sp.getString("ai_url", ""));
        etKey.setTextColor(Color.WHITE); etMod.setTextColor(Color.WHITE); etUrl.setTextColor(Color.WHITE);
        etKey.setHintTextColor(Color.parseColor("#94A3B8")); etMod.setHintTextColor(Color.parseColor("#94A3B8")); etUrl.setHintTextColor(Color.parseColor("#94A3B8"));

        lay.addView(spProv); lay.addView(etKey); lay.addView(etMod); lay.addView(etUrl); sv.addView(lay);
        new AlertDialog.Builder(this).setTitle("🤖 Online AI Setup (All Profiles)").setView(sv)
            .setPositiveButton("Save AI Config", (d, w) -> {
                sp.edit().putString("ai_provider", provs[spProv.getSelectedItemPosition()])
                    .putString("ai_key", etKey.getText().toString().trim())
                    .putString("ai_model", etMod.getText().toString().trim())
                    .putString("ai_url", etUrl.getText().toString().trim()).apply();
                Toast.makeText(this, "Online AI Saved for ALL Profiles ✅", Toast.LENGTH_LONG).show();
            }).setNegativeButton("Cancel", null).show();
    }


    private void runAutoBugSolver() {
        int fixed = 0;
        for (int i = 0; i < profiles.length(); i++) {
            try {
                JSONObject o = profiles.getJSONObject(i);
                if (o.optString("id").isEmpty()) { o.put("id", "P_FIX_" + System.currentTimeMillis() + "_" + i); fixed++; }
                if (!"custom".equals(o.optString("fp_mode")) || o.optString("ua").isEmpty()) {
                    o.put("fp_mode", "custom");
                    o.put("ua", ProfileStore.generateRandomFirefoxUA());
                    fixed++;
                }
                profiles.put(i, o);
            } catch (Exception ignored) {}
        }
        ProfileStore.saveProfiles(this, profiles);
        AppPaths.getHotPatchFile(this);
        renderActiveTab();
        Toast.makeText(this, "🩺 Auto Bug Solver সম্পন্ন ✅ (Fixed: " + fixed + " items!)", Toast.LENGTH_LONG).show();
        requestBatteryIgnore();
    }

}
