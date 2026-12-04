package com.rafi.antibsr2;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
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
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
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
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MainActivity extends Activity {

    private SharedPreferences sp;
    private LinearLayout rootLayout, contentContainer, bottomBar;
    private JSONArray profiles = new JSONArray();
    private JSONArray proxies = new JSONArray();
    private JSONArray trash = new JSONArray();
    private List<String> folders = new ArrayList<>();
    private String currentFolder = "All Profiles";
    private String searchQ = "";
    private boolean hackerTheme = true;
    private int activeTab = 0; // 0=Profiles, 1=Proxies, 2=Settings, 3=Account
    private Handler handler = new Handler(Looper.getMainLooper());
    private static final int REQ_RESTORE_ZIP = 401;

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private String bgMain() { return hackerTheme ? "#0B0F17" : "#F3F5F9"; }
    private String bgCard() { return hackerTheme ? "#121926" : "#FFFFFF"; }
    private String borderCard() { return hackerTheme ? "#1F2937" : "#E2E8F0"; }
    private String txtPrimary() { return hackerTheme ? "#F8FAFC" : "#0F172A"; }
    private String txtSub() { return hackerTheme ? "#94A3B8" : "#64748B"; }
    private String accent() { return hackerTheme ? "#00E676" : "#2563EB"; }

    private GradientDrawable roundBox(String fill, String stroke, int rad) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.parseColor(fill));
        g.setCornerRadius(dp(rad));
        if (stroke != null) g.setStroke(dp(1), Color.parseColor(stroke));
        return g;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTaskDescription(new ActivityManager.TaskDescription("Anti BSR v2.1 Pro"));
        sp = getSharedPreferences("ABSR_V2", MODE_PRIVATE);
        hackerTheme = sp.getBoolean("hacker_theme", true);
        loadFolders();
        buildRootShell();
        askPerms();
    }

    @Override
    protected void onResume() {
        super.onResume();
        profiles = ProfileStore.loadProfiles(this);
        proxies = ProfileStore.loadProxies(this);
        trash = ProfileStore.loadTrash(this);
        if (profiles.length() == 0) bulkCreate(3, "Twitter All Account", "", true);
        renderActiveTab();
    }

    private void askPerms() {
        if (Build.VERSION.SDK_INT >= 23) {
            List<String> req = new ArrayList<>();
            String[] ps = {"android.permission.CAMERA", "android.permission.RECORD_AUDIO", "android.permission.WRITE_EXTERNAL_STORAGE"};
            for (String p : ps) {
                if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) req.add(p);
            }
            if (!req.isEmpty()) requestPermissions(req.toArray(new String[0]), 101);
        }
    }

    private void loadFolders() {
        folders.clear();
        try {
            JSONArray a = new JSONArray(sp.getString("folders", "[\"All Profiles\",\"Twitter All Account\",\"Facebook Profiles\"]"));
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

        // Top App Bar (MAIT TECH PRO Inspired Clean Header)
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setBackgroundColor(Color.parseColor(bgCard()));
        topBar.setPadding(dp(14), dp(12), dp(14), dp(12));

        TextView badge = new TextView(this);
        badge.setText("A");
        badge.setTextColor(Color.WHITE);
        badge.setTextSize(16);
        badge.setTypeface(null, Typeface.BOLD);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(roundBox("#2563EB", null, 20));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(36), dp(36));
        blp.setMargins(0, 0, dp(10), 0);
        badge.setLayoutParams(blp);

        TextView title = new TextView(this);
        title.setText("ANTI BSR\nPRO v2.1");
        title.setTextColor(Color.parseColor(accent()));
        title.setTextSize(13);
        title.setTypeface(null, Typeface.BOLD);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button bTheme = new Button(this);
        bTheme.setText(hackerTheme ? "Hacker" : "Light");
        bTheme.setTextColor(Color.parseColor(accent()));
        bTheme.setTextSize(11);
        bTheme.setAllCaps(false);
        bTheme.setMinHeight(0); bTheme.setMinimumHeight(0);
        bTheme.setPadding(dp(12), dp(6), dp(12), dp(6));
        bTheme.setBackground(roundBox(bgMain(), accent(), 18));
        bTheme.setOnClickListener(v -> {
            hackerTheme = !hackerTheme;
            sp.edit().putBoolean("hacker_theme", hackerTheme).apply();
            buildRootShell();
            renderActiveTab();
        });

        TextView proPill = new TextView(this);
        proPill.setText("👑 GECKO");
        proPill.setTextColor(Color.parseColor("#F59E0B"));
        proPill.setTextSize(11);
        proPill.setTypeface(null, Typeface.BOLD);
        proPill.setBackground(roundBox(hackerTheme ? "#1F1A0D" : "#FEF3C7", "#F59E0B", 16));
        proPill.setPadding(dp(10), dp(6), dp(10), dp(6));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        plp.setMargins(dp(8), 0, 0, 0);
        proPill.setLayoutParams(plp);

        topBar.addView(badge); topBar.addView(title); topBar.addView(bTheme); topBar.addView(proPill);

        ScrollView sv = new ScrollView(this);
        sv.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        contentContainer = new LinearLayout(this);
        contentContainer.setOrientation(LinearLayout.VERTICAL);
        contentContainer.setPadding(dp(14), dp(12), dp(14), dp(24));
        sv.addView(contentContainer);

        // Bottom Navigation Bar (Profiles | Proxies | + | Settings | Account)
        bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setGravity(Gravity.CENTER_VERTICAL);
        bottomBar.setBackgroundColor(Color.parseColor(bgCard()));
        bottomBar.setPadding(dp(6), dp(8), dp(6), dp(8));

        bottomBar.addView(navItem("📚\nProfiles", 0));
        bottomBar.addView(navItem("🌐\nProxies", 1));

        Button fabPlus = new Button(this);
        fabPlus.setText("+");
        fabPlus.setTextColor(hackerTheme ? Color.BLACK : Color.WHITE);
        fabPlus.setTextSize(22);
        fabPlus.setTypeface(null, Typeface.BOLD);
        fabPlus.setMinHeight(0); fabPlus.setMinimumHeight(0);
        fabPlus.setBackground(roundBox(accent(), null, 28));
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(dp(50), dp(50));
        flp.setMargins(dp(6), 0, dp(6), 0);
        fabPlus.setLayoutParams(flp);
        fabPlus.setOnClickListener(v -> showCreateMenuDialog());
        bottomBar.addView(fabPlus);

        bottomBar.addView(navItem("⚙️\nSettings", 2));
        bottomBar.addView(navItem("👤\nTools", 3));

        rootLayout.addView(topBar);
        rootLayout.addView(sv);
        rootLayout.addView(bottomBar);
        setContentView(rootLayout);
    }

    private LinearLayout navItem(String label, final int tabIdx) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(11);
        tv.setTypeface(null, activeTab == tabIdx ? Typeface.BOLD : Typeface.NORMAL);
        tv.setTextColor(Color.parseColor(activeTab == tabIdx ? accent() : txtSub()));
        box.addView(tv);
        box.setOnClickListener(v -> {
            activeTab = tabIdx;
            buildRootShell();
            renderActiveTab();
        });
        return box;
    }

    private void renderActiveTab() {
        contentContainer.removeAllViews();
        if (activeTab == 0) renderProfilesTab();
        else if (activeTab == 1) renderProxiesTab();
        else if (activeTab == 2) renderSettingsTab();
        else renderToolsTab();
    }

    private void renderProfilesTab() {
        // 1. Protection Active Card
        LinearLayout prot = new LinearLayout(this);
        prot.setOrientation(LinearLayout.HORIZONTAL);
        prot.setGravity(Gravity.CENTER_VERTICAL);
        prot.setBackground(roundBox(bgCard(), borderCard(), 14));
        prot.setPadding(dp(12), dp(12), dp(12), dp(12));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        plp.setMargins(0, 0, 0, dp(12));
        prot.setLayoutParams(plp);

        TextView sh = new TextView(this);
        sh.setText("🛡️");
        sh.setTextSize(22);
        sh.setPadding(0, 0, dp(10), 0);

        TextView pTxt = new TextView(this);
        pTxt.setText("● Protection Active\nNative Mozilla GeckoView 134 C++ Engine, WebRTC & Container Isolation enabled.");
        pTxt.setTextColor(Color.parseColor(txtPrimary()));
        pTxt.setTextSize(12);
        prot.addView(sh); prot.addView(pTxt);
        contentContainer.addView(prot);

        // 2. Real Stats Row (3 Cards)
        int liveCnt = 0;
        for (int i = 0; i < profiles.length(); i++) {
            JSONObject o = profiles.optJSONObject(i);
            if (o != null && "LIVE".equals(o.optString("x_status"))) liveCnt++;
        }
        LinearLayout statsRow = new LinearLayout(this);
        statsRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.setMargins(0, 0, 0, dp(12));
        statsRow.setLayoutParams(slp);
        statsRow.addView(statCard(String.valueOf(profiles.length()), "Profiles", accent()));
        statsRow.addView(statCard(String.valueOf(liveCnt), "X Live", "#10B981"));
        statsRow.addView(statCard(String.valueOf(proxies.length()), "Proxies", "#38BDF8"));
        contentContainer.addView(statsRow);

        // 3. Search Bar + Quick Bulk Lightning Button
        LinearLayout sRow = new LinearLayout(this);
        sRow.setOrientation(LinearLayout.HORIZONTAL);
        sRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams srlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        srlp.setMargins(0, 0, 0, dp(10));
        sRow.setLayoutParams(srlp);

        EditText etS = new EditText(this);
        etS.setHint("Search profiles, @user, note...");
        etS.setText(searchQ);
        etS.setTextColor(Color.parseColor(txtPrimary()));
        etS.setHintTextColor(Color.parseColor(txtSub()));
        etS.setTextSize(13); etS.setSingleLine(true);
        etS.setBackground(roundBox(bgCard(), borderCard(), 12));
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
        bBolt.setTextSize(16);
        bBolt.setMinHeight(0); bBolt.setMinimumHeight(0);
        bBolt.setBackground(roundBox(bgCard(), borderCard(), 12));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(44), dp(42));
        blp.setMargins(dp(8), 0, 0, 0);
        bBolt.setLayoutParams(blp);
        bBolt.setOnClickListener(v -> showBulkOperationsMenu());

        sRow.addView(etS); sRow.addView(bBolt);
        contentContainer.addView(sRow);

        // 4. Folder Filter Pills
        HorizontalScrollView fScr = new HorizontalScrollView(this);
        fScr.setHorizontalScrollBarEnabled(false);
        LinearLayout fStrip = new LinearLayout(this);
        fStrip.setOrientation(LinearLayout.HORIZONTAL);
        fStrip.setPadding(0, 0, 0, dp(10));
        for (final String f : folders) {
            boolean act = f.equals(currentFolder);
            Button pb = new Button(this);
            pb.setText(f);
            pb.setTextColor(act ? (hackerTheme ? Color.BLACK : Color.WHITE) : Color.parseColor(txtPrimary()));
            pb.setTextSize(11); pb.setAllCaps(false); pb.setTypeface(null, Typeface.BOLD);
            pb.setMinHeight(0); pb.setMinimumHeight(0);
            pb.setPadding(dp(14), dp(7), dp(14), dp(7));
            pb.setBackground(roundBox(act ? accent() : bgCard(), act ? null : borderCard(), 20));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, dp(8), 0);
            pb.setLayoutParams(lp);
            pb.setOnClickListener(v -> { currentFolder = f; renderActiveTab(); });
            fStrip.addView(pb);
        }
        Button addF = new Button(this);
        addF.setText("+ Folder");
        addF.setTextColor(Color.parseColor(accent()));
        addF.setTextSize(11); addF.setAllCaps(false);
        addF.setMinHeight(0); addF.setMinimumHeight(0);
        addF.setPadding(dp(12), dp(7), dp(12), dp(7));
        addF.setBackground(roundBox(bgCard(), accent(), 20));
        addF.setOnClickListener(v -> showAddFolderDialog());
        fStrip.addView(addF);
        fScr.addView(fStrip);
        contentContainer.addView(fScr);

        // 5. Profile Cards Container
        LinearLayout cardsHost = new LinearLayout(this);
        cardsHost.setId(View.generateViewId());
        cardsHost.setTag("CARDS_HOST");
        cardsHost.setOrientation(LinearLayout.VERTICAL);
        contentContainer.addView(cardsHost);
        renderProfileCardsOnly();
    }

    private void renderProfileCardsOnly() {
        LinearLayout host = contentContainer.findViewWithTag("CARDS_HOST");
        if (host == null) return;
        host.removeAllViews();

        for (int i = 0; i < profiles.length(); i++) {
            final int idx = i;
            final JSONObject p = profiles.optJSONObject(i);
            if (p == null) continue;
            String f = p.optString("folder", "Twitter All Account");
            if (!"All Profiles".equals(currentFolder) && !currentFolder.equals(f)) continue;
            String name = p.optString("name", "Profile " + (i + 1));
            String u = p.optString("x_user", "");
            String note = p.optString("note", "");
            if (!searchQ.isEmpty() && !name.toLowerCase().contains(searchQ) && !u.toLowerCase().contains(searchQ) && !note.toLowerCase().contains(searchQ)) continue;

            String st = p.optString("x_status", "NEW");
            String dotColor = "LIVE".equals(st) ? "#10B981" : ("SUSPENDED".equals(st) ? "#EF4444" : "#38BDF8");

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackground(roundBox(bgCard(), borderCard(), 16));
            card.setPadding(dp(12), dp(12), dp(10), dp(12));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.setMargins(0, 0, 0, dp(10));
            card.setLayoutParams(clp);

            // Status Dot + Fox Icon
            TextView icon = new TextView(this);
            icon.setText("🦊");
            icon.setTextSize(22);
            icon.setGravity(Gravity.CENTER);
            icon.setBackground(roundBox(bgMain(), dotColor, 14));
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(44), dp(44));
            ilp.setMargins(0, 0, dp(12), 0);
            icon.setLayoutParams(ilp);

            // Middle Info
            LinearLayout mid = new LinearLayout(this);
            mid.setOrientation(LinearLayout.VERTICAL);
            mid.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvTitle = new TextView(this);
            tvTitle.setText(name + (u.isEmpty() ? "" : " (@" + u + ")"));
            tvTitle.setTextColor(Color.parseColor(txtPrimary()));
            tvTitle.setTextSize(14); tvTitle.setTypeface(null, Typeface.BOLD); tvTitle.setSingleLine(true);

            String px = p.optString("proxy", "").isEmpty() ? "Direct SIM/WiFi" : p.optString("proxy");
            String ck = p.optString("cookies_header", "").contains("auth_token") ? "🍪 Auth OK" : "No Cookie";
            TextView tvSub = new TextView(this);
            tvSub.setText("🌐 " + px + " • " + ck + "\nAndroid • " + p.optString("device", "Pixel 8 Pro") + " • " + p.optString("res", "393x873"));
            tvSub.setTextColor(Color.parseColor(txtSub()));
            tvSub.setTextSize(11);

            mid.addView(tvTitle); mid.addView(tvSub);

            // Circular Play Button
            Button bPlay = new Button(this);
            bPlay.setText("▶");
            bPlay.setTextColor(hackerTheme ? Color.BLACK : Color.WHITE);
            bPlay.setTextSize(14);
            bPlay.setMinHeight(0); bPlay.setMinimumHeight(0);
            bPlay.setBackground(roundBox(accent(), null, 22));
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(dp(42), dp(42));
            plp.setMargins(dp(8), 0, dp(4), 0);
            bPlay.setLayoutParams(plp);
            bPlay.setOnClickListener(v -> launchProfile(idx));

            // 3-Dot Action Menu
            Button bMenu = new Button(this);
            bMenu.setText("⋮");
            bMenu.setTextColor(Color.parseColor(txtPrimary()));
            bMenu.setTextSize(18);
            bMenu.setMinHeight(0); bMenu.setMinimumHeight(0);
            bMenu.setBackgroundColor(Color.TRANSPARENT);
            bMenu.setLayoutParams(new LinearLayout.LayoutParams(dp(30), dp(42)));
            bMenu.setOnClickListener(v -> showProfileMenu(idx));

            card.addView(icon); card.addView(mid); card.addView(bPlay); card.addView(bMenu);
            host.addView(card);
        }
    }

    private LinearLayout statCard(String big, String lbl, String color) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(roundBox(bgCard(), borderCard(), 14));
        c.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(3), 0, dp(3), 0);
        c.setLayoutParams(lp);
        TextView t1 = new TextView(this);
        t1.setText(big); t1.setTextColor(Color.parseColor(color)); t1.setTextSize(20); t1.setTypeface(null, Typeface.BOLD);
        TextView t2 = new TextView(this);
        t2.setText(lbl); t2.setTextColor(Color.parseColor(txtSub())); t2.setTextSize(11);
        c.addView(t1); c.addView(t2);
        return c;
    }

    private void renderProxiesTab() {
        TextView h = new TextView(this);
        h.setText("🌐 Saved Proxies (" + proxies.length() + ")");
        h.setTextColor(Color.parseColor(txtPrimary())); h.setTextSize(16); h.setTypeface(null, Typeface.BOLD);
        h.setPadding(0, 0, 0, dp(10));
        contentContainer.addView(h);

        Button bAdd = new Button(this);
        bAdd.setText("+ Add Bulk Proxies (ip:port:user:pass or socks5://...)");
        bAdd.setTextColor(hackerTheme ? Color.BLACK : Color.WHITE);
        bAdd.setAllCaps(false); bAdd.setTypeface(null, Typeface.BOLD);
        bAdd.setBackground(roundBox(accent(), null, 12));
        bAdd.setOnClickListener(v -> {
            final EditText et = new EditText(this);
            et.setHint("Paste 1 proxy per line...");
            et.setMinLines(4);
            new AlertDialog.Builder(this).setTitle("Add Proxies").setView(et)
                .setPositiveButton("Save", (d, w) -> {
                    for (String line : et.getText().toString().split("\n")) {
                        String s = line.trim();
                        if (!s.isEmpty()) proxies.put(s);
                    }
                    ProfileStore.saveProxies(this, proxies);
                    renderActiveTab();
                }).setNegativeButton("Cancel", null).show();
        });
        contentContainer.addView(bAdd);

        for (int i = 0; i < proxies.length(); i++) {
            final int pi = i;
            String px = proxies.optString(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(roundBox(bgCard(), borderCard(), 12));
            row.setPadding(dp(12), dp(10), dp(12), dp(10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, dp(8), 0, 0); row.setLayoutParams(lp);

            TextView t = new TextView(this);
            t.setText((i + 1) + ". " + px);
            t.setTextColor(Color.parseColor(txtPrimary())); t.setTextSize(12);
            t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            Button del = new Button(this);
            del.setText("🗑️"); del.setBackgroundColor(Color.TRANSPARENT);
            del.setOnClickListener(v -> { proxies.remove(pi); ProfileStore.saveProxies(this, proxies); renderActiveTab(); });
            row.addView(t); row.addView(del);
            contentContainer.addView(row);
        }
    }

    private void renderSettingsTab() {
        contentContainer.addView(actionCard("⚡ Engine Speed, Firebase & Gemini AI", "X অ্যানিমেশন কমানো, Firebase URL ও Gemini API Key সেট করুন", v -> showEngineSettings()));
        contentContainer.addView(actionCard("☁️ Firebase Cloud Sync", "সব প্রোফাইল ক্লাউডে আপলোড বা অন্য ফোনে রিস্টোর করুন", v -> showFirebaseSyncDialog()));
        contentContainer.addView(actionCard("🗜️ Full ZIP Backup & Restore", "Downloads ফোল্ডারে সম্পূর্ণ ব্যাকআপ নিন বা রিস্টোর করুন", v -> showZipBackupDialog()));
        contentContainer.addView(actionCard("🐛 Export Bug Report", "কোনো এরর হলে Downloads-এ লগ ফাইল এক্সপোর্ট করুন", v -> {
            try {
                File f = ProfileStore.exportBugReportToDownloads(this);
                Toast.makeText(this, "Saved: " + f.getAbsolutePath(), Toast.LENGTH_LONG).show();
            } catch (Exception e) { Toast.makeText(this, "Err: " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
        }));
    }

    private void renderToolsTab() {
        contentContainer.addView(actionCard("🔍 4-API X Live Checker", "বাইরে থেকেই চেক করুন কোন X আইডি LIVE আর কোনটা SUSPENDED", v -> run4ApiXChecker()));
        contentContainer.addView(actionCard("✨ 1-Click Organize Serials", "সব প্রোফাইল #1 থেকে সুন্দর সিরিয়ালে সাজিয়ে নিন", v -> {
            profiles = ProfileStore.organizeFolder(profiles, currentFolder, "X-ID-#");
            ProfileStore.saveProfiles(this, profiles);
            Toast.makeText(this, "Organized ✅", Toast.LENGTH_SHORT).show();
        }));
        contentContainer.addView(actionCard("🗑️ Trash Bin (" + trash.length() + ")", "ডিলিট করা প্রোফাইল রিস্টোর করুন বা স্থায়ীভাবে মুছুন", v -> showTrashDialog()));
        contentContainer.addView(actionCard("🔋 Background Power Mode", "ব্যাকগ্রাউন্ডে ব্রাউজার কিল হওয়া বন্ধ করুন", v -> requestBatteryIgnore()));
    }

    private LinearLayout actionCard(String title, String sub, View.OnClickListener click) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(roundBox(bgCard(), borderCard(), 14));
        c.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(10)); c.setLayoutParams(lp);
        TextView t1 = new TextView(this);
        t1.setText(title); t1.setTextColor(Color.parseColor(txtPrimary())); t1.setTextSize(14); t1.setTypeface(null, Typeface.BOLD);
        TextView t2 = new TextView(this);
        t2.setText(sub); t2.setTextColor(Color.parseColor(txtSub())); t2.setTextSize(11);
        c.addView(t1); c.addView(t2);
        c.setOnClickListener(click);
        return c;
    }

    private void launchProfile(int idx) {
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

    private void showProfileMenu(final int idx) {
        String name = profiles.optJSONObject(idx).optString("name", "Profile");
        String[] opts = {"▶ Launch Browser", "⚙️ Edit Profile (Proxy, UA, Notes)", "🍪 Cookie & Account Vault", "📄 Duplicate Profile", "🗑️ Move to Trash"};
        new AlertDialog.Builder(this).setTitle(name).setItems(opts, (d, w) -> {
            if (w == 0) launchProfile(idx);
            else if (w == 1) showEditProfileDialog(idx);
            else if (w == 2) showProfileVaultDialog(idx);
            else if (w == 3) {
                try {
                    JSONObject copy = new JSONObject(profiles.getJSONObject(idx).toString());
                    copy.put("id", "P" + System.currentTimeMillis() + "_" + new Random().nextInt(9999));
                    copy.put("name", copy.optString("name") + " Copy");
                    profiles.put(copy);
                    ProfileStore.saveProfiles(this, profiles);
                    renderActiveTab();
                } catch (Exception ignored) {}
            } else if (w == 4) {
                trash.put(profiles.optJSONObject(idx));
                profiles.remove(idx);
                ProfileStore.saveTrash(this, trash);
                ProfileStore.saveProfiles(this, profiles);
                renderActiveTab();
            }
        }).show();
    }

    private void showCreateMenuDialog() {
        String[] opts = {"⚡ Bulk Create Profiles (1 - 10,000)", "➕ Single Profile Setup"};
        new AlertDialog.Builder(this).setTitle("Create Profile").setItems(opts, (d, w) -> showBulkCreateDialog(w == 1 ? 1 : 10)).show();
    }

    private void showBulkOperationsMenu() {
        String[] opts = {"⚡ Bulk Create Profiles", "🎲 Rotate Firefox UA for All", "🔍 4-API X Live Check All", "✨ Organize Serials"};
        new AlertDialog.Builder(this).setTitle("Bulk & Batch Operations").setItems(opts, (d, w) -> {
            if (w == 0) showBulkCreateDialog(10);
            else if (w == 1) {
                try {
                    for (int i = 0; i < profiles.length(); i++) {
                        JSONObject o = profiles.getJSONObject(i);
                        o.put("ua", ProfileStore.generateRealFirefoxUA());
                        profiles.put(i, o);
                    }
                    ProfileStore.saveProfiles(this, profiles);
                    renderActiveTab();
                    Toast.makeText(this, "All UAs rotated ✅", Toast.LENGTH_SHORT).show();
                } catch (Exception ignored) {}
            } else if (w == 2) run4ApiXChecker();
            else {
                profiles = ProfileStore.organizeFolder(profiles, currentFolder, "X-ID-#");
                ProfileStore.saveProfiles(this, profiles);
                renderActiveTab();
            }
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
                o.put("ua", ProfileStore.generateRealFirefoxUA());
                o.put("proxy", proxyLines.length > 0 ? proxyLines[i % proxyLines.length].trim() : "");
                o.put("webrtc_block", webrtcBlock);
                o.put("start_url", folder.toLowerCase().contains("face") ? "https://m.facebook.com" : "https://x.com");
                o.put("x_user", ""); o.put("x_email", ""); o.put("x_pass", ""); o.put("note", "");
                o.put("cookies_header", ""); o.put("cookies_json", "[]"); o.put("x_status", "NEW");
                profiles.put(o);
            }
            ProfileStore.saveProfiles(this, profiles);
        } catch (Exception ignored) {}
    }

    private void showBulkCreateDialog(int defCount) {
        ScrollView sv = new ScrollView(this);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(dp(18), dp(14), dp(18), dp(14));

        final EditText etCnt = new EditText(this);
        etCnt.setHint("Number of Profiles (1 - 10000)");
        etCnt.setInputType(InputType.TYPE_CLASS_NUMBER);
        etCnt.setText(String.valueOf(defCount));

        final Spinner spF = new Spinner(this);
        final List<String> opts = new ArrayList<>();
        for (String f : folders) if (!"All Profiles".equals(f)) opts.add(f);
        if (opts.isEmpty()) opts.add("Twitter All Account");
        spF.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, opts));

        final EditText etPx = new EditText(this);
        etPx.setHint("Bulk Proxies (optional, 1 per line: ip:port:user:pass)");
        etPx.setMinLines(3);

        lay.addView(etCnt); lay.addView(spF); lay.addView(etPx);
        sv.addView(lay);

        new AlertDialog.Builder(this).setTitle("Create Profiles").setView(sv)
            .setPositiveButton("Generate Now", (d, w) -> {
                int c = defCount;
                try { c = Math.max(1, Math.min(10000, Integer.parseInt(etCnt.getText().toString().trim()))); } catch (Exception ignored) {}
                String chosen = opts.get(spF.getSelectedItemPosition());
                bulkCreate(c, chosen, etPx.getText().toString(), true);
                activeTab = 0; renderActiveTab();
                Toast.makeText(this, c + " profiles created ✅", Toast.LENGTH_SHORT).show();
            }).setNegativeButton("Cancel", null).show();
    }

    private void showEditProfileDialog(final int idx) {
        try {
            final JSONObject p = profiles.getJSONObject(idx);
            ScrollView sv = new ScrollView(this);
            LinearLayout lay = new LinearLayout(this);
            lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(18), dp(14), dp(18), dp(14));

            final EditText etName = new EditText(this); etName.setHint("Name"); etName.setText(p.optString("name"));
            final EditText etU = new EditText(this); etU.setHint("X Username"); etU.setText(p.optString("x_user"));
            final EditText etEm = new EditText(this); etEm.setHint("Email"); etEm.setText(p.optString("x_email"));
            final EditText etPw = new EditText(this); etPw.setHint("Password"); etPw.setText(p.optString("x_pass"));
            final EditText etPx = new EditText(this); etPx.setHint("Proxy (ip:port:user:pass)"); etPx.setText(p.optString("proxy"));
            final EditText etUa = new EditText(this); etUa.setHint("User-Agent"); etUa.setText(p.optString("ua"));
            final EditText etNote = new EditText(this); etNote.setHint("Notes"); etNote.setText(p.optString("note"));

            lay.addView(etName); lay.addView(etU); lay.addView(etEm); lay.addView(etPw); lay.addView(etPx); lay.addView(etUa); lay.addView(etNote);
            sv.addView(lay);

            new AlertDialog.Builder(this).setTitle("Edit Profile").setView(sv)
                .setPositiveButton("Save", (d, w) -> {
                    try {
                        p.put("name", etName.getText().toString().trim());
                        p.put("x_user", etU.getText().toString().trim().replace("@", ""));
                        p.put("x_email", etEm.getText().toString().trim());
                        p.put("x_pass", etPw.getText().toString().trim());
                        p.put("proxy", etPx.getText().toString().trim());
                        p.put("ua", etUa.getText().toString().trim());
                        p.put("note", etNote.getText().toString().trim());
                        profiles.put(idx, p);
                        ProfileStore.saveProfiles(this, profiles);
                        renderActiveTab();
                    } catch (Exception ignored) {}
                }).setNegativeButton("Cancel", null).show();
        } catch (Exception ignored) {}
    }

    private void showProfileVaultDialog(final int idx) {
        try {
            final JSONObject p = profiles.getJSONObject(idx);
            ScrollView sv = new ScrollView(this);
            LinearLayout lay = new LinearLayout(this);
            lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(16), dp(12), dp(16), dp(12));

            final String hdr = p.optString("cookies_header", "");
            final String jsn = p.optString("cookies_json", "[]");

            Button bCopyHdr = new Button(this); bCopyHdr.setText("📋 Copy Header String (Google Sheets)");
            bCopyHdr.setOnClickListener(v -> {
                ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("hdr", hdr));
                Toast.makeText(this, "Header String Copied ✅", Toast.LENGTH_SHORT).show();
            });
            Button bCopyJsn = new Button(this); bCopyJsn.setText("🍪 Copy Pure JSON");
            bCopyJsn.setOnClickListener(v -> {
                ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("json", jsn));
                Toast.makeText(this, "Pure JSON Copied ✅", Toast.LENGTH_SHORT).show();
            });

            final EditText etCk = new EditText(this);
            etCk.setText(hdr.isEmpty() ? jsn : hdr); etCk.setMinLines(4);

            lay.addView(bCopyHdr); lay.addView(bCopyJsn); lay.addView(etCk);
            sv.addView(lay);

            new AlertDialog.Builder(this).setTitle("Cookie Vault: " + p.optString("name")).setView(sv)
                .setPositiveButton("Save Cookies", (d, w) -> {
                    try {
                        String val = etCk.getText().toString().trim();
                        if (val.startsWith("[")) p.put("cookies_json", val);
                        else p.put("cookies_header", val);
                        profiles.put(idx, p); ProfileStore.saveProfiles(this, profiles);
                        renderActiveTab();
                    } catch (Exception ignored) {}
                }).setNegativeButton("Close", null).show();
        } catch (Exception ignored) {}
    }

    private void showEngineSettings() {
        ScrollView sv = new ScrollView(this);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(18), dp(14), dp(18), dp(14));

        final EditText etFb = new EditText(this); etFb.setHint("Firebase DB URL"); etFb.setText(sp.getString("fb_url", ""));
        final EditText etSec = new EditText(this); etSec.setHint("Firebase Secret (Optional)"); etSec.setText(sp.getString("fb_secret", ""));
        final EditText etUsr = new EditText(this); etUsr.setHint("Workspace User"); etUsr.setText(sp.getString("workspace_user", "rafi_admin"));
        final EditText etGem = new EditText(this); etGem.setHint("Gemini API Key (Optional)"); etGem.setText(sp.getString("gemini_key", ""));
        final CheckBox cbAnim = new CheckBox(this); cbAnim.setText("Reduce X Animations (Fast Mode)"); cbAnim.setChecked(sp.getBoolean("reduce_motion", true));

        lay.addView(etFb); lay.addView(etSec); lay.addView(etUsr); lay.addView(etGem); lay.addView(cbAnim);
        sv.addView(lay);

        new AlertDialog.Builder(this).setTitle("Engine, Cloud & AI Settings").setView(sv)
            .setPositiveButton("Save", (d, w) -> {
                sp.edit().putString("fb_url", etFb.getText().toString().trim())
                    .putString("fb_secret", etSec.getText().toString().trim())
                    .putString("workspace_user", etUsr.getText().toString().trim())
                    .putString("gemini_key", etGem.getText().toString().trim())
                    .putBoolean("reduce_motion", cbAnim.isChecked()).apply();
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
                        if (!up) { profiles = ProfileStore.loadProfiles(this); renderActiveTab(); }
                        Toast.makeText(this, res, Toast.LENGTH_LONG).show();
                    });
                } catch (Exception e) {
                    handler.post(() -> Toast.makeText(this, "Err: " + e.getMessage(), Toast.LENGTH_LONG).show());
                }
            }).start();
        }).show();
    }

    private void showZipBackupDialog() {
        String[] opts = {"🗜️ Create Full ZIP Backup", "📥 Restore ZIP Backup"};
        new AlertDialog.Builder(this).setTitle("ZIP Backup").setItems(opts, (d, w) -> {
            if (w == 0) {
                try {
                    File f = ProfileStore.createFullZipBackup(this);
                    Toast.makeText(this, "Backup saved:\n" + f.getAbsolutePath(), Toast.LENGTH_LONG).show();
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
                profiles = ProfileStore.loadProfiles(this);
                proxies = ProfileStore.loadProxies(this);
                renderActiveTab();
                Toast.makeText(this, "ZIP Restored ✅", Toast.LENGTH_LONG).show();
            } catch (Exception e) { Toast.makeText(this, "Restore Err: " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
        }
    }

    private void showAddFolderDialog() {
        final EditText et = new EditText(this); et.setHint("Folder Name");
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
            ProfileStore.saveProfiles(this, profiles); ProfileStore.saveTrash(this, trash);
            renderActiveTab();
        }).setNegativeButton("Empty All", (d, w) -> { trash = new JSONArray(); ProfileStore.saveTrash(this, trash); renderActiveTab(); }).show();
    }

    private void run4ApiXChecker() {
        Toast.makeText(this, "Checking X accounts...", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            int chk = 0, lv = 0, dd = 0;
            for (int i = 0; i < profiles.length(); i++) {
                try {
                    JSONObject p = profiles.getJSONObject(i);
                    String u = p.optString("x_user", "").trim().replace("@", "");
                    if (u.isEmpty()) continue;
                    chk++;
                    String st = "CHECK";
                    String[] eps = {
                        "https://cdn.syndication.twimg.com/timeline/profile?screen_name=" + u,
                        "https://publish.twitter.com/oembed?url=https://twitter.com/" + u,
                        "https://api.fxtwitter.com/" + u
                    };
                    for (String ep : eps) {
                        try {
                            HttpURLConnection c = (HttpURLConnection) new URL(ep).openConnection();
                            c.setRequestProperty("User-Agent", "Mozilla/5.0");
                            c.setConnectTimeout(4500); c.setReadTimeout(4500);
                            int code = c.getResponseCode();
                            if (code == 200) { st = "LIVE"; break; }
                            if (code == 404 || code == 403) { st = "SUSPENDED"; break; }
                        } catch (Exception ignored) {}
                    }
                    p.put("x_status", st);
                    if ("LIVE".equals(st)) lv++; else if ("SUSPENDED".equals(st)) dd++;
                    profiles.put(i, p);
                } catch (Exception ignored) {}
            }
            ProfileStore.saveProfiles(this, profiles);
            final int fc = chk, fl = lv, fd = dd;
            handler.post(() -> {
                renderActiveTab();
                Toast.makeText(this, "Checked:" + fc + " | Live:" + fl + " | Dead:" + fd, Toast.LENGTH_LONG).show();
            });
        }).start();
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
