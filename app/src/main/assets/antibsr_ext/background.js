let port = null;
let profileConfigs = {};
let activeProfileId = "";
let adBlockEnabled = true;
let forceDarkEnabled = false;
let sniffedMp4 = [];
let sniffedOther = [];

const AD_DOMAINS = [
  "doubleclick.net", "googlesyndication.com", "googleadservices.com",
  "adnxs.com", "taboola.com", "outbrain.com", "popads.net",
  "propellerads.com", "exoclick.com", "juicyads.com", "mc.yandex.ru"
];

async function resolveActiveTabAndStore() {
  let activeTab = null;
  let storeId = null;
  try {
    let tabs = await browser.tabs.query({ active: true }).catch(() => []);
    if (!tabs || tabs.length === 0) tabs = await browser.tabs.query({}).catch(() => []);
    if (tabs && tabs.length > 0) {
      activeTab = tabs.find(t => t.active) || tabs[tabs.length - 1];
      if (activeTab && activeTab.cookieStoreId) storeId = activeTab.cookieStoreId;
    }
    if (!storeId && activeTab && activeTab.id !== undefined) {
      const stores = await browser.cookies.getAllCookieStores().catch(() => []);
      for (const st of stores) {
        if (Array.isArray(st.tabIds) && st.tabIds.includes(activeTab.id)) {
          storeId = st.id;
          break;
        }
      }
    }
  } catch (e) {}
  return { activeTab, storeId };
}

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
            forceDark: forceDarkEnabled,
            fpDeep: !!msg.fpDeep,
            fpCores: msg.fpCores || 8,
            fpMem: msg.fpMem || 8
          };
          await browser.storage.local.set({
            activeProfileId: activeProfileId,
            geminiKey: msg.geminiKey || "",
            dockEnabled: msg.dockEnabled !== false,
            forceDark: forceDarkEnabled,
            fpDeep: !!msg.fpDeep,
            fpCores: msg.fpCores || 8,
            fpMem: msg.fpMem || 8,
            bookmarklets: Array.isArray(msg.bookmarklets) ? msg.bookmarklets : [],
            hotPatchCode: msg.hotPatchCode || ""
          });
          sendNative({ type: "CONFIG_OK", profileId: activeProfileId });
        }

        if (msg.cmd === "EXPORT_COOKIES") {
          const scope = msg.scope || "x";
          const targetPid = msg.profileId || activeProfileId;
          const { activeTab, storeId } = await resolveActiveTabAndStore();
          const map = new Map();

          const collectFrom = async (opts) => {
            const arr = await browser.cookies.getAll(opts).catch(() => []);
            for (const c of arr) map.set(c.name + "|" + c.domain, c);
          };

          // Layer 1: Exact isolated container storeId
          if (storeId) {
            if (scope === "current" && activeTab && activeTab.url && activeTab.url.startsWith("http")) {
              await collectFrom({ url: activeTab.url, storeId });
            } else {
              await collectFrom({ domain: "x.com", storeId });
              await collectFrom({ domain: "twitter.com", storeId });
            }
          }

          // Layer 2: URL-based query with storeId
          if (map.size === 0 && storeId) {
            await collectFrom({ url: "https://x.com/", storeId });
            await collectFrom({ url: "https://twitter.com/", storeId });
          }

          // Layer 3: Fallback without storeId (for GeckoView builds that return default store)
          if (map.size === 0) {
            if (scope === "current" && activeTab && activeTab.url && activeTab.url.startsWith("http")) {
              await collectFrom({ url: activeTab.url });
            } else {
              await collectFrom({ domain: "x.com" });
              await collectFrom({ domain: "twitter.com" });
            }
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
          const { storeId } = await resolveActiveTabAndStore();
          let imported = 0;

          const setCookieSafe = async (name, value, domain, path, httpOnly) => {
            const cleanName = String(name || "").trim();
            const cleanVal = String(value === undefined || value === null ? "" : value).trim();
            if (!cleanName || !cleanVal) return false;
            const domRaw = (domain || ".x.com").trim();
            const host = domRaw.replace(/^\./, "");
            const baseObj = {
              url: "https://" + host + (path || "/"),
              name: cleanName,
              value: cleanVal,
              domain: domRaw,
              path: path || "/",
              secure: true,
              httpOnly: !!httpOnly,
              expirationDate: Math.floor(Date.now() / 1000) + 31536000
            };
            // Try with isolated storeId first, fallback without storeId if GeckoView rejects storeId
            if (storeId) {
              try {
                const ok = await browser.cookies.set(Object.assign({}, baseObj, { storeId }));
                if (ok) return true;
              } catch (e1) {}
            }
            try {
              const ok2 = await browser.cookies.set(baseObj);
              if (ok2) return true;
            } catch (e2) {}
            // Last fallback: omit domain (host-only)
            try {
              delete baseObj.domain;
              const ok3 = await browser.cookies.set(storeId ? Object.assign({}, baseObj, { storeId }) : baseObj);
              return !!ok3;
            } catch (e3) { return false; }
          };

          if (raw.startsWith("[")) {
            const arr = JSON.parse(raw);
            for (const c of arr) {
              if (await setCookieSafe(c.name, c.value, c.domain || ".x.com", c.path || "/", c.httpOnly)) imported++;
            }
          } else if (raw.includes("\t") && raw.includes("\n")) {
            for (const line of raw.split("\n")) {
              const t = line.trim();
              if (!t || t.startsWith("#")) continue;
              const cols = t.split("\t");
              if (cols.length >= 7) {
                if (await setCookieSafe(cols[5], cols[6], cols[0], cols[2], cols[5] === "auth_token")) imported++;
              }
            }
          } else if (!raw.includes("=") && raw.length >= 28 && /^[a-f0-9]+$/i.test(raw)) {
            if (await setCookieSafe("auth_token", raw, ".x.com", "/", true)) imported++;
            await setCookieSafe("auth_token", raw, ".twitter.com", "/", true);
          } else {
            for (const part of raw.split(";")) {
              const p = part.trim();
              const eq = p.indexOf("=");
              if (eq > 0) {
                const k = p.substring(0, eq).trim();
                const v = p.substring(eq + 1).trim();
                const isHttp = (k === "auth_token");
                if (await setCookieSafe(k, v, ".x.com", "/", isHttp)) imported++;
                if (k === "auth_token" || k === "ct0") {
                  await setCookieSafe(k, v, ".twitter.com", "/", isHttp);
                }
              }
            }
          }
          sendNative({ type: "COOKIES_IMPORTED", profileId: targetPid, count: imported });
        }

        if (msg.cmd === "RUN_CUSTOM_JS") {
          const { activeTab } = await resolveActiveTabAndStore();
          if (activeTab && msg.code) {
            let code = msg.code.trim();
            if (code.startsWith("javascript:")) code = decodeURIComponent(code.slice(11));
            await browser.tabs.executeScript(activeTab.id, { code }).catch(e => {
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
      setTimeout(connectNative, 800);
    });
  } catch (e) {
    setTimeout(connectNative, 800);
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

// Smart Playable MP4 Video Sniffer (Prioritizes real playable .mp4 over .m3u8/.ts!)
browser.webRequest.onBeforeRequest.addListener((details) => {
  const rawUrl = details.url || "";
  const u = rawUrl.toLowerCase();
  if (adBlockEnabled) {
    for (let i = 0; i < AD_DOMAINS.length; i++) {
      if (u.includes(AD_DOMAINS[i])) return { cancel: true };
    }
  }
  if (/\.mp4(\?|$)/i.test(rawUrl) && !u.includes(".m4s") && !u.includes("init.mp4")) {
    if (!sniffedMp4.includes(rawUrl)) {
      sniffedMp4.unshift(rawUrl);
      if (sniffedMp4.length > 20) sniffedMp4.pop();
    }
  } else if (/\.webm(\?|$)/i.test(rawUrl)) {
    if (!sniffedOther.includes(rawUrl)) {
      sniffedOther.unshift(rawUrl);
      if (sniffedOther.length > 10) sniffedOther.pop();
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
    return Promise.resolve({ mp4: sniffedMp4.slice(0, 12), other: sniffedOther.slice(0, 5) });
  }
  if (msg.type === "GET_DOCK_DATA") {
    return browser.storage.local.get(["dockEnabled", "bookmarklets", "geminiKey", "hotPatchCode", "forceDark", "fpDeep", "fpCores", "fpMem"]);
  }
});

connectNative();
