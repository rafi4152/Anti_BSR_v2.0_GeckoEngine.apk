let port = null;
let activeProxy = null;
let activeProfileId = "";
let dockConfig = { enabled: true, scale: 1.0, opacity: 0.95, hotPatchUrl: "" };
let bookmarklets = [];
let sniffedVideos = [];

function connectNative() {
  try {
    port = browser.runtime.connectNative("antibsr_native");
    port.onMessage.addListener(async (msg) => {
      try {
        if (!msg || !msg.cmd) return;

        if (msg.cmd === "SET_CONFIG") {
          activeProfileId = msg.profileId || "";
          activeProxy = parseProxyString(msg.proxy || "");
          dockConfig = {
            enabled: msg.dockEnabled !== false,
            scale: msg.dockScale || 1.0,
            opacity: msg.dockOpacity || 0.95,
            hotPatchUrl: msg.hotPatchUrl || ""
          };
          bookmarklets = Array.isArray(msg.bookmarklets) ? msg.bookmarklets : [];
          await browser.storage.local.set({
            geminiKey: msg.geminiKey || "",
            dockConfig: dockConfig,
            bookmarklets: bookmarklets,
            profileId: activeProfileId
          });
          sendNative({ type: "CONFIG_OK", profileId: activeProfileId });
        }

        if (msg.cmd === "EXPORT_COOKIES") {
          const scope = msg.scope || "x"; // "x" or "current"
          const tabs = await browser.tabs.query({ active: true }).catch(() => []);
          const activeTab = tabs[0] || null;
          const storeId = activeTab && activeTab.cookieStoreId ? activeTab.cookieStoreId : null;
          const map = new Map();

          // LAYER 1: Strictly query ONLY this profile's isolated cookieStoreId!
          if (storeId) {
            if (scope === "current" && activeTab && activeTab.url && activeTab.url.startsWith("http")) {
              const curList = await browser.cookies.getAll({ url: activeTab.url, storeId: storeId }).catch(() => []);
              for (const c of curList) map.set(c.name + "|" + c.domain, c);
            } else {
              const c1 = await browser.cookies.getAll({ domain: "x.com", storeId: storeId }).catch(() => []);
              const c2 = await browser.cookies.getAll({ domain: "twitter.com", storeId: storeId }).catch(() => []);
              for (const c of [...c2, ...c1]) map.set(c.name + "|" + c.domain, c);
            }
          }

          // LAYER 2 Fallback: Only if storeId was null (never leak other containers!)
          if (map.size === 0 && !storeId && activeTab && activeTab.url && activeTab.url.startsWith("http")) {
            const fb = await browser.cookies.getAll({ url: activeTab.url }).catch(() => []);
            for (const c of fb) map.set(c.name + "|" + c.domain, c);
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
            profileId: activeProfileId,
            storeId: storeId || "default",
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
          } else if (raw.includes("\t") && raw.includes("\n")) {
            // Netscape format support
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
            // Raw single auth_token paste!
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
          sendNative({ type: "COOKIES_IMPORTED", profileId: activeProfileId, count: imported });
        }

        if (msg.cmd === "RUN_CUSTOM_JS") {
          const tabs = await browser.tabs.query({ active: true }).catch(() => []);
          if (tabs[0] && msg.code) {
            let code = msg.code.trim();
            if (code.startsWith("javascript:")) {
              code = decodeURIComponent(code.slice(11));
            }
            await browser.tabs.executeScript(tabs[0].id, { code: code }).catch((e) => {
              sendNative({ type: "EXT_ERROR", error: "JS Exec: " + String(e) });
            });
          }
        }

        if (msg.cmd === "PING_HEALTH") {
          const tabs = await browser.tabs.query({ active: true }).catch(() => []);
          sendNative({
            type: "HEALTH_OK",
            profileId: activeProfileId,
            storeId: tabs[0] ? (tabs[0].cookieStoreId || "default") : "none",
            proxyActive: !!activeProxy
          });
        }
      } catch (e) {
        sendNative({ type: "EXT_ERROR", error: String(e) });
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

  // Support user:pass@host:port format too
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
      if (sniffedVideos.length > 25) sniffedVideos.pop();
    }
  }
  return {};
}, { urls: ["<all_urls>"] });

browser.runtime.onMessage.addListener((msg) => {
  if (!msg) return;
  if (msg.type === "USER_DETECTED" || msg.type === "CREDS_CAPTURED" || msg.type === "BUG_SNAPSHOT" || msg.type === "DOWNLOAD_URL") {
    msg.profileId = activeProfileId;
    sendNative(msg);
  }
  if (msg.type === "GET_VIDEOS_FROM_CONTENT") {
    return Promise.resolve({ videos: sniffedVideos.slice(0, 15) });
  }
  if (msg.type === "GET_DOCK_DATA") {
    return browser.storage.local.get(["dockConfig", "bookmarklets", "geminiKey"]);
  }
});

connectNative();
