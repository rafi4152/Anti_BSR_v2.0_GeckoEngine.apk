package com.rafi.antibsr2;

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

    // Combinatorial Real 2025-2026 Updated Mobile Device & Gecko/Firefox Pool (100% Arkose-Safe Real Patterns)
    private static final String[] ANDROID_VERS = {"12", "13", "14", "15", "16"};
    private static final String[] FIREFOX_VERS = {
        "132.0", "132.0.1", "132.0.2",
        "133.0", "133.0.1", "133.0.3",
        "134.0", "134.0.1", "134.0.2",
        "135.0", "135.0.1",
        "136.0", "136.0.1"
    };
    private static final String[] DEVICES = {
        "Pixel 9 Pro", "Pixel 9", "Pixel 8 Pro", "Pixel 8a", "Pixel 7 Pro",
        "Samsung Galaxy S25 Ultra", "Samsung Galaxy S24 Ultra", "Samsung Galaxy S24",
        "Samsung Galaxy A55 5G", "Samsung Galaxy A35 5G", "Samsung Galaxy M34",
        "OnePlus 13", "OnePlus 12R", "OnePlus Nord 4",
        "Xiaomi 14 Pro", "Xiaomi 14T", "Redmi Note 13 Pro", "POCO F6",
        "Realme GT 6", "Realme 13 Pro", "Realme C55", "Realme Note 50",
        "Nothing Phone (2a)", "Vivo V40 Pro", "OPPO Reno 12"
    };
    private static final String[] RES = {
        "360x800", "384x854", "390x844", "393x873", "412x915", "412x892", "428x926", "430x932"
    };
    private static final int[] CORES = {4, 6, 8};
    private static final int[] RAMS = {4, 6, 8, 12};

    public static File getInternalRoot(Context ctx) {
        File dir = new File(ctx.getFilesDir(), "antibsr_pro2_db");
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

    // Generates unique, real, updated Firefox Android User-Agents (Zero Fake Chrome-on-Gecko Mismatch!)
    public static String generateRandomFirefoxUA() {
        Random r = new Random();
        String a = ANDROID_VERS[r.nextInt(ANDROID_VERS.length)];
        String ff = FIREFOX_VERS[r.nextInt(FIREFOX_VERS.length)];
        String rv = ff.contains(".") ? ff.substring(0, ff.indexOf(".") + 2) : ff;
        if (r.nextInt(10) == 0) {
            return "Mozilla/5.0 (Android " + a + "; Tablet; rv:" + rv + ") Gecko/" + rv + " Firefox/" + ff;
        }
        return "Mozilla/5.0 (Android " + a + "; Mobile; rv:" + rv + ") Gecko/" + rv + " Firefox/" + ff;
    }

    public static String randomResolution() { return RES[new Random().nextInt(RES.length)]; }
    public static String randomDeviceLabel() { return DEVICES[new Random().nextInt(DEVICES.length)]; }
    public static int randomCores() { return CORES[new Random().nextInt(CORES.length)]; }
    public static int randomRam() { return RAMS[new Random().nextInt(RAMS.length)]; }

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
            StringBuilder sb = new StringBuilder();
            String line;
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

    public static JSONArray loadBookmarks(Context ctx) {
        File f = new File(getInternalRoot(ctx), "bookmarks.json");
        JSONArray arr = loadArray(f);
        if (arr.length() == 0) {
            try {
                arr.put(new JSONObject().put("title", "📢 X Ads Manager").put("url", "https://ads.x.com/"));
                arr.put(new JSONObject().put("title", "𝕏 Home").put("url", "https://x.com/home"));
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
                arr.put(new JSONObject().put("name", "Scroll Bottom Fast").put("code", "window.scrollTo(0, document.body.scrollHeight);"));
                arr.put(new JSONObject().put("name", "Copy Current URL").put("code", "navigator.clipboard.writeText(location.href);alert('Copied: '+location.href);"));
                saveArray(f, arr);
            } catch (Exception ignored) {}
        }
        return arr;
    }
    public static void saveBookmarklets(Context ctx, JSONArray arr) { saveArray(new File(getInternalRoot(ctx), "bookmarklets.json"), arr); }

    public static JSONArray loadTrash(Context ctx) { return loadArray(new File(getInternalRoot(ctx), "trash.json")); }
    public static void saveTrash(Context ctx, JSONArray arr) { saveArray(new File(getInternalRoot(ctx), "trash.json"), arr); }

    public static void updateProfileFields(Context ctx, String id, JSONObject updates) {
        if (id == null || id.isEmpty() || updates == null) return;
        try {
            JSONArray arr = loadProfiles(ctx);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                if (id.equals(o.optString("id"))) {
                    java.util.Iterator<String> it = updates.keys();
                    while (it.hasNext()) {
                        String k = it.next();
                        o.put(k, updates.get(k));
                    }
                    arr.put(i, o);
                    saveProfiles(ctx, arr);
                    return;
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
        SharedPreferences sp = ctx.getSharedPreferences("ABSR_V2", Context.MODE_PRIVATE);
        int cnt = sp.getInt("unsynced_exits", 0) + 1;
        sp.edit().putInt("unsynced_exits", cnt).putString("last_exited_id", profileId).apply();
    }

    public static int getUnsyncedExits(Context ctx) {
        return ctx.getSharedPreferences("ABSR_V2", Context.MODE_PRIVATE).getInt("unsynced_exits", 0);
    }

    public static int getBackupGuardLimit(Context ctx) {
        return ctx.getSharedPreferences("ABSR_V2", Context.MODE_PRIVATE).getInt("backup_guard_limit", 5);
    }

    public static void resetUnsyncedExits(Context ctx) {
        ctx.getSharedPreferences("ABSR_V2", Context.MODE_PRIVATE).edit().putInt("unsynced_exits", 0).apply();
    }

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
        List<JSONObject> inF = new ArrayList<>();
        List<JSONObject> outF = new ArrayList<>();
        for (int i = 0; i < profiles.length(); i++) {
            JSONObject o = profiles.optJSONObject(i);
            if (o == null) continue;
            if ("All Profiles".equals(folder) || folder.equals(o.optString("folder", "Twitter All Account"))) inF.add(o);
            else outF.add(o);
        }
        Collections.sort(inF, new Comparator<JSONObject>() {
            @Override public int compare(JSONObject a, JSONObject b) {
                boolean ra = SessionManager.isRunning(a.optString("id"));
                boolean rb = SessionManager.isRunning(b.optString("id"));
                if (ra != rb) return ra ? -1 : 1;
                boolean pa = a.optBoolean("pinned", false);
                boolean pb = b.optBoolean("pinned", false);
                if (pa != pb) return pa ? -1 : 1;
                return Integer.compare(a.optInt("serial", 99999), b.optInt("serial", 99999));
            }
        });
        for (int i = 0; i < inF.size(); i++) {
            try {
                inF.get(i).put("serial", i + 1);
                if (!"All Profiles".equals(folder)) inF.get(i).put("name", prefix + (i + 1));
            } catch (Exception ignored) {}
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
                if ("custom".equals(fpMode)) o.put("ua", generateRandomFirefoxUA());
                else o.put("ua", generateAuthenticNativeUA());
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
        File out = new File(AppPaths.getBackupDir(ctx), "AntiBSR_Sheets_" + System.currentTimeMillis() + ".csv");
        StringBuilder sb = new StringBuilder();
        sb.append("Name,Folder,Tag,Status,Username,Password,Email,DOB,AuthToken,Proxy,CookiesHeader,Notes\n");
        for (JSONObject o : list) {
            String tok = o.optString("auth_token", extractAuthTokenFromHeader(o.optString("cookies_header")));
            sb.append(csvEsc(o.optString("name"))).append(",")
              .append(csvEsc(o.optString("folder"))).append(",")
              .append(csvEsc(o.optString("tag"))).append(",")
              .append(csvEsc(o.optString("x_status"))).append(",")
              .append(csvEsc(o.optString("x_user"))).append(",")
              .append(csvEsc(o.optString("x_pass"))).append(",")
              .append(csvEsc(o.optString("x_email"))).append(",")
              .append(csvEsc(o.optString("dob"))).append(",")
              .append(csvEsc(tok)).append(",")
              .append(csvEsc(o.optString("proxy"))).append(",")
              .append(csvEsc(o.optString("cookies_header"))).append(",")
              .append(csvEsc(o.optString("note"))).append("\n");
        }
        FileOutputStream fos = new FileOutputStream(out);
        fos.write(sb.toString().getBytes("UTF-8"));
        fos.close();
        return out;
    }

    private static String csvEsc(String s) {
        if (s == null) return "\"\"";
        return "\"" + s.replace("\"", "\"\"").replace("\n", " ") + "\"";
    }

    public static String syncToFirebase(Context ctx, boolean upload) throws Exception {
        SharedPreferences sp = ctx.getSharedPreferences("ABSR_V2", Context.MODE_PRIVATE);
        String dbUrl = sp.getString("fb_url", "").trim();
        String secret = sp.getString("fb_secret", "").trim();
        String user = sp.getString("workspace_user", "rafi_admin").replaceAll("[^a-zA-Z0-9_]", "_");
        if (dbUrl.isEmpty()) throw new Exception("আগে Settings থেকে Firebase URL সেট করো!");
        if (dbUrl.endsWith("/")) dbUrl = dbUrl.substring(0, dbUrl.length() - 1);
        String endpoint = dbUrl + "/antibsr_pro2/" + user + "/profiles.json" + (secret.isEmpty() ? "" : "?auth=" + secret);

        HttpURLConnection conn = (HttpURLConnection) new URL(endpoint).openConnection();
        conn.setConnectTimeout(10000); conn.setReadTimeout(10000);
        if (upload) {
            conn.setRequestMethod("PUT"); conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json");
            byte[] data = loadProfiles(ctx).toString().getBytes("UTF-8");
            OutputStream os = conn.getOutputStream(); os.write(data); os.close();
            int code = conn.getResponseCode();
            if (code >= 200 && code < 300) {
                resetUnsyncedExits(ctx);
                return "Firebase ব্যাকআপ সফল ✅ (" + data.length + " bytes)";
            }
            throw new Exception("Firebase HTTP " + code);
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
        File out = new File(AppPaths.getBackupDir(ctx), "AntiBSR_Backup_" + System.currentTimeMillis() + ".zip");
        ZipOutputStream zos = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(out)));
        zipRec(src, src, zos);
        zos.close();
        resetUnsyncedExits(ctx);
        return out;
    }

    private static void zipRec(File root, File cur, ZipOutputStream zos) throws Exception {
        File[] list = cur.listFiles();
        if (list == null) return;
        for (File f : list) {
            if (f.isDirectory()) zipRec(root, f, zos);
            else {
                String rel = root.toURI().relativize(f.toURI()).getPath();
                zos.putNextEntry(new ZipEntry(rel));
                FileInputStream fis = new FileInputStream(f);
                byte[] buf = new byte[4096]; int n;
                while ((n = fis.read(buf)) > 0) zos.write(buf, 0, n);
                fis.close(); zos.closeEntry();
            }
        }
    }

    public static void restoreFullZip(Context ctx, java.io.InputStream is) throws Exception {
        File dest = getInternalRoot(ctx);
        ZipInputStream zis = new ZipInputStream(is);
        ZipEntry ze; byte[] buf = new byte[4096];
        while ((ze = zis.getNextEntry()) != null) {
            File out = new File(dest, ze.getName());
            if (ze.isDirectory()) out.mkdirs();
            else {
                out.getParentFile().mkdirs();
                FileOutputStream fos = new FileOutputStream(out);
                int n; while ((n = zis.read(buf)) > 0) fos.write(buf, 0, n);
                fos.close();
            }
            zis.closeEntry();
        }
        zis.close();
    }

    public static String autoRepairDatabase(Context ctx) {
        try {
            JSONArray arr = loadProfiles(ctx);
            int fixed = 0;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                if (o.optString("id").isEmpty()) { o.put("id", "P_FIX_" + System.currentTimeMillis() + "_" + i); fixed++; }
                if (o.optString("ua").isEmpty()) { o.put("ua", generateRandomFirefoxUA()); fixed++; }
                if (o.optString("fp_mode").isEmpty()) { o.put("fp_mode", "custom"); fixed++; }
                if (o.optString("auth_token").isEmpty()) {
                    String tok = extractAuthTokenFromHeader(o.optString("cookies_header"));
                    if (!tok.isEmpty()) { o.put("auth_token", tok); fixed++; }
                }
                arr.put(i, o);
            }
            saveProfiles(ctx, arr);
            AppPaths.getHotPatchFile(ctx);
            return "Doctor Auto-Repair সম্পন্ন ✅ (প্রোফাইল: " + arr.length() + ", ফিক্সড: " + fixed + ")";
        } catch (Exception e) {
            return "Repair Err: " + e.getMessage();
        }
    }
}
