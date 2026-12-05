(function() {
  if (window.__absr22Dock) return;
  window.__absr22Dock = true;

  // Passive real credential capture (blur + change -> never overwrites with fake AI!)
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
        capT = setTimeout(() => {
          try { window.AntiBSRBridge.onCredsCaptured(u, em, pw); } catch (e) {}
        }, 400);
      }
    } catch (e) {}
  }
  document.addEventListener("blur", e => capInput(e.target), true);
  document.addEventListener("change", e => capInput(e.target), true);

  // Strict Own-Account X Username Detection
  if (/(^|\.)(x|twitter)\.com$/i.test(location.hostname)) {
    const reserved = new Set(["home","explore","notifications","messages","i","settings","compose","search","login","signup","tos","privacy","bookmarks","lists","communities"]);
    let tries = 0;
    const tmr = setInterval(() => {
      tries++;
      try {
        let found = "";
        const sw = document.querySelector('[data-testid="SideNav_AccountSwitcher_Button"]');
        if (sw && sw.innerText) {
          const m = sw.innerText.match(/@([A-Za-z0-9_]{2,15})/);
          if (m && m[1] && !reserved.has(m[1].toLowerCase())) found = m[1];
        }
        if (!found) {
          const pl = document.querySelector('a[data-testid="AppTabBar_Profile_Link"],a[data-testid="DashButton_ProfileIcon_Link"]');
          if (pl && pl.getAttribute("href")) {
            const seg = pl.getAttribute("href").replace(/^\//, "").split("/")[0];
            if (/^[A-Za-z0-9_]{2,15}$/.test(seg) && !reserved.has(seg.toLowerCase())) found = seg;
          }
        }
        if (found && window.AntiBSRBridge) {
          window.AntiBSRBridge.onUserDetected(found);
          clearInterval(tmr);
        }
      } catch (e) {}
      if (tries >= 6) clearInterval(tmr);
    }, 2600);
  }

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
      <div id="_a22_panel" style="display:none;width:258px;max-width:88vw;background:#091F1C;color:#F1F5F9;border:1.5px solid #00E676;border-radius:14px;padding:9px;margin-top:6px;box-shadow:0 12px 30px rgba(0,0,0,0.92);font-size:11px;touch-action:auto;">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;padding-bottom:4px;border-bottom:1px solid #134E4A;">
          <b style="color:#FACC15;font-size:11.5px;">⚡ Anti BSR 2.2 Turbo Dock</b>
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
          <input id="_ai22_in" placeholder="Topic (optional)..." style="width:100%;box-sizing:border-box;background:#051412;color:#fff;border:1px solid #A855F7;border-radius:5px;padding:4px;margin-bottom:4px;font-size:11px;">
          <button id="_ai22_go" style="width:100%;background:#7C3AED;color:#fff;border:0;border-radius:5px;padding:6px;margin-bottom:4px;font-weight:800;">✨ Generate Viral Post</button>
          <textarea id="_ai22_out" style="width:100%;height:66px;box-sizing:border-box;background:#051412;color:#00E676;border:1px solid #134E4A;border-radius:5px;padding:4px;font-size:11px;"></textarea>
          <button id="_ai22_copy" style="width:100%;background:#10B981;color:#000;border:0;border-radius:5px;padding:5px;margin-top:4px;font-weight:800;">📋 Copy</button>
        </div>

        <div id="_b22_vid" style="display:none;">
          <button id="_v22_scan" style="width:100%;background:#0284C7;color:#fff;border:0;border-radius:5px;padding:6px;margin-bottom:5px;font-weight:800;">🎬 Scan All Site Videos (MP4)</button>
          <div id="_v22_box" style="max-height:88px;overflow:auto;font-size:10px;color:#67E8F9;">Play video 2s then tap Scan...</div>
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
      const cr = Math.max(8, Math.min(op ? Math.max(10, vw - 265) : Math.max(10, vw - 76), isNaN(rV) ? 10 : rV));
      const cb = Math.max(64, Math.min(op ? Math.max(70, vh - 300) : Math.max(70, vh - 110), isNaN(bV) ? 86 : bV));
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

    document.getElementById("_ai22_go").onclick = () => { document.getElementById("_ai22_out").value = offlineHook(document.getElementById("_ai22_in").value); };
    document.getElementById("_ai22_copy").onclick = () => { if (window.AntiBSRBridge) window.AntiBSRBridge.copyText("Post", document.getElementById("_ai22_out").value); };

    document.getElementById("_v22_scan").onclick = () => {
      let mp4s = [];
      try { if (window.AntiBSRBridge) mp4s = JSON.parse(window.AntiBSRBridge.getSniffedVideos() || "[]"); } catch (e) {}
      document.querySelectorAll("video, video source").forEach(el => {
        const src = el.currentSrc || el.src;
        if (src && src.startsWith("http") && !mp4s.includes(src)) mp4s.unshift(src);
      });
      const box = document.getElementById("_v22_box"); box.innerHTML = "";
      if (!mp4s.length) { box.innerHTML = "<div style='color:#FDE047;'>ভিডিও ২ সেকেন্ড Play করে Scan দাও!</div>"; return; }
      mp4s.slice(0, 10).forEach((v, i) => {
        const a = document.createElement("button"); a.textContent = "📥 Playable MP4 #" + (i+1);
        a.style.cssText = "display:block;width:100%;background:#059669;color:#fff;border:0;border-radius:4px;padding:5px;margin-bottom:4px;font-size:10px;font-weight:800;";
        a.onclick = () => { if (window.AntiBSRBridge) window.AntiBSRBridge.downloadUrl(v); };
        box.appendChild(a);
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
