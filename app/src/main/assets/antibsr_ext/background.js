let port = null;
let activeProxy = null;
let redirectBlock = true;
let sniffedVideos = [];

function connectNative() {
  try {
    port = browser.runtime.connectNative("antibsr_native");
    port.onMessage.addListener(async (msg) => {
      try {
        if (!msg || !msg.cmd) return;

        if (msg.cmd === "SET_CONFIG") {
          activeProxy = parseProxyString(msg.proxy || "");
          redirectBlock = msg.redirectBlock !== false;
          if (msg.geminiKey !== undefined) {
            await browser.storage.local.set({
              geminiKey: msg.geminiKey || "",
              profileMeta: msg.profileMeta || {}
            });
          }
          sendNative({ type: "CONFIG_OK" });
        }

        if (msg.cmd === "EXPORT_COOKIES") {
          const allX = await browser.cookies.getAll({ domain: "x.com" });
          const allTw = await browser.cookies.getAll({ domain: "twitter.com" });
          const map = new Map();
          [...allTw, ...allX].forEach(c => map.set(c.name + "|" + c.domain, c));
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
          let imported = 0;
          if (raw.startsWith("[")) {
            const arr = JSON.parse(raw);
            for (const c of arr) {
              if (!c.name || c.value === undefined) continue;
              const dom = (c.domain || ".x.com").replace(/^\./, "");
              await browser.cookies.set({
                url: "https://" + dom + (c.path || "/"),
                name: c.name,
                value: String(c.value),
                domain: c.domain || ".x.com",
                path: c.path || "/",
                secure: true,
                httpOnly: !!c.httpOnly
              }).catch(() => {});
              imported++;
            }
          } else {
            for (const part of raw.split(";")) {
              const p = part.trim();
              const eq = p.indexOf("=");
              if (eq > 0) {
                const k = p.substring(0, eq).trim();
                const v = p.substring(eq + 1).trim();
                await browser.cookies.set({
                  url: "https://x.com/",
                  name: k,
                  value: v,
                  domain: ".x.com",
                  path: "/",
                  secure: true,
                  httpOnly: k === "auth_token"
                }).catch(() => {});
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

        if (msg.cmd === "GET_VIDEOS") {
          sendNative({ type: "VIDEO_LIST", videos: sniffedVideos.slice(0, 15) });
        }
      } catch (e) {
        sendNative({ type: "EXT_ERROR", error: String(e) });
      }
    });
    port.onDisconnect.addListener(() => {
      port = null;
      setTimeout(connectNative, 2000);
    });
  } catch (e) {}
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

// Native per-profile proxy routing (HTTP + SOCKS5 with auth!)
browser.proxy.onRequest.addListener(() => {
  return activeProxy ? activeProxy : { type: "direct" };
}, { urls: ["<all_urls>"] });

// Native Video Stream Sniffer (.mp4 / .m3u8 / video.twimg.com)
browser.webRequest.onBeforeRequest.addListener((details) => {
  const u = details.url || "";
  if (/\.(mp4|m3u8)(\?|$)/i.test(u) || u.includes("video.twimg.com")) {
    if (!sniffedVideos.includes(u)) {
      sniffedVideos.unshift(u);
      if (sniffedVideos.length > 25) sniffedVideos.pop();
      sendNative({ type: "VIDEO_FOUND", url: u });
    }
  }
  return {};
}, { urls: ["<all_urls>"] });

// Receive messages from content.js (X user detect, creds capture, bug snapshot)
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
