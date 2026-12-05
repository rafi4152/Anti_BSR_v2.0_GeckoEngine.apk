#!/data/data/com.termux/files/usr/bin/bash
set -e
ROOT="$HOME/Anti-BSR-v2"
mkdir -p "$ROOT" && cd "$ROOT"
find "$ROOT" -mindepth 1 -maxdepth 1 ! -name ".git" -exec rm -rf {} +

cat << 'BK_EOF_README_MD' > "$ROOT/README.md"
# 🦊 Anti BSR 2.1 — Firefox GeckoView Engine (~90 MB ARM64)

**Anti BSR 2.1** হলো আলাদা প্যাকেজ (`com.rafi.antibsr.v21`) ও আলাদা অরেঞ্জ-সায়ান লোগোযুক্ত **Firefox GeckoView 134.x** অ্যান্টি-ডিটেক্ট ব্রাউজার।

### ✅ v2.1-এ যে বড় ৩টা ব্লকার স্থায়ীভাবে ফিক্স করা হয়েছে:
1. **🍪 100% Working Cookie Import & Export:** GeckoView 134-এর `firstPartyDomain: null` ও `partitionKey: {}` ফিক্স যুক্ত করায় এখন প্রতিটি কনটেইনারের `auth_token` ও `ct0` নিখুঁতভাবে এক্সপোর্ট ও ইমপোর্ট হয়।
2. **📢 Native Popup / `View post ↗` Fix (`onNewSession`):** X Ads Manager-এর **View post ↗** এবং সব `target="_blank"` লিংক এখন Chrome-এর মতোই নতুন ট্যাবে অটোমেটিক ওপেন হয়।
3. **🚀 বিল্ট-ইন আসল V2 X-Card Poster + অফলাইন AI:** ব্রাউজারের নিচের **`🚀V2`** বাটনে চাপ দিলেই তোমার আসল V2 বুকমার্কলেট সরাসরি পেজ কনটেক্সটে (CSP-Free) চালু হয়। কোনো API Key ছাড়াই আনলিমিটেড নাম, পাসওয়ার্ড, DOB ও ভাইরাল পোস্ট জেনারেট হয়।
BK_EOF_README_MD

cat << 'BK_EOF_BUILD_GRADLE' > "$ROOT/build.gradle"
plugins {
    id 'com.android.application' version '8.7.3' apply false
}
BK_EOF_BUILD_GRADLE

cat << 'BK_EOF_GRADLE_PROPERTIES' > "$ROOT/gradle.properties"
org.gradle.jvmargs=-Xmx3072m -Dfile.encoding=UTF-8
android.useAndroidX=true
android.nonTransitiveRClass=true
BK_EOF_GRADLE_PROPERTIES

cat << 'BK_EOF_SETTINGS_GRADLE' > "$ROOT/settings.gradle"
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
        maven { url "https://maven.mozilla.org/maven2/" }
    }
}
rootProject.name = "Anti-BSR-v2.1"
include ':app'
BK_EOF_SETTINGS_GRADLE

mkdir -p "$ROOT/.github/workflows"
cat << 'BK_EOF__GITHUB_WORKFLOWS_BUILD_V21_YML' > "$ROOT/.github/workflows/build-v21.yml"
name: Build Anti BSR 2.1 (Firefox GeckoView ~90MB)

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

      - name: Resolve Stable Mozilla GeckoView 134.x
        run: |
          GECKO_VER=$(python3 -c "import urllib.request, xml.etree.ElementTree as ET; d=urllib.request.urlopen('https://maven.mozilla.org/maven2/org/mozilla/geckoview/geckoview/maven-metadata.xml').read(); r=ET.fromstring(d); vs=[v.text for v in r.findall('./versioning/versions/version') if v.text.startswith('134.')]; print(vs[-1])")
          echo "GECKO_VER=$GECKO_VER" >> $GITHUB_ENV

      - name: Build Anti BSR 2.1 ARM64 APK
        run: gradle assembleDebug --no-daemon --stacktrace

      - name: Prepare Output APK
        run: |
          cp app/build/outputs/apk/debug/app-debug.apk Anti_BSR_2.1_Firefox_ARM64.apk
          ls -lh Anti_BSR_2.1_Firefox_ARM64.apk

      - name: Publish APK to GitHub Releases
        env:
          GH_TOKEN: ${{ secrets.GITHUB_TOKEN }}
        run: |
          gh release create "v2.1-ff-b${{ github.run_number }}" Anti_BSR_2.1_Firefox_ARM64.apk \
            --title "Anti BSR 2.1 Firefox Engine (Build #${{ github.run_number }})" \
            --notes "Fixed FPI/dFPI Cookie Import & Export • Native onNewSession Popup Fix (View post ↗) • Built-in Exact 🚀V2 X-Card Poster (CSP-Free) • Built-in Offline AI • Global Top Shortcut Bar" \
            --latest
BK_EOF__GITHUB_WORKFLOWS_BUILD_V21_YML

mkdir -p "$ROOT/app"
cat << 'BK_EOF_APP_BUILD_GRADLE' > "$ROOT/app/build.gradle"
plugins {
    id 'com.android.application'
}

def geckoVer = System.getenv("GECKO_VER") ?: "134.0.20250113121357"

android {
    namespace 'com.rafi.antibsr21'
    compileSdk 35

    defaultConfig {
        applicationId "com.rafi.antibsr.v21"
        minSdk 24
        targetSdk 34
        versionCode 31
        versionName "2.1-Firefox"

        ndk {
            abiFilters "arm64-v8a"
        }
    }

    buildTypes {
        debug { minifyEnabled false }
        release { minifyEnabled false }
    }

    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }

    packagingOptions {
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

dependencies {
    implementation "org.mozilla.geckoview:geckoview:${geckoVer}"
}
BK_EOF_APP_BUILD_GRADLE

mkdir -p "$ROOT/app/src/main"
cat << 'BK_EOF_APP_SRC_MAIN_ANDROIDMANIFEST_XML' > "$ROOT/app/src/main/AndroidManifest.xml"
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
        android:icon="@drawable/ic_antibsr21"
        android:label="Anti BSR 2.1"
        android:supportsRtl="true"
        android:theme="@style/AntiBsrTheme"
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
            android:documentLaunchMode="intoExisting"
            android:maxRecents="25"
            android:autoRemoveFromRecents="false"
            android:configChanges="keyboard|keyboardHidden|orientation|screenSize|screenLayout|smallestScreenSize|uiMode"
            android:windowSoftInputMode="adjustResize" />
    </application>
</manifest>
BK_EOF_APP_SRC_MAIN_ANDROIDMANIFEST_XML

mkdir -p "$ROOT/app/src/main/assets/antibsr_ext"
cat << 'BK_EOF_APP_SRC_MAIN_ASSETS_ANTIBSR_EXT_BACKGROUND_JS' > "$ROOT/app/src/main/assets/antibsr_ext/background.js"
let port = null;
let profileConfigs = {};
let activeProfileId = "";
let adBlockEnabled = false;
let forceDarkEnabled = false;
let sniffedMp4 = [];

const AD_DOMAINS = [
  "doubleclick.net", "googlesyndication.com", "googleadservices.com",
  "adnxs.com", "taboola.com", "outbrain.com", "popads.net",
  "propellerads.com", "exoclick.com", "juicyads.com", "mc.yandex.ru"
];

async function findTargetStoreIds(profileId) {
  const storeIds = [];
  const ctxHint = profileId ? ("absr_" + profileId) : "";
  try {
    const tabs = await browser.tabs.query({}).catch(() => []);
    const activeTab = tabs.find(t => t.active) || tabs[tabs.length - 1] || null;
    if (activeTab && activeTab.cookieStoreId) storeIds.push(activeTab.cookieStoreId);

    const stores = await browser.cookies.getAllCookieStores().catch(() => []);
    for (const st of stores) {
      if (st && st.id) {
        if (ctxHint && st.id.includes(ctxHint) && !storeIds.includes(st.id)) storeIds.unshift(st.id);
        else if (activeTab && Array.isArray(st.tabIds) && st.tabIds.includes(activeTab.id) && !storeIds.includes(st.id)) storeIds.unshift(st.id);
      }
    }
    for (const st of stores) {
      if (st && st.id && !storeIds.includes(st.id)) storeIds.push(st.id);
    }
    return { activeTab, storeIds };
  } catch (e) {
    return { activeTab: null, storeIds: ["firefox-default"] };
  }
}

async function queryCookiesSafe(opts) {
  try {
    const res = await browser.cookies.getAll(Object.assign({ firstPartyDomain: null, partitionKey: {} }, opts));
    if (Array.isArray(res) && res.length > 0) return res;
  } catch (e1) {}
  try {
    const res2 = await browser.cookies.getAll(Object.assign({ firstPartyDomain: null }, opts));
    if (Array.isArray(res2) && res2.length > 0) return res2;
  } catch (e2) {}
  try {
    const res3 = await browser.cookies.getAll(opts);
    if (Array.isArray(res3)) return res3;
  } catch (e3) {}
  return [];
}

async function clearXCookiesInStore(sid) {
  const base = sid ? { storeId: sid } : {};
  const list1 = await queryCookiesSafe(Object.assign({ domain: "x.com" }, base));
  const list2 = await queryCookiesSafe(Object.assign({ domain: "twitter.com" }, base));
  for (const c of [...list1, ...list2]) {
    try {
      const host = (c.domain || "x.com").replace(/^\./, "");
      const rm = { url: "https://" + host + (c.path || "/"), name: c.name };
      if (sid) rm.storeId = sid;
      await browser.cookies.remove(rm);
    } catch (e) {}
  }
}

function connectNative() {
  try {
    port = browser.runtime.connectNative("antibsr_native");
    port.onMessage.addListener(async (msg) => {
      try {
        if (!msg || !msg.cmd) return;

        if (msg.cmd === "SET_CONFIG") {
          activeProfileId = msg.profileId || "";
          adBlockEnabled = !!msg.adBlock;
          forceDarkEnabled = !!msg.forceDark;
          profileConfigs[activeProfileId] = {
            proxy: parseProxyString(msg.proxy || ""),
            dockEnabled: msg.dockEnabled !== false,
            forceDark: forceDarkEnabled
          };
          await browser.storage.local.set({
            activeProfileId: activeProfileId,
            dockEnabled: msg.dockEnabled !== false,
            forceDark: forceDarkEnabled,
            bookmarklets: Array.isArray(msg.bookmarklets) ? msg.bookmarklets : [],
            globalScripts: Array.isArray(msg.globalScripts) ? msg.globalScripts : [],
            aiProvider: msg.aiProvider || "gemini",
            aiKey: msg.aiKey || "",
            aiModel: msg.aiModel || "gemini-2.0-flash",
            aiUrl: msg.aiUrl || "",
            hotPatchCode: msg.hotPatchCode || ""
          });
          sendNative({ type: "CONFIG_OK", profileId: activeProfileId });
        }

        if (msg.cmd === "DEEP_CLEAR_X") {
          const targetPid = msg.profileId || activeProfileId;
          const { storeIds } = await findTargetStoreIds(targetPid);
          for (const sid of (storeIds.length ? [storeIds[0]] : [undefined])) {
            await clearXCookiesInStore(sid);
          }
          sendNative({ type: "DEEP_CLEAR_OK", profileId: targetPid });
        }

        if (msg.cmd === "EXPORT_COOKIES") {
          const scope = msg.scope || "x";
          const targetPid = msg.profileId || activeProfileId;
          const { activeTab, storeIds } = await findTargetStoreIds(targetPid);
          const map = new Map();
          let matchedStore = storeIds[0] || "firefox-default";

          for (const sid of (storeIds.length ? storeIds : [undefined])) {
            const base = sid ? { storeId: sid } : {};
            let found = [];
            if (scope === "current" && activeTab && activeTab.url && activeTab.url.startsWith("http")) {
              found = await queryCookiesSafe(Object.assign({ url: activeTab.url }, base));
            } else {
              const a = await queryCookiesSafe(Object.assign({ domain: "x.com" }, base));
              const b = await queryCookiesSafe(Object.assign({ domain: "twitter.com" }, base));
              found = [...b, ...a];
              if (found.length === 0) {
                const allInStore = await queryCookiesSafe(base);
                found = allInStore.filter(c => c.domain && (c.domain.includes("x.com") || c.domain.includes("twitter.com")));
              }
            }
            if (found.length > 0) {
              matchedStore = sid || "default";
              for (const c of found) map.set(c.name + "|" + c.domain, c);
              break;
            }
          }

          const list = Array.from(map.values());
          const headerStr = list.map(c => c.name + "=" + c.value).join("; ");
          let authTok = "";
          for (const c of list) { if (c.name === "auth_token" && c.value) { authTok = c.value; break; } }
          const jsonList = list.map(c => ({
            domain: c.domain, expirationDate: c.expirationDate || Math.floor(Date.now() / 1000) + 31536000,
            hostOnly: c.hostOnly, httpOnly: c.httpOnly, name: c.name, path: c.path || "/",
            sameSite: c.sameSite || "no_restriction", secure: c.secure, session: c.session, value: c.value
          }));
          sendNative({
            type: "COOKIES_EXPORTED", profileId: targetPid, storeId: matchedStore,
            authToken: authTok, header: headerStr, json: JSON.stringify(jsonList, null, 2), count: list.length
          });
        }

        if (msg.cmd === "IMPORT_COOKIES") {
          const raw = (msg.data || "").trim();
          const targetPid = msg.profileId || activeProfileId;
          const { storeIds } = await findTargetStoreIds(targetPid);
          const targetStores = storeIds.length ? storeIds.slice(0, 2) : [undefined];
          let imported = 0;

          // Clear stale guest/expired X cookies first so auth_token login succeeds cleanly!
          for (const sid of targetStores) await clearXCookiesInStore(sid);

          const setOne = async (name, value, domain, path, httpOnly) => {
            const k = String(name || "").trim();
            const v = String(value === undefined || value === null ? "" : value).trim().replace(/;+$/, "");
            if (!k || !v) return false;
            const domRaw = (domain || ".x.com").trim();
            const host = domRaw.replace(/^\./, "");
            const base = {
              url: "https://" + host + (path || "/"), name: k, value: v, domain: domRaw,
              path: path || "/", secure: true, httpOnly: !!httpOnly,
              expirationDate: Math.floor(Date.now() / 1000) + 31536000
            };
            let ok = false;
            for (const sid of targetStores) {
              const obj = sid ? Object.assign({}, base, { storeId: sid }) : Object.assign({}, base);
              try { if (await browser.cookies.set(obj)) ok = true; }
              catch (e1) {
                try { delete obj.domain; if (await browser.cookies.set(obj)) ok = true; } catch (e2) {}
              }
            }
            return ok;
          };

          if (raw.startsWith("[")) {
            for (const c of JSON.parse(raw)) {
              if (await setOne(c.name, c.value, c.domain || ".x.com", c.path || "/", c.httpOnly)) imported++;
            }
          } else if (raw.includes("\t") && raw.includes("\n")) {
            for (const line of raw.split("\n")) {
              const t = line.trim(); if (!t || t.startsWith("#")) continue;
              const cols = t.split("\t");
              if (cols.length >= 7 && await setOne(cols[5], cols[6], cols[0], cols[2], cols[5] === "auth_token")) imported++;
            }
          } else {
            const cleanNoSemi = raw.replace(/;+$/, "").trim();
            if (!cleanNoSemi.includes("=") && cleanNoSemi.length >= 28 && /^[a-f0-9]+$/i.test(cleanNoSemi)) {
              if (await setOne("auth_token", cleanNoSemi, ".x.com", "/", true)) imported++;
              await setOne("auth_token", cleanNoSemi, ".twitter.com", "/", true);
            } else {
              for (const part of raw.split(";")) {
                const p = part.trim();
                const eq = p.indexOf("=");
                if (eq > 0) {
                  const k = p.substring(0, eq).trim();
                  const v = p.substring(eq + 1).trim();
                  if (!k || !v) continue;
                  const isHttp = (k === "auth_token");
                  if (await setOne(k, v, ".x.com", "/", isHttp)) imported++;
                  if (k === "auth_token" || k === "ct0") await setOne(k, v, ".twitter.com", "/", isHttp);
                }
              }
            }
          }
          sendNative({ type: "COOKIES_IMPORTED", profileId: targetPid, count: imported });
        }

        if (msg.cmd === "RUN_CUSTOM_JS") {
          const { activeTab } = await findTargetStoreIds(activeProfileId);
          if (activeTab && msg.code) {
            let code = msg.code.trim();
            if (code.startsWith("javascript:")) code = decodeURIComponent(code.slice(11));
            await browser.tabs.executeScript(activeTab.id, { code }).catch(() => {});
          }
        }
      } catch (e) {
        sendNative({ type: "EXT_ERROR", profileId: activeProfileId, error: String(e) });
      }
    });
    port.onDisconnect.addListener(() => { port = null; setTimeout(connectNative, 700); });
  } catch (e) { setTimeout(connectNative, 700); }
}

function sendNative(obj) { try { if (port) port.postMessage(obj); } catch (e) {} }

function parseProxyString(str) {
  const s = (str || "").trim();
  if (!s) return null;
  let type = "http", clean = s;
  if (clean.startsWith("socks5://")) { type = "socks"; clean = clean.slice(9); }
  else if (clean.startsWith("socks4://")) { type = "socks4"; clean = clean.slice(9); }
  else if (clean.startsWith("http://")) { type = "http"; clean = clean.slice(7); }
  else if (clean.startsWith("https://")) { type = "https"; clean = clean.slice(8); }

  if (clean.includes("@")) {
    const [auth, hp] = clean.split("@");
    const [u, pw] = auth.split(":");
    const [h, prt] = hp.split(":");
    if (h && prt) return { type, host: h, port: parseInt(prt, 10), username: u || undefined, password: pw || undefined, proxyDNS: type === "socks" };
  }
  const parts = clean.split(":");
  if (parts.length >= 2) {
    return { type, host: parts[0], port: parseInt(parts[1], 10), username: parts[2] || undefined, password: parts[3] || undefined, proxyDNS: type === "socks" };
  }
  return null;
}

browser.proxy.onRequest.addListener(() => {
  const cfg = profileConfigs[activeProfileId];
  return (cfg && cfg.proxy) ? cfg.proxy : { type: "direct" };
}, { urls: ["<all_urls>"] });

browser.webRequest.onBeforeRequest.addListener((details) => {
  const rawUrl = details.url || "";
  const u = rawUrl.toLowerCase();
  if (adBlockEnabled) {
    for (let i = 0; i < AD_DOMAINS.length; i++) {
      if (u.includes(AD_DOMAINS[i])) return { cancel: true };
    }
  }
  const isBadChunk = u.includes(".m4s") || u.includes(".m3u8") || u.includes(".ts") ||
                     u.includes("init.mp4") || u.includes("mp4a") || u.includes("frag") ||
                     u.includes("chunk") || u.includes("segment") || u.includes("/aud/") || u.includes("byterange");
  if (!isBadChunk && /\.mp4(\?|$)/i.test(rawUrl)) {
    const isTwimgFull = u.includes("video.twimg.com") && (u.includes("/vid/") || u.includes("tweet_video"));
    const isGenericMp4 = !u.includes("video.twimg.com");
    if (isTwimgFull || isGenericMp4) {
      if (!sniffedMp4.includes(rawUrl)) {
        sniffedMp4.unshift(rawUrl);
        if (sniffedMp4.length > 12) sniffedMp4.pop();
      }
    }
  }
  return {};
}, { urls: ["<all_urls>"] }, ["blocking"]);

browser.runtime.onMessage.addListener((msg) => {
  if (!msg) return;
  if (["USER_DETECTED", "CREDS_CAPTURED", "BUG_SNAPSHOT", "DOWNLOAD_URL", "COPY_TEXT", "HOTPATCH_ERR"].includes(msg.type)) {
    msg.profileId = activeProfileId;
    sendNative(msg);
  }
  if (msg.type === "GET_VIDEOS_FROM_CONTENT") return Promise.resolve({ mp4: sniffedMp4.slice(0, 10) });
  if (msg.type === "GET_DOCK_DATA") return browser.storage.local.get(["dockEnabled", "bookmarklets", "globalScripts", "aiProvider", "aiKey", "aiModel", "aiUrl", "hotPatchCode", "forceDark"]);
});

connectNative();
BK_EOF_APP_SRC_MAIN_ASSETS_ANTIBSR_EXT_BACKGROUND_JS

mkdir -p "$ROOT/app/src/main/assets/antibsr_ext"
cat << 'BK_EOF_APP_SRC_MAIN_ASSETS_ANTIBSR_EXT_CONTENT_JS' > "$ROOT/app/src/main/assets/antibsr_ext/content.js"
(function() {
  if (window.__antiBsrV21) return;
  window.__antiBsrV21 = true;

  // Capture REAL typed credentials
  let capTimer = null;
  function captureFromInput(el) {
    try {
      if (!el || !el.value) return;
      const val = String(el.value).trim();
      if (!val) return;
      const nm = ((el.name || "") + " " + (el.autocomplete || "") + " " + (el.placeholder || "") + " " + (el.getAttribute("aria-label") || "")).toLowerCase();
      const tp = (el.type || "").toLowerCase();
      let u = "", em = "", pw = "";
      if (tp === "password" || nm.includes("pass")) pw = val;
      else if (tp === "email" || nm.includes("email") || /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(val)) em = val;
      else if (nm.includes("username") || nm.includes("screen_name")) u = val;
      if (u || em || pw) {
        clearTimeout(capTimer);
        capTimer = setTimeout(() => {
          browser.runtime.sendMessage({ type: "CREDS_CAPTURED", user: u, email: em, pass: pw }).catch(() => {});
        }, 450);
      }
    } catch (err) {}
  }
  document.addEventListener("blur", e => captureFromInput(e.target), true);
  document.addEventListener("change", e => captureFromInput(e.target), true);

  // 3-API MULTI-FALLBACK PLAYABLE PROGRESSIVE MP4 EXTRACTOR (FxTwitter -> VxTwitter -> Syndication)
  async function extractPlayableTweetMp4(tweetId) {
    const out = [];
    if (!tweetId) return out;
    // API 1: FxTwitter (Best single progressive playable MP4!)
    try {
      const r = await fetch("https://api.fxtwitter.com/status/" + tweetId);
      if (r.ok) {
        const j = await r.json();
        const vids = j?.tweet?.media?.videos || [];
        for (const v of vids) {
          if (v.url && /\.mp4/i.test(v.url) && !out.includes(v.url)) out.push(v.url);
        }
      }
    } catch (e) {}
    // API 2: VxTwitter Fallback
    if (out.length === 0) {
      try {
        const r = await fetch("https://api.vxtwitter.com/Twitter/status/" + tweetId);
        if (r.ok) {
          const j = await r.json();
          const m = j?.media_extended || [];
          for (const item of m) {
            if (item.url && /\.mp4/i.test(item.url) && !out.includes(item.url)) out.push(item.url);
          }
        }
      } catch (e) {}
    }
    // API 3: Syndication Fallback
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

  // LONG-PRESS ON ANY IMAGE OR VIDEO -> INSTANT MULTI-FALLBACK DOWNLOAD & COPY POPUP!
  document.addEventListener("contextmenu", async (e) => {
    try {
      const t = e.target;
      if (!t) return;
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
      const old = document.getElementById("_absr_ctx");
      if (old) old.remove();

      const menu = document.createElement("div");
      menu.id = "_absr_ctx";
      menu.style.cssText = "position:fixed;left:50%;bottom:95px;transform:translateX(-50%);z-index:2147483647;width:270px;background:#0B1324;color:#fff;border:2px solid #00E5FF;border-radius:14px;padding:10px;box-shadow:0 12px 32px rgba(0,0,0,0.95);font-family:system-ui,sans-serif;font-size:12px;";
      menu.innerHTML = `<div style="display:flex;justify-content:space-between;margin-bottom:7px;"><b style="color:#00E5FF;">⚡ Smart Media Grabber</b><span id="_ctx_x" style="color:#F43F5E;font-weight:900;cursor:pointer;padding:0 5px;">✕</span></div><div id="_ctx_body" style="color:#FDE047;font-size:11px;">🔍 Working লিংক বের হচ্ছে...</div>`;
      document.body.appendChild(menu);
      document.getElementById("_ctx_x").onclick = () => menu.remove();

      const body = document.getElementById("_ctx_body");
      const items = [];
      if (img && img.src && img.src.startsWith("http")) {
        const hiImg = img.src.includes("pbs.twimg.com") ? img.src.replace(/name=[a-z0-9_]+/i, "name=orig") : img.src;
        items.push({ lbl: "🖼️ Full HD Image", url: hiImg });
      }
      if (vid && (vid.currentSrc || vid.src) && (vid.currentSrc || vid.src).startsWith("http") && /\.mp4/i.test(vid.currentSrc || vid.src)) {
        items.push({ lbl: "🎬 Direct Video MP4", url: vid.currentSrc || vid.src });
      }
      if (tweetId) {
        const twMp4s = await extractPlayableTweetMp4(tweetId);
        twMp4s.forEach((u, idx) => items.push({ lbl: "🎬 Playable Tweet MP4 #" + (idx + 1), url: u }));
      }

      body.innerHTML = "";
      if (!items.length) {
        body.innerHTML = "<div style='color:#FDA4AF;'>কোনো ডাইরেক্ট মিডিয়া পাওয়া যায়নি!</div>";
        return;
      }
      items.slice(0, 4).forEach(it => {
        const row = document.createElement("div");
        row.style.cssText = "display:flex;gap:5px;margin-bottom:6px;";
        const bCp = document.createElement("button");
        bCp.textContent = "📋 Copy " + it.lbl;
        bCp.style.cssText = "flex:1;background:#F59E0B;color:#000;border:0;border-radius:7px;padding:7px;font-weight:800;font-size:10.5px;";
        bCp.onclick = () => { browser.runtime.sendMessage({ type: "COPY_TEXT", label: it.lbl, text: it.url }).catch(() => {}); menu.remove(); };
        const bDl = document.createElement("button");
        bDl.textContent = "📥 DL";
        bDl.style.cssText = "background:#10B981;color:#000;border:0;border-radius:7px;padding:7px 10px;font-weight:900;font-size:10.5px;";
        bDl.onclick = () => { browser.runtime.sendMessage({ type: "DOWNLOAD_URL", url: it.url }).catch(() => {}); menu.remove(); };
        row.appendChild(bCp); row.appendChild(bDl); body.appendChild(row);
      });
    } catch (err) {}
  }, true);

  function offlineAiIdentity() {
    const fn = ["Liam","Noah","Ethan","Mason","Lucas","Owen","Caleb","Ryan","Leo","Jack","Aiden","Henry","Maya","Emma","Aria","Chloe","Nora","Zoe","Hannah","Grace","Lily","Elena","Sofia","Ruby"];
    const ln = ["Miller","Davis","Wilson","Clark","Carter","Brooks","Hayes","Reed","Cole","Grant","Parker","Bennett","Ward","Turner","Morgan","Cooper","Bell","Murphy","Bailey"];
    const months = ["January","February","March","April","May","June","July","August","September","October","November","December"];
    const f = fn[Math.floor(Math.random()*fn.length)], l = ln[Math.floor(Math.random()*ln.length)];
    const uname = (f + l + Math.floor(100 + Math.random()*8999)).toLowerCase().slice(0, 14);
    const yr = 1990 + Math.floor(Math.random()*13), mn = 1 + Math.floor(Math.random()*12), dy = 1 + Math.floor(Math.random()*28);
    const pass = f.slice(0,2) + "#" + Math.floor(100000 + Math.random()*899999) + l.slice(0,2).toLowerCase() + "!";
    return { name: f + " " + l, user: uname, dob: `${months[mn-1]} ${dy}, ${yr}`, pass };
  }

  function offlineAiViralPost(topic) {
    const t = (topic || "").trim();
    const hooks = [
      "Wait till the last 3 seconds... nobody expected this! 🔥👇",
      "Just dropped the full unedited clip right here 👀⚡",
      "Watch this before it gets taken down 🚀👇",
      "Everyone is talking about this right now 😱👇",
      "Stop scrolling for 5 seconds and see this 👀🔥👇"
    ];
    const h = hooks[Math.floor(Math.random()*hooks.length)];
    return t ? (t + " — " + h) : h;
  }

  async function detectOwnXUsername() {
    const reserved = new Set(["home","explore","notifications","messages","i","settings","compose","search","login","signup","tos","privacy","bookmarks","lists","communities","jobs","grok"]);
    let lastSent = "";
    const emit = (u) => {
      const clean = (u || "").replace(/^@/, "").trim();
      if (/^[A-Za-z0-9_]{2,15}$/.test(clean) && !reserved.has(clean.toLowerCase()) && clean !== lastSent) {
        lastSent = clean;
        browser.runtime.sendMessage({ type: "USER_DETECTED", user: clean }).catch(() => {});
      }
    };
    try {
      const ct0Match = document.cookie.match(/(?:^|;\s*)ct0=([^;]+)/);
      if (ct0Match && ct0Match[1]) {
        const res = await fetch("https://x.com/i/api/1.1/account/settings.json", {
          credentials: "include",
          headers: {
            "authorization": "Bearer AAAAAAAAAAAAAAAAAAAAANRILgAAAAAAnNwIzUejRCOuH5E6I8xnZz4puTs%3D1Zv7ttfk8LF81IUq16cHjhLTvJu4FA33AGWWjCpTnA",
            "x-csrf-token": ct0Match[1],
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

  async function boot() {
    if (!document.body || document.getElementById("_absr_dock")) return;
    const stg = await browser.runtime.sendMessage({ type: "GET_DOCK_DATA" }).catch(() => ({}));

    if (stg && stg.forceDark && !document.getElementById("_absr_dark_css")) {
      const st = document.createElement("style"); st.id = "_absr_dark_css";
      st.textContent = "html{filter:invert(0.92) hue-rotate(180deg)!important;background:#111!important;}img,video,canvas{filter:invert(1) hue-rotate(180deg)!important;}";
      (document.head || document.documentElement).appendChild(st);
    }

    if (stg && Array.isArray(stg.globalScripts)) {
      for (const sc of stg.globalScripts) {
        if (sc && sc.enabled !== false && sc.code && sc.code.trim().length > 2) {
          try { (new Function(sc.code))(); } catch (e) {}
        }
      }
    }

    const isX = /(^|\.)(x|twitter)\.com$/i.test(location.hostname);
    if (isX) detectOwnXUsername();

    if (stg && stg.hotPatchCode && stg.hotPatchCode.trim().length > 20) {
      try {
        const runner = new Function("browser", "stg", "isX", stg.hotPatchCode);
        if (runner(browser, stg, isX) === true) return;
      } catch (err) { browser.runtime.sendMessage({ type: "HOTPATCH_ERR", error: String(err) }).catch(() => {}); }
    }

    if (stg && stg.dockEnabled === false) return;
    mountDock(stg || {});
  }

  function mountDock(stg) {
    if (document.getElementById("_absr_dock")) return;
    const uiPref = JSON.parse(localStorage.getItem("_absr_ui_pref") || '{"scale":1,"opacity":0.95}');

    const wrap = document.createElement("div");
    wrap.id = "_absr_dock";
    wrap.style.cssText = `position:fixed;right:10px;bottom:86px;z-index:2147483647;font-family:system-ui,sans-serif;transform:scale(${uiPref.scale});transform-origin:bottom right;opacity:${uiPref.opacity};touch-action:none;max-width:92vw;`;
    wrap.innerHTML = `
      <div id="_absr_fab" style="background:linear-gradient(135deg,#FF6D00,#00E5FF);color:#000;font-weight:900;font-size:11px;padding:7px 12px;border-radius:20px;box-shadow:0 4px 16px rgba(0,229,255,0.5);cursor:move;user-select:none;display:inline-flex;align-items:center;gap:4px;">🦊 2.1</div>
      <div id="_absr_panel" style="display:none;width:262px;max-width:90vw;background:#0B1324;color:#F1F5F9;border:1.5px solid #00E5FF;border-radius:14px;padding:9px;margin-top:6px;box-shadow:0 12px 30px rgba(0,0,0,0.92);font-size:11px;touch-action:auto;">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;padding-bottom:4px;border-bottom:1px solid #1E293B;">
          <b style="color:#00E5FF;font-size:11.5px;">⚡ Anti BSR 2.1 Pro Dock</b>
          <span id="_absr_close" style="color:#F43F5E;font-weight:900;padding:2px 6px;cursor:pointer;">✕</span>
        </div>
        <div style="display:flex;gap:3px;margin-bottom:7px;">
          <button id="_t_id" style="flex:1;background:#0284C7;color:#fff;border:0;border-radius:6px;padding:5px 2px;font-weight:700;font-size:10px;">👤ID</button>
          <button id="_t_ai" style="flex:1;background:#7C3AED;color:#fff;border:0;border-radius:6px;padding:5px 2px;font-weight:700;font-size:10px;">🤖AI</button>
          <button id="_t_vid" style="flex:1;background:#D97706;color:#fff;border:0;border-radius:6px;padding:5px 2px;font-weight:700;font-size:10px;">🎬MP4</button>
          <button id="_t_tl" style="flex:1;background:#059669;color:#fff;border:0;border-radius:6px;padding:5px 2px;font-weight:700;font-size:10px;">🛠️Tools</button>
        </div>

        <div id="_b_id">
          <div style="display:flex;gap:4px;margin-bottom:5px;">
            <button id="_id_gen" style="flex:1;background:#00E676;color:#000;border:0;border-radius:6px;padding:5px;font-weight:800;">🎲 Offline ID</button>
            <button id="_id_fill" style="flex:1;background:#00E5FF;color:#000;border:0;border-radius:6px;padding:5px;font-weight:800;">⚡ Auto-Fill</button>
          </div>
          <textarea id="_id_out" style="width:100%;height:74px;box-sizing:border-box;background:#070D19;color:#00E676;border:1px solid #1E293B;border-radius:6px;padding:5px;font-size:10.5px;"></textarea>
          <div style="display:flex;gap:4px;margin-top:4px;">
            <button id="_id_copy" style="flex:1;background:#1E293B;color:#fff;border:0;border-radius:6px;padding:5px;font-weight:700;">📋 Copy</button>
            <button id="_id_save" style="flex:1;background:#10B981;color:#000;border:0;border-radius:6px;padding:5px;font-weight:800;">💾 Save Pass</button>
          </div>
        </div>

        <div id="_b_ai" style="display:none;">
          <input id="_ai_prompt" placeholder="Write prompt or topic..." style="width:100%;box-sizing:border-box;background:#070D19;color:#fff;border:1px solid #A855F7;border-radius:5px;padding:5px;margin-bottom:4px;font-size:11px;">
          <button id="_ai_go" style="width:100%;background:linear-gradient(135deg,#7C3AED,#EC4899);color:#fff;border:0;border-radius:6px;padding:6px;margin-bottom:4px;font-weight:800;">✨ Generate (Online / Offline AI)</button>
          <textarea id="_ai_out" style="width:100%;height:72px;box-sizing:border-box;background:#070D19;color:#00E676;border:1px solid #1E293B;border-radius:5px;padding:4px;font-size:11px;"></textarea>
          <button id="_ai_copy" style="width:100%;background:#10B981;color:#000;border:0;border-radius:5px;padding:5px;margin-top:4px;font-weight:800;">📋 Copy Result</button>
        </div>

        <div id="_b_vid" style="display:none;">
          <input id="_vid_link" placeholder="Optional: Paste Tweet Link..." style="width:100%;box-sizing:border-box;background:#070D19;color:#fff;border:1px solid #38BDF8;border-radius:5px;padding:4px;margin-bottom:5px;font-size:10.5px;">
          <button id="_vid_scan" style="width:100%;background:linear-gradient(135deg,#0284C7,#00E5FF);color:#000;border:0;border-radius:6px;padding:6px;margin-bottom:5px;font-weight:900;">🎬 Grab Playable MP4 (3-API)</button>
          <div id="_vid_box" style="max-height:105px;overflow:auto;font-size:10px;color:#67E8F9;">পোস্ট ওপেন বা ভিডিওতে চাপ দিয়ে ধরো!</div>
        </div>

        <div id="_b_tl" style="display:none;">
          <div style="display:grid;grid-template-columns:1fr 1fr;gap:4px;margin-bottom:6px;">
            <button id="_tl_top" style="background:#1E293B;color:#fff;border:0;border-radius:5px;padding:5px;font-weight:700;">⬆️ Top</button>
            <button id="_tl_bot" style="background:#1E293B;color:#fff;border:0;border-radius:5px;padding:5px;font-weight:700;">⬇️ Bottom</button>
            <button id="_tl_auto" style="background:#0284C7;color:#fff;border:0;border-radius:5px;padding:5px;font-weight:700;">📜 AutoScroll</button>
            <button id="_tl_url" style="background:#059669;color:#fff;border:0;border-radius:5px;padding:5px;font-weight:700;">🔗 Copy URL</button>
            <button id="_tl_rst" style="background:#334155;color:#fff;border:0;border-radius:5px;padding:5px;font-weight:700;">🔄 Reset Pos</button>
            <button id="_tl_bug" style="background:#E11D48;color:#fff;border:0;border-radius:5px;padding:5px;font-weight:700;">🐛 Bug Log</button>
          </div>
          <label style="font-size:10px;color:#94A3B8;">Dock Size:</label>
          <input id="_ui_sc" type="range" min="0.8" max="1.25" step="0.05" value="${uiPref.scale}" style="width:100%;">
        </div>
      </div>
    `;
    document.body.appendChild(wrap);

    const fab = document.getElementById("_absr_fab"), panel = document.getElementById("_absr_panel");
    function clamp(rV, bV) {
      const vw = Math.max(260, window.innerWidth || 360), vh = Math.max(400, window.innerHeight || 700);
      const op = panel.style.display !== "none";
      const cr = Math.max(8, Math.min(op ? Math.max(10, vw - 268) : Math.max(10, vw - 76), isNaN(rV) ? 10 : rV));
      const cb = Math.max(64, Math.min(op ? Math.max(70, vh - 310) : Math.max(70, vh - 110), isNaN(bV) ? 86 : bV));
      wrap.style.right = cr + "px"; wrap.style.bottom = cb + "px";
      return { right: cr, bottom: cb };
    }
    const spPos = JSON.parse(localStorage.getItem("_absr_fab_pos") || '{"right":10,"bottom":86}');
    clamp(spPos.right, spPos.bottom);
    window.addEventListener("resize", () => clamp(parseFloat(wrap.style.right), parseFloat(wrap.style.bottom)));

    let sx = 0, sy = 0, sr = 10, sb = 86, dr = false;
    fab.addEventListener("touchstart", e => { const t = e.touches[0]; sx = t.clientX; sy = t.clientY; sr = parseFloat(wrap.style.right) || 10; sb = parseFloat(wrap.style.bottom) || 86; dr = false; }, { passive: true });
    fab.addEventListener("touchmove", e => { const t = e.touches[0]; const dx = sx - t.clientX, dy = sy - t.clientY; if (Math.abs(dx) > 6 || Math.abs(dy) > 6) { dr = true; clamp(sr + dx, sb + dy); } }, { passive: true });
    fab.addEventListener("touchend", () => { const c = clamp(parseFloat(wrap.style.right), parseFloat(wrap.style.bottom)); if (dr) localStorage.setItem("_absr_fab_pos", JSON.stringify(c)); });
    fab.addEventListener("click", () => { if (!dr) { panel.style.display = panel.style.display === "none" ? "block" : "none"; clamp(parseFloat(wrap.style.right), parseFloat(wrap.style.bottom)); } });
    document.getElementById("_absr_close").onclick = () => { panel.style.display = "none"; clamp(parseFloat(wrap.style.right), parseFloat(wrap.style.bottom)); };

    const showTab = (id) => ["_b_id","_b_ai","_b_vid","_b_tl"].forEach(b => document.getElementById(b).style.display = b === id ? "block" : "none");
    document.getElementById("_t_id").onclick = () => showTab("_b_id");
    document.getElementById("_t_ai").onclick = () => showTab("_b_ai");
    document.getElementById("_t_vid").onclick = () => showTab("_b_vid");
    document.getElementById("_t_tl").onclick = () => showTab("_b_tl");

    let curId = null;
    document.getElementById("_id_gen").onclick = () => { curId = offlineAiIdentity(); document.getElementById("_id_out").value = `Name: ${curId.name}\nUser: @${curId.user}\nDOB: ${curId.dob}\nPass: ${curId.pass}`; };
    document.getElementById("_id_copy").onclick = () => browser.runtime.sendMessage({ type: "COPY_TEXT", label: "ID", text: document.getElementById("_id_out").value }).catch(() => {});
    document.getElementById("_id_save").onclick = () => { if (curId) { browser.runtime.sendMessage({ type: "CREDS_CAPTURED", pass: curId.pass }).catch(() => {}); alert("Password Saved ✅"); } };
    document.getElementById("_id_fill").onclick = () => {
      if (!curId) { curId = offlineAiIdentity(); document.getElementById("_id_out").value = `Name: ${curId.name}\nUser: @${curId.user}\nDOB: ${curId.dob}\nPass: ${curId.pass}`; }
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

    document.getElementById("_ai_go").onclick = async () => {
      const prompt = document.getElementById("_ai_prompt").value.trim() || "Write a short viral X post hook under 120 characters";
      const out = document.getElementById("_ai_out");
      const key = (stg.aiKey || "").trim(), prov = (stg.aiProvider || "gemini").toLowerCase(), model = (stg.aiModel || "gemini-2.0-flash").trim(), customUrl = (stg.aiUrl || "").trim();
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
      out.value = offlineAiViralPost(prompt);
    };
    document.getElementById("_ai_copy").onclick = () => browser.runtime.sendMessage({ type: "COPY_TEXT", label: "AI Post", text: document.getElementById("_ai_out").value }).catch(() => {});

    document.getElementById("_vid_scan").onclick = async () => {
      const box = document.getElementById("_vid_box");
      box.innerHTML = "<div style='color:#FDE047;'>🔍 FxTwitter + VxTwitter + Syndication স্ক্যান হচ্ছে...</div>";
      const targetUrl = document.getElementById("_vid_link").value.trim() || location.href;
      const tid = (targetUrl.match(/status\/(\d{15,22})/) || [])[1] || "";
      const mp4s = tid ? await extractPlayableTweetMp4(tid) : [];
      const res = await browser.runtime.sendMessage({ type: "GET_VIDEOS_FROM_CONTENT" }).catch(() => ({}));
      if (res && Array.isArray(res.mp4)) for (const u of res.mp4) if (!mp4s.includes(u)) mp4s.push(u);

      box.innerHTML = "";
      if (!mp4s.length) { box.innerHTML = "<div style='color:#FDA4AF;'>ভিডিও পোস্টের লিংক পেস্ট করো অথবা ভিডিওতে চাপ দিয়ে ধরো!</div>"; return; }
      mp4s.slice(0, 6).forEach((v, i) => {
        const row = document.createElement("div");
        row.style.cssText = "display:flex;gap:4px;margin-bottom:5px;align-items:center;background:#070D19;padding:4px;border-radius:6px;border:1px solid #1E293B;";
        const bCp = document.createElement("button");
        bCp.textContent = "📋 Copy MP4 #" + (i + 1);
        bCp.style.cssText = "flex:1;background:#F59E0B;color:#000;border:0;border-radius:5px;padding:5px;font-size:10px;font-weight:800;";
        bCp.onclick = () => browser.runtime.sendMessage({ type: "COPY_TEXT", label: "Playable MP4 #" + (i+1), text: v }).catch(() => {});
        const bDl = document.createElement("button");
        bDl.textContent = "📥 DL";
        bDl.style.cssText = "background:#10B981;color:#000;border:0;border-radius:5px;padding:5px 8px;font-size:10px;font-weight:800;";
        bDl.onclick = () => browser.runtime.sendMessage({ type: "DOWNLOAD_URL", url: v }).catch(() => {});
        row.appendChild(bCp); row.appendChild(bDl); box.appendChild(row);
      });
    };

    let autoTmr = null;
    document.getElementById("_tl_top").onclick = () => window.scrollTo({ top: 0, behavior: "smooth" });
    document.getElementById("_tl_bot").onclick = () => window.scrollTo({ top: document.body.scrollHeight, behavior: "smooth" });
    document.getElementById("_tl_auto").onclick = () => {
      if (autoTmr) { clearInterval(autoTmr); autoTmr = null; alert("AutoScroll OFF"); }
      else { autoTmr = setInterval(() => window.scrollBy(0, 180), 900); alert("AutoScroll ON 📜"); }
    };
    document.getElementById("_tl_url").onclick = () => browser.runtime.sendMessage({ type: "COPY_TEXT", label: "URL", text: location.href }).catch(() => {});
    document.getElementById("_tl_rst").onclick = () => { wrap.style.transform = "scale(1)"; clamp(10, 86); localStorage.removeItem("_absr_fab_pos"); };
    document.getElementById("_tl_bug").onclick = () => {
      const n = prompt("Bug Note:", "Issue");
      if (n !== null) { browser.runtime.sendMessage({ type: "BUG_SNAPSHOT", url: location.href, note: n }).catch(() => {}); alert("Saved ✅"); }
    };
    document.getElementById("_ui_sc").oninput = () => {
      const sc = parseFloat(document.getElementById("_ui_sc").value);
      wrap.style.transform = `scale(${sc})`; localStorage.setItem("_absr_ui_pref", JSON.stringify({ scale: sc, opacity: 0.95 }));
    };
  }

  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", boot);
  else boot();
})();
BK_EOF_APP_SRC_MAIN_ASSETS_ANTIBSR_EXT_CONTENT_JS

mkdir -p "$ROOT/app/src/main/assets/antibsr_ext"
cat << 'BK_EOF_APP_SRC_MAIN_ASSETS_ANTIBSR_EXT_MANIFEST_JSON' > "$ROOT/app/src/main/assets/antibsr_ext/manifest.json"
{
  "manifest_version": 2,
  "name": "AntiBSR 2.1 Firefox Core",
  "version": "2.1.0",
  "description": "100% Working GeckoView Container Cookies (FPI+Partitioned), Proxy Router, AdBlock & MP4 Sniffer",
  "browser_specific_settings": {
    "gecko": {
      "id": "antibsr21@rafi.pro"
    }
  },
  "permissions": [
    "<all_urls>",
    "cookies",
    "tabs",
    "proxy",
    "storage",
    "webRequest",
    "webRequestBlocking",
    "nativeMessaging",
    "geckoViewAddons"
  ],
  "background": {
    "scripts": ["background.js"]
  },
  "content_scripts": [
    {
      "matches": ["<all_urls>"],
      "js": ["content.js"],
      "run_at": "document_start"
    }
  ]
}
BK_EOF_APP_SRC_MAIN_ASSETS_ANTIBSR_EXT_MANIFEST_JSON

mkdir -p "$ROOT/app/src/main/java/com/rafi/antibsr21"
cat << 'BK_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR21_APPPATHS_JAVA' > "$ROOT/app/src/main/java/com/rafi/antibsr21/AppPaths.java"
package com.rafi.antibsr21;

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
        SharedPreferences sp = ctx.getSharedPreferences("ABSR_V21", Context.MODE_PRIVATE);
        String custom = sp.getString("path_workspace", DEFAULT_FOLDER).trim();
        File target = new File(custom.isEmpty() ? DEFAULT_FOLDER : custom);
        if (ensureWritable(target)) return target;
        File fb = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "AntiBSR_21");
        if (ensureWritable(fb)) return fb;
        File internal = new File(ctx.getExternalFilesDir(null), "AntiBSR_21");
        internal.mkdirs();
        return internal;
    }

    public static File getBackupDir(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences("ABSR_V21", Context.MODE_PRIVATE);
        String custom = sp.getString("path_backup", "").trim();
        File d = custom.isEmpty() ? new File(getWorkspaceDir(ctx), "Backups_2.1") : new File(custom);
        if (ensureWritable(d)) return d;
        File fb = new File(getWorkspaceDir(ctx), "Backups_2.1");
        fb.mkdirs();
        return fb;
    }

    public static String getDownloadSubDir(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences("ABSR_V21", Context.MODE_PRIVATE);
        String sub = sp.getString("path_download_sub", "AntiBSR_Downloads").trim();
        return sub.isEmpty() ? "AntiBSR_Downloads" : sub;
    }

    public static File getHotPatchFile(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences("ABSR_V21", Context.MODE_PRIVATE);
        String custom = sp.getString("path_hotpatch", "").trim();
        File f = custom.isEmpty() ? new File(getWorkspaceDir(ctx), "hotpatch_21.js") : new File(custom);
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
        File f = new File(getWorkspaceDir(ctx), "bug_report_21.txt");
        if (f.getParentFile() != null) f.getParentFile().mkdirs();
        return f;
    }

    public static String readHotPatchCode(Context ctx) {
        try {
            File f = getHotPatchFile(ctx);
            if (!f.exists() || f.length() > 250000) return "";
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
        "// 🦊 Anti BSR 2.1 (Firefox Engine) Hot-Patch File (hotpatch_21.js)\n" +
        "// DO NOT modify navigator.webdriver/Canvas/WebGL. Keep under 100 KB. Always end with return false;\n" +
        "try {\n  // Custom JS here\n} catch (e) {}\nreturn false;\n";
}
BK_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR21_APPPATHS_JAVA

mkdir -p "$ROOT/app/src/main/java/com/rafi/antibsr21"
cat << 'BK_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR21_BROWSERACTIVITY_JAVA' > "$ROOT/app/src/main/java/com/rafi/antibsr21/BrowserActivity.java"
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
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.OpenableColumns;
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

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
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

        setTaskDescription(new ActivityManager.TaskDescription("🦊 " + profile.optString("name", "Profile") + " • 2.1"));
        SessionManager.setPortMessageHandler(this::handleExtMessage);
        pushConfigToExt();

        activeSession = SessionManager.startOrGetSession(profile);
        if (activeSession.tabs.isEmpty()) {
            String startUrl = profile.optString("start_url", "https://x.com");
            if (startUrl.isEmpty()) startUrl = "https://x.com";
            createTab("Home", startUrl, true);
        } else {
            for (GeckoSession s : activeSession.tabs) {
                bindDelegates(s);
                if (!s.isOpen()) s.open(runtime);
            }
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
            cfg.put("adBlock", sp.getBoolean("global_adblock", false));
            cfg.put("forceDark", forceDarkLocal);
            cfg.put("globalScripts", ProfileStore.loadGlobalScripts(getApplicationContext()));
            cfg.put("aiProvider", sp.getString("ai_provider", "gemini"));
            cfg.put("aiKey", sp.getString("ai_key", ""));
            cfg.put("aiModel", sp.getString("ai_model", "gemini-2.0-flash"));
            cfg.put("aiUrl", sp.getString("ai_url", ""));
            cfg.put("bookmarklets", ProfileStore.loadBookmarklets(getApplicationContext()));
            cfg.put("hotPatchCode", AppPaths.readHotPatchCode(getApplicationContext()));
            SessionManager.setAndPostConfig(cfg);
        } catch (Exception ignored) {}
    }

    private void safeUi(Runnable r) {
        if (isFinishing() || isDestroyed()) return;
        runOnUiThread(() -> {
            if (!isFinishing() && !isDestroyed()) { try { r.run(); } catch (Exception ignored) {} }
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
            String hdr = m.optString("header", "");
            String jsn = m.optString("json", "[]");
            String tok = m.optString("authToken", ProfileStore.extractAuthTokenFromHeader(hdr));
            int cnt = m.optInt("count", 0);

            if (cnt == 0 || tok.isEmpty()) {
                JSONObject sq = CookieSqliteHelper.extractXCookiesFromGeckoSqlite(getApplicationContext(), pid);
                if (sq.optInt("count", 0) > 0) {
                    hdr = sq.optString("header", hdr);
                    jsn = sq.optString("json", jsn);
                    tok = sq.optString("authToken", tok);
                    cnt = sq.optInt("count", cnt);
                }
            }
            lastHeaderCookies = hdr;
            lastJsonCookies = jsn;
            if (!tok.isEmpty()) {
                try {
                    profile.put("auth_token", tok);
                    profile.put("cookies_header", lastHeaderCookies);
                    profile.put("cookies_json", lastJsonCookies);
                    JSONObject upd = new JSONObject().put("auth_token", tok).put("cookies_header", lastHeaderCookies).put("cookies_json", lastJsonCookies);
                    ProfileStore.updateProfileFields(getApplicationContext(), pid, upd);
                } catch (Exception ignored) {}
            }
            final int fCnt = cnt;
            final String fTok = tok;
            final boolean fullMode = sp.getBoolean("full_cookies_mode", false);
            safeUi(() -> {
                if (activeCookieEditText != null) {
                    if (!fullMode && !fTok.isEmpty()) activeCookieEditText.setText("auth_token=" + fTok + ";");
                    else activeCookieEditText.setText(lastHeaderCookies.isEmpty() ? lastJsonCookies : lastHeaderCookies);
                }
                Toast.makeText(this, fCnt > 0 ? ("🍪 " + fCnt + "টি কুকি / auth_token পাওয়া গেছে ✅") : "⚠️ কোনো কুকি পাওয়া যায়নি (আগে X লগইন করো)", Toast.LENGTH_SHORT).show();
            });
        } else if ("COOKIES_IMPORTED".equals(type)) {
            final int cnt = m.optInt("count", 0);
            safeUi(() -> {
                Toast.makeText(this, cnt > 0 ? ("🍪 " + cnt + "টি কুকি ইমপোর্ট সফল! X খুলছে... ✅") : "⚠️ কুকি ফরম্যাট চেক করো!", Toast.LENGTH_SHORT).show();
                if (cnt > 0 && activeSession != null && !activeSession.tabs.isEmpty()) {
                    activeSession.tabs.get(activeSession.activeTabIdx).loadUri("https://x.com/home");
                }
            });
        } else if ("COPY_TEXT".equals(type)) {
            final String lbl = m.optString("label", "Copied");
            final String txt = m.optString("text", "");
            safeUi(() -> copyClip(lbl, txt));
        } else if ("DOWNLOAD_URL".equals(type)) {
            final String u = m.optString("url", "");
            if (!u.isEmpty()) safeUi(() -> triggerSafeDownload(u));
        } else if ("BUG_SNAPSHOT".equals(type)) {
            ProfileStore.logBug(getApplicationContext(), "SNAPSHOT", profile.optString("name") + " | " + m.optString("url") + " | " + m.optString("note"));
        }
    }

    private void launchXVideoCard() {
        if (activeSession == null || activeSession.tabs.isEmpty()) return;
        activeSession.tabs.get(activeSession.activeTabIdx).loadUri(ProfileStore.BUILTIN_V2_BOOKMARKLET);
        Toast.makeText(this, "🎬 X Video Card চালু হয়েছে ✅", Toast.LENGTH_SHORT).show();
    }

    private void runBookmarkletDirect(String code) {
        if (activeSession == null || activeSession.tabs.isEmpty() || code == null) return;
        String trimmed = code.trim();
        if (trimmed.isEmpty()) return;
        activeSession.tabs.get(activeSession.activeTabIdx).loadUri(trimmed.startsWith("javascript:") ? trimmed : ("javascript:" + trimmed));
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
            req.setTitle(fname); req.setDescription("Anti BSR 2.1 Download");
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
        urlRow.setOrientation(LinearLayout.HORIZONTAL); urlRow.setGravity(Gravity.CENTER_VERTICAL);

        etUrl = new EditText(this);
        etUrl.setHint("Search or enter URL..."); etUrl.setTextColor(Color.WHITE); etUrl.setHintTextColor(Color.parseColor("#94A3B8"));
        etUrl.setTextSize(13); etUrl.setSingleLine(true); etUrl.setImeOptions(EditorInfo.IME_ACTION_GO);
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

        HorizontalScrollView sScr = new HorizontalScrollView(this);
        sScr.setHorizontalScrollBarEnabled(false); sScr.setPadding(0, dp(4), 0, dp(2));
        shortcutStrip = new LinearLayout(this); shortcutStrip.setOrientation(LinearLayout.HORIZONTAL);
        sScr.addView(shortcutStrip);

        HorizontalScrollView tScr = new HorizontalScrollView(this);
        tScr.setHorizontalScrollBarEnabled(false); tScr.setPadding(0, dp(3), 0, 0);
        tabStrip = new LinearLayout(this); tabStrip.setOrientation(LinearLayout.HORIZONTAL);
        tScr.addView(tabStrip);

        top.addView(urlRow); top.addView(progressBar); top.addView(sScr); top.addView(tScr);

        geckoView = new GeckoView(this);
        geckoView.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout bot = new LinearLayout(this);
        bot.setOrientation(LinearLayout.HORIZONTAL);
        bot.setBackgroundColor(Color.parseColor("#0B1324"));
        bot.setPadding(dp(5), dp(6), dp(5), dp(7));

        bot.addView(botBtn("◀", "#23324A", "#141E30", Color.WHITE, 0.7f, v -> {
            if (activeSession != null && !activeSession.tabs.isEmpty()) activeSession.tabs.get(activeSession.activeTabIdx).goBack();
        }));
        bot.addView(botBtn("🏠", "#1A332B", "#0E201A", Color.parseColor("#00E676"), 0.75f, v -> minimizeToHomeKeepingRunning()));
        bot.addView(botBtn("🎬 X Video Card", "#A855F7", "#6B21A8", Color.WHITE, 1.75f, v -> launchXVideoCard()));
        bot.addView(botBtn("🍪Vault", "#23324A", "#141E30", Color.parseColor("#FDE047"), 1.0f, v -> openIsolatedCookieVault("x")));
        bot.addView(botBtn("■Stop", "#E11D48", "#9F1239", Color.WHITE, 0.9f, v -> stopAndExitProfile()));

        root.addView(top); root.addView(geckoView); root.addView(bot);
        setContentView(root);

        bGo.setOnClickListener(v -> { feedback(v); navigateSmart(etUrl.getText().toString().trim()); });
        etUrl.setOnEditorActionListener((v, a, e) -> { bGo.performClick(); return true; });
        bMenu.setOnClickListener(v -> { feedback(v); showColorful3DMenu(); });
    }

    private void renderShortcuts() {
        if (shortcutStrip == null) return;
        shortcutStrip.removeAllViews();
        JSONArray bms = ProfileStore.loadBookmarks(this);
        for (int i = 0; i < bms.length(); i++) {
            final JSONObject o = bms.optJSONObject(i);
            if (o == null) continue;
            Button b = new Button(this);
            b.setText(o.optString("title")); b.setTextColor(Color.WHITE); b.setTextSize(10f); b.setAllCaps(false); b.setTypeface(null, Typeface.BOLD);
            b.setMinHeight(0); b.setMinimumHeight(0); b.setPadding(dp(8), dp(4), dp(8), dp(4));
            b.setBackground(btn3DBox("#19263D", "#0E1626", "#2B3D5B", 12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, dp(5), 0); b.setLayoutParams(lp);
            b.setOnClickListener(v -> { feedback(v); navigateSmart(o.optString("url")); });
            shortcutStrip.addView(b);
        }
        Button add = new Button(this);
        add.setText("＋Save"); add.setTextColor(Color.BLACK); add.setTextSize(10f); add.setAllCaps(false); add.setTypeface(null, Typeface.BOLD);
        add.setMinHeight(0); add.setMinimumHeight(0); add.setPadding(dp(8), dp(4), dp(8), dp(4));
        add.setBackground(btn3DBox("#34FA92", "#00C853", null, 12));
        add.setOnClickListener(v -> {
            feedback(v);
            if (activeSession == null || activeSession.tabs.isEmpty()) return;
            try {
                JSONArray arr = ProfileStore.loadBookmarks(this);
                arr.put(new JSONObject().put("title", "⭐ " + activeSession.tabTitles.get(activeSession.activeTabIdx)).put("url", activeSession.tabUrls.get(activeSession.activeTabIdx)));
                ProfileStore.saveBookmarks(this, arr); renderShortcuts();
                Toast.makeText(this, "⭐ বুকমার্ক সেভ হয়েছে ✅", Toast.LENGTH_SHORT).show();
            } catch (Exception ignored) {}
        });
        shortcutStrip.addView(add);
    }

    private void minimizeToHomeKeepingRunning() {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
    }

    private void stopAndExitProfile() {
        try { if (geckoView != null && geckoView.getSession() != null) geckoView.releaseSession(); } catch (Exception ignored) {}
        if (profile != null) SessionManager.stopProfile(this, profile.optString("id"));
        if (Build.VERSION.SDK_INT >= 21) finishAndRemoveTask();
        else finish();
    }

    private Button botBtn(String t, String topHex, String botHex, int txtColor, float weight, android.view.View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(t); b.setTextColor(txtColor); b.setTextSize(10.5f); b.setTypeface(null, Typeface.BOLD);
        b.setAllCaps(false); b.setMinHeight(0); b.setMinimumHeight(0); b.setSingleLine(true);
        b.setPadding(dp(2), dp(9), dp(2), dp(9));
        b.setBackground(btn3DBox(topHex, botHex, "#2D3F5E", 10));
        if (Build.VERSION.SDK_INT >= 21) b.setElevation(dp(4));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight);
        lp.setMargins(dp(2), 0, dp(2), 0); b.setLayoutParams(lp);
        b.setOnClickListener(v -> { feedback(v); click.onClick(v); });
        return b;
    }

    private void showColorful3DMenu() {
        if (activeSession == null || activeSession.tabs.isEmpty()) return;
        final GeckoSession s = activeSession.tabs.get(activeSession.activeTabIdx);
        final String curUrl = activeSession.tabUrls.get(activeSession.activeTabIdx);

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Color.parseColor("#070D19"));
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.setPadding(dp(12), dp(12), dp(12), dp(12));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(sv).create();

        Button bRef = new Button(this);
        bRef.setText("↻  REFRESH PAGE");
        bRef.setTextColor(Color.WHITE); bRef.setTextSize(13.5f); bRef.setTypeface(null, Typeface.BOLD);
        bRef.setBackground(btn3DBox("#F43F5E", "#BE123C", "#FDA4AF", 14));
        if (Build.VERSION.SDK_INT >= 21) bRef.setElevation(dp(6));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        rlp.setMargins(0, 0, 0, dp(10)); bRef.setLayoutParams(rlp);
        bRef.setOnClickListener(v -> { feedback(v); pushConfigToExt(); s.reload(); dlg.dismiss(); });
        lay.addView(bRef);

        lay.addView(menuCardRow(
            menuCard("▶ Forward", "#0EA5E9", "#0369A1", v -> { s.goForward(); dlg.dismiss(); }),
            menuCard("🎭 Change UA", "#8B5CF6", "#5B21B6", v -> { dlg.dismiss(); showQuickUaSwitcher(); })
        ));
        lay.addView(menuCardRow(
            menuCard("🔖 Bookmarklets", "#F59E0B", "#B45309", v -> { dlg.dismiss(); openQuickBookmarkletRunner(); }),
            menuCard("🕒 History", "#10B981", "#047857", v -> { dlg.dismiss(); showHistoryDialog(); })
        ));
        lay.addView(menuCardRow(
            menuCard("🔎 Find in Page", "#EC4899", "#9D174D", v -> { dlg.dismiss(); showFindInPage(); }),
            menuCard(forceDarkLocal ? "☀️ Day Mode" : "🌙 Night Mode", "#6366F1", "#3730A3", v -> { forceDarkLocal = !forceDarkLocal; pushConfigToExt(); s.reload(); dlg.dismiss(); })
        ));
        lay.addView(menuCardRow(
            menuCard("🔍 Page Zoom", "#14B8A6", "#0F766E", v -> { dlg.dismiss(); showZoomDialog(); }),
            menuCard("📤 Copy URL", "#3B82F6", "#1D4ED8", v -> { copyClip("URL", curUrl); dlg.dismiss(); })
        ));
        lay.addView(menuCardRow(
            menuCard("🛡️ BrowserScan", "#22C55E", "#15803D", v -> { s.loadUri("https://www.browserscan.net/"); dlg.dismiss(); }),
            menuCard("⚙️ about:config", "#64748B", "#334155", v -> { s.loadUri("about:config"); dlg.dismiss(); })
        ));
        lay.addView(menuCardRow(
            menuCard("🧹 Clear Profile", "#EA580C", "#9A3412", v -> {
                runtime.getStorageController().clearDataForSessionContext("absr_" + profile.optString("id"));
                try {
                    String newUa = ProfileStore.generateRandomFirefoxUA();
                    profile.put("fp_mode", "custom"); profile.put("ua", newUa);
                    ProfileStore.updateProfileFields(getApplicationContext(), profile.optString("id"), new JSONObject().put("fp_mode", "custom").put("ua", newUa));
                    s.getSettings().setUserAgentOverride(newUa);
                    SessionManager.postToExt(new JSONObject().put("cmd", "DEEP_CLEAR_X").put("profileId", profile.optString("id")));
                } catch (Exception ignored) {}
                Toast.makeText(this, "🧹 Deep Data Clear + Fresh UA ✅ (নতুন IP নিতে Airplane Mode ON/OFF দাও)", Toast.LENGTH_LONG).show();
                s.loadUri("https://x.com"); dlg.dismiss();
            }),
            menuCard("✕ Close Menu", "#334155", "#1E293B", v -> dlg.dismiss())
        ));

        sv.addView(lay);
        dlg.show();
    }

    private LinearLayout menuCardRow(View left, View right) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(8)); r.setLayoutParams(lp);
        r.addView(left); r.addView(right);
        return r;
    }

    private Button menuCard(String label, String topHex, String botHex, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(label); b.setTextColor(Color.WHITE); b.setTextSize(11.5f); b.setTypeface(null, Typeface.BOLD); b.setAllCaps(false);
        b.setMinHeight(0); b.setMinimumHeight(0); b.setPadding(dp(8), dp(12), dp(8), dp(12));
        b.setBackground(btn3DBox(topHex, botHex, "#44FFFFFF", 13));
        if (Build.VERSION.SDK_INT >= 21) b.setElevation(dp(4));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(3), 0, dp(3), 0); b.setLayoutParams(lp);
        b.setOnClickListener(v -> { feedback(v); click.onClick(v); });
        return b;
    }

    private void showFindInPage() {
        final EditText et = new EditText(this); et.setHint("Text to find...");
        new AlertDialog.Builder(this).setTitle("🔎 Find in Page").setView(et)
            .setPositiveButton("Find", (d, w) -> {
                String q = et.getText().toString().trim().replace("'", "");
                if (!q.isEmpty()) runBookmarkletDirect("javascript:window.find('" + q + "');");
            }).setNegativeButton("Cancel", null).show();
    }

    private void showZoomDialog() {
        String[] zs = {"85%", "100%", "115%", "130%"}; final String[] zv = {"0.85", "1", "1.15", "1.3"};
        new AlertDialog.Builder(this).setTitle("🔍 Zoom").setItems(zs, (d, w) ->
            runBookmarkletDirect("javascript:document.documentElement.style.zoom='" + zv[w] + "';")
        ).show();
    }

    private void openIsolatedCookieVault(String scope) {
        pushConfigToExt();
        JSONObject sq = CookieSqliteHelper.extractXCookiesFromGeckoSqlite(getApplicationContext(), profile.optString("id"));
        if (sq.optInt("count", 0) > 0) {
            lastHeaderCookies = sq.optString("header", lastHeaderCookies);
            lastJsonCookies = sq.optString("json", lastJsonCookies);
            String sqTok = sq.optString("authToken", "");
            if (!sqTok.isEmpty()) {
                try {
                    profile.put("auth_token", sqTok);
                    profile.put("cookies_header", lastHeaderCookies);
                    profile.put("cookies_json", lastJsonCookies);
                    ProfileStore.updateProfileFields(getApplicationContext(), profile.optString("id"),
                        new JSONObject().put("auth_token", sqTok).put("cookies_header", lastHeaderCookies).put("cookies_json", lastJsonCookies));
                } catch (Exception ignored) {}
            }
        }
        if (SessionManager.isPortReady()) {
            try { SessionManager.postToExt(new JSONObject().put("cmd", "EXPORT_COOKIES").put("scope", scope).put("profileId", profile.optString("id"))); } catch (Exception ignored) {}
        }

        ScrollView sv = new ScrollView(this);
        LinearLayout lay = new LinearLayout(this); lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(dp(14), dp(10), dp(14), dp(10));

        String u = profile.optString("x_user", ""), pw = profile.optString("x_pass", ""), em = profile.optString("x_email", "");
        final String tok = profile.optString("auth_token", ProfileStore.extractAuthTokenFromHeader(lastHeaderCookies));
        final String formattedTok = tok.isEmpty() ? "" : ("auth_token=" + tok + ";");
        final boolean fullMode = sp.getBoolean("full_cookies_mode", false);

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
        activeCookieEditText = et;
        et.setHint("Paste auth_token=...; or JSON...");
        et.setText((!fullMode && !formattedTok.isEmpty()) ? formattedTok : (lastHeaderCookies.isEmpty() ? lastJsonCookies : lastHeaderCookies));
        et.setMinLines(4); et.setTextSize(11f);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        bTok.setOnClickListener(v -> { feedback(v); et.setText(formattedTok); copyClip("auth_token", formattedTok); });
        bHdr.setOnClickListener(v -> { feedback(v); et.setText(lastHeaderCookies); copyClip("Full Cookies", lastHeaderCookies); });
        bJsn.setOnClickListener(v -> { feedback(v); et.setText(lastJsonCookies); copyClip("JSON Cookies", lastJsonCookies); });

        lay.addView(row); lay.addView(et); sv.addView(lay);

        new AlertDialog.Builder(this)
            .setTitle("🍪 Cookie Vault (" + (fullMode ? "Full Mode" : "Auth Token Mode") + ")")
            .setView(sv)
            .setPositiveButton("Import & Login X", (d, w) -> {
                String raw = et.getText().toString().trim(); activeCookieEditText = null;
                if (raw.isEmpty()) return;
                try { SessionManager.postToExt(new JSONObject().put("cmd", "IMPORT_COOKIES").put("data", raw).put("profileId", profile.optString("id"))); } catch (Exception ignored) {}
            })
            .setNegativeButton("Close", (d, w) -> activeCookieEditText = null)
            .setOnDismissListener(d -> activeCookieEditText = null)
            .show();
    }

    private LinearLayout miniCopyStrip(final String lbl, String disp, final String val) {
        LinearLayout r = new LinearLayout(this); r.setOrientation(LinearLayout.HORIZONTAL); r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(7), dp(4), dp(5), dp(4)); r.setBackground(btn3DBox("#1B2840", "#111A2B", "#23324A", 8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(4)); r.setLayoutParams(lp);
        TextView tv = new TextView(this); tv.setText(lbl + ": " + disp); tv.setTextColor(Color.WHITE); tv.setTextSize(11); tv.setSingleLine(true);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Button b = new Button(this); b.setText("📋"); b.setTextSize(11); b.setMinHeight(0); b.setMinimumHeight(0); b.setPadding(dp(8), dp(3), dp(8), dp(3));
        b.setBackground(btn3DBox("#34FA92", "#00C853", null, 7));
        b.setOnClickListener(v -> { feedback(v); copyClip(lbl, val); });
        r.addView(tv); r.addView(b); return r;
    }

    private void showQuickUaSwitcher() {
        String[] opts = {"🎲 Rotate Fresh Updated Firefox UA", "🔄 Rotate + Deep Clear X Session", "🖥️ Toggle Desktop Mode", "✏️ Custom Firefox UA"};
        new AlertDialog.Builder(this).setTitle("🎭 UA Switcher").setItems(opts, (d, w) -> {
            if (activeSession == null || activeSession.tabs.isEmpty()) return;
            GeckoSession s = activeSession.tabs.get(activeSession.activeTabIdx);
            try {
                if (w == 0) {
                    String ua = ProfileStore.generateRandomFirefoxUA();
                    profile.put("fp_mode", "custom"); profile.put("ua", ua);
                    ProfileStore.updateProfileFields(getApplicationContext(), profile.optString("id"), new JSONObject().put("fp_mode", "custom").put("ua", ua));
                    s.getSettings().setUserAgentOverride(ua); s.reload(); Toast.makeText(this, "🎲 UA Changed ✅", Toast.LENGTH_SHORT).show();
                } else if (w == 1) {
                    String ua2 = ProfileStore.generateRandomFirefoxUA();
                    profile.put("fp_mode", "custom"); profile.put("ua", ua2);
                    ProfileStore.updateProfileFields(getApplicationContext(), profile.optString("id"), new JSONObject().put("fp_mode", "custom").put("ua", ua2));
                    s.getSettings().setUserAgentOverride(ua2);
                    runtime.getStorageController().clearDataForSessionContext("absr_" + profile.optString("id"));
                    SessionManager.postToExt(new JSONObject().put("cmd", "DEEP_CLEAR_X").put("profileId", profile.optString("id")));
                    s.loadUri("https://x.com/i/flow/login");
                    Toast.makeText(this, "🧹 Deep Cleared + Fresh Firefox UA ✅", Toast.LENGTH_LONG).show();
                } else if (w == 2) {
                    activeSession.desktopMode = !activeSession.desktopMode;
                    s.getSettings().setUserAgentMode(activeSession.desktopMode ? GeckoSessionSettings.USER_AGENT_MODE_DESKTOP : GeckoSessionSettings.USER_AGENT_MODE_MOBILE);
                    s.reload();
                } else if (w == 3) {
                    final EditText et = new EditText(this); et.setText(profile.optString("ua", ProfileStore.generateRandomFirefoxUA()));
                    new AlertDialog.Builder(this).setTitle("Custom UA").setView(et).setPositiveButton("Apply", (d2, w2) -> {
                        String u = et.getText().toString().trim();
                        if (!u.isEmpty()) {
                            try { profile.put("fp_mode", "custom"); profile.put("ua", u); ProfileStore.updateProfileFields(getApplicationContext(), profile.optString("id"), new JSONObject().put("fp_mode", "custom").put("ua", u)); s.getSettings().setUserAgentOverride(u); s.reload(); } catch (Exception ignored) {}
                        }
                    }).setNegativeButton("Cancel", null).show();
                }
            } catch (Exception ignored) {}
        }).show();
    }

    private void showHistoryDialog() {
        final JSONArray hist = ProfileStore.loadHistory(this);
        if (hist.length() == 0) { Toast.makeText(this, "No history yet", Toast.LENGTH_SHORT).show(); return; }
        String[] labels = new String[hist.length()];
        for (int i = 0; i < hist.length(); i++) { JSONObject o = hist.optJSONObject(i); labels[i] = o.optString("time") + " • " + o.optString("title"); }
        new AlertDialog.Builder(this).setTitle("🕒 History").setItems(labels, (d, w) -> {
            if (activeSession != null && !activeSession.tabs.isEmpty()) activeSession.tabs.get(activeSession.activeTabIdx).loadUri(hist.optJSONObject(w).optString("url"));
        }).setNegativeButton("Close", null).show();
    }

    private void openQuickBookmarkletRunner() {
        final JSONArray bms = ProfileStore.loadBookmarklets(getApplicationContext());
        String[] names = new String[bms.length()];
        for (int i = 0; i < bms.length(); i++) names[i] = "▶ " + bms.optJSONObject(i).optString("name");
        new AlertDialog.Builder(this).setTitle("🔖 Run Bookmarklet").setItems(names, (d, w) -> runBookmarkletDirect(bms.optJSONObject(w).optString("code"))).setNegativeButton("Close", null).show();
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
        activeSession.tabs.add(s); activeSession.tabTitles.add(title);
        activeSession.tabUrls.add(url != null ? url : "about:blank"); activeSession.tabCanGoBack.add(false);
        switchTab(activeSession.tabs.size() - 1);
        if (loadNow && url != null && !url.isEmpty()) s.loadUri(url);
        return s;
    }

    private void bindDelegates(final GeckoSession s) {
        s.setProgressDelegate(new GeckoSession.ProgressDelegate() {
            @Override public void onPageStart(GeckoSession session, String u) {
                if (u != null && u.startsWith("javascript:")) return;
                int i = activeSession.tabs.indexOf(session);
                if (i >= 0) activeSession.tabUrls.set(i, u);
                if (i == activeSession.activeTabIdx) safeUi(() -> { etUrl.setText(u); progressBar.setProgress(15); });
            }
            @Override public void onProgressChange(GeckoSession session, int progress) {
                if (activeSession.tabs.indexOf(session) == activeSession.activeTabIdx) safeUi(() -> progressBar.setProgress(progress >= 100 ? 0 : progress));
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
        s.setNavigationDelegate(new GeckoSession.NavigationDelegate() {
            @Override public void onCanGoBack(GeckoSession session, boolean canGoBack) {
                int i = activeSession.tabs.indexOf(session);
                if (i >= 0 && i < activeSession.tabCanGoBack.size()) activeSession.tabCanGoBack.set(i, canGoBack);
            }
            @Override public GeckoResult<GeckoSession> onNewSession(GeckoSession session, final String uri) {
                final GeckoResult<GeckoSession> res = new GeckoResult<>();
                safeUi(() -> res.complete(createTab("New Tab", uri, false)));
                return res;
            }
            @Override public GeckoResult<AllowOrDeny> onLoadRequest(GeckoSession session, LoadRequest req) {
                if (req.uri != null && (req.uri.startsWith("intent://") || req.uri.startsWith("twitter://"))) return GeckoResult.fromValue(AllowOrDeny.DENY);
                return GeckoResult.fromValue(AllowOrDeny.ALLOW);
            }
        });
        s.setPermissionDelegate(new GeckoSession.PermissionDelegate() {
            @Override public void onAndroidPermissionsRequest(GeckoSession session, String[] permissions, Callback callback) {
                if (Build.VERSION.SDK_INT >= 23 && permissions != null && permissions.length > 0) {
                    List<String> missing = new ArrayList<>();
                    for (String perm : permissions) if (checkSelfPermission(perm) != PackageManager.PERMISSION_GRANTED) missing.add(perm);
                    if (!missing.isEmpty()) { pendingPermCallback = callback; requestPermissions(missing.toArray(new String[0]), REQ_RUNTIME_PERM); return; }
                }
                callback.grant();
            }
            @Override public GeckoResult<Integer> onContentPermissionRequest(GeckoSession session, ContentPermission perm) { return GeckoResult.fromValue(ContentPermission.VALUE_ALLOW); }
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
                    String[] labels = new String[flat.size()]; int checkedIdx = -1;
                    for (int i = 0; i < flat.size(); i++) { labels[i] = flat.get(i).label != null ? flat.get(i).label : ""; if (flat.get(i).selected) checkedIdx = i; }
                    AlertDialog.Builder ab = new AlertDialog.Builder(BrowserActivity.this);
                    if (prompt.title != null && !prompt.title.isEmpty()) ab.setTitle(prompt.title);
                    ab.setSingleChoiceItems(labels, checkedIdx, (dialog, which) -> { res.complete(prompt.confirm(flat.get(which))); dialog.dismiss(); });
                    ab.setOnCancelListener(dialog -> res.complete(prompt.dismiss()));
                    ab.setNegativeButton("Cancel", (dialog, which) -> res.complete(prompt.dismiss()));
                    ab.show();
                });
                return res;
            }
            @Override public GeckoResult<PromptResponse> onAlertPrompt(GeckoSession session, final AlertPrompt prompt) {
                final GeckoResult<PromptResponse> res = new GeckoResult<>();
                safeUi(() -> new AlertDialog.Builder(BrowserActivity.this).setTitle(prompt.title != null ? prompt.title : "Alert").setMessage(prompt.message != null ? prompt.message : "").setPositiveButton("OK", (d, w) -> res.complete(prompt.dismiss())).setOnCancelListener(d -> res.complete(prompt.dismiss())).show());
                return res;
            }
            @Override public GeckoResult<PromptResponse> onButtonPrompt(GeckoSession session, final ButtonPrompt prompt) {
                final GeckoResult<PromptResponse> res = new GeckoResult<>();
                safeUi(() -> new AlertDialog.Builder(BrowserActivity.this).setTitle(prompt.title != null ? prompt.title : "Confirm").setMessage(prompt.message != null ? prompt.message : "").setPositiveButton("OK", (d, w) -> res.complete(prompt.confirm(ButtonPrompt.Type.POSITIVE))).setNegativeButton("Cancel", (d, w) -> res.complete(prompt.confirm(ButtonPrompt.Type.NEGATIVE))).setOnCancelListener(d -> res.complete(prompt.dismiss())).show());
                return res;
            }
            @Override public GeckoResult<PromptResponse> onTextPrompt(GeckoSession session, final TextPrompt prompt) {
                final GeckoResult<PromptResponse> res = new GeckoResult<>();
                safeUi(() -> {
                    final EditText et = new EditText(BrowserActivity.this); if (prompt.defaultValue != null) et.setText(prompt.defaultValue);
                    new AlertDialog.Builder(BrowserActivity.this).setTitle(prompt.title != null ? prompt.title : "Input").setMessage(prompt.message != null ? prompt.message : "").setView(et).setPositiveButton("OK", (d, w) -> res.complete(prompt.confirm(et.getText().toString()))).setNegativeButton("Cancel", (d, w) -> res.complete(prompt.dismiss())).setOnCancelListener(d -> res.complete(prompt.dismiss())).show();
                });
                return res;
            }
            @Override public GeckoResult<PromptResponse> onDateTimePrompt(GeckoSession session, final DateTimePrompt prompt) {
                final GeckoResult<PromptResponse> res = new GeckoResult<>();
                safeUi(() -> {
                    Calendar cal = Calendar.getInstance();
                    DatePickerDialog dp = new DatePickerDialog(BrowserActivity.this, (view, y, m, d) -> res.complete(prompt.confirm(String.format("%04d-%02d-%02d", y, m + 1, d))), cal.get(Calendar.YEAR) - 22, cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
                    dp.setOnCancelListener(dialog -> res.complete(prompt.dismiss())); dp.show();
                });
                return res;
            }
            @Override public GeckoResult<PromptResponse> onFilePrompt(GeckoSession session, FilePrompt prompt) {
                pendingFilePrompt = prompt;
                pendingFileResult = new GeckoResult<>();
                Intent in = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                in.addCategory(Intent.CATEGORY_OPENABLE);
                in.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                in.setType("*/*");
                startActivityForResult(Intent.createChooser(in, "Select Media / File"), REQ_FILE_UPLOAD);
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

    private Uri copyUriToTempFile(Uri src) {
        try {
            String fname = "upload_" + System.currentTimeMillis();
            Cursor c = getContentResolver().query(src, null, null, null, null);
            if (c != null) {
                if (c.moveToFirst()) {
                    int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (idx >= 0 && c.getString(idx) != null) fname = c.getString(idx).replaceAll("[^a-zA-Z0-9._-]", "_");
                }
                c.close();
            }
            File dir = new File(getCacheDir(), "uploads");
            if (!dir.exists()) dir.mkdirs();
            File dst = new File(dir, fname);
            InputStream is = getContentResolver().openInputStream(src);
            if (is == null) return src;
            FileOutputStream fos = new FileOutputStream(dst);
            byte[] buf = new byte[8192]; int n;
            while ((n = is.read(buf)) > 0) fos.write(buf, 0, n);
            fos.close(); is.close();
            return Uri.fromFile(dst);
        } catch (Exception e) {
            return src;
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_FILE_UPLOAD && pendingFileResult != null && pendingFilePrompt != null) {
            if (res == RESULT_OK && data != null && data.getData() != null) {
                Uri safeUri = copyUriToTempFile(data.getData());
                pendingFileResult.complete(pendingFilePrompt.confirm(this, safeUri));
            } else {
                pendingFileResult.complete(pendingFilePrompt.dismiss());
            }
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
            final int ti = i; boolean act = (i == activeSession.activeTabIdx);
            LinearLayout pill = new LinearLayout(this); pill.setOrientation(LinearLayout.HORIZONTAL);
            pill.setBackground(btn3DBox(act ? "#24344D" : "#0D1524", act ? "#152033" : "#070D19", act ? "#00E5FF" : "#23324A", 9));
            pill.setPadding(dp(9), dp(4), dp(7), dp(4));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, dp(5), 0); pill.setLayoutParams(lp);
            TextView t = new TextView(this); t.setText(activeSession.tabTitles.get(i)); t.setTextColor(act ? Color.WHITE : Color.parseColor("#94A3B8")); t.setTextSize(10.5f);
            t.setOnClickListener(v -> { feedback(v); switchTab(ti); });
            TextView x = new TextView(this); x.setText("  ✕"); x.setTextColor(Color.parseColor("#EF4444")); x.setTextSize(10.5f);
            x.setOnClickListener(v -> { feedback(v); closeTab(ti); });
            pill.addView(t); pill.addView(x); tabStrip.addView(pill);
        }
        Button add = new Button(this); add.setText("+"); add.setTextColor(Color.BLACK); add.setTextSize(12); add.setTypeface(null, Typeface.BOLD);
        add.setMinHeight(0); add.setMinimumHeight(0); add.setPadding(dp(10), dp(3), dp(10), dp(3));
        add.setBackground(btn3DBox("#00E5FF", "#0284C7", null, 9));
        add.setOnClickListener(v -> { feedback(v); createTab("Google", "https://www.google.com", true); });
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
            if (idx < activeSession.tabCanGoBack.size() && activeSession.tabCanGoBack.get(idx)) {
                activeSession.tabs.get(idx).goBack(); return;
            }
        }
        long now = System.currentTimeMillis();
        if (now - lastBackPressMs < 2000) minimizeToHomeKeepingRunning();
        else { lastBackPressMs = now; Toast.makeText(this, "◀ আবার Back চাপলে Home-এ যাবে", Toast.LENGTH_SHORT).show(); }
    }

    @Override
    protected void onDestroy() {
        try { if (geckoView != null && geckoView.getSession() != null) geckoView.releaseSession(); } catch (Exception ignored) {}
        super.onDestroy();
    }
}
BK_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR21_BROWSERACTIVITY_JAVA

mkdir -p "$ROOT/app/src/main/java/com/rafi/antibsr21"
cat << 'BK_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR21_COOKIESQLITEHELPER_JAVA' > "$ROOT/app/src/main/java/com/rafi/antibsr21/CookieSqliteHelper.java"
package com.rafi.antibsr21;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

public class CookieSqliteHelper {

    public static JSONObject extractXCookiesFromGeckoSqlite(Context ctx, String profileId) {
        JSONObject result = new JSONObject();
        try {
            File dbFile = findCookiesSqlite(ctx.getFilesDir());
            if (dbFile == null || !dbFile.exists()) dbFile = findCookiesSqlite(ctx.getDataDir());
            if (dbFile == null || !dbFile.exists()) return result;

            SQLiteDatabase db = SQLiteDatabase.openDatabase(dbFile.getAbsolutePath(), null, SQLiteDatabase.OPEN_READONLY);
            String sql = "SELECT name, value, host, path, expiry, isSecure, isHttpOnly, originAttributes FROM moz_cookies WHERE host LIKE '%x.com%' OR host LIKE '%twitter.com%'";
            Cursor c = db.rawQuery(sql, null);
            String ctxTag = (profileId != null && !profileId.isEmpty()) ? ("absr_" + profileId) : "";

            Map<String, JSONObject> matched = new LinkedHashMap<>();
            Map<String, JSONObject> fallback = new LinkedHashMap<>();

            while (c.moveToNext()) {
                String name = c.getString(0);
                String val = c.getString(1);
                String host = c.getString(2);
                String path = c.getString(3);
                long exp = c.getLong(4);
                boolean sec = c.getInt(5) == 1;
                boolean http = c.getInt(6) == 1;
                String oa = c.isNull(7) ? "" : c.getString(7);

                JSONObject obj = new JSONObject();
                obj.put("name", name);
                obj.put("value", val);
                obj.put("domain", host);
                obj.put("path", path != null ? path : "/");
                obj.put("expirationDate", exp);
                obj.put("secure", sec);
                obj.put("httpOnly", http);

                if (!ctxTag.isEmpty() && oa.contains(ctxTag)) matched.put(name + "|" + host, obj);
                else fallback.put(name + "|" + host, obj);
            }
            c.close();
            db.close();

            Map<String, JSONObject> map = !matched.isEmpty() ? matched : fallback;
            if (map.isEmpty()) return result;

            StringBuilder hdr = new StringBuilder();
            JSONArray jsonArr = new JSONArray();
            String authToken = "";
            for (JSONObject o : map.values()) {
                String k = o.optString("name"), v = o.optString("value");
                if (hdr.length() > 0) hdr.append("; ");
                hdr.append(k).append("=").append(v);
                if ("auth_token".equals(k) && !v.isEmpty()) authToken = v;
                jsonArr.put(o);
            }
            result.put("count", map.size());
            result.put("authToken", authToken);
            result.put("header", hdr.toString());
            result.put("json", jsonArr.toString(2));
        } catch (Exception e) {
            ProfileStore.logBug(ctx, "SQLITE_CK_ERR", e.toString());
        }
        return result;
    }

    private static File findCookiesSqlite(File dir) {
        if (dir == null || !dir.exists() || !dir.isDirectory()) return null;
        File[] list = dir.listFiles();
        if (list == null) return null;
        for (File f : list) {
            if (f.isFile() && "cookies.sqlite".equals(f.getName())) return f;
            if (f.isDirectory()) {
                File sub = findCookiesSqlite(f);
                if (sub != null) return sub;
            }
        }
        return null;
    }
}
BK_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR21_COOKIESQLITEHELPER_JAVA

mkdir -p "$ROOT/app/src/main/java/com/rafi/antibsr21"
cat << 'BK_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR21_IDENTITYGENERATOR_JAVA' > "$ROOT/app/src/main/java/com/rafi/antibsr21/IdentityGenerator.java"
package com.rafi.antibsr21;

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

    // Built-in Unlimited Instant Offline AI Identity Generator (Zero External API Required!)
    public static JSONObject generateOfflineIdentity() {
        JSONObject res = new JSONObject();
        Random r = new Random();
        try {
            String fn = FIRST[r.nextInt(FIRST.length)];
            String ln = LAST[r.nextInt(LAST.length)];
            String uname = (fn + ln + (100 + r.nextInt(8999))).toLowerCase();
            if (uname.length() > 14) uname = uname.substring(0, 14);
            int yr = 1990 + r.nextInt(13), mn = r.nextInt(12), dy = 1 + r.nextInt(28);
            res.put("name", fn + " " + ln);
            res.put("x_user", uname);
            res.put("x_email", uname + "@duck.com");
            res.put("x_pass", fn.substring(0, 2) + "#" + (100000 + r.nextInt(899999)) + ln.substring(0, 2).toLowerCase() + "!");
            res.put("dob", dy + " " + MONTHS[mn] + " " + yr);
            res.put("source", "Offline AI");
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
BK_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR21_IDENTITYGENERATOR_JAVA

mkdir -p "$ROOT/app/src/main/java/com/rafi/antibsr21"
cat << 'BK_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR21_MAINACTIVITY_JAVA' > "$ROOT/app/src/main/java/com/rafi/antibsr21/MainActivity.java"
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
BK_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR21_MAINACTIVITY_JAVA

mkdir -p "$ROOT/app/src/main/java/com/rafi/antibsr21"
cat << 'BK_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR21_PROFILESTORE_JAVA' > "$ROOT/app/src/main/java/com/rafi/antibsr21/ProfileStore.java"
package com.rafi.antibsr21;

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

    public static final String BUILTIN_V2_BOOKMARKLET = "javascript:(()=>{if(window._x2)return _x2.style.display='';let R=/card:\\/\\/\\d{15,22}/,D=document,q=s=>D.querySelector(s),ls=localStorage,v=[];try{v=JSON.parse(ls._xv2||'[]')}catch(e){}let c=v[0]||'',a=0,pn=0,lg=[],dr=0,mv=0,ox,oy,st=(m,e)=>{_s2.textContent=m;_s2.style.color=e?'#f55':'#0f8';lg.unshift(m)},add=u=>{if(R.test(u)){c=u;v=[...new Set([u,...v])].slice(0,8);ls._xv2=JSON.stringify(v);_i2.value=u;_v2.innerHTML=v.map(x=>'<option>'+x+'</option>').join('');st('OK:'+u)}},fb=()=>{let f='';D.querySelectorAll('article,div').forEach(e=>{if(!f)for(let k in e)if(k[2]=='r')try{let m=JSON.stringify(e[k]).match(R);if(m)f=m[0]}catch(x){}});return f||(D.body.innerHTML.match(R)||[])[0]||''},oJ=JSON.stringify;JSON.stringify=function(x){if(a&&c&&x?.variables&&'tweet_text'in x.variables){x.variables.card_uri=c;a=0;st('HOOK:'+c)}return oJ.apply(this,arguments)};let oF=fetch;fetch=function(u,o){return oF.call(this,u,o).then(r=>{r.clone().text().then(t=>{let m=t.match(R);if(m)add(m[0]);if(t.includes('create_tweet')){let ok=t.includes('\"card\":');st(ok?'SUCCESS!':'No Preview',!ok);if(ok&&pn){pn=0;setTimeout(()=>{q('[data-testid=caret]')?.click();setTimeout(()=>[...D.querySelectorAll('[role=menuitem]')].find(e=>/Pin/i.test(e.textContent))?.click(),400)},1400)}}}).catch(()=>{});return r})};D.body.insertAdjacentHTML('beforeend','<div id=_x2 style=\"position:fixed;top:50px;left:8px;z-index:999999;touch-action:none\"><style>#_x2 *{box-sizing:border-box;font:12px sans-serif}#_p2{width:182px;background:#0d1117;color:#fff;border:1px solid #30363d;padding:6px;border-radius:9px;margin-top:4px}#_p2 input,#_p2 textarea,#_p2 select{width:100%;background:#161b22;color:#fff;border:1px solid #333;border-radius:4px;padding:4px;margin-top:3px}#_p2 textarea{height:42px;resize:none}#_p2 button{border:0;border-radius:4px;color:#fff;padding:4px;font-weight:700}.t2{padding:5px 9px;border-radius:14px;font-weight:700}.f2{display:flex;gap:3px}</style><b id=_h2 class=t2 style=\"background:linear-gradient(135deg,#1d9bf0,#00ba7c);color:#fff\">🚀V2</b> <b id=_c2 class=t2 style=\"background:#222;color:#f55\">✕</b><div id=_p2><div class=f2><button id=_r2 style=\"flex:1;background:#1f6feb\">↻Reload</button><button id=_g2 style=\"background:#333\">?</button><button id=_xr2 style=\"background:#333;color:#1d9bf0\">XRay</button><button id=_l2b style=\"background:#333;color:#f2cc60\">Log</button></div><div id=_d2 style=\"display:none;font-size:11px;color:#ccc;margin-top:3px\">1.Link দিয়ে Get/XRay দিন<br>2.AUTO POST চাপুন</div><div class=f2 style=\"margin-top:3px\"><input id=_u2 placeholder=\"Ads Link\" style=\"margin:0\"><button id=_f2 style=\"background:#238636\">Get</button></div><select id=_v2></select><input id=_i2 value=\"'+c+'\" placeholder=\"card://\" style=\"color:#0f8\"><textarea id=_t2 maxlength=180 placeholder=\"Caption\"></textarea><div style=\"display:flex;justify-content:space-between;align-items:center;margin:3px 0;color:#888\"><span id=_n2>0/180</span><label><input type=checkbox id=_k2 style=\"width:auto;margin:0\">Pin</label></div><button id=_o2 style=\"width:100%;background:#00ba7c\">AUTO POST</button><div id=_s2 style=\"color:#f2cc60;word-break:break-all;margin-top:3px\"></div></div></div>');_v2.innerHTML=v.length?v.map(x=>'<option>'+x).join(''):'<option>Vault(0)';_h2.onpointerdown=e=>{dr=1;mv=0;ox=e.clientX-_x2.offsetLeft;oy=e.clientY-_x2.offsetTop};D.onpointermove=e=>{if(dr){mv=1;_x2.style.left=Math.min(innerWidth-70,Math.max(4,e.clientX-ox))+'px';_x2.style.top=Math.min(innerHeight-40,Math.max(4,e.clientY-oy))+'px'}};D.onpointerup=()=>dr=0;_h2.onclick=()=>{if(!mv)_p2.style.display=_p2.style.display=='none'?'':'none'};_c2.onclick=()=>_x2.style.display='none';_r2.onclick=()=>location.reload();_g2.onclick=()=>_d2.style.display=_d2.style.display=='none'?'':'none';_v2.onchange=e=>{if(e.target.value[0]=='c')c=_i2.value=e.target.value};_i2.oninput=e=>c=e.target.value.trim();_t2.oninput=e=>_n2.textContent=e.target.value.length+'/180';_xr2.onclick=()=>{let m=fb();m?(add(m),st('XRay:'+m)):st('0 cards',1)};_l2b.onclick=()=>{navigator.clipboard?.writeText('V2:\\n'+lg.join('\\n'));st('Copied!')};_f2.onclick=async()=>{let u=_u2.value.trim()||location.href,m=u.match(R);if(m)return add(m[0]);let id=(u.match(/status\\/(\\d{15,22})/)||[])[1];if(!id)return st('Bad Link',1);st('API...');try{let r=await oF('https://cdn.syndication.twimg.com/tweet-result?id='+id+'&lang=en'),cm=(await r.text()).match(R);if(cm)return add(cm[0])}catch(e){}st('Open link & XRay',1)};_o2.onclick=()=>{let t=_t2.value;if(!R.test(c))return st('No card://',1);a=1;pn=_k2.checked?1:0;_p2.style.display='none';if(t.length>0&&t.length<178)t+='\\u200B\\u200C';let n=0,iv=setInterval(()=>{let x=q('[data-testid=\"tweetTextarea_0\"],[role=textbox]');if(x){clearInterval(iv);x.focus();if(t)D.execCommand('insertText',false,t);setTimeout(()=>q('[data-testid*=\"tweetButton\"]')?.click(),450)}else{if(n==0||n==5)q('[data-testid*=Tweet_Button],a[href=\"/compose/post\"]')?.click();if(++n>12)clearInterval(iv)}},250)};let dm=fb();if(dm&&!c)add(dm)})();";

    private static final String[] ANDROID_VERS = {"12", "13", "14", "15", "16"};
    private static final String[] FIREFOX_VERS = {
        "132.0", "132.0.1", "133.0", "133.0.1", "134.0", "134.0.1", "135.0", "135.0.1", "136.0"
    };

    public static File getInternalRoot(Context ctx) {
        File dir = new File(ctx.getFilesDir(), "antibsr_v21_db");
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

    public static String generateAuthenticNativeUA() {
        String realAnd = Build.VERSION.RELEASE != null ? Build.VERSION.RELEASE : "14";
        return "Mozilla/5.0 (Android " + realAnd + "; Mobile; rv:134.0) Gecko/134.0 Firefox/134.0";
    }

    public static String generateRandomFirefoxUA() {
        Random r = new Random();
        String a = ANDROID_VERS[r.nextInt(ANDROID_VERS.length)];
        String ff = FIREFOX_VERS[r.nextInt(FIREFOX_VERS.length)];
        String rv = ff.contains(".") ? ff.substring(0, ff.indexOf(".") + 2) : ff;
        return "Mozilla/5.0 (Android " + a + "; Mobile; rv:" + rv + ") Gecko/" + rv + " Firefox/" + ff;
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
    
    public static JSONArray loadGlobalScripts(Context ctx) {
        return loadArray(new File(getInternalRoot(ctx), "global_scripts.json"));
    }
    public static void saveGlobalScripts(Context ctx, JSONArray arr) {
        saveArray(new File(getInternalRoot(ctx), "global_scripts.json"), arr);
    }

    public static JSONArray loadTrash(Context ctx) { return loadArray(new File(getInternalRoot(ctx), "trash.json")); }
    public static void saveTrash(Context ctx, JSONArray arr) { saveArray(new File(getInternalRoot(ctx), "trash.json"), arr); }

    public static JSONArray loadBookmarks(Context ctx) {
        File f = new File(getInternalRoot(ctx), "bookmarks.json");
        JSONArray arr = loadArray(f);
        if (arr.length() == 0) {
            try {
                arr.put(new JSONObject().put("title", "📢 X Ads Manager").put("url", "https://ads.x.com/"));
                arr.put(new JSONObject().put("title", "𝕏 Home").put("url", "https://x.com/home"));
                arr.put(new JSONObject().put("title", "✍️ Compose Post").put("url", "https://x.com/compose/post"));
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
                arr.put(new JSONObject().put("name", "🚀 V2 X-Card Poster (Default)").put("code", BUILTIN_V2_BOOKMARKLET));
                arr.put(new JSONObject().put("name", "Scroll Bottom Fast").put("code", "javascript:window.scrollTo(0,document.body.scrollHeight);"));
                arr.put(new JSONObject().put("name", "Copy Current URL").put("code", "javascript:navigator.clipboard.writeText(location.href);alert('Copied!');"));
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

    public static void recordProfileExit(Context ctx, String profileId) {
        SharedPreferences sp = ctx.getSharedPreferences("ABSR_V21", Context.MODE_PRIVATE);
        sp.edit().putInt("unsynced_exits", sp.getInt("unsynced_exits", 0) + 1).apply();
    }
    public static int getUnsyncedExits(Context ctx) { return ctx.getSharedPreferences("ABSR_V21", Context.MODE_PRIVATE).getInt("unsynced_exits", 0); }
    public static int getBackupGuardLimit(Context ctx) { return ctx.getSharedPreferences("ABSR_V21", Context.MODE_PRIVATE).getInt("backup_guard_limit", 5); }
    public static void resetUnsyncedExits(Context ctx) { ctx.getSharedPreferences("ABSR_V21", Context.MODE_PRIVATE).edit().putInt("unsynced_exits", 0).apply(); }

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
                boolean ra = SessionManager.isRunning(a.optString("id")), rb = SessionManager.isRunning(b.optString("id"));
                if (ra != rb) return ra ? -1 : 1;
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

    public static int applyMasterGlobalToAll(Context ctx, String fpMode, boolean dockOn, String startUrl, boolean desktop) {
        JSONArray arr = loadProfiles(ctx);
        for (int i = 0; i < arr.length(); i++) {
            try {
                JSONObject o = arr.getJSONObject(i);
                o.put("fp_mode", fpMode);
                o.put("ua", "custom".equals(fpMode) ? generateRandomFirefoxUA() : generateAuthenticNativeUA());
                o.put("dock_on", dockOn);
                if (startUrl != null && !startUrl.isEmpty()) o.put("start_url", startUrl);
                o.put("desktop", desktop);
                arr.put(i, o);
            } catch (Exception ignored) {}
        }
        saveProfiles(ctx, arr);
        return arr.length();
    }

    public static File exportProfilesCsv(Context ctx, List<JSONObject> list) throws Exception {
        File out = new File(AppPaths.getBackupDir(ctx), "AntiBSR_21_Sheets_" + System.currentTimeMillis() + ".csv");
        StringBuilder sb = new StringBuilder("Name,Folder,Tag,Status,Username,Password,Email,DOB,AuthToken,Proxy,CookiesHeader,Notes\n");
        for (JSONObject o : list) {
            String tok = o.optString("auth_token", extractAuthTokenFromHeader(o.optString("cookies_header")));
            sb.append(csvEsc(o.optString("name"))).append(",").append(csvEsc(o.optString("folder"))).append(",")
              .append(csvEsc(o.optString("tag"))).append(",").append(csvEsc(o.optString("x_status"))).append(",")
              .append(csvEsc(o.optString("x_user"))).append(",").append(csvEsc(o.optString("x_pass"))).append(",")
              .append(csvEsc(o.optString("x_email"))).append(",").append(csvEsc(o.optString("dob"))).append(",")
              .append(csvEsc(tok)).append(",").append(csvEsc(o.optString("proxy"))).append(",")
              .append(csvEsc(o.optString("cookies_header"))).append(",").append(csvEsc(o.optString("note"))).append("\n");
        }
        FileOutputStream fos = new FileOutputStream(out); fos.write(sb.toString().getBytes("UTF-8")); fos.close();
        return out;
    }

    private static String csvEsc(String s) { return s == null ? "\"\"" : "\"" + s.replace("\"", "\"\"").replace("\n", " ") + "\""; }

    public static String syncToFirebase(Context ctx, boolean upload) throws Exception {
        SharedPreferences sp = ctx.getSharedPreferences("ABSR_V21", Context.MODE_PRIVATE);
        String dbUrl = sp.getString("fb_url", "").trim();
        String secret = sp.getString("fb_secret", "").trim();
        String user = sp.getString("workspace_user", "rafi_admin").replaceAll("[^a-zA-Z0-9_]", "_");
        if (dbUrl.isEmpty()) throw new Exception("আগে Settings থেকে Firebase URL সেট করো!");
        if (dbUrl.endsWith("/")) dbUrl = dbUrl.substring(0, dbUrl.length() - 1);
        String endpoint = dbUrl + "/antibsr_v21/" + user + "/profiles.json" + (secret.isEmpty() ? "" : "?auth=" + secret);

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
        File out = new File(AppPaths.getBackupDir(ctx), "AntiBSR_21_Backup_" + System.currentTimeMillis() + ".zip");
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
BK_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR21_PROFILESTORE_JAVA

mkdir -p "$ROOT/app/src/main/java/com/rafi/antibsr21"
cat << 'BK_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR21_SESSIONMANAGER_JAVA' > "$ROOT/app/src/main/java/com/rafi/antibsr21/SessionManager.java"
package com.rafi.antibsr21;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;
import org.mozilla.geckoview.GeckoRuntime;
import org.mozilla.geckoview.GeckoRuntimeSettings;
import org.mozilla.geckoview.GeckoSession;
import org.mozilla.geckoview.WebExtension;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SessionManager {

    public static class ActiveProfileSession {
        public String profileId;
        public String profileName;
        public String startedAt;
        public String launchedVia;
        public boolean desktopMode;
        public List<GeckoSession> tabs = new ArrayList<>();
        public List<String> tabTitles = new ArrayList<>();
        public List<String> tabUrls = new ArrayList<>();
        public List<Boolean> tabCanGoBack = new ArrayList<>();
        public int activeTabIdx = 0;
    }

    private static GeckoRuntime sRuntime;
    private static WebExtension.Port sPort;
    private static JSONObject sPendingConfig;
    private static final Map<String, ActiveProfileSession> sRunning = new LinkedHashMap<>();

    public interface PortMessageHandler { void onMessage(JSONObject msg); }
    private static PortMessageHandler sHandler;

    public static void setPortMessageHandler(PortMessageHandler h) { sHandler = h; }

    public static GeckoRuntime getOrInitRuntime(Context ctx) {
        Context app = ctx.getApplicationContext();
        if (sRuntime == null) {
            try {
                SharedPreferences sp = app.getSharedPreferences("ABSR_V21", Context.MODE_PRIVATE);
                boolean redMotion = sp.getBoolean("reduce_motion", true);
                boolean webrtcOff = sp.getBoolean("global_webrtc_off", true);
                File cfg = new File(app.getFilesDir(), "geckoview-config.yaml");
                String yaml = "prefs:\n"
                    + "  dom.webdriver.enabled: false\n"
                    + "  dom.disable_open_during_load: false\n"
                    + "  media.peerconnection.enabled: " + (webrtcOff ? "false" : "true") + "\n"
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
                sRuntime = GeckoRuntime.create(app, settings);
            } catch (Exception e) {
                sRuntime = GeckoRuntime.create(app);
            }
        }

        sRuntime.getWebExtensionController()
            .ensureBuiltIn("resource://android/assets/antibsr_ext/", "antibsr21@rafi.pro")
            .accept(ext -> {
                if (ext == null) return;
                ext.setMessageDelegate(new WebExtension.MessageDelegate() {
                    @Override
                    public void onConnect(WebExtension.Port port) {
                        sPort = port;
                        port.setDelegate(new WebExtension.PortDelegate() {
                            @Override public void onPortMessage(Object message, WebExtension.Port p) {
                                if (message instanceof JSONObject && sHandler != null) sHandler.onMessage((JSONObject) message);
                            }
                            @Override public void onDisconnect(WebExtension.Port p) { if (sPort == p) sPort = null; }
                        });
                        if (sPendingConfig != null) {
                            try { port.postMessage(sPendingConfig); } catch (Exception ignored) {}
                        }
                    }
                }, "antibsr_native");
            }, err -> ProfileStore.logBug(app, "EXT_INIT_ERR", String.valueOf(err)));

        return sRuntime;
    }

    public static void setAndPostConfig(JSONObject cfg) { sPendingConfig = cfg; postToExt(cfg); }
    public static boolean isPortReady() { return sPort != null; }
    public static void postToExt(JSONObject obj) { if (sPort != null && obj != null) { try { sPort.postMessage(obj); } catch (Exception ignored) {} } }
    public static boolean isRunning(String profileId) { return profileId != null && sRunning.containsKey(profileId); }
    public static ActiveProfileSession getRunning(String profileId) { return sRunning.get(profileId); }
    public static int getRunningCount() { return sRunning.size(); }

    public static ActiveProfileSession startOrGetSession(JSONObject profile) {
        String pid = profile.optString("id", "default");
        ActiveProfileSession existing = sRunning.get(pid);
        if (existing != null) return existing;
        ActiveProfileSession s = new ActiveProfileSession();
        s.profileId = pid;
        s.profileName = profile.optString("name", "Profile");
        s.startedAt = ProfileStore.bdTimeShort();
        String px = profile.optString("proxy", "").trim();
        s.launchedVia = px.isEmpty() ? "Direct IP" : ("Proxy " + px.split(":")[0]);
        s.desktopMode = profile.optBoolean("desktop", false);
        sRunning.put(pid, s);
        return s;
    }

    public static void stopProfile(Context ctx, String profileId) {
        ActiveProfileSession s = sRunning.remove(profileId);
        if (s != null) {
            for (GeckoSession tab : s.tabs) { try { tab.close(); } catch (Exception ignored) {} }
            s.tabs.clear();
            ProfileStore.recordProfileExit(ctx.getApplicationContext(), profileId);
        }
    }

    public static void stopAll(Context ctx) {
        for (String k : new ArrayList<>(sRunning.keySet())) stopProfile(ctx, k);
    }
}
BK_EOF_APP_SRC_MAIN_JAVA_COM_RAFI_ANTIBSR21_SESSIONMANAGER_JAVA

mkdir -p "$ROOT/app/src/main/res/drawable"
cat << 'BK_EOF_APP_SRC_MAIN_RES_DRAWABLE_IC_ANTIBSR21_XML' > "$ROOT/app/src/main/res/drawable/ic_antibsr21.xml"
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path android:fillColor="#070D19" android:pathData="M0,0h108v108h-108z" />
    <path android:fillColor="#FF6D00" android:pathData="M54,14 L88,32 L88,68 C88,83 72,93 54,97 C36,93 20,83 20,68 L20,32 Z" />
    <path android:fillColor="#0B1324" android:pathData="M54,26 L77,38 L77,65 C77,75 66,82 54,85 C42,82 31,75 31,65 L31,38 Z" />
    <path android:fillColor="#00E5FF" android:pathData="M36,44 L54,34 L72,44 L54,76 Z" />
</vector>
BK_EOF_APP_SRC_MAIN_RES_DRAWABLE_IC_ANTIBSR21_XML

mkdir -p "$ROOT/app/src/main/res/values"
cat << 'BK_EOF_APP_SRC_MAIN_RES_VALUES_STYLES_XML' > "$ROOT/app/src/main/res/values/styles.xml"
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="AntiBsrTheme" parent="android:Theme.DeviceDefault.NoActionBar">
        <item name="android:statusBarColor">#070D19</item>
        <item name="android:navigationBarColor">#0B1324</item>
    </style>
</resources>
BK_EOF_APP_SRC_MAIN_RES_VALUES_STYLES_XML

git add -A && git commit -m "Restore Anti BSR 2.1 Master Backup" || true && git push -u origin main --force
