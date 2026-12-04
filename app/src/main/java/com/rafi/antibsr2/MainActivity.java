package com.rafi.antibsr2;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.DialogInterface;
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
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class MainActivity extends Activity {

    private SharedPreferences sp;
    private LinearLayout rootLayout, listLayout, folderStrip, bulkBar;
    private TextView tvTotal, tvLive, tvSelCount;
    private JSONArray profiles = new JSONArray();
    private JSONArray trash = new JSONArray();
    private List<String> folders = new ArrayList<>();
    private String currentFolder = "Twitter All Account";
    private String searchQ = "";
    private boolean nightMode = true;
    private boolean selMode = false;
    private Set<String> markedIds = new HashSet<>();
    private int limit = 40;
    private Handler handler = new Handler(Looper.getMainLooper());
    private static final int REQ_RESTORE_ZIP = 401;

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private GradientDrawable box(String c1, String c2, String border, int rad) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{Color.parseColor(c1), Color.parseColor(c2)});
        g.setCornerRadius(dp(rad));
        if (border != null) g.setStroke(dp(1), Color.parseColor(border));
        return g;
    }

    private Button btn(String t, String c1, String c2, String brd) {
        Button b = new Button(this);
        b.setText(t);
        b.setTextColor(Color.WHITE);
        b.setTextSize(10);
        b.setTypeface(null, Typeface.BOLD);
        b.setAllCaps(false);
        b.setSingleLine(true);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setPadding(dp(5), dp(7), dp(5), dp(7));
        b.setBackground(box(c1, c2, brd, 9));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(2), dp(2), dp(2), dp(2));
        b.setLayoutParams(lp);
        return b;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTaskDescription(new ActivityManager.TaskDescription("Anti BSR v2.0 (Gecko Engine)"));
        sp = getSharedPreferences("ABSR_V2", MODE_PRIVATE);
        nightMode = sp.getBoolean("night", true);
        loadFolders();
        buildUI();
        askPerms();
    }

    @Override
    protected void onResume() {
        super.onResume();
        profiles = ProfileStore.loadProfiles(this);
        trash = ProfileStore.loadTrash(this);
        if (profiles.length() == 0) bulkCreate(5, "Twitter All Account", "", true);
        renderFolders();
        renderList();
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
            JSONArray a = new JSONArray(sp.getString("folders", "[\"Twitter All Account\",\"Facebook Profiles\",\"All Profiles\"]"));
            for (int i = 0; i < a.length(); i++) folders.add(a.getString(i));
        } catch (Exception e) {
            folders.add("Twitter All Account");
            folders.add("All Profiles");
        }
    }

    private void saveFolders() {
        JSONArray a = new JSONArray();
        for (String f : folders) a.put(f);
        sp.edit().putString("folders", a.toString()).apply();
    }

    private String folderPrefix(String f) {
        String d = f.toLowerCase().contains("face") ? "FB-ID-#" : "X-ID-#";
        return sp.getString("px_" + f, d);
    }

    private String folderUrl(String f) {
        String d = f.toLowerCase().contains("face") ? "https://m.facebook.com" : "https://x.com";
        return sp.getString("url_" + f, d);
    }

    private void buildUI() {
        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setBackgroundColor(Color.parseColor(nightMode ? "#030712" : "#E2E8F0"));

        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.VERTICAL);
        hdr.setBackground(box("#081229", "#0F2557", "#00E5FF", 0));
        hdr.setPadding(dp(9), dp(8), dp(9), dp(8));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView logo = new TextView(this);
        logo.setText("🦊 Anti BSR v2.0");
        logo.setTextColor(Color.parseColor("#00E5FF"));
        logo.setTextSize(14);
        logo.setSingleLine(true);
        logo.setTypeface(null, Typeface.BOLD);
        logo.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button bPow = new Button(this);
        bPow.setText("🔋 পাওয়ার");
        bPow.setTextColor(Color.parseColor("#86EFAC"));
        bPow.setTextSize(10);
        bPow.setAllCaps(false);
        bPow.setMinHeight(0); bPow.setMinimumHeight(0);
        bPow.setPadding(dp(7), dp(4), dp(7), dp(4));
        bPow.setBackground(box("#064E3B", "#047857", "#34D399", 8));
        bPow.setOnClickListener(v -> requestBatteryIgnore());

        Button bTune = new Button(this);
        bTune.setText("⚡ সেটিং+AI");
        bTune.setTextColor(Color.parseColor("#FDE047"));
        bTune.setTextSize(10);
        bTune.setAllCaps(false);
        bTune.setMinHeight(0); bTune.setMinimumHeight(0);
        bTune.setPadding(dp(7), dp(4), dp(7), dp(4));
        bTune.setBackground(box("#713F12", "#B45309", "#FACC15", 8));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.setMargins(dp(4), 0, dp(4), 0);
        bTune.setLayoutParams(tlp);
        bTune.setOnClickListener(v -> showEngineCloudAndAiSettings());

        Button bTheme = new Button(this);
        bTheme.setText(nightMode ? "☀️" : "🌙");
        bTheme.setTextSize(11);
        bTheme.setMinHeight(0); bTheme.setMinimumHeight(0);
        bTheme.setPadding(dp(7), dp(4), dp(7), dp(4));
        bTheme.setBackground(box("#4C1D95", "#6D28D9", "#C084FC", 8));
        bTheme.setOnClickListener(v -> {
            nightMode = !nightMode;
            sp.edit().putBoolean("night", nightMode).apply();
            rootLayout.setBackgroundColor(Color.parseColor(nightMode ? "#030712" : "#E2E8F0"));
            bTheme.setText(nightMode ? "☀️" : "🌙");
            renderList();
        });

        top.addView(logo); top.addView(bPow); top.addView(bTune); top.addView(bTheme);

        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        stats.setPadding(0, dp(6), 0, dp(4));
        tvTotal = statPill("প্রোফাইল: 0", "#0A1931", "#38BDF8");
        tvLive = statPill("X লাইভ: 0", "#064E3B", "#00FF88");
        TextView tvEng = statPill("Engine: GeckoView 🦊", "#2E1065", "#E879F9");
        stats.addView(tvTotal); stats.addView(tvLive); stats.addView(tvEng);

        LinearLayout r1 = new LinearLayout(this);
        r1.setOrientation(LinearLayout.HORIZONTAL);
        Button bBulk = btn("⚡ বাল্ক তৈরি", "#047857", "#10B981", "#6EE7B7");
        Button bOrg = btn("✨ অর্গানাইজ", "#0E7490", "#06B6D4", "#67E8F9");
        Button bChk = btn("🔍 X চেক", "#1D4ED8", "#3B82F6", "#93C5FD");
        Button bCloud = btn("☁️ Firebase", "#6D28D9", "#8B5CF6", "#C4B5FD");
        r1.addView(bBulk); r1.addView(bOrg); r1.addView(bChk); r1.addView(bCloud);

        LinearLayout r2 = new LinearLayout(this);
        r2.setOrientation(LinearLayout.HORIZONTAL);
        Button bMark = btn("☑️ মার্ক", "#4338CA", "#6366F1", "#A5B4FC");
        Button bZip = btn("🗜️ ZIP ব্যাকআপ", "#B45309", "#D97706", "#FCD34D");
        Button bBug = btn("🐛 বাগ রিপোর্ট", "#9F1239", "#E11D48", "#FDA4AF");
        Button bTr = btn("🗑️ ট্র্যাশ", "#881337", "#BE123C", "#FB7185");
        r2.addView(bMark); r2.addView(bZip); r2.addView(bBug); r2.addView(bTr);

        HorizontalScrollView fScroll = new HorizontalScrollView(this);
        fScroll.setHorizontalScrollBarEnabled(false);
        fScroll.setPadding(0, dp(5), 0, dp(3));
        folderStrip = new LinearLayout(this);
        folderStrip.setOrientation(LinearLayout.HORIZONTAL);
        fScroll.addView(folderStrip);

        EditText etS = new EditText(this);
        etS.setHint("🔎 নাম, @username, ইমেইল বা নোট খুঁজুন...");
        etS.setTextColor(Color.WHITE);
        etS.setHintTextColor(Color.parseColor("#94A3B8"));
        etS.setTextSize(12);
        etS.setSingleLine(true);
        etS.setBackground(box("#0A1633", "#0A1633", "#38BDF8", 9));
        etS.setPadding(dp(10), dp(6), dp(10), dp(6));
        etS.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { searchQ = s.toString().trim().toLowerCase(); renderList(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        hdr.addView(top); hdr.addView(stats); hdr.addView(r1); hdr.addView(r2); hdr.addView(fScroll); hdr.addView(etS);

        // Bulk Mark Bar
        bulkBar = new LinearLayout(this);
        bulkBar.setOrientation(LinearLayout.HORIZONTAL);
        bulkBar.setGravity(Gravity.CENTER_VERTICAL);
        bulkBar.setBackground(box("#1E1B4B", "#312E81", "#00E5FF", 0));
        bulkBar.setPadding(dp(8), dp(6), dp(8), dp(6));
        bulkBar.setVisibility(View.GONE);
        tvSelCount = new TextView(this);
        tvSelCount.setTextColor(Color.parseColor("#00E5FF"));
        tvSelCount.setTextSize(11);
        tvSelCount.setTypeface(null, Typeface.BOLD);
        Button bAll = btn("সব", "#0284C7", "#0EA5E9", "#7DD3FC");
        Button bNewUa = btn("🎲 নতুন UA", "#6D28D9", "#8B5CF6", "#C4B5FD");
        Button bDelSel = btn("🗑️ ট্র্যাশ", "#9F1239", "#E11D48", "#FDA4AF");
        Button bCan = btn("✖", "#334155", "#475569", "#94A3B8");
        bulkBar.addView(tvSelCount); bulkBar.addView(bAll); bulkBar.addView(bNewUa); bulkBar.addView(bDelSel); bulkBar.addView(bCan);

        ScrollView sv = new ScrollView(this);
        sv.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        listLayout = new LinearLayout(this);
        listLayout.setOrientation(LinearLayout.VERTICAL);
        listLayout.setPadding(dp(9), dp(9), dp(9), dp(22));
        sv.addView(listLayout);

        rootLayout.addView(hdr); rootLayout.addView(bulkBar); rootLayout.addView(sv);
        setContentView(rootLayout);

        bBulk.setOnClickListener(v -> showBulkCreateDialog());
        bOrg.setOnClickListener(v -> {
            profiles = ProfileStore.organizeFolder(profiles, currentFolder, folderPrefix(currentFolder));
            ProfileStore.saveProfiles(this, profiles);
            renderList();
            Toast.makeText(this, "✨ ফোল্ডার সিরিয়াল #1 থেকে অর্গানাইজ হয়েছে ✅", Toast.LENGTH_SHORT).show();
        });
        bChk.setOnClickListener(v -> run4ApiXChecker());
        bCloud.setOnClickListener(v -> showFirebaseSyncDialog());
        bMark.setOnClickListener(v -> { selMode = !selMode; if (!selMode) markedIds.clear(); renderList(); });
        bZip.setOnClickListener(v -> showZipBackupDialog());
        bBug.setOnClickListener(v -> {
            try {
                File f = ProfileStore.exportBugReportToDownloads(this);
                Toast.makeText(this, "বাগ রিপোর্ট সেভ হয়েছে:\n" + f.getAbsolutePath(), Toast.LENGTH_LONG).show();
            } catch (Exception e) { Toast.makeText(this, "Err: " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
        });
        bTr.setOnClickListener(v -> showTrashDialog());

        bAll.setOnClickListener(v -> {
            if (!markedIds.isEmpty()) markedIds.clear();
            else for (int i = 0; i < profiles.length(); i++) {
                JSONObject o = profiles.optJSONObject(i);
                if (o != null && ("All Profiles".equals(currentFolder) || currentFolder.equals(o.optString("folder")))) markedIds.add(o.optString("id"));
            }
            renderList();
        });
        bNewUa.setOnClickListener(v -> {
            try {
                for (int i = 0; i < profiles.length(); i++) {
                    JSONObject o = profiles.getJSONObject(i);
                    if (markedIds.contains(o.optString("id"))) {
                        o.put("ua", ProfileStore.generateRealFirefoxUA());
                        o.put("res", ProfileStore.randomResolution());
                        profiles.put(i, o);
                    }
                }
                ProfileStore.saveProfiles(this, profiles);
                renderList();
                Toast.makeText(this, "নতুন আসল Firefox UA সেট হয়েছে 🎲✅", Toast.LENGTH_SHORT).show();
            } catch (Exception ignored) {}
        });
        bDelSel.setOnClickListener(v -> {
            JSONArray rem = new JSONArray();
            for (int i = 0; i < profiles.length(); i++) {
                JSONObject o = profiles.optJSONObject(i);
                if (o != null) {
                    if (markedIds.contains(o.optString("id"))) trash.put(o);
                    else rem.put(o);
                }
            }
            profiles = rem; markedIds.clear(); selMode = false;
            ProfileStore.saveProfiles(this, profiles);
            ProfileStore.saveTrash(this, trash);
            renderList();
        });
        bCan.setOnClickListener(v -> { selMode = false; markedIds.clear(); renderList(); });
    }

    private TextView statPill(String txt, String bg, String fg) {
        TextView tv = new TextView(this);
        tv.setText(txt);
        tv.setTextColor(Color.parseColor(fg));
        tv.setTextSize(10);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setBackground(box(bg, bg, fg, 8));
        tv.setPadding(dp(5), dp(5), dp(5), dp(5));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(2), 0, dp(2), 0);
        tv.setLayoutParams(lp);
        return tv;
    }

    private void renderFolders() {
        folderStrip.removeAllViews();
        for (final String f : folders) {
            boolean act = f.equals(currentFolder);
            Button b = new Button(this);
            b.setText("📁 " + f);
            b.setTextColor(act ? Color.BLACK : Color.WHITE);
            b.setTextSize(10);
            b.setTypeface(null, Typeface.BOLD);
            b.setAllCaps(false);
            b.setMinHeight(0); b.setMinimumHeight(0);
            b.setPadding(dp(9), dp(5), dp(9), dp(5));
            b.setBackground(box(act ? "#00E5FF" : "#0F294A", act ? "#38BDF8" : "#1E3A8A", act ? "#FFFFFF" : "#38BDF8", 8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, dp(5), 0);
            b.setLayoutParams(lp);
            b.setOnClickListener(v -> { currentFolder = f; renderFolders(); renderList(); });
            folderStrip.addView(b);
        }
        if (!"All Profiles".equals(currentFolder)) {
            Button cfg = new Button(this);
            cfg.setText("⚙️ ফোল্ডার");
            cfg.setTextColor(Color.parseColor("#FDE047"));
            cfg.setTextSize(10); cfg.setAllCaps(false);
            cfg.setMinHeight(0); cfg.setMinimumHeight(0);
            cfg.setPadding(dp(8), dp(5), dp(8), dp(5));
            cfg.setBackground(box("#713F12", "#B45309", "#FACC15", 8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, dp(5), 0);
            cfg.setLayoutParams(lp);
            cfg.setOnClickListener(v -> showFolderConfig(currentFolder));
            folderStrip.addView(cfg);
        }
        Button add = new Button(this);
        add.setText("+ ফোল্ডার");
        add.setTextColor(Color.WHITE);
        add.setTextSize(10); add.setAllCaps(false);
        add.setMinHeight(0); add.setMinimumHeight(0);
        add.setPadding(dp(9), dp(5), dp(9), dp(5));
        add.setBackground(box("#047857", "#10B981", "#6EE7B7", 8));
        add.setOnClickListener(v -> showAddFolderDialog());
        folderStrip.addView(add);
    }

    private void renderList() {
        listLayout.removeAllViews();
        bulkBar.setVisibility(selMode ? View.VISIBLE : View.GONE);
        tvSelCount.setText("মার্ক: " + markedIds.size() + " ");

        int live = 0;
        for (int i = 0; i < profiles.length(); i++) {
            JSONObject o = profiles.optJSONObject(i);
            if (o != null && "LIVE".equals(o.optString("x_status"))) live++;
        }
        tvTotal.setText("প্রোফাইল: " + profiles.length());
        tvLive.setText("X লাইভ: " + live);

        int shown = 0;
        for (int i = 0; i < profiles.length(); i++) {
            final int idx = i;
            final JSONObject p = profiles.optJSONObject(i);
            if (p == null) continue;
            String f = p.optString("folder", "Twitter All Account");
            if (!"All Profiles".equals(currentFolder) && !currentFolder.equals(f)) continue;
            String name = p.optString("name", "X-ID-#" + (i + 1));
            String u = p.optString("x_user", "");
            String em = p.optString("x_email", "");
            String note = p.optString("note", "");
            if (!searchQ.isEmpty() && !name.toLowerCase().contains(searchQ) && !u.toLowerCase().contains(searchQ) && !em.toLowerCase().contains(searchQ) && !note.toLowerCase().contains(searchQ)) continue;
            if (shown >= limit) break;
            shown++;

            final String id = p.optString("id");
            String st = p.optString("x_status", "NEW");
            boolean isLive = "LIVE".equals(st);
            boolean isDead = "SUSPENDED".equals(st);
            String brd = isLive ? "#00FF88" : (isDead ? "#FB7185" : "#3B82F6");

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(box(nightMode ? "#081229" : "#FFFFFF", nightMode ? "#0F2557" : "#F1F5F9", brd, 12));
            card.setPadding(dp(10), dp(9), dp(10), dp(9));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.setMargins(0, 0, 0, dp(8));
            card.setLayoutParams(clp);

            LinearLayout rTop = new LinearLayout(this);
            rTop.setOrientation(LinearLayout.HORIZONTAL);
            rTop.setGravity(Gravity.CENTER_VERTICAL);
            if (selMode) {
                CheckBox cb = new CheckBox(this);
                cb.setChecked(markedIds.contains(id));
                cb.setOnClickListener(v -> { if (markedIds.contains(id)) markedIds.remove(id); else markedIds.add(id); renderList(); });
                rTop.addView(cb);
            }
            TextView tvN = new TextView(this);
            tvN.setText("#" + p.optInt("serial", i + 1) + " " + name + (u.isEmpty() ? "" : " (@" + u + ")"));
            tvN.setTextColor(nightMode ? Color.WHITE : Color.BLACK);
            tvN.setTextSize(13); tvN.setSingleLine(true); tvN.setTypeface(null, Typeface.BOLD);
            tvN.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvSt = new TextView(this);
            tvSt.setText(isLive ? "🟢 LIVE" : (isDead ? "🔴 SUSP" : "🦊 " + st));
            tvSt.setTextColor(Color.parseColor(isLive ? "#00FF88" : (isDead ? "#FB7185" : "#67E8F9")));
            tvSt.setTextSize(10); tvSt.setTypeface(null, Typeface.BOLD);
            tvSt.setBackground(box("#040B1A", "#0A1931", brd, 7));
            tvSt.setPadding(dp(6), dp(3), dp(6), dp(3));

            rTop.addView(tvN); rTop.addView(tvSt);

            TextView tvInfo = new TextView(this);
            String px = p.optString("proxy", "").isEmpty() ? "Direct SIM/WiFi IP" : "Proxy: " + p.optString("proxy");
            String ck = p.optString("cookies_header", "").contains("auth_token") ? "🍪 Auth OK" : "No Cookie";
            String tLast = p.optString("last_open", "").isEmpty() ? "" : " | 🕒 " + p.optString("last_open");
            String nLine = note.isEmpty() ? "" : "\n📝 " + note;
            tvInfo.setText("📁 " + f + " | " + p.optString("device", "Android") + " | " + ck + "\n🌐 " + px + tLast + nLine);
            tvInfo.setTextColor(Color.parseColor(nightMode ? "#BAE6FD" : "#334155"));
            tvInfo.setTextSize(10);
            tvInfo.setPadding(0, dp(4), 0, dp(6));

            LinearLayout btns = new LinearLayout(this);
            btns.setOrientation(LinearLayout.HORIZONTAL);
            Button bOpen = btn("▶ ওপেন (Gecko)", "#047857", "#10B981", "#6EE7B7");
            Button bCk = btn("🍪 কুকি+ইনফো", "#1D4ED8", "#3B82F6", "#93C5FD");
            Button bEd = btn("⚙️ এডিট", "#B45309", "#D97706", "#FCD34D");
            Button bDel = btn("🗑️ ট্র্যাশ", "#9F1239", "#E11D48", "#FDA4AF");
            btns.addView(bOpen); btns.addView(bCk); btns.addView(bEd); btns.addView(bDel);

            bOpen.setOnClickListener(v -> {
                try {
                    p.put("last_open", ProfileStore.bdTime());
                    profiles.put(idx, p);
                    ProfileStore.saveProfiles(this, profiles);
                    Intent in = new Intent(this, BrowserActivity.class);
                    in.putExtra("profile_json", p.toString());
                    startActivity(in);
                } catch (Exception e) { ProfileStore.logBug(this, "OPEN_ERR", e.toString()); }
            });
            bCk.setOnClickListener(v -> showProfileVaultDialog(idx));
            bEd.setOnClickListener(v -> showEditProfileDialog(idx));
            bDel.setOnClickListener(v -> {
                trash.put(p); profiles.remove(idx);
                ProfileStore.saveTrash(this, trash); ProfileStore.saveProfiles(this, profiles);
                renderList();
            });

            card.addView(rTop); card.addView(tvInfo); card.addView(btns);
            listLayout.addView(card);
        }

        if (profiles.length() > limit) {
            Button more = new Button(this);
            more.setText("⬇️ আরও দেখুন (" + limit + "/" + profiles.length() + ")");
            more.setTextColor(Color.WHITE);
            more.setBackground(box("#0E7490", "#1D4ED8", "#00E5FF", 9));
            more.setOnClickListener(v -> { limit += 50; renderList(); });
            listLayout.addView(more);
        }
    }

    private void bulkCreate(int count, String folder, String proxiesText, boolean webrtcBlock) {
        try {
            int next = ProfileStore.getNextSerial(profiles, trash, folder);
            String px = folderPrefix(folder);
            String url = folderUrl(folder);
            String[] proxyLines = proxiesText.trim().isEmpty() ? new String[0] : proxiesText.trim().split("\n");
            Random r = new Random();
            for (int i = 0; i < count; i++) {
                int ser = next + i;
                JSONObject o = new JSONObject();
                o.put("id", "P" + System.currentTimeMillis() + "_" + ser + "_" + r.nextInt(99999));
                o.put("serial", ser);
                o.put("name", px + ser);
                o.put("folder", folder);
                o.put("device", ProfileStore.randomDeviceLabel());
                o.put("res", ProfileStore.randomResolution());
                o.put("ua", ProfileStore.generateRealFirefoxUA());
                o.put("proxy", proxyLines.length > 0 ? proxyLines[i % proxyLines.length].trim() : "");
                o.put("webrtc_block", webrtcBlock);
                o.put("start_url", url);
                o.put("x_user", "");
                o.put("x_email", "");
                o.put("x_pass", "");
                o.put("note", "");
                o.put("cookies_header", "");
                o.put("cookies_json", "[]");
                o.put("x_status", "NEW");
                profiles.put(o);
            }
            ProfileStore.saveProfiles(this, profiles);
        } catch (Exception ignored) {}
    }

    private void showBulkCreateDialog() {
        ScrollView sv = new ScrollView(this);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(dp(18), dp(14), dp(18), dp(14));

        final EditText etCnt = new EditText(this);
        etCnt.setHint("কয়টা প্রোফাইল? (1 - 10000)");
        etCnt.setInputType(InputType.TYPE_CLASS_NUMBER);
        etCnt.setText("10");

        final Spinner spF = new Spinner(this);
        final List<String> opts = new ArrayList<>();
        for (String f : folders) if (!"All Profiles".equals(f)) opts.add(f);
        spF.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, opts));
        int ci = opts.indexOf(currentFolder);
        if (ci >= 0) spF.setSelection(ci);

        final EditText etProxies = new EditText(this);
        etProxies.setHint("বাল্ক প্রক্সি (প্রতি লাইনে ১টা: ip:port:user:pass বা socks5://ip:port - খালি রাখলে সিম IP)");
        etProxies.setMinLines(3);

        final CheckBox cbRtc = new CheckBox(this);
        cbRtc.setText("Native WebRTC Leak Block (ON)");
        cbRtc.setChecked(true);

        lay.addView(etCnt); lay.addView(spF); lay.addView(etProxies); lay.addView(cbRtc);
        sv.addView(lay);

        new AlertDialog.Builder(this)
            .setTitle("⚡ ১-ক্লিক বাল্ক প্রোফাইল (Real GeckoView)")
            .setView(sv)
            .setPositiveButton("তৈরি করুন", (d, w) -> {
                int c = 10;
                try { c = Math.max(1, Math.min(10000, Integer.parseInt(etCnt.getText().toString().trim()))); } catch (Exception ignored) {}
                String chosen = opts.get(spF.getSelectedItemPosition());
                bulkCreate(c, chosen, etProxies.getText().toString(), cbRtc.isChecked());
                currentFolder = chosen;
                renderFolders(); renderList();
                Toast.makeText(this, chosen + "-এ " + c + "টি প্রোফাইল রেডি ✅", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("বাতিল", null)
            .show();
    }

    private void showEditProfileDialog(final int idx) {
        try {
            final JSONObject p = profiles.getJSONObject(idx);
            ScrollView sv = new ScrollView(this);
            LinearLayout lay = new LinearLayout(this);
            lay.setOrientation(LinearLayout.VERTICAL);
            lay.setPadding(dp(18), dp(14), dp(18), dp(14));

            final EditText etName = new EditText(this); etName.setHint("নাম"); etName.setText(p.optString("name"));
            final EditText etU = new EditText(this); etU.setHint("X Username (@ ছাড়া)"); etU.setText(p.optString("x_user"));
            final EditText etEm = new EditText(this); etEm.setHint("Email"); etEm.setText(p.optString("x_email"));
            final EditText etPw = new EditText(this); etPw.setHint("Password"); etPw.setText(p.optString("x_pass"));
            final EditText etPx = new EditText(this); etPx.setHint("Proxy (ip:port:user:pass বা socks5://...)"); etPx.setText(p.optString("proxy"));
            final EditText etUa = new EditText(this); etUa.setHint("User-Agent"); etUa.setText(p.optString("ua"));
            final EditText etUrl = new EditText(this); etUrl.setHint("Start URL"); etUrl.setText(p.optString("start_url", "https://x.com"));
            final EditText etNote = new EditText(this); etNote.setHint("নোট"); etNote.setText(p.optString("note"));

            Button bRnd = new Button(this);
            bRnd.setText("🎲 নতুন আসল Firefox UA জেনারেট");
            bRnd.setOnClickListener(v -> etUa.setText(ProfileStore.generateRealFirefoxUA()));

            lay.addView(etName); lay.addView(etU); lay.addView(etEm); lay.addView(etPw);
            lay.addView(etPx); lay.addView(etUa); lay.addView(bRnd); lay.addView(etUrl); lay.addView(etNote);
            sv.addView(lay);

            new AlertDialog.Builder(this)
                .setTitle("⚙️ প্রোফাইল কাস্টমাইজেশন")
                .setView(sv)
                .setPositiveButton("সেভ করুন", (d, w) -> {
                    try {
                        p.put("name", etName.getText().toString().trim());
                        p.put("x_user", etU.getText().toString().trim().replace("@", ""));
                        p.put("x_email", etEm.getText().toString().trim());
                        p.put("x_pass", etPw.getText().toString().trim());
                        p.put("proxy", etPx.getText().toString().trim());
                        p.put("ua", etUa.getText().toString().trim());
                        p.put("start_url", etUrl.getText().toString().trim());
                        p.put("note", etNote.getText().toString().trim());
                        profiles.put(idx, p);
                        ProfileStore.saveProfiles(this, profiles);
                        renderList();
                    } catch (Exception ignored) {}
                })
                .setNegativeButton("বাতিল", null)
                .show();
        } catch (Exception ignored) {}
    }

    private void showProfileVaultDialog(final int idx) {
        try {
            final JSONObject p = profiles.getJSONObject(idx);
            ScrollView sv = new ScrollView(this);
            LinearLayout lay = new LinearLayout(this);
            lay.setOrientation(LinearLayout.VERTICAL);
            lay.setPadding(dp(16), dp(12), dp(16), dp(12));

            final String hdr = p.optString("cookies_header", "");
            final String jsn = p.optString("cookies_json", "[]");

            LinearLayout topBtns = new LinearLayout(this);
            topBtns.setOrientation(LinearLayout.HORIZONTAL);
            Button bCopyHdr = btn("📋 Header String (Sheets)", "#047857", "#10B981", "#6EE7B7");
            Button bCopyJson = btn("🍪 Pure JSON", "#1D4ED8", "#3B82F6", "#93C5FD");
            topBtns.addView(bCopyHdr); topBtns.addView(bCopyJson);

            TextView tvSum = new TextView(this);
            tvSum.setText("User: @" + p.optString("x_user", "N/A") + "\nEmail: " + p.optString("x_email", "N/A") + "\nPass: " + p.optString("x_pass", "N/A"));
            tvSum.setTextColor(Color.parseColor("#00FF88"));
            tvSum.setTextIsSelectable(true);
            tvSum.setPadding(dp(8), dp(8), dp(8), dp(8));

            final EditText etCk = new EditText(this);
            etCk.setText(hdr.isEmpty() ? jsn : hdr);
            etCk.setMinLines(4); etCk.setTextSize(11);

            bCopyHdr.setOnClickListener(v -> {
                ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("hdr", hdr));
                Toast.makeText(this, "Header String কপি হয়েছে (Google Sheets Ready) ✅", Toast.LENGTH_SHORT).show();
            });
            bCopyJson.setOnClickListener(v -> {
                ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("json", jsn));
                Toast.makeText(this, "Pure JSON কপি হয়েছে ✅", Toast.LENGTH_SHORT).show();
            });

            lay.addView(topBtns); lay.addView(tvSum); lay.addView(etCk);
            sv.addView(lay);

            new AlertDialog.Builder(this)
                .setTitle("🍪 কুকি ও অ্যাকাউন্ট ভল্ট: " + p.optString("name"))
                .setView(sv)
                .setPositiveButton("কুকি সেভ করুন", (d, w) -> {
                    try {
                        String val = etCk.getText().toString().trim();
                        if (val.startsWith("[")) p.put("cookies_json", val);
                        else p.put("cookies_header", val);
                        profiles.put(idx, p);
                        ProfileStore.saveProfiles(this, profiles);
                        renderList();
                    } catch (Exception ignored) {}
                })
                .setNegativeButton("বন্ধ করুন", null)
                .show();
        } catch (Exception ignored) {}
    }

    private void showEngineCloudAndAiSettings() {
        ScrollView sv = new ScrollView(this);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(dp(18), dp(14), dp(18), dp(14));

        final EditText etFbUrl = new EditText(this);
        etFbUrl.setHint("Firebase Realtime DB URL (https://xxx.firebaseio.com)");
        etFbUrl.setText(sp.getString("fb_url", ""));

        final EditText etFbSec = new EditText(this);
        etFbSec.setHint("Firebase Auth Secret / Token (অপশনাল)");
        etFbSec.setText(sp.getString("fb_secret", ""));

        final EditText etUser = new EditText(this);
        etUser.setHint("Admin / Workspace User ID (যেমন: rafi_admin)");
        etUser.setText(sp.getString("workspace_user", "rafi_admin"));

        final EditText etGem = new EditText(this);
        etGem.setHint("Gemini API Key (AI ফ্লোটিং বাটনের জন্য - খালি রাখলে অফলাইন AI চলবে)");
        etGem.setText(sp.getString("gemini_key", ""));

        final CheckBox cbNoAnim = new CheckBox(this);
        cbNoAnim.setText("⚡ X অ্যানিমেশন কমান (Realme C55 / Note 50 সুপার ফাস্ট মোড)");
        cbNoAnim.setChecked(sp.getBoolean("reduce_motion", true));

        final CheckBox cbNoImg = new CheckBox(this);
        cbNoImg.setText("🚀 আল্ট্রা স্পিড মোড (হাই ডাটা/ইমেজ লিমিট - লো নেটওয়ার্কে)");
        cbNoImg.setChecked(sp.getBoolean("ultra_speed", false));

        lay.addView(etFbUrl); lay.addView(etFbSec); lay.addView(etUser);
        lay.addView(etGem); lay.addView(cbNoAnim); lay.addView(cbNoImg);
        sv.addView(lay);

        new AlertDialog.Builder(this)
            .setTitle("⚡ ইঞ্জিন স্পিড, Firebase ও AI সেটিংস")
            .setView(sv)
            .setPositiveButton("সেভ করুন", (d, w) -> {
                sp.edit()
                    .putString("fb_url", etFbUrl.getText().toString().trim())
                    .putString("fb_secret", etFbSec.getText().toString().trim())
                    .putString("workspace_user", etUser.getText().toString().trim())
                    .putString("gemini_key", etGem.getText().toString().trim())
                    .putBoolean("reduce_motion", cbNoAnim.isChecked())
                    .putBoolean("ultra_speed", cbNoImg.isChecked())
                    .apply();
                Toast.makeText(this, "সব সেটিংস সেভ হয়েছে ✅", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("বাতিল", null)
            .show();
    }

    private void showFirebaseSyncDialog() {
        String[] opts = {"☁️ সব প্রোফাইল Firebase ক্লাউডে আপলোড (Batch Quota-Safe)", "📥 Firebase ক্লাউড থেকে রিস্টোর করুন", "⚙️ Firebase URL ও Admin User সেট করুন"};
        new AlertDialog.Builder(this)
            .setTitle("☁️ Firebase ক্লাউড ও Admin কন্ট্রোল")
            .setItems(opts, (d, which) -> {
                if (which == 2) { showEngineCloudAndAiSettings(); return; }
                final boolean up = (which == 0);
                Toast.makeText(this, up ? "আপলোড হচ্ছে..." : "ডাউনলোড হচ্ছে...", Toast.LENGTH_SHORT).show();
                new Thread(() -> {
                    try {
                        final String res = ProfileStore.syncToFirebase(this, up);
                        handler.post(() -> {
                            if (!up) { profiles = ProfileStore.loadProfiles(this); renderList(); }
                            Toast.makeText(this, res, Toast.LENGTH_LONG).show();
                        });
                    } catch (Exception e) {
                        handler.post(() -> Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show());
                    }
                }).start();
            })
            .show();
    }

    private void showZipBackupDialog() {
        String[] opts = {"🗜️ সম্পূর্ণ অ্যাপ ডাটা ZIP ব্যাকআপ (Downloads ফোল্ডারে)", "📥 ব্যাকআপ ZIP ফাইল রিস্টোর করুন"};
        new AlertDialog.Builder(this)
            .setTitle("🗜️ ফুল ZIP ব্যাকআপ ও রিস্টোর")
            .setItems(opts, (d, w) -> {
                if (w == 0) {
                    try {
                        File f = ProfileStore.createFullZipBackup(this);
                        Toast.makeText(this, "ব্যাকআপ রেডি:\n" + f.getAbsolutePath(), Toast.LENGTH_LONG).show();
                    } catch (Exception e) { Toast.makeText(this, "ZIP Err: " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
                } else {
                    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    i.setType("*/*");
                    startActivityForResult(i, REQ_RESTORE_ZIP);
                }
            })
            .show();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_RESTORE_ZIP && res == RESULT_OK && data != null && data.getData() != null) {
            try {
                ProfileStore.restoreFullZip(this, getContentResolver().openInputStream(data.getData()));
                profiles = ProfileStore.loadProfiles(this);
                renderList();
                Toast.makeText(this, "ZIP রিস্টোর সম্পন্ন ✅", Toast.LENGTH_LONG).show();
            } catch (Exception e) { Toast.makeText(this, "Restore Err: " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
        }
    }

    private void showAddFolderDialog() {
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(dp(18), dp(12), dp(18), dp(12));
        final EditText etN = new EditText(this); etN.setHint("ফোল্ডার নাম");
        final EditText etP = new EditText(this); etP.setHint("নাম প্যাটার্ন (যেমন: X-ID-#)");
        final EditText etU = new EditText(this); etU.setHint("ডিফল্ট লিংক (https://x.com)");
        lay.addView(etN); lay.addView(etP); lay.addView(etU);
        new AlertDialog.Builder(this).setTitle("📁 নতুন ফোল্ডার").setView(lay)
            .setPositiveButton("তৈরি করুন", (d, w) -> {
                String n = etN.getText().toString().trim();
                if (!n.isEmpty() && !folders.contains(n)) {
                    folders.add(0, n); saveFolders();
                    if (!etP.getText().toString().trim().isEmpty()) sp.edit().putString("px_" + n, etP.getText().toString().trim()).apply();
                    if (!etU.getText().toString().trim().isEmpty()) sp.edit().putString("url_" + n, etU.getText().toString().trim()).apply();
                    currentFolder = n; renderFolders(); renderList();
                }
            }).setNegativeButton("বাতিল", null).show();
    }

    private void showFolderConfig(final String f) {
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(dp(18), dp(12), dp(18), dp(12));
        final EditText etP = new EditText(this); etP.setText(folderPrefix(f));
        final EditText etU = new EditText(this); etU.setText(folderUrl(f));
        lay.addView(etP); lay.addView(etU);
        new AlertDialog.Builder(this).setTitle("⚙️ ফোল্ডার সেটিং: " + f).setView(lay)
            .setPositiveButton("সেভ ও অর্গানাইজ", (d, w) -> {
                sp.edit().putString("px_" + f, etP.getText().toString().trim()).putString("url_" + f, etU.getText().toString().trim()).apply();
                profiles = ProfileStore.organizeFolder(profiles, f, folderPrefix(f));
                ProfileStore.saveProfiles(this, profiles);
                renderList();
            }).setNegativeButton("বাতিল", null).show();
    }

    private void showTrashDialog() {
        if (trash.length() == 0) { Toast.makeText(this, "ট্র্যাশ খালি!", Toast.LENGTH_SHORT).show(); return; }
        String[] items = new String[trash.length()];
        for (int i = 0; i < trash.length(); i++) items[i] = "♻️ " + trash.optJSONObject(i).optString("name");
        new AlertDialog.Builder(this).setTitle("🗑️ ট্র্যাশ (" + trash.length() + ")")
            .setItems(items, (d, w) -> {
                profiles.put(trash.optJSONObject(w)); trash.remove(w);
                ProfileStore.saveProfiles(this, profiles); ProfileStore.saveTrash(this, trash);
                renderList();
            })
            .setNegativeButton("সব মুছুন", (d, w) -> { trash = new JSONArray(); ProfileStore.saveTrash(this, trash); })
            .show();
    }

    private void run4ApiXChecker() {
        Toast.makeText(this, "৪টি API দিয়ে X আইডি চেক হচ্ছে... 🔍", Toast.LENGTH_SHORT).show();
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
                        "https://api.fxtwitter.com/" + u,
                        "https://api.vxtwitter.com/" + u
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
                renderList();
                Toast.makeText(this, "চেক শেষ! মোট:" + fc + " | 🟢লাইভ:" + fl + " | 🔴ডেড:" + fd, Toast.LENGTH_LONG).show();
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
                } else Toast.makeText(this, "ফুল পাওয়ার মোড ইতিমধ্যেই চালু ⚡✅", Toast.LENGTH_SHORT).show();
            } catch (Exception ignored) {}
        }
    }
}
