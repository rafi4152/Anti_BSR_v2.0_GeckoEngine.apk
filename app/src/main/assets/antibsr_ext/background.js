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
