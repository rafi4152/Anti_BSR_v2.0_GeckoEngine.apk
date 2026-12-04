let port = null;
let profileConfigs = {}; // profileId -> { proxy, dockEnabled, ... }
let activeProfileId = "";
let adBlockEnabled = true;
let forceDarkEnabled = false;
let sniffedVideos = [];

const AD_DOMAINS = [
  "doubleclick.net", "googlesyndication.com", "googleadservices.com",
  "adnxs.com", "taboola.com", "outbrain.com", "popads.net",
  "propellerads.com", "exoclick.com", "juicyads.com", "mc.yandex.ru"
];

function connectNative() {
  try {
    port = browser.runtime.connectNative("antibsr_native");
    port.onMessage.addListener(async (msg) => {
      try {
        if (!msg || !msg.cmd) return;

        if (msg.cmd === "SET_CONFIG") {
          activeProfileId = msg.profileId || "";
          adBlockEnabled = msg.adBlock !== false;
          forceDarkEnabled = !!msg.forceDark;
          const pObj = parseProxyString(msg.proxy || "");
          profileConfigs[activeProfileId] = {
            proxy: pObj,
            dockEnabled: msg.dockEnabled !== false,
            forceDark: forceDarkEnabled
          };
          await browser.storage.local.set({
            activeProfileId: activeProfileId,
            geminiKey: msg.geminiKey || "",
            dockEnabled: msg.dockEnabled !== false,
            forceDark: forceDarkEnabled,
            bookmarklets: Array.isArray(msg.bookmarklets) ? msg.bookmarklets : [],
            hotPatchCode: msg.hotPatchCode || ""
          });
          sendNative({ type: "CONFIG_OK", profileId: activeProfileId });
        }

        if (msg.cmd === "EXPORT_COOKIES") {
          const scope = msg.scope || "x";
          const targetPid = msg.profileId || activeProfileId;
          const tabs = await browser.tabs.query({ active: true }).catch(() => []);
          const activeTab = tabs[0] || null;
          const storeId = activeTab && activeTab.cookieStoreId ? activeTab.cookieStoreId : null;
          const map = new Map();

          if (storeId) {
            if (scope === "current" && activeTab && activeTab.url && activeTab.url.startsWith("http")) {
              const cur = await browser.cookies.getAll({ url: activeTab.url, storeId }).catch(() => []);
              for (const c of cur) map.set(c.name + "|" + c.domain, c);
            } else {
              const c1 = await browser.cookies.getAll({ domain: "x.com", storeId }).catch(() => []);
              const c2 = await browser.cookies.getAll({ domain: "twitter.com", storeId }).catch(() => []);
              for (const c of [...c2, ...c1]) map.set(c.name + "|" + c.domain, c);
            }
          } else if (activeTab && activeTab.url && activeTab.url.startsWith("http")) {
            const fb = await browser.cookies.getAll({ url: activeTab.url }).catch(() => []);
            for (const c of fb) map.set(c.name + "|" + c.domain, c);
          }

          const list = Array.from(map.values());
          const headerStr = list.map(c => c.name + "=" + c.value).join("; ");
          let authTok = "";
          for (const c of list) {
            if (c.name === "auth_token" && c.value) { authTok = c.value; break; }
          }
          const jsonList = list.map(c => ({
            domain: c.domain,
            expirationDate: c.expirationDate || Math.floor(Date.now() / 1000) + 31536000,
            hostOnly: c.hostOnly,
            httpOnly: c.httpOnly,
            name: c.name,
            path: c.path || "/",
            sameSite: c.sameSite || "no_restriction",
            secure: c.secure,
            session: c.session,
            value: c.value
          }));
          const netscape = "# Netscape HTTP Cookie File\n" + jsonList.map(c =>
            `${c.domain}\tTRUE\t${c.path}\t${c.secure ? "TRUE" : "FALSE"}\t${Math.floor(c.expirationDate)}\t${c.name}\t${c.value}`
          ).join("\n");

          sendNative({
            type: "COOKIES_EXPORTED",
            profileId: targetPid,
            storeId: storeId || "default",
            authToken: authTok,
            header: headerStr,
            json: JSON.stringify(jsonList, null, 2),
            netscape: netscape,
            count: list.length
          });
        }

        if (msg.cmd === "IMPORT_COOKIES") {
          const raw = (msg.data || "").trim();
          const targetPid = msg.profileId || activeProfileId;
          const tabs = await browser.tabs.query({ active: true }).catch(() => []);
          const targetStore = (tabs[0] && tabs[0].cookieStoreId) ? tabs[0].cookieStoreId : undefined;
          let imported = 0;

          const setOne = async (name, value, domain, path, httpOnly) => {
            const dom = (domain || ".x.com").replace(/^\./, "");
            const obj = {
              url: "https://" + dom + (path || "/"),
              name: name,
              value: String(value),
              domain: domain || ".x.com",
              path: path || "/",
              secure: true,
              httpOnly: !!httpOnly
            };
            if (targetStore) obj.storeId = targetStore;
            await browser.cookies.set(obj).catch(() => {});
          };

          if (raw.startsWith("[")) {
            const arr = JSON.parse(raw);
            for (const c of arr) {
              if (!c.name || c.value === undefined) continue;
              await setOne(c.name, c.value, c.domain || ".x.com", c.path || "/", c.httpOnly);
              imported++;
            }
          } else if (raw.includes("\t") && raw.includes("\n")) {
            for (const line of raw.split("\n")) {
              const t = line.trim();
              if (!t || t.startsWith("#")) continue;
              const cols = t.split("\t");
              if (cols.length >= 7) {
                await setOne(cols[5], cols[6], cols[0], cols[2], cols[5] === "auth_token");
                imported++;
              }
            }
          } else if (!raw.includes("=") && raw.length >= 30 && /^[a-f0-9]+$/i.test(raw)) {
            await setOne("auth_token", raw, ".x.com", "/", true);
            imported++;
          } else {
            for (const part of raw.split(";")) {
              const p = part.trim();
              const eq = p.indexOf("=");
              if (eq > 0) {
                const k = p.substring(0, eq).trim();
                const v = p.substring(eq + 1).trim();
                await setOne(k, v, ".x.com", "/", k === "auth_token");
                imported++;
              }
            }
          }
          sendNative({ type: "COOKIES_IMPORTED", profileId: targetPid, count: imported });
        }

        if (msg.cmd === "RUN_CUSTOM_JS") {
          const tabs = await browser.tabs.query({ active: true }).catch(() => []);
          if (tabs[0] && msg.code) {
            let code = msg.code.trim();
            if (code.startsWith("javascript:")) code = decodeURIComponent(code.slice(11));
            await browser.tabs.executeScript(tabs[0].id, { code }).catch(e => {
              sendNative({ type: "EXT_ERROR", profileId: activeProfileId, error: "JS Exec: " + String(e) });
            });
          }
        }
      } catch (e) {
        sendNative({ type: "EXT_ERROR", profileId: activeProfileId, error: String(e) });
      }
    });
    port.onDisconnect.addListener(() => {
      port = null;
      setTimeout(connectNative, 1000);
    });
  } catch (e) {
    setTimeout(connectNative, 1000);
  }
}

function sendNative(obj) {
  try { if (port) port.postMessage(obj); } catch (e) {}
}

function parseProxyString(str) {
  const s = (str || "").trim();
  if (!s) return null;
  let type = "http";
  let clean = s;
  if (clean.startsWith("socks5://")) { type = "socks"; clean = clean.slice(9); }
  else if (clean.startsWith("socks4://")) { type = "socks4"; clean = clean.slice(9); }
  else if (clean.startsWith("http://")) { type = "http"; clean = clean.slice(7); }
  else if (clean.startsWith("https://")) { type = "https"; clean = clean.slice(8); }

  if (clean.includes("@")) {
    const [auth, hp] = clean.split("@");
    const [u, pw] = auth.split(":");
    const [h, prt] = hp.split(":");
    if (h && prt) {
      return { type, host: h, port: parseInt(prt, 10), username: u || undefined, password: pw || undefined, proxyDNS: type === "socks" };
    }
  }
  const parts = clean.split(":");
  if (parts.length >= 2) {
    return {
      type, host: parts[0], port: parseInt(parts[1], 10),
      username: parts[2] || undefined, password: parts[3] || undefined,
      proxyDNS: type === "socks"
    };
  }
  return null;
}

browser.proxy.onRequest.addListener(() => {
  const cfg = profileConfigs[activeProfileId];
  return (cfg && cfg.proxy) ? cfg.proxy : { type: "direct" };
}, { urls: ["<all_urls>"] });

browser.webRequest.onBeforeRequest.addListener((details) => {
  const u = (details.url || "").toLowerCase();
  if (adBlockEnabled) {
    for (let i = 0; i < AD_DOMAINS.length; i++) {
      if (u.includes(AD_DOMAINS[i])) return { cancel: true };
    }
  }
  if (/\.(mp4|m3u8)(\?|$)/i.test(details.url || "") || u.includes("video.twimg.com")) {
    if (!sniffedVideos.includes(details.url)) {
      sniffedVideos.unshift(details.url);
      if (sniffedVideos.length > 25) sniffedVideos.pop();
    }
  }
  return {};
}, { urls: ["<all_urls>"] }, ["blocking"]);

browser.runtime.onMessage.addListener((msg) => {
  if (!msg) return;
  if (["USER_DETECTED", "CREDS_CAPTURED", "BUG_SNAPSHOT", "DOWNLOAD_URL", "HOTPATCH_ERR"].includes(msg.type)) {
    msg.profileId = activeProfileId;
    sendNative(msg);
  }
  if (msg.type === "GET_VIDEOS_FROM_CONTENT") {
    return Promise.resolve({ videos: sniffedVideos.slice(0, 15) });
  }
  if (msg.type === "GET_DOCK_DATA") {
    return browser.storage.local.get(["dockEnabled", "bookmarklets", "geminiKey", "hotPatchCode", "forceDark"]);
  }
});

connectNative();
