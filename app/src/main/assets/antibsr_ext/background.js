let port = null;
let activeProxy = null;
let sniffedVideos = [];

function connectNative() {
  try {
    port = browser.runtime.connectNative("antibsr_native");
    port.onMessage.addListener(async (msg) => {
      try {
        if (!msg || !msg.cmd) return;

        if (msg.cmd === "SET_CONFIG") {
          activeProxy = parseProxyString(msg.proxy || "");
          if (msg.geminiKey !== undefined) {
            await browser.storage.local.set({ geminiKey: msg.geminiKey || "" });
          }
          sendNative({ type: "CONFIG_OK" });
        }

        if (msg.cmd === "EXPORT_COOKIES") {
          const map = new Map();
          const stores = await browser.cookies.getAllCookieStores().catch(() => [{ id: "firefox-default" }]);
          for (const st of stores) {
            const c1 = await browser.cookies.getAll({ domain: "x.com", storeId: st.id }).catch(() => []);
            const c2 = await browser.cookies.getAll({ domain: "twitter.com", storeId: st.id }).catch(() => []);
            for (const c of [...c2, ...c1]) {
              map.set(c.name + "|" + c.domain + "|" + (c.storeId || ""), c);
            }
          }
          if (map.size === 0) {
            const all = await browser.cookies.getAll({}).catch(() => []);
            for (const c of all) {
              if (c.domain && (c.domain.includes("x.com") || c.domain.includes("twitter.com"))) {
                map.set(c.name + "|" + c.domain, c);
              }
            }
          }
          const list = Array.from(map.values());
          const headerStr = list.map(c => c.name + "=" + c.value).join("; ");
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
            header: headerStr,
            json: JSON.stringify(jsonList, null, 2),
            netscape: netscape,
            count: list.length
          });
        }

        if (msg.cmd === "IMPORT_COOKIES") {
          const raw = (msg.data || "").trim();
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
          sendNative({ type: "COOKIES_IMPORTED", count: imported });
        }

        if (msg.cmd === "RUN_CUSTOM_JS") {
          const tabs = await browser.tabs.query({ active: true });
          if (tabs[0] && msg.code) {
            await browser.tabs.executeScript(tabs[0].id, { code: msg.code }).catch(() => {});
          }
        }
      } catch (e) {
        sendNative({ type: "EXT_ERROR", error: String(e) });
      }
    });
    port.onDisconnect.addListener(() => {
      port = null;
      setTimeout(connectNative, 1500);
    });
  } catch (e) {
    setTimeout(connectNative, 1500);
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
  const parts = clean.split(":");
  if (parts.length >= 2) {
    return {
      type: type,
      host: parts[0],
      port: parseInt(parts[1], 10),
      username: parts[2] || undefined,
      password: parts[3] || undefined,
      proxyDNS: type === "socks"
    };
  }
  return null;
}

browser.proxy.onRequest.addListener(() => {
  return activeProxy ? activeProxy : { type: "direct" };
}, { urls: ["<all_urls>"] });

browser.webRequest.onBeforeRequest.addListener((details) => {
  const u = details.url || "";
  if (/\.(mp4|m3u8)(\?|$)/i.test(u) || u.includes("video.twimg.com")) {
    if (!sniffedVideos.includes(u)) {
      sniffedVideos.unshift(u);
      if (sniffedVideos.length > 20) sniffedVideos.pop();
    }
  }
  return {};
}, { urls: ["<all_urls>"] });

browser.runtime.onMessage.addListener((msg) => {
  if (!msg) return;
  if (msg.type === "USER_DETECTED" || msg.type === "CREDS_CAPTURED" || msg.type === "BUG_SNAPSHOT") {
    sendNative(msg);
  }
  if (msg.type === "GET_VIDEOS_FROM_CONTENT") {
    return Promise.resolve({ videos: sniffedVideos.slice(0, 12) });
  }
});

connectNative();
