(function() {
  if (window.__antiBsrProV2) return;
  window.__antiBsrProV2 = true;

  // Passive credential auto-capture
  document.addEventListener("change", e => {
    try {
      const el = e.target;
      if (!el || !el.value) return;
      const nm = ((el.name || "") + " " + (el.autocomplete || "") + " " + (el.placeholder || "")).toLowerCase();
      const tp = (el.type || "").toLowerCase();
      let u = "", em = "", pw = "";
      if (tp === "password" || nm.includes("pass")) pw = el.value;
      else if (tp === "email" || nm.includes("email") || (el.value.includes("@") && el.value.includes("."))) em = el.value;
      else if (nm.includes("username") || nm.includes("screen_name")) u = el.value;
      if (u || em || pw) {
        browser.runtime.sendMessage({ type: "CREDS_CAPTURED", user: u, email: em, pass: pw }).catch(() => {});
      }
    } catch (err) {}
  }, true);

  async function boot() {
    if (!document.body || document.getElementById("_absr_dock")) return;
    const stg = await browser.runtime.sendMessage({ type: "GET_DOCK_DATA" }).catch(() => ({}));

    if (stg && stg.forceDark && !document.getElementById("_absr_dark_css")) {
      const st = document.createElement("style");
      st.id = "_absr_dark_css";
      st.textContent = "html{filter:invert(0.92) hue-rotate(180deg)!important;background:#111!important;}img,video,canvas{filter:invert(1) hue-rotate(180deg)!important;}";
      (document.head || document.documentElement).appendChild(st);
    }

    // Strict Own-Account X Username Detection
    const isX = /(^|\.)(x|twitter)\.com$/i.test(location.hostname);
    if (isX) {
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
          if (found) {
            browser.runtime.sendMessage({ type: "USER_DETECTED", user: found }).catch(() => {});
            clearInterval(tmr);
          }
        } catch (e) {}
        if (tries >= 6) clearInterval(tmr);
      }, 2800);
    }

    // Self-Healing HotPatch Runner
    if (stg && stg.hotPatchCode && stg.hotPatchCode.trim().length > 20) {
      try {
        const runner = new Function("browser", "stg", "isX", stg.hotPatchCode);
        const handled = runner(browser, stg, isX);
        if (handled === true) return;
      } catch (err) {
        browser.runtime.sendMessage({ type: "HOTPATCH_ERR", error: String(err) }).catch(() => {});
      }
    }

    if (stg && stg.dockEnabled === false) return;
    mountBuiltInSafeDock(stg || {}, isX);
  }

  function mountBuiltInSafeDock(stg, isX) {
    if (document.getElementById("_absr_dock")) return;
    const bms = Array.isArray(stg.bookmarklets) ? stg.bookmarklets : [];
    const geminiKey = stg.geminiKey || "";
    const uiPref = JSON.parse(localStorage.getItem("_absr_ui_pref") || '{"scale":1,"opacity":0.95}');

    const R = /card:\/\/\d{15,22}/;
    let cardUri = "", armed = 0;
    if (isX) {
      const origJ = JSON.stringify;
      JSON.stringify = function(x) {
        if (armed && cardUri && x && x.variables && "tweet_text" in x.variables) {
          x.variables.card_uri = cardUri;
          armed = 0;
        }
        return origJ.apply(this, arguments);
      };
    }

    const wrap = document.createElement("div");
    wrap.id = "_absr_dock";
    wrap.style.cssText = `position:fixed;right:10px;bottom:86px;z-index:2147483647;font-family:system-ui,sans-serif;transform:scale(${uiPref.scale});transform-origin:bottom right;opacity:${uiPref.opacity};touch-action:none;max-width:92vw;`;
    wrap.innerHTML = `
      <div id="_absr_fab" style="background:linear-gradient(135deg,#00E676,#0EA5E9);color:#000;font-weight:900;font-size:11px;padding:7px 12px;border-radius:20px;box-shadow:0 4px 16px rgba(0,230,118,0.5);cursor:move;user-select:none;display:inline-flex;align-items:center;gap:4px;">🦊 PRO</div>
      <div id="_absr_panel" style="display:none;width:255px;max-width:88vw;background:#0B1220;color:#F1F5F9;border:1.5px solid #00E676;border-radius:14px;padding:9px;margin-top:6px;box-shadow:0 12px 30px rgba(0,0,0,0.92);font-size:11px;touch-action:auto;">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;padding-bottom:4px;border-bottom:1px solid #1E293B;">
          <b style="color:#00E676;font-size:11.5px;">⚡ Anti BSR Pro Dock</b>
          <span id="_absr_close" style="color:#F43F5E;font-weight:900;padding:2px 6px;cursor:pointer;">✕</span>
        </div>
        <div style="display:flex;gap:3px;margin-bottom:7px;">
          <button id="_t_id" style="flex:1;background:#0284C7;color:#fff;border:0;border-radius:6px;padding:5px 2px;font-weight:700;font-size:10px;">👤ID</button>
          <button id="_t_v2" style="flex:1;background:#059669;color:#fff;border:0;border-radius:6px;padding:5px 2px;font-weight:700;font-size:10px;">🚀V2</button>
          <button id="_t_ai" style="flex:1;background:#7C3AED;color:#fff;border:0;border-radius:6px;padding:5px 2px;font-weight:700;font-size:10px;">🤖AI</button>
          <button id="_t_bm" style="flex:1;background:#D97706;color:#fff;border:0;border-radius:6px;padding:5px 2px;font-weight:700;font-size:10px;">🔖JS</button>
          <button id="_t_ui" style="flex:1;background:#334155;color:#fff;border:0;border-radius:6px;padding:5px 2px;font-weight:700;font-size:10px;">⚙️UI</button>
        </div>

        <div id="_b_id">
          <div style="display:flex;gap:4px;margin-bottom:5px;">
            <button id="_id_gen" style="flex:1;background:#00E676;color:#000;border:0;border-radius:6px;padding:5px;font-weight:800;">🎲 Free API ID</button>
            <button id="_id_fill" style="flex:1;background:#38BDF8;color:#000;border:0;border-radius:6px;padding:5px;font-weight:800;">⚡ Auto-Fill</button>
          </div>
          <textarea id="_id_out" style="width:100%;height:78px;box-sizing:border-box;background:#070B14;color:#00E676;border:1px solid #1E293B;border-radius:6px;padding:5px;font-size:10.5px;"></textarea>
          <div style="display:flex;gap:4px;margin-top:4px;">
            <button id="_id_copy" style="flex:1;background:#1E293B;color:#fff;border:0;border-radius:6px;padding:5px;font-weight:700;">📋 Copy</button>
            <button id="_id_save" style="flex:1;background:#10B981;color:#000;border:0;border-radius:6px;padding:5px;font-weight:800;">💾 Save ID</button>
          </div>
        </div>

        <div id="_b_v2" style="display:none;">
          <div style="display:flex;gap:4px;margin-bottom:4px;">
            <input id="_v2_link" placeholder="Ads Tweet Link" style="flex:1;background:#070B14;color:#fff;border:1px solid #38BDF8;border-radius:5px;padding:4px;font-size:11px;">
            <button id="_v2_get" style="background:#10B981;color:#000;border:0;border-radius:5px;padding:4px 7px;font-weight:800;">Get</button>
          </div>
          <input id="_v2_card" placeholder="card://..." style="width:100%;box-sizing:border-box;background:#070B14;color:#00E676;border:1px solid #1E293B;border-radius:5px;padding:4px;margin-bottom:4px;font-size:11px;">
          <textarea id="_v2_cap" maxlength="240" placeholder="Caption..." style="width:100%;height:46px;box-sizing:border-box;background:#070B14;color:#fff;border:1px solid #1E293B;border-radius:5px;padding:4px;font-size:11px;"></textarea>
          <button id="_v2_post" style="width:100%;background:#00E676;color:#000;border:0;border-radius:6px;padding:6px;margin-top:4px;font-weight:900;">⚡ AUTO POST CARD</button>
          <div id="_v2_st" style="margin-top:3px;color:#FDE047;font-size:10px;"></div>
        </div>

        <div id="_b_ai" style="display:none;">
          <input id="_ai_prompt" placeholder="Topic (e.g. Viral X Hook)" style="width:100%;box-sizing:border-box;background:#070B14;color:#fff;border:1px solid #A855F7;border-radius:5px;padding:4px;margin-bottom:4px;font-size:11px;">
          <button id="_ai_go" style="width:100%;background:#7C3AED;color:#fff;border:0;border-radius:5px;padding:5px;margin-bottom:4px;font-weight:800;">✨ Generate AI Post</button>
          <textarea id="_ai_out" style="width:100%;height:68px;box-sizing:border-box;background:#070B14;color:#00E676;border:1px solid #1E293B;border-radius:5px;padding:4px;font-size:11px;"></textarea>
          <button id="_ai_copy" style="width:100%;background:#10B981;color:#000;border:0;border-radius:5px;padding:5px;margin-top:4px;font-weight:800;">📋 Copy</button>
        </div>

        <div id="_b_bm" style="display:none;">
          <div id="_bm_list" style="max-height:90px;overflow:auto;margin-bottom:5px;"></div>
          <textarea id="_bm_custom" placeholder="Quick JS..." style="width:100%;height:42px;box-sizing:border-box;background:#070B14;color:#38BDF8;border:1px solid #1E293B;border-radius:5px;padding:4px;font-size:10px;"></textarea>
          <button id="_bm_run" style="width:100%;background:#F59E0B;color:#000;border:0;border-radius:5px;padding:5px;margin-top:4px;font-weight:800;">▶ Run JS</button>
        </div>

        <div id="_b_ui" style="display:none;">
          <label style="font-size:10px;color:#94A3B8;">Size Scale:</label>
          <input id="_ui_sc" type="range" min="0.75" max="1.25" step="0.05" value="${uiPref.scale}" style="width:100%;margin-bottom:4px;">
          <label style="font-size:10px;color:#94A3B8;">Opacity:</label>
          <input id="_ui_op" type="range" min="0.45" max="1" step="0.05" value="${uiPref.opacity}" style="width:100%;margin-bottom:5px;">
          <button id="_vid_scan" style="width:100%;background:#0284C7;color:#fff;border:0;border-radius:5px;padding:5px;margin-bottom:4px;font-weight:700;">🎬 Scan Playable MP4 Videos</button>
          <div id="_vid_box" style="max-height:70px;overflow:auto;font-size:10px;color:#67E8F9;margin-bottom:4px;"></div>
          <div style="display:flex;gap:4px;">
            <button id="_ui_reset" style="flex:1;background:#334155;color:#fff;border:0;border-radius:5px;padding:5px;font-weight:700;">🔄 Reset Pos</button>
            <button id="_ui_bug" style="flex:1;background:#E11D48;color:#fff;border:0;border-radius:5px;padding:5px;font-weight:700;">🐛 Bug Log</button>
          </div>
        </div>
      </div>
    `;
    document.body.appendChild(wrap);

    const fab = document.getElementById("_absr_fab");
    const panel = document.getElementById("_absr_panel");

    // STRICT BOUNDARY CLAMP -> Floating Button can NEVER escape the screen!
    function clampToViewport(rVal, bVal) {
      const vw = Math.max(260, window.innerWidth || 360);
      const vh = Math.max(400, window.innerHeight || 700);
      const isOpen = panel.style.display !== "none";
      const minR = 8;
      const maxR = isOpen ? Math.max(10, vw - 265) : Math.max(10, vw - 76);
      const minB = 64;
      const maxB = isOpen ? Math.max(70, vh - 310) : Math.max(70, vh - 110);
      const cr = Math.max(minR, Math.min(maxR, isNaN(rVal) ? 10 : rVal));
      const cb = Math.max(minB, Math.min(maxB, isNaN(bVal) ? 86 : bVal));
      wrap.style.right = cr + "px";
      wrap.style.bottom = cb + "px";
      return { right: cr, bottom: cb };
    }

    const savedPos = JSON.parse(localStorage.getItem("_absr_fab_pos") || '{"right":10,"bottom":86}');
    clampToViewport(savedPos.right, savedPos.bottom);
    window.addEventListener("resize", () => {
      clampToViewport(parseFloat(wrap.style.right), parseFloat(wrap.style.bottom));
    });

    let sx = 0, sy = 0, sr = 10, sb = 86, dragged = false;
    fab.addEventListener("touchstart", e => {
      const t = e.touches[0];
      sx = t.clientX; sy = t.clientY;
      sr = parseFloat(wrap.style.right) || 10;
      sb = parseFloat(wrap.style.bottom) || 86;
      dragged = false;
    }, { passive: true });
    fab.addEventListener("touchmove", e => {
      const t = e.touches[0];
      const dx = sx - t.clientX, dy = sy - t.clientY;
      if (Math.abs(dx) > 6 || Math.abs(dy) > 6) {
        dragged = true;
        clampToViewport(sr + dx, sb + dy);
      }
    }, { passive: true });
    fab.addEventListener("touchend", () => {
      const clamped = clampToViewport(parseFloat(wrap.style.right), parseFloat(wrap.style.bottom));
      if (dragged) localStorage.setItem("_absr_fab_pos", JSON.stringify(clamped));
    });
    fab.addEventListener("click", () => {
      if (dragged) return;
      panel.style.display = panel.style.display === "none" ? "block" : "none";
      clampToViewport(parseFloat(wrap.style.right), parseFloat(wrap.style.bottom));
    });
    document.getElementById("_absr_close").onclick = () => {
      panel.style.display = "none";
      clampToViewport(parseFloat(wrap.style.right), parseFloat(wrap.style.bottom));
    };

    const showTab = (id) => ["_b_id","_b_v2","_b_ai","_b_bm","_b_ui"].forEach(b => document.getElementById(b).style.display = b === id ? "block" : "none");
    document.getElementById("_t_id").onclick = () => showTab("_b_id");
    document.getElementById("_t_v2").onclick = () => showTab("_b_v2");
    document.getElementById("_t_ai").onclick = () => showTab("_b_ai");
    document.getElementById("_t_bm").onclick = () => showTab("_b_bm");
    document.getElementById("_t_ui").onclick = () => showTab("_b_ui");

    let curId = null;
    document.getElementById("_id_gen").onclick = async () => {
      const out = document.getElementById("_id_out");
      out.value = "Fetching Free API...";
      const months = ["January","February","March","April","May","June","July","August","September","October","November","December"];
      try {
        const res = await fetch("https://randomuser.me/api/?nat=us,gb,au,ca", { cache: "no-store" });
        const j = await res.json();
        const u = j.results[0];
        const dobDate = new Date(u.dob.date);
        const yr = Math.min(2003, Math.max(1989, dobDate.getFullYear()));
        const mn = dobDate.getMonth() + 1;
        const dy = Math.min(28, Math.max(1, dobDate.getDate()));
        curId = {
          name: u.name.first + " " + u.name.last,
          user: (u.name.first + u.name.last + Math.floor(100 + Math.random()*899)).toLowerCase().replace(/[^a-z0-9]/g, ""),
          dob: `${months[mn-1]} ${dy}, ${yr}`,
          pass: "Ax#" + Math.floor(100000 + Math.random()*899999) + "kZ!",
          email: u.email
        };
      } catch (e) {
        const fn = ["Liam","Noah","Ethan","Mason","Lucas","Maya","Emma","Aria","Owen","Leo"];
        const ln = ["Miller","Davis","Wilson","Clark","Carter","Brooks","Hayes","Reed","Cole"];
        const f = fn[Math.floor(Math.random()*fn.length)], l = ln[Math.floor(Math.random()*ln.length)];
        const yr = 1991 + Math.floor(Math.random()*12), mn = 1 + Math.floor(Math.random()*12), dy = 1 + Math.floor(Math.random()*28);
        const uname = (f + l + Math.floor(100 + Math.random()*899)).toLowerCase();
        curId = { name: f + " " + l, user: uname, dob: `${months[mn-1]} ${dy}, ${yr}`, pass: "Rx#" + Math.floor(100000 + Math.random()*899999) + "mP!", email: uname + "@duck.com" };
      }
      out.value = `Name: ${curId.name}\nUser: @${curId.user}\nDOB: ${curId.dob}\nPass: ${curId.pass}\nEmail: ${curId.email}`;
    };
    document.getElementById("_id_copy").onclick = () => navigator.clipboard?.writeText(document.getElementById("_id_out").value);
    document.getElementById("_id_save").onclick = () => {
      if (!curId) return;
      browser.runtime.sendMessage({ type: "CREDS_CAPTURED", user: curId.user, email: curId.email, pass: curId.pass }).catch(() => {});
      alert("Saved to Current Profile ✅");
    };
    document.getElementById("_id_fill").onclick = () => {
      if (!curId) return alert("Tap 'Free API ID' first!");
      const setVal = (el, val) => {
        const proto = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, "value");
        if (proto && proto.set) proto.set.call(el, val); else el.value = val;
        el.dispatchEvent(new Event("input", { bubbles: true }));
        el.dispatchEvent(new Event("change", { bubbles: true }));
      };
      document.querySelectorAll("input").forEach(el => {
        const k = ((el.name || "") + " " + (el.autocomplete || "") + " " + (el.placeholder || "")).toLowerCase();
        if (el.type === "password" || k.includes("pass")) setVal(el, curId.pass);
        else if (el.type === "email" || k.includes("email")) setVal(el, curId.email);
        else if (k.includes("name") && !k.includes("user")) setVal(el, curId.name);
        else if (k.includes("user")) setVal(el, curId.user);
      });
    };

    const st = m => document.getElementById("_v2_st").textContent = m;
    document.getElementById("_v2_get").onclick = async () => {
      const u = document.getElementById("_v2_link").value.trim() || location.href;
      const id = (u.match(/status\/(\d{15,22})/) || [])[1];
      if (!id) return st("Invalid Tweet Link");
      st("Fetching...");
      try {
        const res = await fetch("https://cdn.syndication.twimg.com/tweet-result?id=" + id + "&lang=en");
        const m = (await res.text()).match(R);
        if (m) { cardUri = m[0]; document.getElementById("_v2_card").value = m[0]; st("Card Ready ✅"); }
        else st("No Card Found");
      } catch (e) { st("API Err"); }
    };
    document.getElementById("_v2_post").onclick = () => {
      cardUri = document.getElementById("_v2_card").value.trim();
      if (!R.test(cardUri)) return st("No valid card://");
      armed = 1;
      const cap = document.getElementById("_v2_cap").value;
      panel.style.display = "none";
      const box = document.querySelector('[data-testid="tweetTextarea_0"],[role="textbox"]');
      if (box) {
        box.focus();
        if (cap) document.execCommand("insertText", false, cap + "\u200B");
        setTimeout(() => { const btn = document.querySelector('[data-testid*="tweetButton"]'); if (btn) btn.click(); }, 400);
      }
    };

    document.getElementById("_ai_go").onclick = async () => {
      const prompt = document.getElementById("_ai_prompt").value.trim() || "Short catchy viral X post under 120 chars";
      const out = document.getElementById("_ai_out");
      out.value = "Generating...";
      if (geminiKey && geminiKey.length > 15) {
        try {
          const r = await fetch(`https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=${encodeURIComponent(geminiKey)}`, {
            method: "POST", headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ contents: [{ parts: [{ text: prompt }] }] })
          });
          const j = await r.json();
          out.value = j.candidates?.[0]?.content?.parts?.[0]?.text || "No response";
          return;
        } catch (e) {}
      }
      const hooks = ["Wait till the last 3 seconds... 🔥👇", "Full unedited clip dropped here 👀⚡", "Watch before it's gone 🚀👇"];
      out.value = hooks[Math.floor(Math.random()*hooks.length)];
    };
    document.getElementById("_ai_copy").onclick = () => navigator.clipboard?.writeText(document.getElementById("_ai_out").value);

    const bmBox = document.getElementById("_bm_list");
    if (bms.length === 0) bmBox.innerHTML = `<div style="color:#94A3B8;font-size:10px;">Add bookmarklets from Tools tab.</div>`;
    else bms.forEach((b, idx) => {
      const btn = document.createElement("button");
      btn.textContent = "▶ " + (b.name || ("Script #" + (idx+1)));
      btn.style.cssText = "width:100%;text-align:left;background:#162033;color:#38BDF8;border:1px solid #1E293B;border-radius:5px;padding:5px;margin-bottom:3px;font-size:10.5px;font-weight:700;";
      btn.onclick = () => {
        try {
          let code = (b.code || "").trim();
          if (code.startsWith("javascript:")) code = decodeURIComponent(code.slice(11));
          (new Function(code))();
        } catch (err) { alert("BM Err: " + err); }
      };
      bmBox.appendChild(btn);
    });
    document.getElementById("_bm_run").onclick = () => {
      try { (new Function(document.getElementById("_bm_custom").value))(); } catch (e) { alert("Err: " + e); }
    };

    const saveUi = () => {
      const sc = parseFloat(document.getElementById("_ui_sc").value);
      const op = parseFloat(document.getElementById("_ui_op").value);
      wrap.style.transform = `scale(${sc})`; wrap.style.opacity = op;
      localStorage.setItem("_absr_ui_pref", JSON.stringify({ scale: sc, opacity: op }));
    };
    document.getElementById("_ui_sc").oninput = saveUi;
    document.getElementById("_ui_op").oninput = saveUi;
    document.getElementById("_ui_reset").onclick = () => {
      wrap.style.transform = "scale(1)"; wrap.style.opacity = "0.95";
      clampToViewport(10, 86);
      localStorage.removeItem("_absr_fab_pos"); localStorage.removeItem("_absr_ui_pref");
    };

    // Playable MP4 Scanner (also checks DOM <video> tags directly!)
    document.getElementById("_vid_scan").onclick = async () => {
      const res = await browser.runtime.sendMessage({ type: "GET_VIDEOS_FROM_CONTENT" }).catch(() => ({}));
      const mp4s = Array.isArray(res && res.mp4) ? [...res.mp4] : [];
      document.querySelectorAll("video, video source").forEach(el => {
        const src = el.currentSrc || el.src;
        if (src && src.startsWith("http") && /\.mp4(\?|$)/i.test(src) && !mp4s.includes(src)) {
          mp4s.unshift(src);
        }
      });
      const box = document.getElementById("_vid_box");
      box.innerHTML = "";
      if (!mp4s.length) {
        box.innerHTML = "<div style='color:#FDE047;'>কোনো ডাইরেক্ট .mp4 পাওয়া যায়নি। আগে ভিডিওটা ২ সেকেন্ড Play করে আবার Scan দাও!</div>";
        return;
      }
      mp4s.forEach((v, i) => {
        const a = document.createElement("button");
        a.textContent = "📥 Playable MP4 #" + (i+1);
        a.style.cssText = "display:block;width:100%;background:#059669;color:#fff;border:0;border-radius:4px;padding:5px;margin-bottom:4px;font-size:10px;font-weight:800;";
        a.onclick = () => browser.runtime.sendMessage({ type: "DOWNLOAD_URL", url: v }).catch(() => {});
        box.appendChild(a);
      });
    };
    document.getElementById("_ui_bug").onclick = () => {
      const note = prompt("সমস্যার ছোট্ট নোট লিখো (bug_report.txt-এ সেভ হবে):", "Page issue");
      if (note !== null) {
        browser.runtime.sendMessage({ type: "BUG_SNAPSHOT", url: location.href, note: note || "Snapshot" }).catch(() => {});
        alert("Bug saved ✅");
      }
    };
  }

  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", boot);
  else boot();
})();
