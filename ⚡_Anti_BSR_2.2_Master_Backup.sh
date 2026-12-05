#!/data/data/com.termux/files/usr/bin/bash
set -e
ROOT="$HOME/Anti-BSR-v2"
mkdir -p "$ROOT" && cd "$ROOT"
find "$ROOT" -mindepth 1 -maxdepth 1 ! -name ".git" -exec rm -rf {} +

cat << 'BK22_EOF_README_MD' > "$ROOT/README.md"
# ⚡ Anti BSR 2.2 — WebView Max-Security Turbo Engine

**Anti BSR 2.2** হলো আলাদা প্যাকেজ (`com.rafi.antibsr.v22`) ও আলাদা **এমেরাল্ড-গোল্ড লোগোযুক্ত** হাই-স্পিড WebView অ্যান্টি-ডিটেক্ট ব্রাউজার, যা `Anti BSR 2.1`-এর পাশাপাশি একই ফোনে ইনস্টল করা যায়।

### 🏆 v2.2-এর মূল শক্তি (১০০% গ্যারান্টিড ওয়ার্কিং):
1. **🍪 ১ মিলিসেকেন্ডে ইনস্ট্যান্ট `auth_token=xxxx;` ভল্ট:** Android `CookieManager` দিয়ে সরাসরি `HttpOnly` `auth_token` ও কুকি এক্সপোর্ট ও ইমপোর্ট হয় (Settings থেকে **Full Cookies Mode** অন করা যায়)।
2. **🔒 স্ট্রিক্ট পার-প্রোফাইল স্ন্যাপশট ও ওয়াইপ (v1.4-এর লিক ফিক্সড!):** প্রতিটি প্রোফাইল ছাড়ার সময় কুকি সিকিউর ইন্টারনাল স্টোরেজে লক হয় এবং নতুন প্রোফাইল খোলার আগে আগের সব কুকি ও `WebStorage` সম্পূর্ণ মুছে নতুন প্রোফাইলের কুকি রিস্টোর হয়।
3. **🛡️ ম্যাক্স WebView স্টিলথ:** `androidx.webkit` দিয়ে **`X-Requested-With`** হেডার বন্ধ + `; wv)` ছাড়া আসল Chrome Mobile User-Agent + `ProxyController` প্রক্সি রাউটিং।
4. **🎬 X Video Card + গ্যালারি আপলোড + ইউনিভার্সাল MP4 ডাউনলোডার + ৩D লাল রিফ্রেশ মেনু + অফলাইন AI + `hotpatch_22.js`!**
BK22_EOF_README_MD

cat << 'BK22_EOF_BUILD_GRADLE' > "$ROOT/build.gradle"
plugins {
    id 'com.android.application' version '8.7.3' apply false
}
BK22_EOF_BUILD_GRADLE

cat << 'BK22_EOF_GRADLE_PROPERTIES' > "$ROOT/gradle.properties"
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
android.useAndroidX=true
android.nonTransitiveRClass=true
BK22_EOF_GRADLE_PROPERTIES

cat << 'BK22_EOF_SETTINGS_GRADLE' > "$ROOT/settings.gradle"
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "Anti-BSR-2.2"
include ':app'
BK22_EOF_SETTINGS_GRADLE

mkdir -p "$ROOT/.github/workflows"
cat << 'BK22_EOF__GITHUB_WORKFLOWS_BUILD_V22_YML' > "$ROOT/.github/workflows/build-v22.yml"
name: Build Anti BSR 2.2 (WebView Max-Security Turbo)

on:
  push:
    branches: [ main, master ]
  workflow_dispatch:

permissions:
  contents: write

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - name: Checkout Repository
        uses: actions/checkout@v4

      - name: Setup JDK 17
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'

      - name: Setup Gradle 8.9
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '8.9'

      - name: Build Anti BSR 2.2 APK
        run: gradle assembleDebug --no-daemon --stacktrace

      - name: Prepare Output APK
        run: |
          cp app/build/outputs/apk/debug/app-debug.apk Anti_BSR_2.2_WebView_MaxSec.apk
          ls -lh Anti_BSR_2.2_WebView_MaxSec.apk

      - name: Publish APK to GitHub Releases
        env:
          GH_TOKEN: ${{ secrets.GITHUB_TOKEN }}
        run: |
          gh release create "v2.2-wv-b${{ github.run_number }}" Anti_BSR_2.2_WebView_MaxSec.apk \
            --title "Anti BSR 2.2 WebView Max-Security (Build #${{ github.run_number }})" \
            --notes "Instant 1ms CookieManager auth_token=xxxx; • Strict Per-Profile Cookie Snapshot & Wipe (Fixes v1.4 leak) • X-Requested-With Header Stripped • Native Popup View post ↗ • Gallery Cache Upload • Universal MP4 Sniffer • Purple 🎬 X Video Card • 3D Red Refresh Menu" \
            --latest
BK22_EOF__GITHUB_WORKFLOWS_BUILD_V22_YML

mkdir -p "$ROOT/app"
cat << 'BK22_EOF_APP_BUILD_GRADLE' > "$ROOT/app/build.gradle"
plugins {
    id 'com.android.application'
}

android {
    namespace 'com.rafi.antibsr22'
    compileSdk 35

    defaultConfig {
        applicationId "com.rafi.antibsr.v22"
        minSdk 24
        targetSdk 34
        versionCode 32
        versionName "2.2-WebView-MaxSec"
    }

    buildTypes {
        debug { minifyEnabled false }
        release { minifyEnabled false }
    }

    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
}

dependencies {
    implementation 'androidx.webkit:webkit:1.12.1'
}
BK22_EOF_APP_BUILD_GRADLE

mkdir -p "$ROOT/app/src/main"
cat << 'BK22_EOF_APP_SRC_MAIN_ANDROIDMANIFEST_XML' > "$ROOT/app/src/main/AndroidManifest.xml"
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
    <uses-permission android:name="android.permission.VIBRATE" />
    <uses-permission android:name="android.permission.CAMERA" />
    <uses-permission android:name="android.permission.RECORD_AUDIO" />
    <uses-permission android:name="android.permission.MODIFY_AUDIO_SETTINGS" />
    <uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" android:maxSdkVersion="32" />
    <uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" android:maxSdkVersion="32" />
    <uses-permission android:name="android.permission.MANAGE_EXTERNAL_STORAGE" />
    <uses-permission android:name="android.permission.READ_MEDIA_IMAGES" />
    <uses-permission android:name="android.permission.READ_MEDIA_VIDEO" />
    <uses-permission android:name="android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" />

    <uses-feature android:name="android.hardware.camera" android:required="false" />
    <uses-feature android:name="android.hardware.microphone" android:required="false" />

    <application
        android:allowBackup="false"
        android:hardwareAccelerated="true"
        android:largeHeap="true"
        android:requestLegacyExternalStorage="true"
        android:icon="@drawable/ic_antibsr22"
        android:label="Anti BSR 2.2"
        android:supportsRtl="true"
        android:theme="@style/AntiBsr22Theme"
        android:usesCleartextTraffic="true">

        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:launchMode="singleTop"
            android:configChanges="keyboard|keyboardHidden|orientation|screenSize|screenLayout|smallestScreenSize|uiMode"
            android:windowSoftInputMode="adjustResize">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <activity
            android:name=".BrowserActivity"
            android:exported="false"
            android:launchMode="singleTop"
            android:configChanges="keyboard|keyboardHidden|orientation|screenSize|screenLayout|smallestScreenSize|uiMode"
            android:windowSoftInputMode="adjustResize" />
    </application>
</manifest>
BK22_EOF_APP_SRC_MAIN_ANDROIDMANIFEST_XML

mkdir -p "$ROOT/app/src/main/assets"
cat << 'BK22_EOF_APP_SRC_MAIN_ASSETS_DOCK_22_JS' > "$ROOT/app/src/main/assets/dock_22.js"
(function() {
  if (window.__absr22Dock) return;
  window.__absr22Dock = true;

  // 1. Real Credential Capture (blur + change -> NEVER overwrites with fake AI!)
  let capT = null;
  function capInput(el) {
    try {
      if (!el || !el.value || !window.AntiBSRBridge) return;
      const val = String(el.value).trim();
      if (!val) return;
      const nm = ((el.name || "") + " " + (el.autocomplete || "") + " " + (el.placeholder || "") + " " + (el.getAttribute("aria-label") || "")).toLowerCase();
      const tp = (el.type || "").toLowerCase();
      let u = "", em = "", pw = "";
      if (tp === "password" || nm.includes("pass")) pw = val;
      else if (tp === "email" || nm.includes("email") || /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(val)) em = val;
      else if (nm.includes("username") || nm.includes("screen_name")) u = val;
      if (u || em || pw) {
        clearTimeout(capT);
        capT = setTimeout(() => { try { window.AntiBSRBridge.onCredsCaptured(u, em, pw); } catch (e) {} }, 400);
      }
    } catch (e) {}
  }
  document.addEventListener("blur", e => capInput(e.target), true);
  document.addEventListener("change", e => capInput(e.target), true);

  // 2. 3-LAYER STRICT OWN-ACCOUNT X USERNAME DETECTOR (Official ct0 API + Strict Nav DOM)
  async function detectOwnXUser() {
    if (!/(^|\.)(x|twitter)\.com$/i.test(location.hostname) || !window.AntiBSRBridge) return;
    const reserved = new Set(["home","explore","notifications","messages","i","settings","compose","search","login","signup","tos","privacy","bookmarks","lists","communities","jobs","grok"]);
    let lastSent = "";
    const emit = (u) => {
      const clean = (u || "").replace(/^@/, "").trim();
      if (/^[A-Za-z0-9_]{2,15}$/.test(clean) && !reserved.has(clean.toLowerCase()) && clean !== lastSent) {
        lastSent = clean;
        try { window.AntiBSRBridge.onUserDetected(clean); } catch (e) {}
      }
    };
    try {
      const ct0 = (document.cookie.match(/(?:^|;\s*)ct0=([^;]+)/) || [])[1];
      if (ct0) {
        const res = await fetch("https://x.com/i/api/1.1/account/settings.json", {
          credentials: "include",
          headers: {
            "authorization": "Bearer AAAAAAAAAAAAAAAAAAAAANRILgAAAAAAnNwIzUejRCOuH5E6I8xnZz4puTs%3D1Zv7ttfk8LF81IUq16cHjhLTvJu4FA33AGWWjCpTnA",
            "x-csrf-token": ct0,
            "x-twitter-active-user": "yes",
            "x-twitter-auth-type": "OAuth2Session"
          }
        });
        if (res.ok) { const j = await res.json(); if (j && j.screen_name) { emit(j.screen_name); return; } }
      }
    } catch (e) {}
    let tries = 0;
    const tmr = setInterval(() => {
      tries++;
      try {
        const sw = document.querySelector('[data-testid="SideNav_AccountSwitcher_Button"]');
        if (sw && sw.innerText) { const m = sw.innerText.match(/@([A-Za-z0-9_]{2,15})/); if (m && m[1]) { emit(m[1]); clearInterval(tmr); return; } }
        const pl = document.querySelector('a[data-testid="AppTabBar_Profile_Link"],a[data-testid="DashButton_ProfileIcon_Link"]');
        if (pl && pl.getAttribute("href")) { const seg = pl.getAttribute("href").replace(/^\//, "").split("/")[0]; if (seg) { emit(seg); clearInterval(tmr); return; } }
      } catch (e) {}
      if (tries >= 8) clearInterval(tmr);
    }, 2200);
  }
  detectOwnXUser();

  // 3. 3-API MULTI-FALLBACK PLAYABLE PROGRESSIVE MP4 EXTRACTOR (FxTwitter -> VxTwitter -> Syndication)
  async function extractPlayableTweetMp4(tweetId) {
    const out = [];
    if (!tweetId) return out;
    try {
      const r = await fetch("https://api.fxtwitter.com/status/" + tweetId);
      if (r.ok) {
        const j = await r.json();
        for (const v of (j?.tweet?.media?.videos || [])) {
          if (v.url && /\.mp4/i.test(v.url) && !out.includes(v.url)) out.push(v.url);
        }
      }
    } catch (e) {}
    if (out.length === 0) {
      try {
        const r = await fetch("https://api.vxtwitter.com/Twitter/status/" + tweetId);
        if (r.ok) {
          const j = await r.json();
          for (const m of (j?.media_extended || [])) {
            if (m.url && /\.mp4/i.test(m.url) && !out.includes(m.url)) out.push(m.url);
          }
        }
      } catch (e) {}
    }
    if (out.length === 0) {
      try {
        const r = await fetch("https://cdn.syndication.twimg.com/tweet-result?id=" + tweetId + "&lang=en");
        const txt = await r.text();
        const allTw = txt.match(/https?:\\?\/\\?\/video\.twimg\.com[^"'\s\\]+\.mp4[^"'\s\\]*/gi) || [];
        for (const raw of allTw) {
          const clean = raw.replace(/\\\//g, "/");
          if (!clean.includes(".m4s") && !out.includes(clean)) out.push(clean);
        }
      } catch (e) {}
    }
    return out;
  }

  // 4. LONG-PRESS ON ANY IMAGE OR VIDEO -> INSTANT MEDIA GRABBER POPUP!
  document.addEventListener("contextmenu", async (e) => {
    try {
      const t = e.target; if (!t || !window.AntiBSRBridge) return;
      const img = t.tagName === "IMG" ? t : (t.closest ? t.closest("img") : null);
      const vid = t.tagName === "VIDEO" ? t : (t.closest ? t.closest("video") : null);
      const art = t.closest ? t.closest("article") : null;
      let tweetId = (location.href.match(/status\/(\d{15,22})/) || [])[1] || "";
      if (!tweetId && art) {
        const lnk = art.querySelector('a[href*="/status/"]');
        if (lnk) tweetId = ((lnk.getAttribute("href") || "").match(/status\/(\d{15,22})/) || [])[1] || "";
      }
      if (!img && !vid && !tweetId) return;

      e.preventDefault();
      const old = document.getElementById("_a22_ctx"); if (old) old.remove();
      const menu = document.createElement("div");
      menu.id = "_a22_ctx";
      menu.style.cssText = "position:fixed;left:50%;bottom:95px;transform:translateX(-50%);z-index:2147483647;width:270px;background:#091F1C;color:#fff;border:2px solid #00E676;border-radius:14px;padding:10px;box-shadow:0 12px 32px rgba(0,0,0,0.95);font-family:system-ui,sans-serif;font-size:12px;";
      menu.innerHTML = `<div style="display:flex;justify-content:space-between;margin-bottom:7px;"><b style="color:#FACC15;">⚡ Smart Media Grabber 2.2</b><span id="_ctx22_x" style="color:#F43F5E;font-weight:900;cursor:pointer;padding:0 5px;">✕</span></div><div id="_ctx22_b" style="color:#67E8F9;font-size:11px;">🔍 Working MP4/HD লিংক বের হচ্ছে...</div>`;
      document.body.appendChild(menu);
      document.getElementById("_ctx22_x").onclick = () => menu.remove();

      const body = document.getElementById("_ctx22_b");
      const items = [];
      if (img && img.src && img.src.startsWith("http")) {
        const hi = img.src.includes("pbs.twimg.com") ? img.src.replace(/name=[a-z0-9_]+/i, "name=orig") : img.src;
        items.push({ lbl: "🖼️ HD Image", url: hi });
      }
      if (vid && (vid.currentSrc || vid.src) && (vid.currentSrc || vid.src).startsWith("http") && /\.mp4/i.test(vid.currentSrc || vid.src)) {
        items.push({ lbl: "🎬 Direct MP4", url: vid.currentSrc || vid.src });
      }
      if (tweetId) {
        const mp4s = await extractPlayableTweetMp4(tweetId);
        mp4s.forEach((u, idx) => items.push({ lbl: "🎬 Tweet MP4 #" + (idx + 1), url: u }));
      }

      body.innerHTML = "";
      if (!items.length) { body.innerHTML = "<div style='color:#FDA4AF;'>কোনো ডাইরেক্ট মিডিয়া পাওয়া যায়নি!</div>"; return; }
      items.slice(0, 4).forEach(it => {
        const row = document.createElement("div"); row.style.cssText = "display:flex;gap:5px;margin-bottom:6px;";
        const bCp = document.createElement("button"); bCp.textContent = "📋 Copy " + it.lbl;
        bCp.style.cssText = "flex:1;background:#FACC15;color:#000;border:0;border-radius:7px;padding:7px;font-weight:800;font-size:10.5px;";
        bCp.onclick = () => { window.AntiBSRBridge.copyText(it.lbl, it.url); menu.remove(); };
        const bDl = document.createElement("button"); bDl.textContent = "📥 DL";
        bDl.style.cssText = "background:#00E676;color:#000;border:0;border-radius:7px;padding:7px 10px;font-weight:900;font-size:10.5px;";
        bDl.onclick = () => { window.AntiBSRBridge.downloadUrl(it.url); menu.remove(); };
        row.appendChild(bCp); row.appendChild(bDl); body.appendChild(row);
      });
    } catch (err) {}
  }, true);

  function offlineId() {
    const fn = ["Liam","Noah","Ethan","Mason","Lucas","Owen","Caleb","Ryan","Leo","Jack","Aiden","Henry","Maya","Emma","Aria","Chloe","Nora","Zoe","Hannah","Grace","Lily","Elena","Sofia"];
    const ln = ["Miller","Davis","Wilson","Clark","Carter","Brooks","Hayes","Reed","Cole","Grant","Parker","Bennett","Ward","Turner","Morgan","Cooper","Bell","Murphy","Bailey"];
    const months = ["January","February","March","April","May","June","July","August","September","October","November","December"];
    const f = fn[Math.floor(Math.random()*fn.length)], l = ln[Math.floor(Math.random()*ln.length)];
    const uname = (f + l + Math.floor(100 + Math.random()*8999)).toLowerCase().slice(0, 14);
    const yr = 1990 + Math.floor(Math.random()*13), mn = 1 + Math.floor(Math.random()*12), dy = 1 + Math.floor(Math.random()*28);
    const pass = f.slice(0,2) + "#" + Math.floor(100000 + Math.random()*899999) + l.slice(0,2).toLowerCase() + "!";
    return { name: f + " " + l, user: uname, dob: `${months[mn-1]} ${dy}, ${yr}`, pass };
  }

  function offlineHook(topic) {
    const t = (topic || "").trim();
    const hooks = [
      "Wait till the last 3 seconds... nobody expected this! 🔥👇",
      "Full unedited clip just dropped right here 👀⚡",
      "Watch this before it gets removed 🚀👇",
      "Everyone is talking about this moment 😱👇",
      "Stop scrolling for 5 seconds and check this 👀🔥👇"
    ];
    const h = hooks[Math.floor(Math.random()*hooks.length)];
    return t ? (t + " — " + h) : h;
  }

  function mount() {
    if (!document.body || document.getElementById("_absr22_dock")) return;
    const uiPref = JSON.parse(localStorage.getItem("_absr22_ui") || '{"scale":1}');
    const wrap = document.createElement("div");
    wrap.id = "_absr22_dock";
    wrap.style.cssText = `position:fixed;right:10px;bottom:86px;z-index:2147483647;font-family:system-ui,sans-serif;transform:scale(${uiPref.scale});transform-origin:bottom right;touch-action:none;max-width:92vw;`;
    wrap.innerHTML = `
      <div id="_a22_fab" style="background:linear-gradient(135deg,#00E676,#FACC15);color:#000;font-weight:900;font-size:11px;padding:7px 12px;border-radius:20px;box-shadow:0 4px 16px rgba(0,230,118,0.55);cursor:move;user-select:none;display:inline-flex;align-items:center;gap:4px;">⚡ 2.2</div>
      <div id="_a22_panel" style="display:none;width:262px;max-width:90vw;background:#091F1C;color:#F1F5F9;border:1.5px solid #00E676;border-radius:14px;padding:9px;margin-top:6px;box-shadow:0 12px 30px rgba(0,0,0,0.92);font-size:11px;touch-action:auto;">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;padding-bottom:4px;border-bottom:1px solid #134E4A;">
          <b style="color:#FACC15;font-size:11.5px;">⚡ Anti BSR 2.2 Pro Dock</b>
          <span id="_a22_close" style="color:#F43F5E;font-weight:900;padding:2px 6px;cursor:pointer;">✕</span>
        </div>
        <div style="display:flex;gap:3px;margin-bottom:7px;">
          <button id="_t22_id" style="flex:1;background:#0284C7;color:#fff;border:0;border-radius:6px;padding:5px 2px;font-weight:700;font-size:10px;">👤ID</button>
          <button id="_t22_ai" style="flex:1;background:#7C3AED;color:#fff;border:0;border-radius:6px;padding:5px 2px;font-weight:700;font-size:10px;">🤖AI</button>
          <button id="_t22_vid" style="flex:1;background:#D97706;color:#fff;border:0;border-radius:6px;padding:5px 2px;font-weight:700;font-size:10px;">🎬MP4</button>
          <button id="_t22_tl" style="flex:1;background:#059669;color:#fff;border:0;border-radius:6px;padding:5px 2px;font-weight:700;font-size:10px;">🛠️Tools</button>
        </div>

        <div id="_b22_id">
          <div style="display:flex;gap:4px;margin-bottom:5px;">
            <button id="_id22_gen" style="flex:1;background:#00E676;color:#000;border:0;border-radius:6px;padding:5px;font-weight:800;">🎲 Offline ID</button>
            <button id="_id22_fill" style="flex:1;background:#FACC15;color:#000;border:0;border-radius:6px;padding:5px;font-weight:800;">⚡ Auto-Fill</button>
          </div>
          <textarea id="_id22_out" style="width:100%;height:74px;box-sizing:border-box;background:#051412;color:#00E676;border:1px solid #134E4A;border-radius:6px;padding:5px;font-size:10.5px;"></textarea>
          <div style="display:flex;gap:4px;margin-top:4px;">
            <button id="_id22_copy" style="flex:1;background:#1E293B;color:#fff;border:0;border-radius:6px;padding:5px;font-weight:700;">📋 Copy</button>
            <button id="_id22_save" style="flex:1;background:#10B981;color:#000;border:0;border-radius:6px;padding:5px;font-weight:800;">💾 Save Pass</button>
          </div>
        </div>

        <div id="_b22_ai" style="display:none;">
          <input id="_ai22_in" placeholder="Write prompt or topic..." style="width:100%;box-sizing:border-box;background:#051412;color:#fff;border:1px solid #A855F7;border-radius:5px;padding:5px;margin-bottom:4px;font-size:11px;">
          <button id="_ai22_go" style="width:100%;background:linear-gradient(135deg,#7C3AED,#EC4899);color:#fff;border:0;border-radius:6px;padding:6px;margin-bottom:4px;font-weight:800;">✨ Generate (Online / Offline AI)</button>
          <textarea id="_ai22_out" style="width:100%;height:70px;box-sizing:border-box;background:#051412;color:#00E676;border:1px solid #134E4A;border-radius:5px;padding:4px;font-size:11px;"></textarea>
          <button id="_ai22_copy" style="width:100%;background:#10B981;color:#000;border:0;border-radius:5px;padding:5px;margin-top:4px;font-weight:800;">📋 Copy Result</button>
        </div>

        <div id="_b22_vid" style="display:none;">
          <input id="_v22_in" placeholder="Optional: Paste Tweet Link..." style="width:100%;box-sizing:border-box;background:#051412;color:#fff;border:1px solid #38BDF8;border-radius:5px;padding:4px;margin-bottom:5px;font-size:10.5px;">
          <button id="_v22_scan" style="width:100%;background:linear-gradient(135deg,#0284C7,#00E676);color:#000;border:0;border-radius:6px;padding:6px;margin-bottom:5px;font-weight:900;">🎬 Grab Playable MP4 (3-API)</button>
          <div id="_v22_box" style="max-height:105px;overflow:auto;font-size:10px;color:#67E8F9;">পোস্ট ওপেন বা ভিডিওতে চাপ দিয়ে ধরো!</div>
        </div>

        <div id="_b22_tl" style="display:none;">
          <div style="display:grid;grid-template-columns:1fr 1fr;gap:4px;margin-bottom:6px;">
            <button id="_tl22_top" style="background:#134E4A;color:#fff;border:0;border-radius:5px;padding:5px;font-weight:700;">⬆️ Top</button>
            <button id="_tl22_bot" style="background:#134E4A;color:#fff;border:0;border-radius:5px;padding:5px;font-weight:700;">⬇️ Bottom</button>
            <button id="_tl22_auto" style="background:#0284C7;color:#fff;border:0;border-radius:5px;padding:5px;font-weight:700;">📜 AutoScroll</button>
            <button id="_tl22_url" style="background:#059669;color:#fff;border:0;border-radius:5px;padding:5px;font-weight:700;">🔗 Copy URL</button>
            <button id="_tl22_rst" style="background:#334155;color:#fff;border:0;border-radius:5px;padding:5px;font-weight:700;">🔄 Reset Pos</button>
            <button id="_tl22_bug" style="background:#E11D48;color:#fff;border:0;border-radius:5px;padding:5px;font-weight:700;">🐛 Bug Log</button>
          </div>
          <label style="font-size:10px;color:#94A3B8;">Dock Size:</label>
          <input id="_sc22" type="range" min="0.8" max="1.25" step="0.05" value="${uiPref.scale}" style="width:100%;">
        </div>
      </div>
    `;
    document.body.appendChild(wrap);

    const fab = document.getElementById("_a22_fab"), panel = document.getElementById("_a22_panel");
    function clamp(rV, bV) {
      const vw = Math.max(260, window.innerWidth || 360), vh = Math.max(400, window.innerHeight || 700);
      const op = panel.style.display !== "none";
      const cr = Math.max(8, Math.min(op ? Math.max(10, vw - 268) : Math.max(10, vw - 76), isNaN(rV) ? 10 : rV));
      const cb = Math.max(64, Math.min(op ? Math.max(70, vh - 310) : Math.max(70, vh - 110), isNaN(bV) ? 86 : bV));
      wrap.style.right = cr + "px"; wrap.style.bottom = cb + "px";
      return { right: cr, bottom: cb };
    }
    const sp = JSON.parse(localStorage.getItem("_absr22_pos") || '{"right":10,"bottom":86}');
    clamp(sp.right, sp.bottom);
    window.addEventListener("resize", () => clamp(parseFloat(wrap.style.right), parseFloat(wrap.style.bottom)));

    let sx = 0, sy = 0, sr = 10, sb = 86, dr = false;
    fab.addEventListener("touchstart", e => { const t = e.touches[0]; sx = t.clientX; sy = t.clientY; sr = parseFloat(wrap.style.right) || 10; sb = parseFloat(wrap.style.bottom) || 86; dr = false; }, { passive: true });
    fab.addEventListener("touchmove", e => { const t = e.touches[0]; const dx = sx - t.clientX, dy = sy - t.clientY; if (Math.abs(dx) > 6 || Math.abs(dy) > 6) { dr = true; clamp(sr + dx, sb + dy); } }, { passive: true });
    fab.addEventListener("touchend", () => { const c = clamp(parseFloat(wrap.style.right), parseFloat(wrap.style.bottom)); if (dr) localStorage.setItem("_absr22_pos", JSON.stringify(c)); });
    fab.addEventListener("click", () => { if (!dr) { panel.style.display = panel.style.display === "none" ? "block" : "none"; clamp(parseFloat(wrap.style.right), parseFloat(wrap.style.bottom)); } });
    document.getElementById("_a22_close").onclick = () => { panel.style.display = "none"; clamp(parseFloat(wrap.style.right), parseFloat(wrap.style.bottom)); };

    const tab = (id) => ["_b22_id","_b22_ai","_b22_vid","_b22_tl"].forEach(b => document.getElementById(b).style.display = b === id ? "block" : "none");
    document.getElementById("_t22_id").onclick = () => tab("_b22_id");
    document.getElementById("_t22_ai").onclick = () => tab("_b22_ai");
    document.getElementById("_t22_vid").onclick = () => tab("_b22_vid");
    document.getElementById("_t22_tl").onclick = () => tab("_b22_tl");

    let curId = null;
    document.getElementById("_id22_gen").onclick = () => { curId = offlineId(); document.getElementById("_id22_out").value = `Name: ${curId.name}\nUser: @${curId.user}\nDOB: ${curId.dob}\nPass: ${curId.pass}`; };
    document.getElementById("_id22_copy").onclick = () => { if (window.AntiBSRBridge) window.AntiBSRBridge.copyText("ID", document.getElementById("_id22_out").value); };
    document.getElementById("_id22_save").onclick = () => { if (curId && window.AntiBSRBridge) { window.AntiBSRBridge.onCredsCaptured("", "", curId.pass); alert("Password Saved ✅"); } };
    document.getElementById("_id22_fill").onclick = () => {
      if (!curId) { curId = offlineId(); document.getElementById("_id22_out").value = `Name: ${curId.name}\nUser: @${curId.user}\nDOB: ${curId.dob}\nPass: ${curId.pass}`; }
      const setV = (el, val) => {
        const p = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, "value");
        if (p && p.set) p.set.call(el, val); else el.value = val;
        el.dispatchEvent(new Event("input", { bubbles: true })); el.dispatchEvent(new Event("change", { bubbles: true }));
      };
      document.querySelectorAll("input").forEach(el => {
        const k = ((el.name || "") + " " + (el.autocomplete || "") + " " + (el.placeholder || "")).toLowerCase();
        if (el.type === "password" || k.includes("pass")) setV(el, curId.pass);
        else if (k.includes("name") && !k.includes("user")) setV(el, curId.name);
        else if (k.includes("user")) setV(el, curId.user);
      });
    };

    document.getElementById("_ai22_go").onclick = async () => {
      const prompt = document.getElementById("_ai22_in").value.trim() || "Write a short viral X hook under 120 chars";
      const out = document.getElementById("_ai22_out");
      let cfg = {};
      try { if (window.AntiBSRBridge) cfg = JSON.parse(window.AntiBSRBridge.getAiConfig() || "{}"); } catch (e) {}
      const key = (cfg.key || "").trim(), prov = (cfg.provider || "gemini").toLowerCase(), model = (cfg.model || "gemini-2.0-flash").trim(), customUrl = (cfg.url || "").trim();
      if (key.length > 10) {
        out.value = "🤖 Online AI generating...";
        try {
          if (prov === "gemini") {
            const r = await fetch(`https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent?key=${encodeURIComponent(key)}`, {
              method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ contents: [{ parts: [{ text: prompt }] }] })
            });
            const j = await r.json(), txt = j.candidates?.[0]?.content?.parts?.[0]?.text;
            if (txt) { out.value = txt.trim(); return; }
          } else {
            const ep = customUrl || (prov === "groq" ? "https://api.groq.com/openai/v1/chat/completions" : "https://api.openai.com/v1/chat/completions");
            const r = await fetch(ep, {
              method: "POST", headers: { "Content-Type": "application/json", "Authorization": "Bearer " + key },
              body: JSON.stringify({ model: model || "gpt-4o-mini", messages: [{ role: "user", content: prompt }] })
            });
            const j = await r.json(), txt = j.choices?.[0]?.message?.content;
            if (txt) { out.value = txt.trim(); return; }
          }
        } catch (e) {}
      }
      out.value = offlineHook(prompt);
    };
    document.getElementById("_ai22_copy").onclick = () => { if (window.AntiBSRBridge) window.AntiBSRBridge.copyText("AI Post", document.getElementById("_ai22_out").value); };

    document.getElementById("_v22_scan").onclick = async () => {
      const box = document.getElementById("_v22_box");
      box.innerHTML = "<div style='color:#FACC15;'>🔍 FxTwitter + VxTwitter + Syndication স্ক্যান হচ্ছে...</div>";
      const targetUrl = document.getElementById("_v22_in").value.trim() || location.href;
      const tid = (targetUrl.match(/status\/(\d{15,22})/) || [])[1] || "";
      const mp4s = tid ? await extractPlayableTweetMp4(tid) : [];
      try {
        const sn = JSON.parse(window.AntiBSRBridge ? window.AntiBSRBridge.getSniffedVideos() : "[]");
        for (const u of sn) if (!mp4s.includes(u)) mp4s.push(u);
      } catch (e) {}
      box.innerHTML = "";
      if (!mp4s.length) { box.innerHTML = "<div style='color:#FDA4AF;'>ভিডিও পোস্টের লিংক দাও অথবা ভিডিওতে চাপ দিয়ে ধরো!</div>"; return; }
      mp4s.slice(0, 6).forEach((v, i) => {
        const row = document.createElement("div"); row.style.cssText = "display:flex;gap:4px;margin-bottom:5px;align-items:center;background:#051412;padding:4px;border-radius:6px;border:1px solid #134E4A;";
        const bCp = document.createElement("button"); bCp.textContent = "📋 Copy MP4 #" + (i + 1);
        bCp.style.cssText = "flex:1;background:#FACC15;color:#000;border:0;border-radius:5px;padding:5px;font-size:10px;font-weight:800;";
        bCp.onclick = () => { if (window.AntiBSRBridge) window.AntiBSRBridge.copyText("MP4 #" + (i+1), v); };
        const bDl = document.createElement("button"); bDl.textContent = "📥 DL";
        bDl.style.cssText = "background:#00E676;color:#000;border:0;border-radius:5px;padding:5px 8px;font-size:10px;font-weight:800;";
        bDl.onclick = () => { if (window.AntiBSRBridge) window.AntiBSRBridge.downloadUrl(v); };
        row.appendChild(bCp); row.appendChild(bDl); box.appendChild(row);
      });
    };

    let autoT = null;
    document.getElementById("_tl22_top").onclick = () => window.scrollTo({ top: 0, behavior: "smooth" });
    document.getElementById("_tl22_bot").onclick = () => window.scrollTo({ top: document.body.scrollHeight, behavior: "smooth" });
    document.getElementById("_tl22_auto").onclick = () => {
      if (autoT) { clearInterval(autoT); autoT = null; alert("AutoScroll OFF"); }
      else { autoT = setInterval(() => window.scrollBy(0, 180), 900); alert("AutoScroll ON 📜"); }
    };
    document.getElementById("_tl22_url").onclick = () => { if (window.AntiBSRBridge) window.AntiBSRBridge.copyText("URL", location.href); };
    document.getElementById("_tl22_rst").onclick = () => { wrap.style.transform = "scale(1)"; clamp(10, 86); localStorage.removeItem("_absr22_pos"); };
    document.getElementById("_tl22_bug").onclick = () => {
      const n = prompt("Bug Note:", "Issue");
      if (n !== null && window.AntiBSRBridge) { window.AntiBSRBridge.logBugNote(location.href, n); alert("Saved ✅"); }
    };
    document.getElementById("_sc22").oninput = () => {
      const sc = parseFloat(document.getElementById("_sc22").value);
      wrap.style.transform = `scale(${sc})`; localStorage.setItem("_absr22_ui", JSON.stringify({ scale: sc }));
    };
  }

  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", mount);
  else mount();
})();
BK22_EOF_APP_SRC_MAIN_ASSETS_DOCK_22_JS

mkdir -p "$ROOT/app/src/main/java/com/rafi/antibsr22"
cat << 'BK22_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR22_APPPATHS_JAVA' > "$ROOT/app/src/main/java/com/rafi/antibsr22/AppPaths.java"
package com.rafi.antibsr22;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Environment;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;

public class AppPaths {

    public static final String DEFAULT_FOLDER = "/storage/emulated/0/\uD83D\uDFE2My-Anti-Browser\uD83D\uDFE2";

    public static boolean hasAllFilesAccess() {
        return Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageManager();
    }

    public static File getWorkspaceDir(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences("ABSR_V22", Context.MODE_PRIVATE);
        String custom = sp.getString("path_workspace", DEFAULT_FOLDER).trim();
        File target = new File(custom.isEmpty() ? DEFAULT_FOLDER : custom);
        if (ensureWritable(target)) return target;
        File fb = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "AntiBSR_22");
        if (ensureWritable(fb)) return fb;
        File internal = new File(ctx.getExternalFilesDir(null), "AntiBSR_22");
        internal.mkdirs();
        return internal;
    }

    public static File getBackupDir(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences("ABSR_V22", Context.MODE_PRIVATE);
        String custom = sp.getString("path_backup", "").trim();
        File d = custom.isEmpty() ? new File(getWorkspaceDir(ctx), "Backups_2.2") : new File(custom);
        if (ensureWritable(d)) return d;
        File fb = new File(getWorkspaceDir(ctx), "Backups_2.2");
        fb.mkdirs();
        return fb;
    }

    public static String getDownloadSubDir(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences("ABSR_V22", Context.MODE_PRIVATE);
        String sub = sp.getString("path_download_sub", "AntiBSR_Downloads").trim();
        return sub.isEmpty() ? "AntiBSR_Downloads" : sub;
    }

    public static File getHotPatchFile(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences("ABSR_V22", Context.MODE_PRIVATE);
        String custom = sp.getString("path_hotpatch", "").trim();
        File f = custom.isEmpty() ? new File(getWorkspaceDir(ctx), "hotpatch_22.js") : new File(custom);
        if (!f.exists()) {
            try {
                if (f.getParentFile() != null) f.getParentFile().mkdirs();
                FileOutputStream fos = new FileOutputStream(f);
                fos.write(DEFAULT_HOTPATCH.getBytes("UTF-8"));
                fos.close();
            } catch (Exception ignored) {}
        }
        return f;
    }

    public static File getBugReportFile(Context ctx) {
        File f = new File(getWorkspaceDir(ctx), "bug_report_22.txt");
        if (f.getParentFile() != null) f.getParentFile().mkdirs();
        return f;
    }

    public static String readHotPatchCode(Context ctx) {
        try {
            File f = getHotPatchFile(ctx);
            if (!f.exists() || f.length() > 200000) return "";
            BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
            StringBuilder sb = new StringBuilder(); String line;
            while ((line = br.readLine()) != null) sb.append(line).append("\n");
            br.close();
            return sb.toString();
        } catch (Exception e) { return ""; }
    }

    private static boolean ensureWritable(File dir) {
        try {
            if (!dir.exists()) dir.mkdirs();
            if (!dir.exists() || !dir.isDirectory()) return false;
            File test = new File(dir, ".write_test");
            FileOutputStream fos = new FileOutputStream(test); fos.write(1); fos.close(); test.delete();
            return true;
        } catch (Exception e) { return false; }
    }

    private static final String DEFAULT_HOTPATCH =
        "// ⚡ Anti BSR 2.2 (WebView Max-Sec) Instant Hot-Patch (hotpatch_22.js)\n" +
        "// RULES: Keep under 100 KB. Do NOT inject fake Canvas/WebGL noise (triggers Arkose Labs).\n" +
        "try {\n  // Your custom instant JS here\n} catch (e) {}\n";
}
BK22_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR22_APPPATHS_JAVA

mkdir -p "$ROOT/app/src/main/java/com/rafi/antibsr22"
cat << 'BK22_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR22_BROWSERACTIVITY_JAVA' > "$ROOT/app/src/main/java/com/rafi/antibsr22/BrowserActivity.java"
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
BK22_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR22_BROWSERACTIVITY_JAVA

mkdir -p "$ROOT/app/src/main/java/com/rafi/antibsr22"
cat << 'BK22_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR22_COOKIEVAULTENGINE_JAVA' > "$ROOT/app/src/main/java/com/rafi/antibsr22/CookieVaultEngine.java"
package com.rafi.antibsr22;

import android.content.Context;
import android.webkit.CookieManager;
import android.webkit.WebStorage;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.util.LinkedHashMap;
import java.util.Map;

public class CookieVaultEngine {

    private static final String[] X_URLS = {
        "https://x.com/", "https://mobile.x.com/", "https://ads.x.com/",
        "https://twitter.com/", "https://api.x.com/"
    };

    private static File getVaultFile(Context ctx, String profileId) {
        File dir = new File(ProfileStore.getInternalRoot(ctx), "cookie_vaults");
        if (!dir.exists()) dir.mkdirs();
        String safe = (profileId == null ? "def" : profileId).replaceAll("[^a-zA-Z0-9_-]", "_");
        return new File(dir, safe + ".json");
    }

    // Read ALL X/Twitter cookies from Android CookieManager instantly (including HttpOnly auth_token!)
    public static JSONObject readLiveXCookies() {
        JSONObject out = new JSONObject();
        try {
            CookieManager cm = CookieManager.getInstance();
            cm.flush();
            Map<String, String> map = new LinkedHashMap<>();
            for (String u : X_URLS) {
                String raw = cm.getCookie(u);
                if (raw == null || raw.trim().isEmpty()) continue;
                for (String part : raw.split(";")) {
                    String p = part.trim();
                    int eq = p.indexOf('=');
                    if (eq > 0) {
                        String k = p.substring(0, eq).trim();
                        String v = p.substring(eq + 1).trim();
                        if (!k.isEmpty() && !v.isEmpty()) map.put(k, v);
                    }
                }
            }
            StringBuilder hdr = new StringBuilder();
            JSONArray jsonArr = new JSONArray();
            String authToken = "";
            for (Map.Entry<String, String> en : map.entrySet()) {
                String k = en.getKey(), v = en.getValue();
                if (hdr.length() > 0) hdr.append("; ");
                hdr.append(k).append("=").append(v);
                if ("auth_token".equals(k)) authToken = v;
                JSONObject cj = new JSONObject();
                cj.put("domain", ".x.com");
                cj.put("name", k);
                cj.put("value", v);
                cj.put("path", "/");
                cj.put("secure", true);
                cj.put("httpOnly", "auth_token".equals(k));
                jsonArr.put(cj);
            }
            out.put("count", map.size());
            out.put("authToken", authToken);
            out.put("header", hdr.toString());
            out.put("json", jsonArr.toString(2));
        } catch (Exception ignored) {}
        return out;
    }

    // Snapshot active profile's cookies into secure internal vault before switching!
    public static void snapshotProfileCookies(Context ctx, String profileId) {
        if (profileId == null || profileId.isEmpty()) return;
        try {
            JSONObject live = readLiveXCookies();
            if (live.optInt("count", 0) > 0) {
                File f = getVaultFile(ctx, profileId);
                FileOutputStream fos = new FileOutputStream(f);
                fos.write(live.toString().getBytes("UTF-8"));
                fos.close();

                String tok = live.optString("authToken", "");
                if (!tok.isEmpty()) {
                    JSONObject upd = new JSONObject()
                        .put("auth_token", tok)
                        .put("cookies_header", live.optString("header"))
                        .put("cookies_json", live.optString("json"));
                    ProfileStore.updateProfileFields(ctx, profileId, upd);
                }
            }
        } catch (Exception ignored) {}
    }

    // Wipe global WebView state completely so ZERO cookies/storage leak between profiles!
    public static void wipeGlobalWebViewState() {
        try {
            CookieManager cm = CookieManager.getInstance();
            cm.removeAllCookies(null);
            cm.flush();
            WebStorage.getInstance().deleteAllData();
        } catch (Exception ignored) {}
    }

    // Restore ONLY this profile's isolated cookies into CookieManager!
    public static int restoreProfileCookies(Context ctx, String profileId, String fallbackHeader) {
        wipeGlobalWebViewState();
        String dataToLoad = fallbackHeader;
        try {
            File f = getVaultFile(ctx, profileId);
            if (f.exists()) {
                BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
                StringBuilder sb = new StringBuilder(); String l;
                while ((l = br.readLine()) != null) sb.append(l);
                br.close();
                JSONObject saved = new JSONObject(sb.toString());
                if (!saved.optString("header").isEmpty()) dataToLoad = saved.optString("header");
            }
        } catch (Exception ignored) {}
        return importCookiesToLiveManager(dataToLoad);
    }

    // Import auth_token, Header string, Pure JSON, or Netscape into CookieManager cleanly!
    public static int importCookiesToLiveManager(String rawInput) {
        if (rawInput == null || rawInput.trim().isEmpty()) return 0;
        String raw = rawInput.trim();
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        int count = 0;

        try {
            if (raw.startsWith("[")) {
                JSONArray arr = new JSONArray(raw);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject c = arr.optJSONObject(i);
                    if (c == null) continue;
                    String k = c.optString("name").trim(), v = c.optString("value").trim();
                    if (k.isEmpty() || v.isEmpty()) continue;
                    String dom = c.optString("domain", ".x.com").trim();
                    setCookieBoth(cm, k, v, dom, "auth_token".equals(k) || c.optBoolean("httpOnly", false));
                    count++;
                }
            } else if (raw.contains("\t") && raw.contains("\n")) {
                for (String line : raw.split("\n")) {
                    String t = line.trim();
                    if (t.isEmpty() || t.startsWith("#")) continue;
                    String[] cols = t.split("\t");
                    if (cols.length >= 7) {
                        setCookieBoth(cm, cols[5], cols[6], cols[0], "auth_token".equals(cols[5]));
                        count++;
                    }
                }
            } else if (!raw.contains("=") && raw.length() >= 28) {
                String cleanTok = raw.replace(";", "").trim();
                setCookieBoth(cm, "auth_token", cleanTok, ".x.com", true);
                count++;
            } else {
                for (String part : raw.split(";")) {
                    String p = part.trim();
                    int eq = p.indexOf('=');
                    if (eq > 0) {
                        String k = p.substring(0, eq).trim(), v = p.substring(eq + 1).trim();
                        if (!k.isEmpty() && !v.isEmpty()) {
                            setCookieBoth(cm, k, v, ".x.com", "auth_token".equals(k));
                            count++;
                        }
                    }
                }
            }
            cm.flush();
        } catch (Exception ignored) {}
        return count;
    }

    private static void setCookieBoth(CookieManager cm, String k, String v, String domain, boolean httpOnly) {
        String dom = (domain == null || domain.isEmpty()) ? ".x.com" : domain;
        String cookieStr = k + "=" + v + "; Domain=" + dom + "; Path=/; Secure" + (httpOnly ? "; HttpOnly" : "") + "; SameSite=None";
        cm.setCookie("https://x.com/", cookieStr);
        if ("auth_token".equals(k) || "ct0".equals(k)) {
            String twStr = k + "=" + v + "; Domain=.twitter.com; Path=/; Secure" + (httpOnly ? "; HttpOnly" : "") + "; SameSite=None";
            cm.setCookie("https://twitter.com/", twStr);
        }
    }
}
BK22_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR22_COOKIEVAULTENGINE_JAVA

mkdir -p "$ROOT/app/src/main/java/com/rafi/antibsr22"
cat << 'BK22_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR22_IDENTITYGENERATOR_JAVA' > "$ROOT/app/src/main/java/com/rafi/antibsr22/IdentityGenerator.java"
package com.rafi.antibsr22;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.URL;
import java.util.Random;

public class IdentityGenerator {

    private static final String[] FIRST = {"Liam","Noah","Ethan","Mason","Lucas","Owen","Caleb","Ryan","Leo","Jack","Aiden","Henry","Maya","Emma","Aria","Chloe","Nora","Zoe","Hannah","Grace","Lily","Elena"};
    private static final String[] LAST = {"Miller","Davis","Wilson","Clark","Carter","Brooks","Hayes","Reed","Cole","Grant","Parker","Bennett","Ward","Turner","Morgan","Cooper","Bell","Murphy","Bailey"};
    private static final String[] MONTHS = {"Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec"};

    public static JSONObject generateOfflineIdentity() {
        JSONObject res = new JSONObject();
        Random r = new Random();
        try {
            String fn = FIRST[r.nextInt(FIRST.length)], ln = LAST[r.nextInt(LAST.length)];
            String uname = (fn + ln + (100 + r.nextInt(8999))).toLowerCase();
            if (uname.length() > 14) uname = uname.substring(0, 14);
            int yr = 1990 + r.nextInt(13), mn = r.nextInt(12), dy = 1 + r.nextInt(28);
            res.put("name", fn + " " + ln);
            res.put("x_user", uname);
            res.put("x_email", uname + "@duck.com");
            res.put("x_pass", fn.substring(0, 2) + "#" + (100000 + r.nextInt(899999)) + ln.substring(0, 2).toLowerCase() + "!");
            res.put("dob", dy + " " + MONTHS[mn] + " " + yr);
        } catch (Exception ignored) {}
        return res;
    }

    public static String checkXStatus4Api(String username) {
        String u = (username == null ? "" : username.trim().replace("@", ""));
        if (u.isEmpty()) return "NEW";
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
                if (code == 200) return "LIVE";
                if (code == 404 || code == 403) return "SUSPENDED";
            } catch (Exception ignored) {}
        }
        return "CHECK";
    }

    public static JSONObject fetchIpDetails(String proxyStr) {
        JSONObject out = new JSONObject();
        long t0 = System.currentTimeMillis();
        try {
            HttpURLConnection c;
            String s = proxyStr == null ? "" : proxyStr.trim();
            if (s.isEmpty()) {
                c = (HttpURLConnection) new URL("http://ip-api.com/json/?fields=status,country,city,query,isp").openConnection();
            } else {
                Proxy.Type pt = s.startsWith("socks") ? Proxy.Type.SOCKS : Proxy.Type.HTTP;
                String clean = s.replaceFirst("^(socks5|socks4|https|http)://", "");
                if (clean.contains("@")) clean = clean.substring(clean.indexOf("@") + 1);
                String[] parts = clean.split(":");
                Proxy proxy = new Proxy(pt, new InetSocketAddress(parts[0], Integer.parseInt(parts[1])));
                c = (HttpURLConnection) new URL("http://ip-api.com/json/?fields=status,country,city,query,isp").openConnection(proxy);
            }
            c.setConnectTimeout(6000); c.setReadTimeout(6000);
            int code = c.getResponseCode();
            long ms = System.currentTimeMillis() - t0;
            if (code == 200) {
                BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
                StringBuilder sb = new StringBuilder(); String l;
                while ((l = br.readLine()) != null) sb.append(l);
                br.close();
                JSONObject j = new JSONObject(sb.toString());
                out.put("ok", true); out.put("ms", ms);
                out.put("ip", j.optString("query")); out.put("country", j.optString("country"));
                out.put("city", j.optString("city")); out.put("isp", j.optString("isp"));
                return out;
            }
            out.put("ok", false); out.put("err", "HTTP " + code);
        } catch (Exception e) {
            try { out.put("ok", false); out.put("err", e.getMessage()); } catch (Exception ignored) {}
        }
        return out;
    }
}
BK22_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR22_IDENTITYGENERATOR_JAVA

mkdir -p "$ROOT/app/src/main/java/com/rafi/antibsr22"
cat << 'BK22_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR22_MAINACTIVITY_JAVA' > "$ROOT/app/src/main/java/com/rafi/antibsr22/MainActivity.java"
package com.rafi.antibsr22;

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
import android.os.VibrationEffect;
import android.os.Vibrator;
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
        "⚡ Anti BSR 2.2 Turbo! উড়াধুরা কাজ কর — লক্ষ্য ১,০০,০০০+ টাকা! 💰🔥",
        "🚀 যার টাকা আছে দুনিয়া তার! প্রতিটা X আইডি তোর একেকটা টাকার মেশিন!",
        "💪 অপমানের জবাব মুখে না, ব্যাংক ব্যালেন্স আর নিজের পিসি কিনে দিবি!",
        "🔥 বিছমিল্লাহ বলে শুরু কর—একটা ভাইরাল পোস্টই পুরো গেম ঘুরিয়ে দেবে!",
        "🏆 সময় নষ্ট না, ২টা ফোন দিয়েই ৭ ডিসেম্বরের আগেই ইতিহাস গড়বি ইনশাআল্লাহ!"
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
    private float fontScale = 1.0f;

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private float spf(float base) { return base * fontScale; }

    private void feedback(View v) {
        if (v != null) {
            if (sp != null && sp.getBoolean("ui_sound", true)) { try { v.playSoundEffect(SoundEffectConstants.CLICK); } catch (Exception ignored) {} }
            v.animate().scaleX(0.92f).scaleY(0.92f).rotation(-1.2f).setDuration(65).withEndAction(() -> v.animate().scaleX(1.03f).scaleY(1.03f).rotation(1.2f).setDuration(75).withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).rotation(0f).setDuration(70).start()).start()).start();
        }
        if (sp != null && sp.getBoolean("ui_vibrate", true)) {
            try {
                Vibrator vb = (Vibrator) getSystemService(VIBRATOR_SERVICE);
                if (vb != null && vb.hasVibrator()) {
                    if (Build.VERSION.SDK_INT >= 26) vb.vibrate(VibrationEffect.createOneShot(16, VibrationEffect.DEFAULT_AMPLITUDE));
                    else vb.vibrate(16);
                }
            } catch (Exception ignored) {}
        }
    }

    private String bgMain() { return themeIdx == 1 ? "#000000" : (themeIdx == 2 ? "#07101F" : (themeIdx == 3 ? "#EEF2F6" : "#051412")); }
    private String bgCard() { return themeIdx == 1 ? "#0E0E0E" : (themeIdx == 2 ? "#0F1D36" : (themeIdx == 3 ? "#FFFFFF" : "#091F1C")); }
    private String bgCardTop() { return themeIdx == 3 ? "#F8FAFC" : (themeIdx == 1 ? "#1A1A1A" : "#11322D"); }
    private String borderCard() { return themeIdx == 3 ? "#CBD5E1" : "#184E47"; }
    private String txtPrimary() { return themeIdx == 3 ? "#0F172A" : "#F8FAFC"; }
    private String txtSub() { return themeIdx == 3 ? "#475569" : "#94A3B8"; }

    private Drawable card3DBox(String strokeHex, int rad) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{ Color.parseColor(bgCardTop()), Color.parseColor(bgCard()) });
        g.setCornerRadius(dp(rad));
        if (strokeHex != null) g.setStroke(dp(1), Color.parseColor(strokeHex));
        if (Build.VERSION.SDK_INT >= 21) return new RippleDrawable(ColorStateList.valueOf(Color.parseColor("#38FFFFFF")), g, null);
        return g;
    }

    private Drawable btn3DBox(String topHex, String botHex, String strokeHex, int rad) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{ Color.parseColor(topHex), Color.parseColor(botHex) });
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
        final Thread.UncaughtExceptionHandler def = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> { ProfileStore.logBug(getApplicationContext(), "CRASH", e.toString()); if (def != null) def.uncaughtException(t, e); });
        setTaskDescription(new ActivityManager.TaskDescription("Anti BSR 2.2"));
        sp = getSharedPreferences("ABSR_V22", MODE_PRIVATE);
        quoteIdx = new Random().nextInt(MOTIVATIONS.length);
        themeIdx = sp.getInt("ui_theme", 0);
        customAccent = sp.getString("ui_accent", "#00E676");
        cardDensity = sp.getInt("ui_density", 1);
        loadFolders();
        buildRootShell();
        askEssentialPerms();
        AppPaths.getHotPatchFile(this);
        if (!sp.getBoolean("asked_battery_once", false)) { sp.edit().putBoolean("asked_battery_once", true).apply(); requestBatteryIgnore(); }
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
            try { Intent i = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION); i.setData(Uri.parse("package:" + getPackageName())); startActivity(i); }
            catch (Exception e) { startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)); }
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
        JSONArray a = new JSONArray(); for (String f : folders) a.put(f);
        sp.edit().putString("folders", a.toString()).apply();
    }

    private void buildRootShell() {
        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setBackgroundColor(Color.parseColor(bgMain()));
        rootLayout.setFitsSystemWindows(true);
        if (Build.VERSION.SDK_INT >= 20) {
            rootLayout.setOnApplyWindowInsetsListener((v, insets) -> { v.setPadding(0, insets.getSystemWindowInsetTop(), 0, insets.getSystemWindowInsetBottom()); return insets; });
        }

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL); topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setBackgroundColor(Color.parseColor(bgCard())); topBar.setPadding(dp(12), dp(10), dp(12), dp(10));
        if (Build.VERSION.SDK_INT >= 21) topBar.setElevation(dp(6));

        TextView badge = new TextView(this);
        badge.setText("⚡"); badge.setTextSize(19); badge.setGravity(Gravity.CENTER);
        badge.setBackground(btn3DBox("#00E676", "#059669", "#FACC15", 13));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(38), dp(38));
        blp.setMargins(0, 0, dp(9), 0); badge.setLayoutParams(blp);

        TextView title = new TextView(this);
        title.setText("ANTI BSR 2.2 (TURBO)"); title.setSingleLine(true);
        title.setTextColor(Color.parseColor("#FACC15")); title.setTextSize(spf(13.5f)); title.setTypeface(null, Typeface.BOLD);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button bSel = new Button(this);
        bSel.setText(selectMode ? "✕ Exit" : "☑️ Bulk"); bSel.setTextColor(Color.WHITE); bSel.setTextSize(11f); bSel.setAllCaps(false); bSel.setTypeface(null, Typeface.BOLD);
        bSel.setMinHeight(0); bSel.setMinimumHeight(0); bSel.setPadding(dp(10), dp(7), dp(10), dp(7));
        bSel.setBackground(selectMode ? btn3DBox("#F43F5E", "#BE123C", null, 14) : btn3DBox("#134E4A", "#0A2A27", "#00E676", 14));
        bSel.setOnClickListener(v -> { feedback(v); selectMode = !selectMode; if (!selectMode) selectedIds.clear(); buildRootShell(); renderActiveTab(); });

        Button bUi = new Button(this);
        bUi.setText("🎨"); bUi.setTextSize(14); bUi.setMinHeight(0); bUi.setMinimumHeight(0); bUi.setPadding(dp(9), dp(6), dp(9), dp(6));
        bUi.setBackground(btn3DBox("#134E4A", "#0A2A27", borderCard(), 14));
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ulp.setMargins(dp(6), 0, 0, 0); bUi.setLayoutParams(ulp);
        bUi.setOnClickListener(v -> { feedback(v); showUiCustomizerDialog(); });

        topBar.addView(badge); topBar.addView(title); topBar.addView(bSel); topBar.addView(bUi);

        bulkBar = new LinearLayout(this);
        bulkBar.setOrientation(LinearLayout.HORIZONTAL); bulkBar.setGravity(Gravity.CENTER_VERTICAL);
        bulkBar.setBackgroundColor(Color.parseColor("#11322D")); bulkBar.setPadding(dp(10), dp(8), dp(10), dp(8));
        bulkBar.setVisibility(selectMode ? View.VISIBLE : View.GONE);
        Button bAll = miniBtn("All", "#0284C7", "#0369A1", v -> {
            for (int i = 0; i < profiles.length(); i++) {
                JSONObject o = profiles.optJSONObject(i);
                if (o != null && ("All Profiles".equals(currentFolder) || currentFolder.equals(o.optString("folder")))) selectedIds.add(o.optString("id"));
            }
            renderActiveTab();
        });
        Button bNone = miniBtn("None", "#475569", "#334155", v -> { selectedIds.clear(); renderActiveTab(); });
        Button bEditBulk = miniBtn("⚡ Bulk Edit (" + selectedIds.size() + ")", "#FACC15", "#CA8A04", v -> showBulkEditSelectedDialog());
        bEditBulk.setTextColor(Color.BLACK); bEditBulk.setTag("BULK_BTN");
        bulkBar.addView(bAll); bulkBar.addView(bNone); bulkBar.addView(bEditBulk);

        mainScroll = new ScrollView(this);
        mainScroll.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        mainScroll.setOnTouchListener((v, ev) -> {
            if (ev.getAction() == MotionEvent.ACTION_DOWN) { if (mainScroll.getScrollY() == 0) { pullStartY = ev.getY(); pulling = true; } else pulling = false; }
            else if (ev.getAction() == MotionEvent.ACTION_UP && pulling) {
                pulling = false;
                if (ev.getY() - pullStartY > dp(85) && mainScroll.getScrollY() == 0) { profiles = ProfileStore.loadProfiles(this); renderActiveTab(); Toast.makeText(this, "↻ রিফ্রেশ হয়েছে ✅", Toast.LENGTH_SHORT).show(); }
            }
            return false;
        });

        contentContainer = new LinearLayout(this); contentContainer.setOrientation(LinearLayout.VERTICAL); contentContainer.setPadding(dp(12), dp(10), dp(12), dp(22));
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
        fabPlus.setBackground(btn3DBox("#34FA92", "#00C853", "#FACC15", 26));
        if (Build.VERSION.SDK_INT >= 21) fabPlus.setElevation(dp(8));
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(dp(52), dp(52));
        flp.setMargins(dp(6), 0, dp(6), 0); fabPlus.setLayoutParams(flp);
        fabPlus.setOnClickListener(v -> { feedback(v); showCreateMenuDialog(); });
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
        b.setOnClickListener(v -> { feedback(v); click.onClick(v); });
        return b;
    }

    private LinearLayout navItem(String label, final int tabIdx) {
        boolean act = (activeTab == tabIdx);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL); box.setGravity(Gravity.CENTER);
        box.setBackground(act ? btn3DBox("#134E4A", "#0A2A27", "#00E676", 13) : btn3DBox(bgCardTop(), bgCard(), borderCard(), 13));
        box.setPadding(dp(4), dp(7), dp(4), dp(7));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(3), 0, dp(3), 0); box.setLayoutParams(lp);
        TextView tv = new TextView(this);
        tv.setText(label); tv.setGravity(Gravity.CENTER); tv.setTextSize(10.8f);
        tv.setTypeface(null, act ? Typeface.BOLD : Typeface.NORMAL);
        tv.setTextColor(Color.parseColor(act ? "#00E676" : txtPrimary()));
        box.addView(tv);
        box.setOnClickListener(v -> { feedback(v); activeTab = tabIdx; buildRootShell(); renderActiveTab(); });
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
        if (sp.getBoolean("show_motivation", true)) {
            LinearLayout mot = new LinearLayout(this);
            mot.setOrientation(LinearLayout.VERTICAL);
            mot.setBackground(btn3DBox("#064E3B", "#051F1A", "#FACC15", 16));
            if (Build.VERSION.SDK_INT >= 21) mot.setElevation(dp(6));
            mot.setPadding(dp(13), dp(10), dp(13), dp(10));
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            mlp.setMargins(0, 0, 0, dp(9)); mot.setLayoutParams(mlp);
            TextView mHdr = new TextView(this);
            mHdr.setText("⚡ ANTI BSR 2.2 MAX-SECURITY WEBVIEW • MISSION 100K+ 🔥");
            mHdr.setTextColor(Color.parseColor("#FACC15")); mHdr.setTextSize(spf(10.8f)); mHdr.setTypeface(null, Typeface.BOLD);
            TextView mQuote = new TextView(this);
            mQuote.setText(MOTIVATIONS[quoteIdx % MOTIVATIONS.length]);
            mQuote.setTextColor(Color.WHITE); mQuote.setTextSize(spf(12.5f)); mQuote.setTypeface(null, Typeface.BOLD);
            mot.addView(mHdr); mot.addView(mQuote);
            mot.setOnClickListener(v -> { feedback(v); quoteIdx = (quoteIdx + 1) % MOTIVATIONS.length; mQuote.setText(MOTIVATIONS[quoteIdx]); });
            contentContainer.addView(mot);
        }

        if (!AppPaths.hasAllFilesAccess()) {
            LinearLayout permBox = new LinearLayout(this);
            permBox.setBackground(btn3DBox("#3B1623", "#240C15", "#F43F5E", 12));
            permBox.setPadding(dp(12), dp(9), dp(12), dp(9));
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            plp.setMargins(0, 0, 0, dp(9)); permBox.setLayoutParams(plp);
            TextView tv = new TextView(this);
            tv.setText("📂 তোমার ফোল্ডারে ব্যাকআপ ও hotpatch_22.js সেভ করতে ট্যাপ করে All Files Access দাও!");
            tv.setTextColor(Color.parseColor("#FDA4AF")); tv.setTextSize(11.5f); tv.setTypeface(null, Typeface.BOLD);
            permBox.addView(tv);
            permBox.setOnClickListener(v -> { feedback(v); requestAllFilesPermission(); });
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
        statsRow.addView(statCard(String.valueOf(profiles.length()), "Total", "#00E676"));
        statsRow.addView(statCard(String.valueOf(liveCnt), "X Live", "#10B981"));
        statsRow.addView(statCard(String.valueOf(deadCnt), "Dead", "#F43F5E"));
        statsRow.addView(statCard(String.valueOf(ckCnt), "Tokens", "#FACC15"));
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
        bBolt.setBackground(btn3DBox("#FACC15", "#CA8A04", null, 12));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(44), dp(42));
        blp.setMargins(dp(7), 0, 0, 0); bBolt.setLayoutParams(blp);
        bBolt.setOnClickListener(v -> { feedback(v); showQuickPowerMenu(); });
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
            pb.setBackground(act ? btn3DBox("#34FA92", "#00C853", null, 20) : btn3DBox(bgCardTop(), bgCard(), borderCard(), 20));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, dp(7), 0); pb.setLayoutParams(lp);
            pb.setOnClickListener(v -> { feedback(v); currentFolder = f; renderActiveTab(); });
            fStrip.addView(pb);
        }
        Button addF = new Button(this);
        addF.setText("+ Folder"); addF.setTextColor(Color.parseColor("#00E676")); addF.setTextSize(11.5f); addF.setAllCaps(false);
        addF.setMinHeight(0); addF.setMinimumHeight(0); addF.setPadding(dp(12), dp(7), dp(12), dp(7));
        addF.setBackground(btn3DBox(bgCardTop(), bgCard(), "#00E676", 20));
        addF.setOnClickListener(v -> { feedback(v); showAddFolderDialog(); });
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

        for (int i = 0; i < profiles.length(); i++) {
            final int idx = i;
            final JSONObject p = profiles.optJSONObject(i); if (p == null) continue;
            final String pid = p.optString("id");
            String f = p.optString("folder", "Twitter All Account");
            if (!"All Profiles".equals(currentFolder) && !currentFolder.equals(f)) continue;

            final String name = p.optString("name", "Profile " + (i + 1));
            final String u = p.optString("x_user", "");
            final String tag = p.optString("tag", "");
            final String px = p.optString("proxy", "");
            final String tok = p.optString("auth_token", ProfileStore.extractAuthTokenFromHeader(p.optString("cookies_header")));
            if (!searchQ.isEmpty() && !name.toLowerCase().contains(searchQ) && !u.toLowerCase().contains(searchQ) && !tag.toLowerCase().contains(searchQ)) continue;

            String st = p.optString("x_status", "NEW");
            String statusColor = "LIVE".equals(st) ? "#10B981" : ("SUSPENDED".equals(st) ? "#EF4444" : "#FACC15");
            boolean isSel = selectedIds.contains(pid);

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            String[] neonPalette = {"#00E676", "#FACC15", "#00E5FF", "#A855F7", "#EC4899", "#38BDF8"};
            card.setBackground(card3DBox(isSel ? "#FACC15" : neonPalette[i % neonPalette.length], 16));
            if (Build.VERSION.SDK_INT >= 21) card.setElevation(dp(4));
            card.setPadding(dp(11), dp(11), dp(10), dp(11));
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
                icon.setText(p.optBoolean("pinned", false) ? "📌" : "⚡");
                icon.setTextSize(19); icon.setGravity(Gravity.CENTER);
                icon.setBackground(btn3DBox("#123631", "#081C19", statusColor, 13));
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

            String stIcon = "LIVE".equals(st) ? "🟢 LIVE" : ("SUSPENDED".equals(st) ? "🔴 DEAD" : "🟡 " + st);
            TextView tvMeta = new TextView(this);
            tvMeta.setText(stIcon + " • 🌐 " + (px.isEmpty() ? "Direct" : px) + " • Isolated Vault");
            tvMeta.setTextColor(Color.parseColor(txtSub())); tvMeta.setTextSize(spf(10.8f)); tvMeta.setSingleLine(true);
            mid.addView(tvMeta);
            topRow.addView(mid);

            Button bPlay = new Button(this);
            bPlay.setText("▶"); bPlay.setTextColor(Color.BLACK); bPlay.setTextSize(14);
            bPlay.setMinHeight(0); bPlay.setMinimumHeight(0);
            bPlay.setBackground(btn3DBox("#34FA92", "#00C853", "#FACC15", 20));
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(dp(42), dp(42));
            plp.setMargins(dp(6), 0, dp(5), 0); bPlay.setLayoutParams(plp);
            bPlay.setOnClickListener(v -> { feedback(v); launchProfileWithBackupGuard(idx); });
            topRow.addView(bPlay);

            Button bMenu = new Button(this);
            bMenu.setText("⋮"); bMenu.setTextColor(Color.parseColor(txtPrimary())); bMenu.setTextSize(17);
            bMenu.setMinHeight(0); bMenu.setMinimumHeight(0);
            bMenu.setBackground(btn3DBox("#123631", "#081C19", borderCard(), 10));
            bMenu.setLayoutParams(new LinearLayout.LayoutParams(dp(34), dp(40)));
            bMenu.setOnClickListener(v -> { feedback(v); showProfileMenu(idx); });
            topRow.addView(bMenu);
            card.addView(topRow);

            LinearLayout chips = new LinearLayout(this);
            chips.setOrientation(LinearLayout.HORIZONTAL); chips.setPadding(0, dp(7), 0, 0);
            chips.addView(quickChip(u.isEmpty() ? "@No-User" : ("@" + u + " 📋"), u.isEmpty() ? txtSub() : "#38BDF8", v -> copyClip("Username", u)));
            chips.addView(quickChip(tok.isEmpty() ? "🔑 No Auth" : ("🔑 " + (tok.length() > 8 ? tok.substring(0, 8) + ".. 📋" : tok + " 📋")), tok.isEmpty() ? txtSub() : "#FACC15", v -> copyClip("auth_token", tok.isEmpty() ? "" : ("auth_token=" + tok + ";"))));
            chips.addView(quickChip("📋 Info & Vault", "#00E676", v -> showProfileVaultDialog(idx)));
            card.addView(chips);

            card.setOnLongClickListener(v -> { selectMode = true; selectedIds.add(pid); buildRootShell(); renderActiveTab(); return true; });
            host.addView(card);
        }
    }

    private TextView quickChip(String label, String txtColor, View.OnClickListener click) {
        TextView tv = new TextView(this);
        tv.setText(label); tv.setTextColor(Color.parseColor(txtColor)); tv.setTextSize(10.2f); tv.setTypeface(null, Typeface.BOLD); tv.setSingleLine(true);
        tv.setBackground(btn3DBox("#123631", "#091F1C", borderCard(), 8)); tv.setPadding(dp(8), dp(5), dp(8), dp(5));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, dp(6), 0); tv.setLayoutParams(lp);
        tv.setOnClickListener(v -> { feedback(v); click.onClick(v); });
        return tv;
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
            Intent in = new Intent(this, BrowserActivity.class);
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
        Button bAdd = miniBtn("+ Add Proxies", "#34FA92", "#00C853", v -> {
            final EditText et = new EditText(this); et.setHint("ip:port (1 per line)"); et.setMinLines(4);
            new AlertDialog.Builder(this).setTitle("Add Proxies").setView(et).setPositiveButton("Save", (d, w) -> {
                for (String line : et.getText().toString().split("\n")) { String s = line.trim(); if (!s.isEmpty()) proxies.put(s); }
                ProfileStore.saveProxies(this, proxies); renderActiveTab();
            }).setNegativeButton("Cancel", null).show();
        });
        bAdd.setTextColor(Color.BLACK);
        btns.addView(bAdd); btns.addView(miniBtn("📡 Check SIM IP Diff", "#0284C7", "#0369A1", v -> runIpDiffChecker("")));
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
        contentContainer.addView(actionCard("📂 Folder, Hot-Patch (hotpatch_22.js) & Downloads", AppPaths.getWorkspaceDir(this).getAbsolutePath(), v -> showPathsDialog()));
        contentContainer.addView(actionCard("🎨 UI, Sound, Vibration & Full Cookie Mode", "Haptic Vibrate, Click Sound, Motivation & Full Cookies toggle", v -> showUiCustomizerDialog()));
        contentContainer.addView(actionCard("🛡️ 1-Click Master Stealth (X-Safe / Full Masking)", "১ ক্লিকে হার্ডওয়্যার/Canvas/WebGL/WebRTC মাস্কিং অথবা X-Safe মোড ও AdBlock কন্ট্রোল করো", v -> showMasterStealthDialog()));
        contentContainer.addView(actionCard("📜 Unlimited Global Auto-Scripts (Card Manager)", "৫০/১০০/২০০+ কাস্টম স্ক্রিপ্ট কালারফুল কার্ড আকারে অ্যাড ও অন/অফ করো", v -> showGlobalScriptsManager()));
        contentContainer.addView(actionCard("🤖 Online AI Setup (Gemini / OpenAI / Groq)", "একবার API Key দিলে সব প্রোফাইলে Online AI চলবে", v -> showAiApiSettings()));
        contentContainer.addView(actionCard("⚡ Backup Guard (5-Limit) & Firebase Cloud", "৫ অ্যাকাউন্ট লিমিট ও Firebase Cloud DB", v -> showEngineSettings()));
        contentContainer.addView(actionCard("☁️ Firebase Cloud Sync", "Upload / Restore Profiles", v -> showFirebaseSyncDialog()));
        contentContainer.addView(actionCard("🗜️ Full ZIP Backup & Restore", "Manual ZIP Backup to your folder", v -> showZipBackupDialog()));
    }

    private void renderToolsTab() {
        contentContainer.addView(actionCard("📥 Bulk Import Cookies / Accounts", "100+ lines auth_token or user:pass:email:token", v -> showBulkCookieImportDialog()));
        contentContainer.addView(actionCard("🔖 Bookmarklet Vault (" + bookmarklets.length() + ")", "Includes your exact 🎬 X Video Card", v -> showBookmarkletsManager()));
        contentContainer.addView(actionCard("🔍 4-API X Live Checker", "Check LIVE vs SUSPENDED", v -> run4ApiXChecker(null)));
        contentContainer.addView(actionCard("📄 Export All to CSV (Google Sheets)", "Export credentials & auth_token=xxxx;", v -> exportCsvList(null)));
        contentContainer.addView(actionCard("🗑️ Trash Bin (" + trash.length() + ")", "Restore or Empty Trash", v -> showTrashDialog()));
        contentContainer.addView(actionCard("🩺 Auto Bug Solver (1-Tap Self-Heal)", "নষ্ট প্রোফাইল, ফাঁকা UA, ক্যাশ ও ব্যাটারি অপ্টিমাইজেশন ১ ক্লিকে ফিক্স করো", v -> runAutoBugSolver()));
        contentContainer.addView(actionCard("🔋 Background Power Mode (No Crash)", "ফোন যেন ব্যাকগ্রাউন্ডে অ্যাপ কিল না করে", v -> requestBatteryIgnore()));
    }

    private LinearLayout actionCard(String title, String sub, View.OnClickListener click) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL); c.setBackground(card3DBox(borderCard(), 16)); c.setPadding(dp(14), dp(13), dp(14), dp(13));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(9)); c.setLayoutParams(lp);
        TextView t1 = new TextView(this); t1.setText(title); t1.setTextColor(Color.parseColor(txtPrimary())); t1.setTextSize(spf(13.5f)); t1.setTypeface(null, Typeface.BOLD);
        TextView t2 = new TextView(this); t2.setText(sub); t2.setTextColor(Color.parseColor(txtSub())); t2.setTextSize(spf(11f));
        c.addView(t1); c.addView(t2); c.setOnClickListener(v -> { feedback(v); click.onClick(v); });
        return c;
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
            final String fmtTok = tok.isEmpty() ? "" : ("auth_token=" + tok + ";");

            lay.addView(copyRowView("👤 User", u.isEmpty() ? "(খালি)" : "@" + u, u));
            lay.addView(copyRowView("🔒 Pass", pw.isEmpty() ? "(খালি)" : pw, pw));
            lay.addView(copyRowView("📧 Mail", em.isEmpty() ? "(খালি)" : em, em));
            lay.addView(copyRowView("🎂 DOB", dob.isEmpty() ? "(খালি)" : dob, dob));
            lay.addView(copyRowView("🔑 Token", tok.isEmpty() ? "(খালি)" : fmtTok, fmtTok));

            LinearLayout br = new LinearLayout(this); br.setOrientation(LinearLayout.HORIZONTAL); br.setPadding(0, dp(6), 0, dp(6));
            br.addView(miniBtn("🔑 Token;", "#FACC15", "#CA8A04", v -> copyClip("auth_token", fmtTok)));
            br.addView(miniBtn("📋 Full", "#10B981", "#059669", v -> copyClip("Header", hdr)));
            br.addView(miniBtn("🍪 JSON", "#38BDF8", "#0284C7", v -> copyClip("JSON", jsn)));
            lay.addView(br);

            final EditText etCk = mkEdit("Cookies", fmtTok.isEmpty() ? hdr : fmtTok); etCk.setMinLines(4); lay.addView(etCk);
            sv.addView(lay);
            new AlertDialog.Builder(this).setTitle("📋 Vault: " + p.optString("name")).setView(sv).setPositiveButton("Save", (d, w) -> {
                try {
                    String val = etCk.getText().toString().trim();
                    if (val.startsWith("[")) p.put("cookies_json", val);
                    else if (!val.contains("=") && val.length() >= 28) { p.put("auth_token", val); p.put("cookies_header", "auth_token=" + val + ";"); }
                    else { p.put("cookies_header", val); String ex = ProfileStore.extractAuthTokenFromHeader(val); if (!ex.isEmpty()) p.put("auth_token", ex); }
                    profiles.put(idx, p); ProfileStore.saveProfiles(this, profiles); renderActiveTab();
                } catch (Exception ignored) {}
            }).setNegativeButton("Close", null).show();
        } catch (Exception ignored) {}
    }

    private LinearLayout copyRowView(final String label, String display, final String rawVal) {
        LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(8), dp(6), dp(6), dp(6)); row.setBackground(btn3DBox("#123631", "#091F1C", "#184E47", 9));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(5)); row.setLayoutParams(lp);
        TextView tv = new TextView(this); tv.setText(label + ": " + display); tv.setTextColor(Color.WHITE); tv.setTextSize(11.5f); tv.setSingleLine(true);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Button b = miniBtn("📋 Copy", "#34FA92", "#00C853", v -> copyClip(label, rawVal)); b.setTextColor(Color.BLACK);
        row.addView(tv); row.addView(b); return row;
    }

    private void showProfileMenu(final int idx) {
        final JSONObject p = profiles.optJSONObject(idx); if (p == null) return;
        String[] opts = {"▶ Launch Browser", "📋 Account & Cookie Vault", "🎭 Rotate Chrome UA", "🛠️ Edit Profile", "🎲 Offline AI Identity", "📌 Pin/Unpin", "🗑️ Trash"};
        new AlertDialog.Builder(this).setTitle(p.optString("name")).setItems(opts, (d, w) -> {
            if (w == 0) launchProfileWithBackupGuard(idx);
            else if (w == 1) showProfileVaultDialog(idx);
            else if (w == 2) {
                try { p.put("ua", ProfileStore.generateRandomChromeUA()); profiles.put(idx, p); ProfileStore.saveProfiles(this, profiles); renderActiveTab(); Toast.makeText(this, "Chrome UA Rotated ✅", Toast.LENGTH_SHORT).show(); } catch (Exception ignored) {}
            } else if (w == 3) showDeepProfileEditor(idx);
            else if (w == 4) {
                try {
                    JSONObject id = IdentityGenerator.generateOfflineIdentity();
                    p.put("x_user", id.optString("x_user")); p.put("x_pass", id.optString("x_pass")); p.put("dob", id.optString("dob"));
                    profiles.put(idx, p); ProfileStore.saveProfiles(this, profiles); renderActiveTab(); Toast.makeText(this, "Offline AI Saved ✅", Toast.LENGTH_SHORT).show();
                } catch (Exception ignored) {}
            } else if (w == 5) {
                try { p.put("pinned", !p.optBoolean("pinned", false)); profiles.put(idx, p); profiles = ProfileStore.organizeFolder(profiles, "All Profiles", "X-22-#"); ProfileStore.saveProfiles(this, profiles); renderActiveTab(); } catch (Exception ignored) {}
            } else if (w == 6) { trash.put(p); profiles.remove(idx); ProfileStore.saveTrash(this, trash); ProfileStore.saveProfiles(this, profiles); renderActiveTab(); }
        }).show();
    }

    private void showDeepProfileEditor(final int idx) {
        try {
            final JSONObject p = profiles.getJSONObject(idx);
            ScrollView sv = new ScrollView(this);
            LinearLayout lay = new LinearLayout(this); lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(16), dp(12), dp(16), dp(12));
            final EditText etN = mkEdit("Name", p.optString("name")), etF = mkEdit("Folder", p.optString("folder", "Twitter All Account")), etT = mkEdit("Tag", p.optString("tag"));
            final EditText etU = mkEdit("Username", p.optString("x_user")), etE = mkEdit("Email", p.optString("x_email")), etP = mkEdit("Pass", p.optString("x_pass")), etD = mkEdit("DOB", p.optString("dob"));
            final EditText etPx = mkEdit("Proxy", p.optString("proxy")), etUa = mkEdit("Chrome UA", p.optString("ua", ProfileStore.generateRandomChromeUA()));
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
        String[] actions = {"🌐 Assign Proxies", "🎲 Rotate Chrome UA", "🍪 Bulk Assign auth_token", "📁 Move Folder", "🔗 Bulk Start URL", "🔍 4-API Check", "📄 Export CSV", "🗑️ Move to Trash"};
        new AlertDialog.Builder(this).setTitle("⚡ Bulk Edit (" + selectedIds.size() + ")").setItems(actions, (d, w) -> {
            if (w == 0) {
                final EditText et = new EditText(this); et.setHint("1 proxy per line"); et.setMinLines(4);
                new AlertDialog.Builder(this).setTitle("Assign Proxies").setView(et).setPositiveButton("Apply", (d2, w2) -> {
                    String[] lines = et.getText().toString().trim().split("\n"); int k = 0;
                    for (int i = 0; i < profiles.length(); i++) { JSONObject o = profiles.optJSONObject(i); if (o != null && selectedIds.contains(o.optString("id"))) { try { o.put("proxy", lines.length > 0 ? lines[k++ % lines.length].trim() : ""); } catch (Exception ignored) {} } }
                    ProfileStore.saveProfiles(this, profiles); renderActiveTab();
                }).show();
            } else if (w == 1) {
                for (int i = 0; i < profiles.length(); i++) { JSONObject o = profiles.optJSONObject(i); if (o != null && selectedIds.contains(o.optString("id"))) { try { o.put("ua", ProfileStore.generateRandomChromeUA()); } catch (Exception ignored) {} } }
                ProfileStore.saveProfiles(this, profiles); renderActiveTab(); Toast.makeText(this, "Chrome UAs Rotated ✅", Toast.LENGTH_SHORT).show();
            } else if (w == 2) {
                final EditText et = new EditText(this); et.setHint("Paste auth_token (1 per line)"); et.setMinLines(4);
                new AlertDialog.Builder(this).setTitle("🍪 Bulk Cookies").setView(et).setPositiveButton("Apply", (d2, w2) -> {
                    String[] lines = et.getText().toString().trim().split("\n"); int k = 0;
                    for (int i = 0; i < profiles.length(); i++) { JSONObject o = profiles.optJSONObject(i); if (o != null && selectedIds.contains(o.optString("id")) && k < lines.length) { try { String t = lines[k++].trim().replace("auth_token=", "").replace(";", ""); o.put("auth_token", t); o.put("cookies_header", "auth_token=" + t + ";"); } catch (Exception ignored) {} } }
                    ProfileStore.saveProfiles(this, profiles); renderActiveTab(); Toast.makeText(this, "Bulk Tokens Saved ✅", Toast.LENGTH_SHORT).show();
                }).show();
            } else if (w == 3 || w == 4) {
                final EditText et = mkEdit(w == 3 ? "Folder" : "https://x.com", "");
                new AlertDialog.Builder(this).setTitle(actions[w]).setView(et).setPositiveButton("Apply", (d2, w2) -> {
                    String val = et.getText().toString().trim(), key = w == 3 ? "folder" : "start_url";
                    for (int i = 0; i < profiles.length(); i++) { JSONObject o = profiles.optJSONObject(i); if (o != null && selectedIds.contains(o.optString("id"))) { try { o.put(key, val); } catch (Exception ignored) {} } }
                    if (w == 3 && !val.isEmpty() && !folders.contains(val)) { folders.add(val); saveFolders(); }
                    ProfileStore.saveProfiles(this, profiles); renderActiveTab();
                }).show();
            } else if (w == 5) run4ApiXChecker(new HashSet<>(selectedIds));
            else if (w == 6) {
                List<JSONObject> picked = new ArrayList<>();
                for (int i = 0; i < profiles.length(); i++) { JSONObject o = profiles.optJSONObject(i); if (o != null && selectedIds.contains(o.optString("id"))) picked.add(o); }
                exportCsvList(picked);
            } else if (w == 7) {
                JSONArray keep = new JSONArray();
                for (int i = 0; i < profiles.length(); i++) { JSONObject o = profiles.optJSONObject(i); if (o != null && selectedIds.contains(o.optString("id"))) trash.put(o); else if (o != null) keep.put(o); }
                profiles = keep; selectedIds.clear(); ProfileStore.saveProfiles(this, profiles); ProfileStore.saveTrash(this, trash); renderActiveTab();
            }
        }).show();
    }

    private void showUiCustomizerDialog() {
        LinearLayout lay = new LinearLayout(this); lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(16), dp(12), dp(16), dp(12));
        final Spinner spTh = new Spinner(this);
        spTh.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, new String[]{"Emerald Gold Turbo", "OLED Pitch Black", "Midnight Blue", "Clean Light"}));
        spTh.setSelection(themeIdx);
        final CheckBox cbSnd = new CheckBox(this); cbSnd.setText("🔊 Button Click Sound"); cbSnd.setChecked(sp.getBoolean("ui_sound", true));
        final CheckBox cbVib = new CheckBox(this); cbVib.setText("📳 Haptic Vibration"); cbVib.setChecked(sp.getBoolean("ui_vibrate", true));
        final CheckBox cbMot = new CheckBox(this); cbMot.setText("🔥 Power Motivation Panel"); cbMot.setChecked(sp.getBoolean("show_motivation", true));
        final CheckBox cbFullCk = new CheckBox(this); cbFullCk.setText("🍪 Full Cookies Mode (OFF = auth_token=xxxx;)"); cbFullCk.setChecked(sp.getBoolean("full_cookies_mode", false));
        lay.addView(spTh); lay.addView(cbSnd); lay.addView(cbVib); lay.addView(cbMot); lay.addView(cbFullCk);
        new AlertDialog.Builder(this).setTitle("🎨 UI & Cookie Mode Studio").setView(lay).setPositiveButton("Apply", (d, w) -> {
            themeIdx = spTh.getSelectedItemPosition();
            sp.edit().putInt("ui_theme", themeIdx).putBoolean("ui_sound", cbSnd.isChecked()).putBoolean("ui_vibrate", cbVib.isChecked())
                .putBoolean("show_motivation", cbMot.isChecked()).putBoolean("full_cookies_mode", cbFullCk.isChecked()).apply();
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
        final EditText etN = mkEdit("Name", cur != null ? cur.optString("name") : ""), etC = mkEdit("JS Code...", cur != null ? cur.optString("code") : "");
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
                    o.put("id", "P22_" + System.currentTimeMillis() + "_" + ser + "_" + r.nextInt(99999)); o.put("serial", ser); o.put("name", "X-22-#" + ser);
                    o.put("folder", "Twitter All Account"); o.put("ua", ProfileStore.generateRandomChromeUA()); o.put("start_url", "https://x.com"); o.put("dock_on", true); o.put("x_status", "NEW");
                    if (s.contains(":")) { String[] p = s.split(":"); o.put("x_user", p[0]); if (p.length > 1) o.put("x_pass", p[1]); if (p.length > 2) o.put("x_email", p[2]); if (p.length > 3) { o.put("auth_token", p[3]); o.put("cookies_header", "auth_token=" + p[3] + ";"); } }
                    else if (s.contains("auth_token=")) { o.put("cookies_header", s); o.put("auth_token", ProfileStore.extractAuthTokenFromHeader(s)); }
                    else { String t = s.replace(";", ""); o.put("auth_token", t); o.put("cookies_header", "auth_token=" + t + ";"); }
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
            else { profiles = ProfileStore.organizeFolder(profiles, currentFolder, "X-22-#"); ProfileStore.saveProfiles(this, profiles); renderActiveTab(); }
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
                o.put("id", "P22_" + System.currentTimeMillis() + "_" + ser + "_" + r.nextInt(99999)); o.put("serial", ser);
                o.put("name", (folder.toLowerCase().contains("face") ? "FB-" : "X-22-#") + ser); o.put("folder", folder);
                o.put("ua", ProfileStore.generateRandomChromeUA());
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
        ScrollView sv = new ScrollView(this);
        LinearLayout lay = new LinearLayout(this); lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(16), dp(12), dp(16), dp(12));
        final EditText etLim = mkEdit("Backup Guard Limit (5)", String.valueOf(sp.getInt("backup_guard_limit", 5))); etLim.setInputType(InputType.TYPE_CLASS_NUMBER);
        final EditText etScr = mkEdit("Global Auto-Inject JS Script (All Profiles)", sp.getString("global_auto_script", "")); etScr.setMinLines(3);
        final EditText etFb = mkEdit("Firebase URL", sp.getString("fb_url", "")), etSec = mkEdit("Firebase Secret", sp.getString("fb_secret", ""));
        lay.addView(etLim); lay.addView(etScr); lay.addView(etFb); lay.addView(etSec); sv.addView(lay);
        new AlertDialog.Builder(this).setTitle("⚡ Global Script & Cloud").setView(sv).setPositiveButton("Save", (d, w) -> {
            int lim = 5; try { lim = Math.max(1, Math.min(50, Integer.parseInt(etLim.getText().toString().trim()))); } catch (Exception ignored) {}
            sp.edit().putInt("backup_guard_limit", lim).putString("global_auto_script", etScr.getText().toString().trim())
                .putString("fb_url", etFb.getText().toString().trim()).putString("fb_secret", etSec.getText().toString().trim()).apply();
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

    private void showMasterStealthDialog() {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Color.parseColor("#051412"));
        LinearLayout lay = new LinearLayout(this); lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(14), dp(12), dp(14), dp(12));

        final CheckBox cbMask = new CheckBox(this);
        cbMask.setText("🎭 Full Hardware/Canvas/WebGL Masking\n(OFF = X-Safe Real 0-Masking Recommended for Arkose)");
        cbMask.setTextColor(Color.WHITE); cbMask.setChecked(sp.getBoolean("stealth_full_mask", false));

        final CheckBox cbWrtc = new CheckBox(this);
        cbWrtc.setText("🛡️ Block WebRTC IP Leak (Recommended)");
        cbWrtc.setTextColor(Color.WHITE); cbWrtc.setChecked(sp.getBoolean("stealth_webrtc_off", true));

        final CheckBox cbAd = new CheckBox(this);
        cbAd.setText("🚫 Built-in AdBlocker (OFF by default for X safety)");
        cbAd.setTextColor(Color.WHITE); cbAd.setChecked(sp.getBoolean("global_adblock", false));

        final CheckBox cbDk = new CheckBox(this);
        cbDk.setText("🌙 Force Dark Mode on Websites");
        cbDk.setTextColor(Color.WHITE); cbDk.setChecked(sp.getBoolean("global_force_dark", false));

        lay.addView(cbMask); lay.addView(cbWrtc); lay.addView(cbAd); lay.addView(cbDk); sv.addView(lay);
        new AlertDialog.Builder(this).setTitle("🛡️ 1-Click Master Stealth (All Profiles)").setView(sv)
            .setPositiveButton("Apply to ALL", (d, w) -> {
                sp.edit().putBoolean("stealth_full_mask", cbMask.isChecked())
                    .putBoolean("stealth_webrtc_off", cbWrtc.isChecked())
                    .putBoolean("global_adblock", cbAd.isChecked())
                    .putBoolean("global_force_dark", cbDk.isChecked()).apply();
                Toast.makeText(this, "Master Stealth Updated for ALL Profiles ✅", Toast.LENGTH_LONG).show();
            }).setNegativeButton("Cancel", null).show();
    }

    private void showGlobalScriptsManager() {
        final JSONArray scripts = ProfileStore.loadGlobalScripts(this);
        ScrollView sv = new ScrollView(this); sv.setBackgroundColor(Color.parseColor("#051412"));
        LinearLayout lay = new LinearLayout(this); lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(12), dp(12), dp(12), dp(12));
        final AlertDialog dlg = new AlertDialog.Builder(this).setView(sv).create();

        Button bAdd = new Button(this);
        bAdd.setText("➕ ADD NEW GLOBAL SCRIPT (" + scripts.length() + " Saved)");
        bAdd.setTextColor(Color.BLACK); bAdd.setTextSize(12.5f); bAdd.setTypeface(null, Typeface.BOLD);
        bAdd.setBackground(btn3DBox("#34FA92", "#00C853", "#FACC15", 12));
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(44));
        alp.setMargins(0, 0, 0, dp(10)); bAdd.setLayoutParams(alp);
        bAdd.setOnClickListener(v -> { dlg.dismiss(); editGlobalScriptCard(-1); });
        lay.addView(bAdd);

        String[][] colors = { {"#0EA5E9","#0369A1"}, {"#8B5CF6","#5B21B6"}, {"#10B981","#047857"}, {"#F59E0B","#B45309"}, {"#EC4899","#9D174D"} };
        for (int i = 0; i < scripts.length(); i++) {
            final int si = i; JSONObject s = scripts.optJSONObject(i); if (s == null) continue;
            boolean on = s.optBoolean("enabled", true);
            String[] col = on ? colors[i % colors.length] : new String[]{"#334155","#1E293B"};
            LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.HORIZONTAL); card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackground(btn3DBox(col[0], col[1], "#44FFFFFF", 13)); card.setPadding(dp(10), dp(10), dp(8), dp(10));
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
            card.addView(tv); card.addView(bTog); lay.addView(card);
        }
        lay.addView(miniBtn("✕ Close", "#E11D48", "#9F1239", v -> dlg.dismiss()));
        sv.addView(lay); dlg.show();
    }

    private void editGlobalScriptCard(final int idx) {
        final JSONArray scripts = ProfileStore.loadGlobalScripts(this);
        JSONObject cur = idx >= 0 ? scripts.optJSONObject(idx) : null;
        ScrollView sv = new ScrollView(this);
        LinearLayout lay = new LinearLayout(this); lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(14), dp(12), dp(14), dp(12));
        final EditText etN = mkEdit("Script Name", cur != null ? cur.optString("name") : "");
        final EditText etC = mkEdit("Paste JS Code...", cur != null ? cur.optString("code") : ""); etC.setMinLines(5);
        lay.addView(etN); lay.addView(etC); sv.addView(lay);
        AlertDialog.Builder b = new AlertDialog.Builder(this).setTitle(idx >= 0 ? "✏️ Edit Script" : "➕ New Script").setView(sv)
            .setPositiveButton("Save", (d, w) -> {
                try {
                    JSONObject o = new JSONObject().put("name", etN.getText().toString().trim()).put("code", etC.getText().toString().trim()).put("enabled", true);
                    if (idx >= 0) scripts.put(idx, o); else scripts.put(o);
                    ProfileStore.saveGlobalScripts(this, scripts); showGlobalScriptsManager();
                } catch (Exception ignored) {}
            }).setNegativeButton("Cancel", null);
        if (idx >= 0) b.setNeutralButton("🗑️ Delete", (d, w) -> { scripts.remove(idx); ProfileStore.saveGlobalScripts(this, scripts); showGlobalScriptsManager(); });
        b.show();
    }

    private void showAiApiSettings() {
        ScrollView sv = new ScrollView(this); sv.setBackgroundColor(Color.parseColor("#051412"));
        LinearLayout lay = new LinearLayout(this); lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(14), dp(12), dp(14), dp(12));
        final Spinner spProv = new Spinner(this);
        final String[] provs = {"gemini", "openai", "groq", "custom"};
        spProv.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, new String[]{"✨ Google Gemini API", "🤖 OpenAI API", "⚡ Groq Fast API", "🌐 Custom OpenAI URL"}));
        String curP = sp.getString("ai_provider", "gemini");
        for (int i = 0; i < provs.length; i++) if (provs[i].equals(curP)) spProv.setSelection(i);
        final EditText etKey = mkEdit("API Key (All Profiles)", sp.getString("ai_key", ""));
        final EditText etMod = mkEdit("Model (e.g. gemini-2.0-flash)", sp.getString("ai_model", "gemini-2.0-flash"));
        final EditText etUrl = mkEdit("Custom Endpoint URL", sp.getString("ai_url", ""));
        etKey.setTextColor(Color.WHITE); etMod.setTextColor(Color.WHITE); etUrl.setTextColor(Color.WHITE);
        etKey.setHintTextColor(Color.parseColor("#94A3B8")); etMod.setHintTextColor(Color.parseColor("#94A3B8")); etUrl.setHintTextColor(Color.parseColor("#94A3B8"));
        lay.addView(spProv); lay.addView(etKey); lay.addView(etMod); lay.addView(etUrl); sv.addView(lay);
        new AlertDialog.Builder(this).setTitle("🤖 Online AI Setup (All Profiles)").setView(sv)
            .setPositiveButton("Save", (d, w) -> {
                sp.edit().putString("ai_provider", provs[spProv.getSelectedItemPosition()])
                    .putString("ai_key", etKey.getText().toString().trim())
                    .putString("ai_model", etMod.getText().toString().trim())
                    .putString("ai_url", etUrl.getText().toString().trim()).apply();
                Toast.makeText(this, "Online AI Saved ✅", Toast.LENGTH_LONG).show();
            }).setNegativeButton("Cancel", null).show();
    }

    private void runAutoBugSolver() {
        int fixed = 0;
        for (int i = 0; i < profiles.length(); i++) {
            try {
                JSONObject o = profiles.getJSONObject(i);
                if (o.optString("id").isEmpty()) { o.put("id", "P22_FIX_" + System.currentTimeMillis() + "_" + i); fixed++; }
                if (o.optString("ua").isEmpty() || o.optString("ua").contains("; wv)")) { o.put("ua", ProfileStore.generateRandomChromeUA()); fixed++; }
                profiles.put(i, o);
            } catch (Exception ignored) {}
        }
        ProfileStore.saveProfiles(this, profiles);
        AppPaths.getHotPatchFile(this);
        renderActiveTab();
        Toast.makeText(this, "🩺 Auto Bug Solver সম্পন্ন ✅ (Fixed: " + fixed + ")", Toast.LENGTH_LONG).show();
        requestBatteryIgnore();
    }

}
BK22_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR22_MAINACTIVITY_JAVA

mkdir -p "$ROOT/app/src/main/java/com/rafi/antibsr22"
cat << 'BK22_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR22_PROFILESTORE_JAVA' > "$ROOT/app/src/main/java/com/rafi/antibsr22/ProfileStore.java"
package com.rafi.antibsr22;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.TimeZone;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class ProfileStore {

    public static final String BUILTIN_X_VIDEO_CARD_JS = "(()=>{if(window._x2)return _x2.style.display='';let R=/card:\\/\\/\\d{15,22}/,D=document,q=s=>D.querySelector(s),ls=localStorage,v=[];try{v=JSON.parse(ls._xv2||'[]')}catch(e){}let c=v[0]||'',a=0,pn=0,lg=[],dr=0,mv=0,ox,oy,st=(m,e)=>{_s2.textContent=m;_s2.style.color=e?'#f55':'#0f8';lg.unshift(m)},add=u=>{if(R.test(u)){c=u;v=[...new Set([u,...v])].slice(0,8);ls._xv2=JSON.stringify(v);_i2.value=u;_v2.innerHTML=v.map(x=>'<option>'+x+'</option>').join('');st('OK:'+u)}},fb=()=>{let f='';D.querySelectorAll('article,div').forEach(e=>{if(!f)for(let k in e)if(k[2]=='r')try{let m=JSON.stringify(e[k]).match(R);if(m)f=m[0]}catch(x){}});return f||(D.body.innerHTML.match(R)||[])[0]||''},oJ=JSON.stringify;JSON.stringify=function(x){if(a&&c&&x?.variables&&'tweet_text'in x.variables){x.variables.card_uri=c;a=0;st('HOOK:'+c)}return oJ.apply(this,arguments)};let oF=fetch;fetch=function(u,o){return oF.call(this,u,o).then(r=>{r.clone().text().then(t=>{let m=t.match(R);if(m)add(m[0]);if(t.includes('create_tweet')){let ok=t.includes('\"card\":');st(ok?'SUCCESS!':'No Preview',!ok);if(ok&&pn){pn=0;setTimeout(()=>{q('[data-testid=caret]')?.click();setTimeout(()=>[...D.querySelectorAll('[role=menuitem]')].find(e=>/Pin/i.test(e.textContent))?.click(),400)},1400)}}}).catch(()=>{});return r})};D.body.insertAdjacentHTML('beforeend','<div id=_x2 style=\"position:fixed;top:50px;left:8px;z-index:999999;touch-action:none\"><style>#_x2 *{box-sizing:border-box;font:12px sans-serif}#_p2{width:182px;background:#0d1117;color:#fff;border:1px solid #30363d;padding:6px;border-radius:9px;margin-top:4px}#_p2 input,#_p2 textarea,#_p2 select{width:100%;background:#161b22;color:#fff;border:1px solid #333;border-radius:4px;padding:4px;margin-top:3px}#_p2 textarea{height:42px;resize:none}#_p2 button{border:0;border-radius:4px;color:#fff;padding:4px;font-weight:700}.t2{padding:5px 9px;border-radius:14px;font-weight:700}.f2{display:flex;gap:3px}</style><b id=_h2 class=t2 style=\"background:linear-gradient(135deg,#a855f7,#00e676);color:#fff\">🎬XCard</b> <b id=_c2 class=t2 style=\"background:#222;color:#f55\">✕</b><div id=_p2><div class=f2><button id=_r2 style=\"flex:1;background:#1f6feb\">↻Reload</button><button id=_g2 style=\"background:#333\">?</button><button id=_xr2 style=\"background:#333;color:#1d9bf0\">XRay</button><button id=_l2b style=\"background:#333;color:#f2cc60\">Log</button></div><div id=_d2 style=\"display:none;font-size:11px;color:#ccc;margin-top:3px\">1.Link দিয়ে Get/XRay দিন<br>2.AUTO POST চাপুন</div><div class=f2 style=\"margin-top:3px\"><input id=_u2 placeholder=\"Ads Link\" style=\"margin:0\"><button id=_f2 style=\"background:#238636\">Get</button></div><select id=_v2></select><input id=_i2 value=\"'+c+'\" placeholder=\"card://\" style=\"color:#0f8\"><textarea id=_t2 maxlength=180 placeholder=\"Caption\"></textarea><div style=\"display:flex;justify-content:space-between;align-items:center;margin:3px 0;color:#888\"><span id=_n2>0/180</span><label><input type=checkbox id=_k2 style=\"width:auto;margin:0\">Pin</label></div><button id=_o2 style=\"width:100%;background:#00ba7c\">AUTO POST</button><div id=_s2 style=\"color:#f2cc60;word-break:break-all;margin-top:3px\"></div></div></div>');_v2.innerHTML=v.length?v.map(x=>'<option>'+x).join(''):'<option>Vault(0)';_h2.onpointerdown=e=>{dr=1;mv=0;ox=e.clientX-_x2.offsetLeft;oy=e.clientY-_x2.offsetTop};D.onpointermove=e=>{if(dr){mv=1;_x2.style.left=Math.min(innerWidth-70,Math.max(4,e.clientX-ox))+'px';_x2.style.top=Math.min(innerHeight-40,Math.max(4,e.clientY-oy))+'px'}};D.onpointerup=()=>dr=0;_h2.onclick=()=>{if(!mv)_p2.style.display=_p2.style.display=='none'?'':'none'};_c2.onclick=()=>_x2.style.display='none';_r2.onclick=()=>location.reload();_g2.onclick=()=>_d2.style.display=_d2.style.display=='none'?'':'none';_v2.onchange=e=>{if(e.target.value[0]=='c')c=_i2.value=e.target.value};_i2.oninput=e=>c=e.target.value.trim();_t2.oninput=e=>_n2.textContent=e.target.value.length+'/180';_xr2.onclick=()=>{let m=fb();m?(add(m),st('XRay:'+m)):st('0 cards',1)};_l2b.onclick=()=>{navigator.clipboard?.writeText('V2:\\n'+lg.join('\\n'));st('Copied!')};_f2.onclick=async()=>{let u=_u2.value.trim()||location.href,m=u.match(R);if(m)return add(m[0]);let id=(u.match(/status\\/(\\d{15,22})/)||[])[1];if(!id)return st('Bad Link',1);st('API...');try{let r=await oF('https://cdn.syndication.twimg.com/tweet-result?id='+id+'&lang=en'),cm=(await r.text()).match(R);if(cm)return add(cm[0])}catch(e){}st('Open link & XRay',1)};_o2.onclick=()=>{let t=_t2.value;if(!R.test(c))return st('No card://',1);a=1;pn=_k2.checked?1:0;_p2.style.display='none';if(t.length>0&&t.length<178)t+='\\u200B\\u200C';let n=0,iv=setInterval(()=>{let x=q('[data-testid=\"tweetTextarea_0\"],[role=textbox]');if(x){clearInterval(iv);x.focus();if(t)D.execCommand('insertText',false,t);setTimeout(()=>q('[data-testid*=\"tweetButton\"]')?.click(),450)}else{if(n==0||n==5)q('[data-testid*=Tweet_Button],a[href=\"/compose/post\"]')?.click();if(++n>12)clearInterval(iv)}},250)};let dm=fb();if(dm&&!c)add(dm)})();";

    // Real Updated 2025-2026 Chrome Android User-Agents (Zero "; wv)" WebView tag!)
    private static final String[] CHROME_VERS = {
        "131.0.6778.200", "132.0.6834.163", "133.0.6943.137", "134.0.6998.135", "135.0.7049.111"
    };
    private static final String[] AND_VERS = {"12", "13", "14", "15"};

    public static File getInternalRoot(Context ctx) {
        File dir = new File(ctx.getFilesDir(), "antibsr_v22_secure_db");
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    public static String bdTime() {
        SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a, dd MMM", Locale.US);
        sdf.setTimeZone(TimeZone.getTimeZone("Asia/Dhaka"));
        return sdf.format(new Date());
    }

    public static String bdTimeShort() {
        SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a", Locale.US);
        sdf.setTimeZone(TimeZone.getTimeZone("Asia/Dhaka"));
        return sdf.format(new Date());
    }

    // Strips "; wv)" from real system WebView UA so X sees a genuine Chrome Mobile browser!
    public static String generateCleanChromeUA(String defaultWebViewUa) {
        if (defaultWebViewUa != null && defaultWebViewUa.contains("Chrome/")) {
            return defaultWebViewUa.replace("; wv)", ")").replace("Version/4.0 ", "");
        }
        String realAnd = Build.VERSION.RELEASE != null ? Build.VERSION.RELEASE : "14";
        return "Mozilla/5.0 (Linux; Android " + realAnd + "; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.6998.135 Mobile Safari/537.36";
    }

    public static String generateRandomChromeUA() {
        Random r = new Random();
        String a = AND_VERS[r.nextInt(AND_VERS.length)];
        String cv = CHROME_VERS[r.nextInt(CHROME_VERS.length)];
        return "Mozilla/5.0 (Linux; Android " + a + "; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/" + cv + " Mobile Safari/537.36";
    }

    public static void logBug(Context ctx, String tag, String msg) {
        try {
            File f = AppPaths.getBugReportFile(ctx);
            FileOutputStream fos = new FileOutputStream(f, true);
            fos.write(("[" + bdTime() + "] [" + tag + "] " + msg + "\n").getBytes("UTF-8"));
            fos.close();
        } catch (Exception ignored) {}
    }

    public static JSONArray loadArray(File f) {
        try {
            if (!f.exists()) return new JSONArray();
            BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
            StringBuilder sb = new StringBuilder(); String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();
            return new JSONArray(sb.toString());
        } catch (Exception e) { return new JSONArray(); }
    }

    public static void saveArray(File f, JSONArray arr) {
        try {
            FileOutputStream fos = new FileOutputStream(f);
            fos.write(arr.toString(2).getBytes("UTF-8"));
            fos.close();
        } catch (Exception ignored) {}
    }

    public static JSONArray loadProfiles(Context ctx) { return loadArray(new File(getInternalRoot(ctx), "profiles.json")); }
    public static void saveProfiles(Context ctx, JSONArray arr) { saveArray(new File(getInternalRoot(ctx), "profiles.json"), arr); }
    public static JSONArray loadProxies(Context ctx) { return loadArray(new File(getInternalRoot(ctx), "proxies.json")); }
    public static void saveProxies(Context ctx, JSONArray arr) { saveArray(new File(getInternalRoot(ctx), "proxies.json"), arr); }
    public static JSONArray loadGlobalScripts(Context ctx) { return loadArray(new File(getInternalRoot(ctx), "global_scripts.json")); }
    public static void saveGlobalScripts(Context ctx, JSONArray arr) { saveArray(new File(getInternalRoot(ctx), "global_scripts.json"), arr); }
    public static JSONArray loadTrash(Context ctx) { return loadArray(new File(getInternalRoot(ctx), "trash.json")); }
    public static void saveTrash(Context ctx, JSONArray arr) { saveArray(new File(getInternalRoot(ctx), "trash.json"), arr); }

    public static JSONArray loadBookmarks(Context ctx) {
        File f = new File(getInternalRoot(ctx), "bookmarks.json");
        JSONArray arr = loadArray(f);
        if (arr.length() == 0) {
            try {
                arr.put(new JSONObject().put("title", "📢 X Ads Manager").put("url", "https://ads.x.com/"));
                arr.put(new JSONObject().put("title", "𝕏 Home").put("url", "https://x.com/home"));
                arr.put(new JSONObject().put("title", "✍️ Compose").put("url", "https://x.com/compose/post"));
                arr.put(new JSONObject().put("title", "🛡️ BrowserScan").put("url", "https://www.browserscan.net/"));
                arr.put(new JSONObject().put("title", "🔍 Pixelscan").put("url", "https://pixelscan.net/"));
                saveArray(f, arr);
            } catch (Exception ignored) {}
        }
        return arr;
    }
    public static void saveBookmarks(Context ctx, JSONArray arr) { saveArray(new File(getInternalRoot(ctx), "bookmarks.json"), arr); }

    public static JSONArray loadHistory(Context ctx) { return loadArray(new File(getInternalRoot(ctx), "history.json")); }
    public static void addHistory(Context ctx, String title, String url) {
        if (url == null || !url.startsWith("http")) return;
        try {
            JSONArray arr = loadHistory(ctx);
            JSONArray next = new JSONArray();
            next.put(new JSONObject().put("title", title == null || title.isEmpty() ? url : title).put("url", url).put("time", bdTimeShort()));
            for (int i = 0; i < Math.min(arr.length(), 49); i++) next.put(arr.get(i));
            saveArray(new File(getInternalRoot(ctx), "history.json"), next);
        } catch (Exception ignored) {}
    }

    public static JSONArray loadBookmarklets(Context ctx) {
        File f = new File(getInternalRoot(ctx), "bookmarklets.json");
        JSONArray arr = loadArray(f);
        if (arr.length() == 0) {
            try {
                arr.put(new JSONObject().put("name", "🎬 X Video Card (Default)").put("code", BUILTIN_X_VIDEO_CARD_JS));
                arr.put(new JSONObject().put("name", "Scroll Bottom Fast").put("code", "window.scrollTo(0,document.body.scrollHeight);"));
                saveArray(f, arr);
            } catch (Exception ignored) {}
        }
        return arr;
    }
    public static void saveBookmarklets(Context ctx, JSONArray arr) { saveArray(new File(getInternalRoot(ctx), "bookmarklets.json"), arr); }

    public static void updateProfileFields(Context ctx, String id, JSONObject updates) {
        if (id == null || id.isEmpty() || updates == null) return;
        try {
            JSONArray arr = loadProfiles(ctx);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                if (id.equals(o.optString("id"))) {
                    java.util.Iterator<String> it = updates.keys();
                    while (it.hasNext()) { String k = it.next(); o.put(k, updates.get(k)); }
                    arr.put(i, o); saveProfiles(ctx, arr); return;
                }
            }
        } catch (Exception ignored) {}
    }

    public static void updateProfileById(Context ctx, String id, String key, String val, String status) {
        try {
            JSONObject u = new JSONObject().put(key, val);
            if (status != null) u.put("x_status", status);
            updateProfileFields(ctx, id, u);
        } catch (Exception ignored) {}
    }

    public static String extractAuthTokenFromHeader(String hdr) {
        if (hdr == null) return "";
        for (String p : hdr.split(";")) {
            String t = p.trim();
            if (t.startsWith("auth_token=")) return t.substring(11).trim();
        }
        return "";
    }

    public static void recordProfileExit(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences("ABSR_V22", Context.MODE_PRIVATE);
        sp.edit().putInt("unsynced_exits", sp.getInt("unsynced_exits", 0) + 1).apply();
    }
    public static int getUnsyncedExits(Context ctx) { return ctx.getSharedPreferences("ABSR_V22", Context.MODE_PRIVATE).getInt("unsynced_exits", 0); }
    public static int getBackupGuardLimit(Context ctx) { return ctx.getSharedPreferences("ABSR_V22", Context.MODE_PRIVATE).getInt("backup_guard_limit", 5); }
    public static void resetUnsyncedExits(Context ctx) { ctx.getSharedPreferences("ABSR_V22", Context.MODE_PRIVATE).edit().putInt("unsynced_exits", 0).apply(); }

    public static int getNextSerial(JSONArray profiles, JSONArray trash, String folder) {
        int max = 0;
        for (int i = 0; i < profiles.length(); i++) {
            JSONObject o = profiles.optJSONObject(i);
            if (o != null && folder.equals(o.optString("folder", "Twitter All Account"))) max = Math.max(max, o.optInt("serial", 0));
        }
        for (int i = 0; i < trash.length(); i++) {
            JSONObject o = trash.optJSONObject(i);
            if (o != null && folder.equals(o.optString("folder", "Twitter All Account"))) max = Math.max(max, o.optInt("serial", 0));
        }
        return max + 1;
    }

    public static JSONArray organizeFolder(JSONArray profiles, String folder, String prefix) {
        List<JSONObject> inF = new ArrayList<>(), outF = new ArrayList<>();
        for (int i = 0; i < profiles.length(); i++) {
            JSONObject o = profiles.optJSONObject(i);
            if (o == null) continue;
            if ("All Profiles".equals(folder) || folder.equals(o.optString("folder", "Twitter All Account"))) inF.add(o);
            else outF.add(o);
        }
        Collections.sort(inF, new Comparator<JSONObject>() {
            @Override public int compare(JSONObject a, JSONObject b) {
                boolean pa = a.optBoolean("pinned", false), pb = b.optBoolean("pinned", false);
                if (pa != pb) return pa ? -1 : 1;
                return Integer.compare(a.optInt("serial", 99999), b.optInt("serial", 99999));
            }
        });
        for (int i = 0; i < inF.size(); i++) {
            try { inF.get(i).put("serial", i + 1); if (!"All Profiles".equals(folder)) inF.get(i).put("name", prefix + (i + 1)); } catch (Exception ignored) {}
        }
        JSONArray res = new JSONArray();
        for (JSONObject o : inF) res.put(o);
        for (JSONObject o : outF) res.put(o);
        return res;
    }

    public static File exportProfilesCsv(Context ctx, List<JSONObject> list) throws Exception {
        File out = new File(AppPaths.getBackupDir(ctx), "AntiBSR_22_Sheets_" + System.currentTimeMillis() + ".csv");
        StringBuilder sb = new StringBuilder("Name,Folder,Tag,Status,Username,Password,Email,DOB,AuthToken,Proxy,CookiesHeader,Notes\n");
        for (JSONObject o : list) {
            String tok = o.optString("auth_token", extractAuthTokenFromHeader(o.optString("cookies_header")));
            sb.append(csvEsc(o.optString("name"))).append(",").append(csvEsc(o.optString("folder"))).append(",")
              .append(csvEsc(o.optString("tag"))).append(",").append(csvEsc(o.optString("x_status"))).append(",")
              .append(csvEsc(o.optString("x_user"))).append(",").append(csvEsc(o.optString("x_pass"))).append(",")
              .append(csvEsc(o.optString("x_email"))).append(",").append(csvEsc(o.optString("dob"))).append(",")
              .append(csvEsc(tok.isEmpty() ? "" : ("auth_token=" + tok + ";"))).append(",")
              .append(csvEsc(o.optString("proxy"))).append(",")
              .append(csvEsc(o.optString("cookies_header"))).append(",").append(csvEsc(o.optString("note"))).append("\n");
        }
        FileOutputStream fos = new FileOutputStream(out); fos.write(sb.toString().getBytes("UTF-8")); fos.close();
        return out;
    }

    private static String csvEsc(String s) { return s == null ? "\"\"" : "\"" + s.replace("\"", "\"\"").replace("\n", " ") + "\""; }

    public static String syncToFirebase(Context ctx, boolean upload) throws Exception {
        SharedPreferences sp = ctx.getSharedPreferences("ABSR_V22", Context.MODE_PRIVATE);
        String dbUrl = sp.getString("fb_url", "").trim();
        String secret = sp.getString("fb_secret", "").trim();
        String user = sp.getString("workspace_user", "rafi_admin").replaceAll("[^a-zA-Z0-9_]", "_");
        if (dbUrl.isEmpty()) throw new Exception("আগে Settings থেকে Firebase URL সেট করো!");
        if (dbUrl.endsWith("/")) dbUrl = dbUrl.substring(0, dbUrl.length() - 1);
        String endpoint = dbUrl + "/antibsr_v22/" + user + "/profiles.json" + (secret.isEmpty() ? "" : "?auth=" + secret);

        HttpURLConnection conn = (HttpURLConnection) new URL(endpoint).openConnection();
        conn.setConnectTimeout(10000); conn.setReadTimeout(10000);
        if (upload) {
            conn.setRequestMethod("PUT"); conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json");
            byte[] data = loadProfiles(ctx).toString().getBytes("UTF-8");
            OutputStream os = conn.getOutputStream(); os.write(data); os.close();
            if (conn.getResponseCode() >= 200 && conn.getResponseCode() < 300) {
                resetUnsyncedExits(ctx);
                return "Firebase ব্যাকআপ সফল ✅ (" + data.length + " bytes)";
            }
            throw new Exception("Firebase HTTP " + conn.getResponseCode());
        } else {
            conn.setRequestMethod("GET");
            if (conn.getResponseCode() != 200) throw new Exception("Firebase Download Err");
            BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder(); String l;
            while ((l = br.readLine()) != null) sb.append(l);
            br.close();
            String raw = sb.toString().trim();
            if (raw.equals("null") || raw.isEmpty()) return "ক্লাউডে কোনো ডাটা নেই!";
            JSONArray arr = new JSONArray(raw);
            saveProfiles(ctx, arr);
            return "Firebase থেকে " + arr.length() + "টি প্রোফাইল রিস্টোর হয়েছে ✅";
        }
    }

    public static File createFullZipBackup(Context ctx) throws Exception {
        File src = getInternalRoot(ctx);
        File out = new File(AppPaths.getBackupDir(ctx), "AntiBSR_22_Backup_" + System.currentTimeMillis() + ".zip");
        ZipOutputStream zos = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(out)));
        zipRec(src, src, zos); zos.close(); resetUnsyncedExits(ctx);
        return out;
    }

    private static void zipRec(File root, File cur, ZipOutputStream zos) throws Exception {
        File[] list = cur.listFiles(); if (list == null) return;
        for (File f : list) {
            if (f.isDirectory()) zipRec(root, f, zos);
            else {
                zos.putNextEntry(new ZipEntry(root.toURI().relativize(f.toURI()).getPath()));
                FileInputStream fis = new FileInputStream(f); byte[] buf = new byte[4096]; int n;
                while ((n = fis.read(buf)) > 0) zos.write(buf, 0, n);
                fis.close(); zos.closeEntry();
            }
        }
    }

    public static void restoreFullZip(Context ctx, java.io.InputStream is) throws Exception {
        File dest = getInternalRoot(ctx);
        ZipInputStream zis = new ZipInputStream(is); ZipEntry ze; byte[] buf = new byte[4096];
        while ((ze = zis.getNextEntry()) != null) {
            File out = new File(dest, ze.getName());
            if (ze.isDirectory()) out.mkdirs();
            else {
                out.getParentFile().mkdirs();
                FileOutputStream fos = new FileOutputStream(out); int n;
                while ((n = zis.read(buf)) > 0) fos.write(buf, 0, n);
                fos.close();
            }
            zis.closeEntry();
        }
        zis.close();
    }
}
BK22_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR22_PROFILESTORE_JAVA

mkdir -p "$ROOT/app/src/main/java/com/rafi/antibsr22"
cat << 'BK22_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR22_STEALTHINJECTOR_JAVA' > "$ROOT/app/src/main/java/com/rafi/antibsr22/StealthInjector.java"
package com.rafi.antibsr22;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

public class StealthInjector {

    // Generates either X-Safe Stealth JS (0-Masking) OR Full Masking JS (Hardware/Canvas/WebGL/WebRTC/Battery)
    public static String buildStealthJs(Context ctx, JSONObject profile) {
        SharedPreferences sp = ctx.getSharedPreferences("ABSR_V22", Context.MODE_PRIVATE);
        boolean fullMask = sp.getBoolean("stealth_full_mask", false);
        boolean blockWebrtc = sp.getBoolean("stealth_webrtc_off", true);

        StringBuilder sb = new StringBuilder();
        sb.append("(function(){try{");
        // Always hide navigator.webdriver cleanly
        sb.append("Object.defineProperty(navigator,'webdriver',{get:()=>false,configurable:true});");

        if (blockWebrtc) {
            sb.append("if(window.RTCPeerConnection){window.RTCPeerConnection=function(){throw new Error('Blocked');};}");
            sb.append("if(window.webkitRTCPeerConnection){window.webkitRTCPeerConnection=function(){throw new Error('Blocked');};}");
        }

        if (fullMask) {
            String pid = profile != null ? profile.optString("id", "def") : "def";
            int seed = Math.abs(pid.hashCode());
            int[] coresList = {4, 6, 8};
            int[] memList = {4, 6, 8};
            String[] gpus = {
                "Adreno (TM) 740", "Adreno (TM) 730", "Adreno (TM) 650",
                "Mali-G715 MC7", "Mali-G610 MC6", "Mali-G78 MP14"
            };
            int cores = coresList[seed % coresList.length];
            int mem = memList[(seed / 3) % memList.length];
            String gpu = gpus[(seed / 7) % gpus.length];
            int noise = (seed % 5) + 1;

            sb.append("Object.defineProperty(navigator,'hardwareConcurrency',{get:()=>").append(cores).append(",configurable:true});");
            sb.append("Object.defineProperty(navigator,'deviceMemory',{get:()=>").append(mem).append(",configurable:true});");
            sb.append("if(navigator.getBattery){navigator.getBattery=()=>Promise.resolve({charging:true,chargingTime:0,dischargingTime:Infinity,level:0.89});}");

            // Subtle deterministic per-profile Canvas noise
            sb.append("const _toData=HTMLCanvasElement.prototype.toDataURL;");
            sb.append("HTMLCanvasElement.prototype.toDataURL=function(){try{const c=this.getContext('2d');if(c){c.fillStyle='rgba(255,255,255,0.00").append(noise).append(")';c.fillRect(0,0,1,1);}}catch(e){}return _toData.apply(this,arguments);};");

            // WebGL Vendor/Renderer mask
            sb.append("const _gp=WebGLRenderingContext.prototype.getParameter;");
            sb.append("WebGLRenderingContext.prototype.getParameter=function(p){if(p===37445)return 'Qualcomm';if(p===37446)return '").append(gpu).append("';return _gp.apply(this,arguments);};");
        }

        sb.append("}catch(e){}})();");
        return sb.toString();
    }
}
BK22_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR22_STEALTHINJECTOR_JAVA

mkdir -p "$ROOT/app/src/main/res/drawable"
cat << 'BK22_EOF_APP_SRC_MAIN_RES_DRAWABLE_IC_ANTIBSR22_XML' > "$ROOT/app/src/main/res/drawable/ic_antibsr22.xml"
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path android:fillColor="#051412" android:pathData="M0,0h108v108h-108z" />
    <path android:fillColor="#00E676" android:pathData="M54,12 L88,30 L88,68 C88,83 72,94 54,98 C36,94 20,83 20,68 L20,30 Z" />
    <path android:fillColor="#091F1C" android:pathData="M54,24 L77,36 L77,65 C77,75 66,83 54,86 C42,83 31,75 31,65 L31,36 Z" />
    <path android:fillColor="#FACC15" android:pathData="M58,31 L38,57 L52,57 L48,79 L70,51 L55,51 Z" />
</vector>
BK22_EOF_APP_SRC_MAIN_RES_DRAWABLE_IC_ANTIBSR22_XML

mkdir -p "$ROOT/app/src/main/res/values"
cat << 'BK22_EOF_APP_SRC_MAIN_RES_VALUES_STYLES_XML' > "$ROOT/app/src/main/res/values/styles.xml"
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="AntiBsr22Theme" parent="android:Theme.DeviceDefault.NoActionBar">
        <item name="android:statusBarColor">#051412</item>
        <item name="android:navigationBarColor">#091F1C</item>
    </style>
</resources>
BK22_EOF_APP_SRC_MAIN_RES_VALUES_STYLES_XML

git add -A && git commit -m "Restore Anti BSR 2.2 Master Backup" || true && git push -u origin main --force
