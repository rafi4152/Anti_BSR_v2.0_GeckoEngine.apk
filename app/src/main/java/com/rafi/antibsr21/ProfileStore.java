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
