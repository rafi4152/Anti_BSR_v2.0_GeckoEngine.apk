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
import android.view.View;
import android.view.WindowInsets;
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

    private SharedPreferences sp;
    private LinearLayout rootLayout, contentContainer, bottomBar, bulkBar;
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
    private Handler handler = new Handler(Looper.getMainLooper());
    private static final int REQ_RESTORE_ZIP = 401;

    private int themeIdx = 0;
    private String customAccent = "#00E676";
    private int cardDensity = 1;
    private int cardRadius = 15;
    private float fontScale = 1.05f;

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private float spf(float base) { return base * fontScale; }

    private String bgMain() {
        if (themeIdx == 1) return "#000000";
        if (themeIdx == 2) return "#07101F";
        if (themeIdx == 3) return "#12091F";
        if (themeIdx == 4) return "#F1F5F9";
        return "#0B0F17";
    }
    private String bgCard() {
        if (themeIdx == 1) return "#0C0C0C";
        if (themeIdx == 2) return "#0F1D36";
        if (themeIdx == 3) return "#1B102E";
        if (themeIdx == 4) return "#FFFFFF";
        return "#121926";
    }
    private String borderCard() {
        if (themeIdx == 4) return "#CBD5E1";
        if (themeIdx == 3) return "#3B1F63";
        return "#243247";
    }
    private String txtPrimary() { return themeIdx == 4 ? "#0F172A" : "#F8FAFC"; }
    private String txtSub() { return themeIdx == 4 ? "#475569" : "#94A3B8"; }
    private String accent() { return customAccent; }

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
        super.onCreate(savedInstanceState);
        installGlobalCrashGuard();
        setTaskDescription(new ActivityManager.TaskDescription("Anti BSR v2.0"));
        sp = getSharedPreferences("ABSR_V2", MODE_PRIVATE);
        loadUiPrefs();
        loadFolders();
        buildRootShell();
        askEssentialPerms();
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
        cardRadius = sp.getInt("ui_radius", 15);
        fontScale = sp.getFloat("ui_font", 1.05f);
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
                int top = insets.getSystemWindowInsetTop();
                int bot = insets.getSystemWindowInsetBottom();
                v.setPadding(0, top, 0, bot);
                return insets;
            });
        }

        // Top Bar (Zero Status Bar Overlap!)
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setBackgroundColor(Color.parseColor(bgCard()));
        topBar.setPadding(dp(14), dp(12), dp(14), dp(12));

        TextView badge = new TextView(this);
        badge.setText("🦊");
        badge.setTextSize(20);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(rippleBox(bgMain(), accent(), 14));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(42), dp(42));
        blp.setMargins(0, 0, dp(10), 0);
        badge.setLayoutParams(blp);

        TextView title = new TextView(this);
        title.setText("ANTI BSR v2.0\nPRO GECKO ENGINE");
        title.setTextColor(Color.parseColor(accent()));
        title.setTextSize(spf(13f));
        title.setTypeface(null, Typeface.BOLD);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button bSel = new Button(this);
        bSel.setText(selectMode ? "✕ Exit" : "☑️ Select");
        bSel.setTextColor(selectMode ? Color.WHITE : Color.parseColor(accent()));
        bSel.setTextSize(11.5f); bSel.setAllCaps(false); bSel.setTypeface(null, Typeface.BOLD);
        bSel.setMinHeight(0); bSel.setMinimumHeight(0);
        bSel.setPadding(dp(12), dp(8), dp(12), dp(8));
        bSel.setBackground(rippleBox(selectMode ? "#E11D48" : bgMain(), selectMode ? null : accent(), 16));
        bSel.setOnClickListener(v -> {
            selectMode = !selectMode;
            if (!selectMode) selectedIds.clear();
            buildRootShell();
            renderActiveTab();
        });

        Button bUi = new Button(this);
        bUi.setText("🎨");
        bUi.setTextSize(16);
        bUi.setMinHeight(0); bUi.setMinimumHeight(0);
        bUi.setPadding(dp(10), dp(7), dp(10), dp(7));
        bUi.setBackground(rippleBox(bgMain(), borderCard(), 16));
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ulp.setMargins(dp(7), 0, 0, 0);
        bUi.setLayoutParams(ulp);
        bUi.setOnClickListener(v -> showUiCustomizerDialog());

        topBar.addView(badge); topBar.addView(title); topBar.addView(bSel); topBar.addView(bUi);

        bulkBar = new LinearLayout(this);
        bulkBar.setOrientation(LinearLayout.HORIZONTAL);
        bulkBar.setGravity(Gravity.CENTER_VERTICAL);
        bulkBar.setBackgroundColor(Color.parseColor("#1E293B"));
        bulkBar.setPadding(dp(10), dp(8), dp(10), dp(8));
        bulkBar.setVisibility(selectMode ? View.VISIBLE : View.GONE);

        Button bAll = miniBtn("All", "#0284C7", v -> {
            for (int i = 0; i < profiles.length(); i++) {
                JSONObject o = profiles.optJSONObject(i);
                if (o != null && ("All Profiles".equals(currentFolder) || currentFolder.equals(o.optString("folder")))) {
                    selectedIds.add(o.optString("id"));
                }
            }
            renderActiveTab();
        });
        Button bNone = miniBtn("None", "#475569", v -> { selectedIds.clear(); renderActiveTab(); });
        Button bEditBulk = miniBtn("⚡ Bulk Edit (" + selectedIds.size() + ")", "#00E676", v -> showBulkEditSelectedDialog());
        bEditBulk.setTextColor(Color.BLACK);
        bEditBulk.setTag("BULK_BTN");
        bulkBar.addView(bAll); bulkBar.addView(bNone); bulkBar.addView(bEditBulk);

        ScrollView sv = new ScrollView(this);
        sv.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        contentContainer = new LinearLayout(this);
        contentContainer.setOrientation(LinearLayout.VERTICAL);
        contentContainer.setPadding(dp(12), dp(10), dp(12), dp(20));
        sv.addView(contentContainer);

        // Clean Styled Bottom Navigation Bar (Zero System Nav Overlap!)
        bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setGravity(Gravity.CENTER_VERTICAL);
        bottomBar.setBackgroundColor(Color.parseColor(bgCard()));
        bottomBar.setPadding(dp(8), dp(8), dp(8), dp(10));

        bottomBar.addView(navItem("📚\nProfiles", 0));
        bottomBar.addView(navItem("🌐\nProxies", 1));

        Button fabPlus = new Button(this);
        fabPlus.setText("+");
        fabPlus.setTextColor(Color.BLACK);
        fabPlus.setTextSize(24); fabPlus.setTypeface(null, Typeface.BOLD);
        fabPlus.setMinHeight(0); fabPlus.setMinimumHeight(0);
        fabPlus.setBackground(rippleBox(accent(), null, 26));
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(dp(52), dp(52));
        flp.setMargins(dp(6), 0, dp(6), 0);
        fabPlus.setLayoutParams(flp);
        fabPlus.setOnClickListener(v -> showCreateMenuDialog());
        bottomBar.addView(fabPlus);

        bottomBar.addView(navItem("⚙️\nSettings", 2));
        bottomBar.addView(navItem("🛠️\nTools", 3));

        rootLayout.addView(topBar);
        rootLayout.addView(bulkBar);
        rootLayout.addView(sv);
        rootLayout.addView(bottomBar);
        setContentView(rootLayout);
    }

    private Button miniBtn(String txt, String bg, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(txt); b.setTextColor(Color.WHITE); b.setTextSize(11.5f); b.setAllCaps(false); b.setTypeface(null, Typeface.BOLD);
        b.setMinHeight(0); b.setMinimumHeight(0); b.setPadding(dp(12), dp(7), dp(12), dp(7));
        b.setBackground(rippleBox(bg, null, 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, dp(6), 0); b.setLayoutParams(lp);
        b.setOnClickListener(click);
        return b;
    }

    private LinearLayout navItem(String label, final int tabIdx) {
        boolean act = (activeTab == tabIdx);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackground(rippleBox(act ? bgMain() : bgCard(), act ? accent() : borderCard(), 12));
        box.setPadding(dp(4), dp(7), dp(4), dp(7));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(3), 0, dp(3), 0);
        box.setLayoutParams(lp);
        TextView tv = new TextView(this);
        tv.setText(label); tv.setGravity(Gravity.CENTER); tv.setTextSize(11);
        tv.setTypeface(null, act ? Typeface.BOLD : Typeface.NORMAL);
        tv.setTextColor(Color.parseColor(act ? accent() : txtPrimary()));
        box.addView(tv);
        box.setOnClickListener(v -> { activeTab = tabIdx; buildRootShell(); renderActiveTab(); });
        return box;
    }

    private void renderActiveTab() {
        if (isFinishing() || isDestroyed()) return;
        Button bb = bulkBar.findViewWithTag("BULK_BTN");
        if (bb != null) bb.setText("⚡ Bulk Edit (" + selectedIds.size() + ")");
        contentContainer.removeAllViews();
        if (activeTab == 0) renderProfilesTab();
        else if (activeTab == 1) renderProxiesTab();
        else if (activeTab == 2) renderSettingsTab();
        else renderToolsTab();
    }

    private void renderProfilesTab() {
        int unsynced = ProfileStore.getUnsyncedExits(this);
        int limit = ProfileStore.getBackupGuardLimit(this);
        LinearLayout prot = new LinearLayout(this);
        prot.setOrientation(LinearLayout.HORIZONTAL);
        prot.setGravity(Gravity.CENTER_VERTICAL);
        prot.setBackground(rippleBox(bgCard(), unsynced >= limit ? "#F43F5E" : borderCard(), cardRadius));
        prot.setPadding(dp(12), dp(11), dp(12), dp(11));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        plp.setMargins(0, 0, 0, dp(10));
        prot.setLayoutParams(plp);

        TextView pTxt = new TextView(this);
        pTxt.setText("🛡️ GeckoView 134 Native • 0-Masking Engine\n💾 Unsynced Exits: " + unsynced + "/" + limit + (unsynced >= limit ? " (ব্যাকআপ ওয়ার্নিং রেডি!)" : " (Safe)"));
        pTxt.setTextColor(Color.parseColor(unsynced >= limit ? "#F43F5E" : txtPrimary()));
        pTxt.setTextSize(spf(12f));
        pTxt.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        prot.addView(pTxt);
        prot.setOnClickListener(v -> showBackupChoiceDialog(null));
        contentContainer.addView(prot);

        int liveCnt = 0, ckCnt = 0;
        for (int i = 0; i < profiles.length(); i++) {
            JSONObject o = profiles.optJSONObject(i);
            if (o != null) {
                if ("LIVE".equals(o.optString("x_status"))) liveCnt++;
                if (o.optString("cookies_header").contains("auth_token")) ckCnt++;
            }
        }
        LinearLayout statsRow = new LinearLayout(this);
        statsRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.setMargins(0, 0, 0, dp(10));
        statsRow.setLayoutParams(slp);
        statsRow.addView(statCard(String.valueOf(profiles.length()), "Profiles", accent()));
        statsRow.addView(statCard(String.valueOf(liveCnt), "X Live", "#10B981"));
        statsRow.addView(statCard(String.valueOf(ckCnt), "Cookies", "#F59E0B"));
        statsRow.addView(statCard(String.valueOf(proxies.length()), "Proxies", "#38BDF8"));
        contentContainer.addView(statsRow);

        LinearLayout sRow = new LinearLayout(this);
        sRow.setOrientation(LinearLayout.HORIZONTAL);
        sRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams srlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        srlp.setMargins(0, 0, 0, dp(9));
        sRow.setLayoutParams(srlp);

        EditText etS = new EditText(this);
        etS.setHint("Search name, @user, tag, proxy, note...");
        etS.setText(searchQ);
        etS.setTextColor(Color.parseColor(txtPrimary()));
        etS.setHintTextColor(Color.parseColor(txtSub()));
        etS.setTextSize(spf(13f)); etS.setSingleLine(true);
        etS.setBackground(rippleBox(bgCard(), borderCard(), 12));
        etS.setPadding(dp(12), dp(10), dp(12), dp(10));
        etS.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        etS.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { searchQ = s.toString().trim().toLowerCase(); renderProfileCardsOnly(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        Button bBolt = new Button(this);
        bBolt.setText("⚡");
        bBolt.setTextColor(Color.parseColor(accent()));
        bBolt.setTextSize(17);
        bBolt.setMinHeight(0); bBolt.setMinimumHeight(0);
        bBolt.setBackground(rippleBox(bgCard(), borderCard(), 12));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(44), dp(42));
        blp.setMargins(dp(7), 0, 0, 0);
        bBolt.setLayoutParams(blp);
        bBolt.setOnClickListener(v -> showQuickPowerMenu());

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
            pb.setBackground(rippleBox(act ? accent() : bgCard(), act ? null : borderCard(), 20));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, dp(7), 0); pb.setLayoutParams(lp);
            pb.setOnClickListener(v -> { currentFolder = f; renderActiveTab(); });
            fStrip.addView(pb);
        }
        Button addF = new Button(this);
        addF.setText("+ Folder"); addF.setTextColor(Color.parseColor(accent())); addF.setTextSize(11.5f); addF.setAllCaps(false);
        addF.setMinHeight(0); addF.setMinimumHeight(0); addF.setPadding(dp(12), dp(7), dp(12), dp(7));
        addF.setBackground(rippleBox(bgCard(), accent(), 20));
        addF.setOnClickListener(v -> showAddFolderDialog());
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

        boolean showProxy = sp.getBoolean("show_proxy", true);
        boolean showCk = sp.getBoolean("show_ck", true);
        boolean showNote = sp.getBoolean("show_note", true);
        int padV = cardDensity == 0 ? 8 : (cardDensity == 2 ? 15 : 12);

        for (int i = 0; i < profiles.length(); i++) {
            final int idx = i;
            final JSONObject p = profiles.optJSONObject(i);
            if (p == null) continue;
            final String pid = p.optString("id");
            String f = p.optString("folder", "Twitter All Account");
            if (!"All Profiles".equals(currentFolder) && !currentFolder.equals(f)) continue;

            String name = p.optString("name", "Profile " + (i + 1));
            String u = p.optString("x_user", "");
            String tag = p.optString("tag", "");
            String note = p.optString("note", "");
            String px = p.optString("proxy", "");
            if (!searchQ.isEmpty() && !name.toLowerCase().contains(searchQ) && !u.toLowerCase().contains(searchQ)
                && !note.toLowerCase().contains(searchQ) && !tag.toLowerCase().contains(searchQ) && !px.toLowerCase().contains(searchQ)) continue;

            String st = p.optString("x_status", "NEW");
            String dotColor = "LIVE".equals(st) ? "#10B981" : ("SUSPENDED".equals(st) ? "#EF4444" : "#38BDF8");
            boolean isSel = selectedIds.contains(pid);

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackground(rippleBox(bgCard(), isSel ? accent() : borderCard(), cardRadius));
            card.setPadding(dp(12), dp(padV), dp(10), dp(padV));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.setMargins(0, 0, 0, dp(9));
            card.setLayoutParams(clp);

            if (selectMode) {
                CheckBox cb = new CheckBox(this);
                cb.setChecked(isSel);
                cb.setOnCheckedChangeListener((b, ch) -> {
                    if (ch) selectedIds.add(pid); else selectedIds.remove(pid);
                    Button bb = bulkBar.findViewWithTag("BULK_BTN");
                    if (bb != null) bb.setText("⚡ Bulk Edit (" + selectedIds.size() + ")");
                    card.setBackground(rippleBox(bgCard(), ch ? accent() : borderCard(), cardRadius));
                });
                card.addView(cb);
            } else {
                TextView icon = new TextView(this);
                icon.setText(p.optBoolean("pinned", false) ? "📌" : "🦊");
                icon.setTextSize(cardDensity == 0 ? 18 : 22);
                icon.setGravity(Gravity.CENTER);
                icon.setBackground(rippleBox(bgMain(), dotColor, 13));
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(cardDensity == 0 ? 38 : 46), dp(cardDensity == 0 ? 38 : 46));
                ilp.setMargins(0, 0, dp(11), 0);
                icon.setLayoutParams(ilp);
                card.addView(icon);
            }

            LinearLayout mid = new LinearLayout(this);
            mid.setOrientation(LinearLayout.VERTICAL);
            mid.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            String titleStr = name + (u.isEmpty() ? "" : " (@" + u + ")") + (tag.isEmpty() ? "" : " [" + tag + "]");
            TextView tvTitle = new TextView(this);
            tvTitle.setText(titleStr);
            tvTitle.setTextColor(Color.parseColor(txtPrimary()));
            tvTitle.setTextSize(spf(cardDensity == 0 ? 13f : 14f));
            tvTitle.setTypeface(null, Typeface.BOLD);
            tvTitle.setSingleLine(true);
            mid.addView(tvTitle);

            StringBuilder sub = new StringBuilder();
            if (showProxy) sub.append("🌐 ").append(px.isEmpty() ? "Direct" : px);
            if (showCk) sub.append(sub.length() > 0 ? " • " : "").append(p.optString("cookies_header").contains("auth_token") ? "🍪 Auth OK" : "No Cookie");
            if (cardDensity >= 1) {
                String fp = "native".equals(p.optString("fp_mode", "native")) ? "🟢 Native 0-Mask" : "🎭 Custom UA";
                sub.append("\n").append(fp).append(" • ").append(st);
            }
            if (cardDensity == 2 && showNote && !note.isEmpty()) {
                sub.append("\n📝 ").append(note);
            }
            TextView tvSub = new TextView(this);
            tvSub.setText(sub.toString());
            tvSub.setTextColor(Color.parseColor(txtSub()));
            tvSub.setTextSize(spf(11f));
            mid.addView(tvSub);

            Button bPlay = new Button(this);
            bPlay.setText("▶");
            bPlay.setTextColor(Color.BLACK);
            bPlay.setTextSize(15);
            bPlay.setMinHeight(0); bPlay.setMinimumHeight(0);
            bPlay.setBackground(rippleBox(accent(), null, 22));
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(dp(42), dp(42));
            plp.setMargins(dp(7), 0, dp(4), 0);
            bPlay.setLayoutParams(plp);
            bPlay.setOnClickListener(v -> launchProfileWithBackupGuard(idx));

            Button bMenu = new Button(this);
            bMenu.setText("⋮");
            bMenu.setTextColor(Color.parseColor(txtPrimary()));
            bMenu.setTextSize(18);
            bMenu.setMinHeight(0); bMenu.setMinimumHeight(0);
            bMenu.setBackground(rippleBox(bgMain(), borderCard(), 10));
            bMenu.setLayoutParams(new LinearLayout.LayoutParams(dp(34), dp(42)));
            bMenu.setOnClickListener(v -> showProfileMenu(idx));

            card.setOnLongClickListener(v -> {
                selectMode = true;
                selectedIds.add(pid);
                buildRootShell();
                renderActiveTab();
                return true;
            });

            card.addView(mid); card.addView(bPlay); card.addView(bMenu);
            host.addView(card);
        }
    }

    private void launchProfileWithBackupGuard(final int idx) {
        int unsynced = ProfileStore.getUnsyncedExits(this);
        int limit = ProfileStore.getBackupGuardLimit(this);
        if (unsynced >= limit) {
            showBackupChoiceDialog(() -> launchProfileDirect(idx));
        } else {
            launchProfileDirect(idx);
        }
    }

    private void showBackupChoiceDialog(final Runnable continueAction) {
        int unsynced = ProfileStore.getUnsyncedExits(this);
        String msg = "তুমি ইতিমধ্যে " + unsynced + "টি অ্যাকাউন্ট থেকে বের হয়েছো!\nনতুন অ্যাকাউন্ট সুইচ করার আগে কি ডাটাবেজে ব্যাকআপ সেভ করতে চাও?";
        AlertDialog.Builder b = new AlertDialog.Builder(this)
            .setTitle("💾 ডাটাবেজ ব্যাকআপ ওয়ার্নিং")
            .setMessage(msg)
            .setPositiveButton("☁️ Firebase ব্যাকআপ", (d, w) -> {
                new Thread(() -> {
                    try {
                        final String r = ProfileStore.syncToFirebase(this, true);
                        handler.post(() -> {
                            Toast.makeText(this, r, Toast.LENGTH_LONG).show();
                            renderActiveTab();
                            if (continueAction != null) continueAction.run();
                        });
                    } catch (Exception e) {
                        handler.post(() -> Toast.makeText(this, "Err: " + e.getMessage(), Toast.LENGTH_LONG).show());
                    }
                }).start();
            })
            .setNeutralButton("🗜️ ZIP ব্যাকআপ", (d, w) -> {
                try {
                    File f = ProfileStore.createFullZipBackup(this);
                    Toast.makeText(this, "ZIP Saved: " + f.getName() + " ✅", Toast.LENGTH_LONG).show();
                    renderActiveTab();
                    if (continueAction != null) continueAction.run();
                } catch (Exception e) { Toast.makeText(this, "ZIP Err: " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
            });
        if (continueAction != null) {
            b.setNegativeButton("⏭️ পরে করবো (চালু করো)", (d, w) -> {
                ProfileStore.resetUnsyncedExits(this);
                continueAction.run();
            });
        } else {
            b.setNegativeButton("বন্ধ করো", null);
        }
        b.show();
    }

    private void launchProfileDirect(int idx) {
        try {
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
        c.setBackground(rippleBox(bgCard(), borderCard(), 12));
        c.setPadding(dp(9), dp(9), dp(9), dp(9));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(2), 0, dp(2), 0); c.setLayoutParams(lp);
        TextView t1 = new TextView(this);
        t1.setText(big); t1.setTextColor(Color.parseColor(color)); t1.setTextSize(18); t1.setTypeface(null, Typeface.BOLD);
        TextView t2 = new TextView(this);
        t2.setText(lbl); t2.setTextColor(Color.parseColor(txtSub())); t2.setTextSize(10.5f);
        c.addView(t1); c.addView(t2);
        return c;
    }

    private void renderProxiesTab() {
        TextView h = new TextView(this);
        h.setText("🌐 Proxy Vault (" + proxies.length() + ")");
        h.setTextColor(Color.parseColor(txtPrimary())); h.setTextSize(16); h.setTypeface(null, Typeface.BOLD);
        h.setPadding(0, 0, 0, dp(8));
        contentContainer.addView(h);

        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        Button bAdd = miniBtn("+ Add Bulk Proxies", accent(), v -> {
            final EditText et = new EditText(this);
            et.setHint("ip:port:user:pass বা socks5://ip:port (প্রতি লাইনে ১টা)");
            et.setMinLines(4);
            new AlertDialog.Builder(this).setTitle("Add Bulk Proxies").setView(et)
                .setPositiveButton("Save", (d, w) -> {
                    for (String line : et.getText().toString().split("\n")) {
                        String s = line.trim();
                        if (!s.isEmpty()) proxies.put(s);
                    }
                    ProfileStore.saveProxies(this, proxies);
                    renderActiveTab();
                }).setNegativeButton("Cancel", null).show();
        });
        bAdd.setTextColor(Color.BLACK);
        Button bMyIp = miniBtn("📡 Test My Direct IP", "#0284C7", v -> runProxyTestDialog(""));
        btns.addView(bAdd); btns.addView(bMyIp);
        contentContainer.addView(btns);

        for (int i = 0; i < proxies.length(); i++) {
            final int pi = i;
            final String px = proxies.optString(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(rippleBox(bgCard(), borderCard(), 12));
            row.setPadding(dp(10), dp(9), dp(8), dp(9));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, dp(7), 0, 0); row.setLayoutParams(lp);

            TextView t = new TextView(this);
            t.setText((i + 1) + ". " + px);
            t.setTextColor(Color.parseColor(txtPrimary())); t.setTextSize(12f);
            t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            Button bTst = miniBtn("Ping", "#059669", v -> runProxyTestDialog(px));
            Button del = miniBtn("🗑️", "#E11D48", v -> { proxies.remove(pi); ProfileStore.saveProxies(this, proxies); renderActiveTab(); });
            row.addView(t); row.addView(bTst); row.addView(del);
            contentContainer.addView(row);
        }
    }

    private void runProxyTestDialog(final String px) {
        Toast.makeText(this, "Testing IP & Ping...", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            final String res = IdentityGenerator.testProxyOrDirect(px);
            handler.post(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    new AlertDialog.Builder(this)
                        .setTitle(px.isEmpty() ? "📡 Direct Connection IP" : "📡 Proxy Test")
                        .setMessage(res)
                        .setPositiveButton("OK", null).show();
                }
            });
        }).start();
    }

    private void renderSettingsTab() {
        contentContainer.addView(actionCard("🎨 UI, Theme & Card Customizer Studio", "ডার্ক/OLED/লাইট থিম, Accent কালার, ফন্ট সাইজ, কার্ড ঘনত্ব কাস্টমাইজ করো", v -> showUiCustomizerDialog()));
        contentContainer.addView(actionCard("⚡ Engine, Backup Guard (5-Limit), AI & Hot-Patch", "৫ প্রোফাইল ব্যাকআপ ওয়ার্নিং লিমিট, Firebase, Gemini Key ও রিমোট হট-প্যাচ সেট করো", v -> showEngineSettings()));
        contentContainer.addView(actionCard("☁️ Firebase Cloud Sync", "সব প্রোফাইল ক্লাউডে আপলোড বা অন্য ফোনে রিস্টোর করো", v -> showFirebaseSyncDialog()));
        contentContainer.addView(actionCard("🗜️ Full ZIP Backup & Restore", "Downloads/AntiBSR_v2_Exports-এ ফুল ব্যাকআপ নাও বা রিস্টোর করো", v -> showZipBackupDialog()));
    }

    private void renderToolsTab() {
        contentContainer.addView(actionCard("📥 Bulk Import Cookies / Accounts (100+ Lines)", "একসাথে অনেকগুলো auth_token বা user:pass:email:token পেস্ট করে অটো প্রোফাইল বানাও", v -> showBulkCookieImportDialog()));
        contentContainer.addView(actionCard("🔖 Bookmarklet & Custom JS Vault (" + bookmarklets.length() + ")", "নিজের সব বুকমার্কলেট সেভ, এডিট ও ডিলিট করো — ব্রাউজারে ১ ট্যাপে চলবে", v -> showBookmarkletsManager()));
        contentContainer.addView(actionCard("🔍 4-API X Live Checker (Multi-Fallback)", "সব প্রোফাইলের X স্ট্যাটাস LIVE নাকি SUSPENDED চেক করো", v -> run4ApiXChecker(null)));
        contentContainer.addView(actionCard("📄 Export All to Google Sheets (CSV)", "সব প্রোফাইল, ইউজারনেম, পাসওয়ার্ড ও কুকি CSV ফাইলে এক্সপোর্ট করো", v -> exportCsvList(null)));
        contentContainer.addView(actionCard("🩺 Self-Healing Doctor & Auto-Repair", "নষ্ট প্রোফাইল অটো-রিপেয়ার, ক্র্যাশ লগ এক্সপোর্ট ও স্টোরেজ হেলথ চেক", v -> showDoctorPanel()));
        contentContainer.addView(actionCard("🗑️ Trash Bin (" + trash.length() + ")", "ডিলিট করা প্রোফাইল রিস্টোর করো বা স্থায়ীভাবে মুছো", v -> showTrashDialog()));
        contentContainer.addView(actionCard("🔋 Background Power Mode", "ফোন যেন ব্যাকগ্রাউন্ডে ব্রাউজার কিল না করে", v -> requestBatteryIgnore()));
    }

    private LinearLayout actionCard(String title, String sub, View.OnClickListener click) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(rippleBox(bgCard(), borderCard(), cardRadius));
        c.setPadding(dp(14), dp(13), dp(14), dp(13));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(9)); c.setLayoutParams(lp);
        TextView t1 = new TextView(this);
        t1.setText(title); t1.setTextColor(Color.parseColor(txtPrimary())); t1.setTextSize(spf(13.5f)); t1.setTypeface(null, Typeface.BOLD);
        TextView t2 = new TextView(this);
        t2.setText(sub); t2.setTextColor(Color.parseColor(txtSub())); t2.setTextSize(spf(11.5f));
        c.addView(t1); c.addView(t2);
        c.setOnClickListener(click);
        return c;
    }

    private void showProfileMenu(final int idx) {
        final JSONObject p = profiles.optJSONObject(idx);
        if (p == null) return;
        String[] opts = {
            "▶ Launch Browser",
            "🎭 1-Tap Change / Rotate User-Agent",
            "🛠️ Full Pro Editor (Identity, Proxy, Stealth, Notes)",
            "🍪 Cookie Vault (Header / JSON / Netscape)",
            "🎲 Auto-Generate Identity (Free API + Offline)",
            "📌 " + (p.optBoolean("pinned", false) ? "Unpin Profile" : "Pin to Top"),
            "📄 Duplicate Profile",
            "🗑️ Move to Trash"
        };
        new AlertDialog.Builder(this).setTitle(p.optString("name")).setItems(opts, (d, w) -> {
            if (w == 0) launchProfileWithBackupGuard(idx);
            else if (w == 1) {
                try {
                    String newUa = ProfileStore.generateRandomFirefoxUA();
                    p.put("fp_mode", "custom");
                    p.put("ua", newUa);
                    profiles.put(idx, p);
                    ProfileStore.saveProfiles(this, profiles);
                    renderActiveTab();
                    Toast.makeText(this, "UA Changed ✅\n" + newUa, Toast.LENGTH_LONG).show();
                } catch (Exception ignored) {}
            } else if (w == 2) showDeepProfileEditor(idx);
            else if (w == 3) showProfileVaultDialog(idx);
            else if (w == 4) {
                Toast.makeText(this, "Generating Identity...", Toast.LENGTH_SHORT).show();
                new Thread(() -> {
                    final JSONObject id = IdentityGenerator.generateIdentityOnlineOrOffline();
                    handler.post(() -> {
                        try {
                            p.put("x_user", id.optString("x_user"));
                            p.put("x_email", id.optString("x_email"));
                            p.put("x_pass", id.optString("x_pass"));
                            p.put("dob", id.optString("dob"));
                            profiles.put(idx, p);
                            ProfileStore.saveProfiles(this, profiles);
                            renderActiveTab();
                            Toast.makeText(this, "Identity Saved (" + id.optString("source") + ") ✅", Toast.LENGTH_LONG).show();
                        } catch (Exception ignored) {}
                    });
                }).start();
            } else if (w == 5) {
                try {
                    p.put("pinned", !p.optBoolean("pinned", false));
                    profiles.put(idx, p);
                    profiles = ProfileStore.organizeFolder(profiles, "All Profiles", "X-ID-#");
                    ProfileStore.saveProfiles(this, profiles);
                    renderActiveTab();
                } catch (Exception ignored) {}
            } else if (w == 6) {
                try {
                    JSONObject copy = new JSONObject(p.toString());
                    copy.put("id", "P" + System.currentTimeMillis() + "_" + new Random().nextInt(9999));
                    copy.put("name", copy.optString("name") + " Copy");
                    profiles.put(copy);
                    ProfileStore.saveProfiles(this, profiles);
                    renderActiveTab();
                } catch (Exception ignored) {}
            } else if (w == 7) {
                trash.put(p); profiles.remove(idx);
                ProfileStore.saveTrash(this, trash); ProfileStore.saveProfiles(this, profiles);
                renderActiveTab();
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
            final EditText etTag = mkEdit("Tag (e.g. VIP, Warmup, Sold)", p.optString("tag"));
            final EditText etStart = mkEdit("Start URL", p.optString("start_url", "https://x.com"));
            final EditText etU = mkEdit("X Username", p.optString("x_user"));
            final EditText etEm = mkEdit("Email", p.optString("x_email"));
            final EditText etPw = mkEdit("Password", p.optString("x_pass"));
            final EditText etDob = mkEdit("DOB", p.optString("dob"));
            final EditText etPx = mkEdit("Proxy (ip:port:user:pass or socks5://...)", p.optString("proxy"));
            final Spinner spFp = new Spinner(this);
            final String[] fpOpts = {"🟢 Authentic Native (0 Masking - Recommended)", "🎭 Custom User-Agent Override"};
            spFp.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, fpOpts));
            spFp.setSelection("custom".equals(p.optString("fp_mode", "native")) ? 1 : 0);
            final EditText etUa = mkEdit("Custom User-Agent", p.optString("ua", ProfileStore.generateAuthenticNativeUA()));
            Button bRotUa = new Button(this); bRotUa.setText("🎲 Generate New Firefox UA");
            bRotUa.setOnClickListener(v -> {
                spFp.setSelection(1);
                etUa.setText(ProfileStore.generateRandomFirefoxUA());
            });
            final CheckBox cbDesk = new CheckBox(this); cbDesk.setText("Start in Desktop Mode"); cbDesk.setChecked(p.optBoolean("desktop", false));
            final CheckBox cbDock = new CheckBox(this); cbDock.setText("Enable Floating PRO Dock"); cbDock.setChecked(p.optBoolean("dock_on", true));
            final EditText etNote = mkEdit("Notes", p.optString("note"));

            Button bGen = new Button(this); bGen.setText("🎲 Auto-Fill Free API Identity");
            bGen.setOnClickListener(v -> new Thread(() -> {
                final JSONObject id = IdentityGenerator.generateIdentityOnlineOrOffline();
                handler.post(() -> {
                    etU.setText(id.optString("x_user"));
                    etEm.setText(id.optString("x_email"));
                    etPw.setText(id.optString("x_pass"));
                    etDob.setText(id.optString("dob"));
                    Toast.makeText(this, "Filled (" + id.optString("source") + ") ✅", Toast.LENGTH_SHORT).show();
                });
            }).start());

            lay.addView(bGen); lay.addView(etName); lay.addView(etFolder); lay.addView(etTag); lay.addView(etStart);
            lay.addView(etU); lay.addView(etEm); lay.addView(etPw); lay.addView(etDob);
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
                        p.put("proxy", etPx.getText().toString().trim());
                        p.put("fp_mode", spFp.getSelectedItemPosition() == 1 ? "custom" : "native");
                        p.put("ua", etUa.getText().toString().trim());
                        p.put("desktop", cbDesk.isChecked());
                        p.put("dock_on", cbDock.isChecked());
                        p.put("note", etNote.getText().toString().trim());
                        profiles.put(idx, p);
                        ProfileStore.saveProfiles(this, profiles);
                        renderActiveTab();
                        Toast.makeText(this, "Profile Saved ✅", Toast.LENGTH_SHORT).show();
                    } catch (Exception ignored) {}
                }).setNegativeButton("Cancel", null).show();
        } catch (Exception ignored) {}
    }

    private EditText mkEdit(String hint, String val) {
        EditText et = new EditText(this);
        et.setHint(hint); et.setText(val); et.setTextSize(13f);
        return et;
    }

    private void showBulkEditSelectedDialog() {
        if (selectedIds.isEmpty()) { Toast.makeText(this, "আগে অন্তত ১টি প্রোফাইল সিলেক্ট করো!", Toast.LENGTH_SHORT).show(); return; }
        String[] actions = {
            "🌐 Bulk Assign Proxies (Line-by-Line)",
            "🟢 Bulk Set Fingerprint: Authentic Native (0 Masking)",
            "🎭 Bulk Rotate Random Firefox UA",
            "📁 Bulk Move to Folder",
            "🏷️ Bulk Set Color Tag (VIP / Warmup / Sold)",
            "🔗 Bulk Change Start URL",
            "🔍 Bulk 4-API X Live Check",
            "📄 Bulk Export Selected to CSV (Google Sheets)",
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
                        Toast.makeText(this, "Proxies Assigned ✅", Toast.LENGTH_SHORT).show();
                    }).setNegativeButton("Cancel", null).show();
            } else if (w == 1 || w == 2) {
                for (int i = 0; i < profiles.length(); i++) {
                    JSONObject o = profiles.optJSONObject(i);
                    if (o != null && selectedIds.contains(o.optString("id"))) {
                        try {
                            o.put("fp_mode", w == 1 ? "native" : "custom");
                            o.put("ua", w == 1 ? ProfileStore.generateAuthenticNativeUA() : ProfileStore.generateRandomFirefoxUA());
                        } catch (Exception ignored) {}
                    }
                }
                ProfileStore.saveProfiles(this, profiles); renderActiveTab();
                Toast.makeText(this, "Fingerprints Updated ✅", Toast.LENGTH_SHORT).show();
            } else if (w == 3 || w == 4 || w == 5) {
                final EditText et = new EditText(this);
                et.setHint(w == 3 ? "Folder Name" : (w == 4 ? "Tag (e.g. VIP)" : "https://x.com"));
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
                        Toast.makeText(this, "Bulk Updated ✅", Toast.LENGTH_SHORT).show();
                    }).setNegativeButton("Cancel", null).show();
            } else if (w == 6) {
                run4ApiXChecker(new HashSet<>(selectedIds));
            } else if (w == 7) {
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
                    if (o != null && selectedIds.contains(o.optString("id"))) trash.put(o);
                    else if (o != null) keep.put(o);
                }
                profiles = keep; selectedIds.clear();
                ProfileStore.saveProfiles(this, profiles); ProfileStore.saveTrash(this, trash);
                renderActiveTab();
                Toast.makeText(this, "Moved to Trash 🗑️", Toast.LENGTH_SHORT).show();
            }
        }).show();
    }

    private void showUiCustomizerDialog() {
        ScrollView sv = new ScrollView(this);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(16), dp(12), dp(16), dp(12));

        final Spinner spTh = new Spinner(this);
        spTh.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
            new String[]{"Hacker Dark", "OLED Pitch Black", "Midnight Blue", "Cyber Purple", "Clean Light"}));
        spTh.setSelection(themeIdx);

        final Spinner spAc = new Spinner(this);
        final String[] accNames = {"Neon Green (#00E676)", "Sky Blue (#38BDF8)", "Amber Gold (#F59E0B)", "Cyber Pink (#F43F5E)", "Purple (#A855F7)"};
        final String[] accHex = {"#00E676", "#38BDF8", "#F59E0B", "#F43F5E", "#A855F7"};
        spAc.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, accNames));
        for (int i = 0; i < accHex.length; i++) if (accHex[i].equalsIgnoreCase(customAccent)) spAc.setSelection(i);

        final Spinner spDen = new Spinner(this);
        spDen.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
            new String[]{"Compact Cards", "Standard Cards", "Detailed Cards (With Notes)"}));
        spDen.setSelection(cardDensity);

        final CheckBox cbPx = new CheckBox(this); cbPx.setText("Show Proxy on Card"); cbPx.setChecked(sp.getBoolean("show_proxy", true));
        final CheckBox cbCk = new CheckBox(this); cbCk.setText("Show Cookie Status Badge"); cbCk.setChecked(sp.getBoolean("show_ck", true));
        final CheckBox cbNt = new CheckBox(this); cbNt.setText("Show Notes on Detailed Card"); cbNt.setChecked(sp.getBoolean("show_note", true));

        lay.addView(spTh); lay.addView(spAc); lay.addView(spDen); lay.addView(cbPx); lay.addView(cbCk); lay.addView(cbNt);
        sv.addView(lay);

        new AlertDialog.Builder(this).setTitle("🎨 UI & Theme Customizer Studio").setView(sv)
            .setPositiveButton("Apply Theme", (d, w) -> {
                themeIdx = spTh.getSelectedItemPosition();
                customAccent = accHex[spAc.getSelectedItemPosition()];
                cardDensity = spDen.getSelectedItemPosition();
                sp.edit().putInt("ui_theme", themeIdx).putString("ui_accent", customAccent).putInt("ui_density", cardDensity)
                    .putBoolean("show_proxy", cbPx.isChecked()).putBoolean("show_ck", cbCk.isChecked()).putBoolean("show_note", cbNt.isChecked()).apply();
                buildRootShell(); renderActiveTab();
                Toast.makeText(this, "UI Customized ✅", Toast.LENGTH_SHORT).show();
            }).setNegativeButton("Cancel", null).show();
    }

    private void showBookmarkletsManager() {
        String[] items = new String[bookmarklets.length() + 1];
        items[0] = "➕ Add New Bookmarklet / JS Script";
        for (int i = 0; i < bookmarklets.length(); i++) {
            items[i + 1] = "🔖 " + bookmarklets.optJSONObject(i).optString("name");
        }
        new AlertDialog.Builder(this).setTitle("🔖 Bookmarklet Vault").setItems(items, (d, w) -> {
            if (w == 0) editBookmarkletDialog(-1);
            else editBookmarkletDialog(w - 1);
        }).show();
    }

    private void editBookmarkletDialog(final int idx) {
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(16), dp(12), dp(16), dp(12));
        JSONObject cur = idx >= 0 ? bookmarklets.optJSONObject(idx) : null;
        final EditText etN = mkEdit("Bookmarklet Name", cur != null ? cur.optString("name") : "");
        final EditText etC = mkEdit("javascript:(function(){...})();", cur != null ? cur.optString("code") : "");
        etC.setMinLines(4);
        lay.addView(etN); lay.addView(etC);

        AlertDialog.Builder b = new AlertDialog.Builder(this).setTitle(idx >= 0 ? "Edit Bookmarklet" : "New Bookmarklet").setView(lay)
            .setPositiveButton("Save", (d, w) -> {
                try {
                    JSONObject o = new JSONObject().put("name", etN.getText().toString().trim()).put("code", etC.getText().toString().trim());
                    if (idx >= 0) bookmarklets.put(idx, o); else bookmarklets.put(o);
                    ProfileStore.saveBookmarklets(this, bookmarklets);
                    renderActiveTab();
                } catch (Exception ignored) {}
            }).setNegativeButton("Cancel", null);
        if (idx >= 0) {
            b.setNeutralButton("Delete", (d, w) -> {
                bookmarklets.remove(idx); ProfileStore.saveBookmarklets(this, bookmarklets); renderActiveTab();
            });
        }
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
                        o.put("device", ProfileStore.randomDeviceLabel());
                        o.put("res", ProfileStore.randomResolution());
                        o.put("fp_mode", "native");
                        o.put("ua", ProfileStore.generateAuthenticNativeUA());
                        o.put("start_url", "https://x.com");
                        o.put("x_status", "NEW");
                        if (s.contains(":")) {
                            String[] p = s.split(":");
                            o.put("x_user", p.length > 0 ? p[0] : "");
                            o.put("x_pass", p.length > 1 ? p[1] : "");
                            o.put("x_email", p.length > 2 ? p[2] : "");
                            if (p.length > 3) o.put("cookies_header", "auth_token=" + p[3]);
                        } else if (s.contains("auth_token=")) {
                            o.put("cookies_header", s);
                        } else {
                            o.put("cookies_header", "auth_token=" + s);
                        }
                        profiles.put(o);
                        added++;
                    } catch (Exception ignored) {}
                }
                ProfileStore.saveProfiles(this, profiles);
                activeTab = 0; renderActiveTab();
                Toast.makeText(this, added + "টি প্রোফাইল ইমপোর্ট হয়েছে ✅", Toast.LENGTH_LONG).show();
            }).setNegativeButton("Cancel", null).show();
    }

    private void showDoctorPanel() {
        String[] opts = {
            "🩺 Auto-Repair Database & Fingerprints",
            "🔄 Reset 5-Account Backup Counter",
            "🐛 Export Crash & Bug Log to Downloads"
        };
        new AlertDialog.Builder(this).setTitle("🩺 Self-Healing Doctor").setItems(opts, (d, w) -> {
            if (w == 0) {
                Toast.makeText(this, ProfileStore.autoRepairDatabase(this), Toast.LENGTH_LONG).show();
                profiles = ProfileStore.loadProfiles(this); renderActiveTab();
            } else if (w == 1) {
                ProfileStore.resetUnsyncedExits(this);
                renderActiveTab();
                Toast.makeText(this, "Counter Reset ✅", Toast.LENGTH_SHORT).show();
            } else {
                try {
                    File f = ProfileStore.exportBugReportToDownloads(this);
                    Toast.makeText(this, "Saved: " + f.getAbsolutePath(), Toast.LENGTH_LONG).show();
                } catch (Exception e) { Toast.makeText(this, "Err: " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
            }
        }).show();
    }

    private void showQuickPowerMenu() {
        String[] opts = {"⚡ Bulk Create Profiles", "☑️ Enter Multi-Select Bulk Edit", "🔍 4-API X Live Check All", "✨ Organize Serials"};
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
                o.put("device", ProfileStore.randomDeviceLabel());
                o.put("res", ProfileStore.randomResolution());
                o.put("fp_mode", "native");
                o.put("ua", ProfileStore.generateAuthenticNativeUA());
                o.put("proxy", proxyLines.length > 0 ? proxyLines[i % proxyLines.length].trim() : "");
                o.put("webrtc_block", webrtcBlock);
                o.put("dock_on", true);
                o.put("start_url", folder.toLowerCase().contains("face") ? "https://m.facebook.com" : "https://x.com");
                o.put("x_user", ""); o.put("x_email", ""); o.put("x_pass", ""); o.put("dob", ""); o.put("note", ""); o.put("tag", "");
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

    private void showProfileVaultDialog(final int idx) {
        try {
            final JSONObject p = profiles.getJSONObject(idx);
            ScrollView sv = new ScrollView(this);
            LinearLayout lay = new LinearLayout(this);
            lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(16), dp(12), dp(16), dp(12));
            final String hdr = p.optString("cookies_header", "");
            final String jsn = p.optString("cookies_json", "[]");

            Button b1 = new Button(this); b1.setText("📋 Copy Header String (Google Sheets)");
            b1.setOnClickListener(v -> { ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("hdr", hdr)); Toast.makeText(this, "Copied ✅", Toast.LENGTH_SHORT).show(); });
            Button b2 = new Button(this); b2.setText("🍪 Copy Pure JSON");
            b2.setOnClickListener(v -> { ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("json", jsn)); Toast.makeText(this, "Copied ✅", Toast.LENGTH_SHORT).show(); });
            final EditText etCk = mkEdit("Cookies", hdr.isEmpty() ? jsn : hdr); etCk.setMinLines(4);

            lay.addView(b1); lay.addView(b2); lay.addView(etCk);
            sv.addView(lay);
            new AlertDialog.Builder(this).setTitle("Cookie Vault: " + p.optString("name")).setView(sv)
                .setPositiveButton("Save", (d, w) -> {
                    try {
                        String val = etCk.getText().toString().trim();
                        if (val.startsWith("[")) p.put("cookies_json", val); else p.put("cookies_header", val);
                        profiles.put(idx, p); ProfileStore.saveProfiles(this, profiles); renderActiveTab();
                    } catch (Exception ignored) {}
                }).setNegativeButton("Close", null).show();
        } catch (Exception ignored) {}
    }

    private void showEngineSettings() {
        ScrollView sv = new ScrollView(this);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(16), dp(12), dp(16), dp(12));

        final EditText etLim = mkEdit("Backup Warning After X Accounts (Default 5)", String.valueOf(sp.getInt("backup_guard_limit", 5)));
        etLim.setInputType(InputType.TYPE_CLASS_NUMBER);
        final EditText etFb = mkEdit("Firebase Realtime DB URL", sp.getString("fb_url", ""));
        final EditText etSec = mkEdit("Firebase Secret (Optional)", sp.getString("fb_secret", ""));
        final EditText etUsr = mkEdit("Workspace User ID", sp.getString("workspace_user", "rafi_admin"));
        final EditText etGem = mkEdit("Gemini API Key (Optional)", sp.getString("gemini_key", ""));
        final EditText etHot = mkEdit("Remote Hot-Patch JS URL (Self-Heal)", sp.getString("hot_patch_url", ""));
        final CheckBox cbAnim = new CheckBox(this); cbAnim.setText("Smooth Low-RAM Mode (Reduce X Animations)"); cbAnim.setChecked(sp.getBoolean("reduce_motion", true));

        lay.addView(etLim); lay.addView(etFb); lay.addView(etSec); lay.addView(etUsr); lay.addView(etGem); lay.addView(etHot); lay.addView(cbAnim);
        sv.addView(lay);

        new AlertDialog.Builder(this).setTitle("⚡ Engine, Backup Guard & AI Settings").setView(sv)
            .setPositiveButton("Save", (d, w) -> {
                int lim = 5;
                try { lim = Math.max(1, Math.min(50, Integer.parseInt(etLim.getText().toString().trim()))); } catch (Exception ignored) {}
                sp.edit().putInt("backup_guard_limit", lim)
                    .putString("fb_url", etFb.getText().toString().trim())
                    .putString("fb_secret", etSec.getText().toString().trim())
                    .putString("workspace_user", etUsr.getText().toString().trim())
                    .putString("gemini_key", etGem.getText().toString().trim())
                    .putString("hot_patch_url", etHot.getText().toString().trim())
                    .putBoolean("reduce_motion", cbAnim.isChecked()).apply();
                renderActiveTab();
                Toast.makeText(this, "Settings Saved ✅", Toast.LENGTH_SHORT).show();
            }).setNegativeButton("Cancel", null).show();
    }

    private void showFirebaseSyncDialog() {
        String[] opts = {"☁️ Upload All Profiles to Firebase", "📥 Restore Profiles from Firebase"};
        new AlertDialog.Builder(this).setTitle("Firebase Cloud Sync").setItems(opts, (d, w) -> {
            final boolean up = (w == 0);
            new Thread(() -> {
                try {
                    final String res = ProfileStore.syncToFirebase(this, up);
                    handler.post(() -> {
                        if (!up) profiles = ProfileStore.loadProfiles(this);
                        renderActiveTab();
                        Toast.makeText(this, res, Toast.LENGTH_LONG).show();
                    });
                } catch (Exception e) { handler.post(() -> Toast.makeText(this, "Err: " + e.getMessage(), Toast.LENGTH_LONG).show()); }
            }).start();
        }).show();
    }

    private void showZipBackupDialog() {
        String[] opts = {"🗜️ Create Full ZIP Backup", "📥 Restore ZIP Backup"};
        new AlertDialog.Builder(this).setTitle("ZIP Backup").setItems(opts, (d, w) -> {
            if (w == 0) {
                try {
                    File f = ProfileStore.createFullZipBackup(this);
                    renderActiveTab();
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
