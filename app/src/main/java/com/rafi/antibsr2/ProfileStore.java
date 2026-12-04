package com.rafi.antibsr2;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Environment;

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

    private static final String[] MODELS = {
        "Pixel 9 Pro", "Pixel 8 Pro", "SM-S928B (S24 Ultra)", "SM-A556E (A55)",
        "RMX3840 (Realme)", "CPH2581 (OnePlus)", "23116PN5BC (Xiaomi 14)"
    };
    private static final String[] RES = {"360x800", "384x854", "393x873", "412x915"};

    public static File getInternalRoot(Context ctx) {
        File dir = new File(ctx.getFilesDir(), "antibsr_v2_data");
        if (!dir.exists()) dir.mkdirs();
        new File(dir, "profiles").mkdirs();
        new File(dir, "logs").mkdirs();
        return dir;
    }

    public static File getExportDir() {
        File d = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "AntiBSR_v2_Exports");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public static String bdTime() {
        SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a, dd MMM", Locale.US);
        sdf.setTimeZone(TimeZone.getTimeZone("Asia/Dhaka"));
        return sdf.format(new Date());
    }

    // Authentic GeckoView 134 UA matching REAL device Android version -> Prevents BrowserScan "Masking detected"!
    public static String generateAuthenticNativeUA() {
        String realAnd = Build.VERSION.RELEASE != null ? Build.VERSION.RELEASE : "14";
        return "Mozilla/5.0 (Android " + realAnd + "; Mobile; rv:134.0) Gecko/134.0 Firefox/134.0";
    }

    public static String generateRandomFirefoxUA() {
        Random r = new Random();
        String[] ands = {"13", "14", "15"};
        String[] ffs = {"134.0", "133.0", "132.0"};
        String a = ands[r.nextInt(ands.length)];
        String ff = ffs[r.nextInt(ffs.length)];
        return "Mozilla/5.0 (Android " + a + "; Mobile; rv:" + ff + ") Gecko/" + ff + " Firefox/" + ff;
    }

    public static String randomResolution() { return RES[new Random().nextInt(RES.length)]; }
    public static String randomDeviceLabel() { return MODELS[new Random().nextInt(MODELS.length)]; }

    public static void logBug(Context ctx, String tag, String msg) {
        try {
            File f = new File(new File(getInternalRoot(ctx), "logs"), "bug_report.txt");
            FileOutputStream fos = new FileOutputStream(f, true);
            fos.write(("[" + bdTime() + "] [" + tag + "] " + msg + "\n").getBytes("UTF-8"));
            fos.close();
        } catch (Exception ignored) {}
    }

    public static File exportBugReportToDownloads(Context ctx) throws Exception {
        File src = new File(new File(getInternalRoot(ctx), "logs"), "bug_report.txt");
        File out = new File(getExportDir(), "AntiBSR_BugReport_" + System.currentTimeMillis() + ".txt");
        FileOutputStream fos = new FileOutputStream(out);
        if (src.exists()) {
            FileInputStream fis = new FileInputStream(src);
            byte[] buf = new byte[4096];
            int n;
            while ((n = fis.read(buf)) > 0) fos.write(buf, 0, n);
            fis.close();
        } else {
            fos.write(("[" + bdTime() + "] Zero crashes logged.\n").getBytes("UTF-8"));
        }
        fos.close();
        return out;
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

    public static JSONArray loadProfiles(Context ctx) {
        return loadArray(new File(new File(getInternalRoot(ctx), "profiles"), "profiles.json"));
    }

    public static void saveProfiles(Context ctx, JSONArray arr) {
        saveArray(new File(new File(getInternalRoot(ctx), "profiles"), "profiles.json"), arr);
    }

    public static JSONArray loadProxies(Context ctx) {
        return loadArray(new File(new File(getInternalRoot(ctx), "profiles"), "proxies.json"));
    }

    public static void saveProxies(Context ctx, JSONArray arr) {
        saveArray(new File(new File(getInternalRoot(ctx), "profiles"), "proxies.json"), arr);
    }

    public static JSONArray loadBookmarklets(Context ctx) {
        File f = new File(new File(getInternalRoot(ctx), "profiles"), "bookmarklets.json");
        JSONArray arr = loadArray(f);
        if (arr.length() == 0) {
            try {
                arr.put(new JSONObject().put("name", "Scroll Bottom Fast").put("code", "window.scrollTo(0, document.body.scrollHeight);"));
                arr.put(new JSONObject().put("name", "Copy Current URL").put("code", "navigator.clipboard.writeText(location.href);alert('Copied: '+location.href);"));
                arr.put(new JSONObject().put("name", "Show Page Cookies").put("code", "alert(document.cookie || 'HttpOnly protected - use Cookie button');"));
                saveArray(f, arr);
            } catch (Exception ignored) {}
        }
        return arr;
    }

    public static void saveBookmarklets(Context ctx, JSONArray arr) {
        saveArray(new File(new File(getInternalRoot(ctx), "profiles"), "bookmarklets.json"), arr);
    }

    public static JSONArray loadTrash(Context ctx) {
        return loadArray(new File(new File(getInternalRoot(ctx), "profiles"), "trash.json"));
    }

    public static void saveTrash(Context ctx, JSONArray arr) {
        saveArray(new File(new File(getInternalRoot(ctx), "profiles"), "trash.json"), arr);
    }

    public static void updateProfileById(Context ctx, String id, String key, String val, String status) {
        if (id == null || id.isEmpty()) return;
        try {
            JSONArray arr = loadProfiles(ctx);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                if (id.equals(o.optString("id"))) {
                    o.put(key, val);
                    if (status != null) o.put("x_status", status);
                    arr.put(i, o);
                    saveProfiles(ctx, arr);
                    return;
                }
            }
        } catch (Exception ignored) {}
    }

    // 5-Account Exit Backup Guard Tracking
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
            if (o != null && folder.equals(o.optString("folder", "Twitter All Account"))) {
                max = Math.max(max, o.optInt("serial", 0));
            }
        }
        for (int i = 0; i < trash.length(); i++) {
            JSONObject o = trash.optJSONObject(i);
            if (o != null && folder.equals(o.optString("folder", "Twitter All Account"))) {
                max = Math.max(max, o.optInt("serial", 0));
            }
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

    public static File exportProfilesCsv(Context ctx, List<JSONObject> list) throws Exception {
        File out = new File(getExportDir(), "AntiBSR_Sheets_Export_" + System.currentTimeMillis() + ".csv");
        StringBuilder sb = new StringBuilder();
        sb.append("Name,Folder,Tag,Status,Username,Email,Password,DOB,Proxy,CookiesHeader,Notes\n");
        for (JSONObject o : list) {
            sb.append(csvEsc(o.optString("name"))).append(",")
              .append(csvEsc(o.optString("folder"))).append(",")
              .append(csvEsc(o.optString("tag"))).append(",")
              .append(csvEsc(o.optString("x_status"))).append(",")
              .append(csvEsc(o.optString("x_user"))).append(",")
              .append(csvEsc(o.optString("x_email"))).append(",")
              .append(csvEsc(o.optString("x_pass"))).append(",")
              .append(csvEsc(o.optString("dob"))).append(",")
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
        String user = sp.getString("workspace_user", "admin").replaceAll("[^a-zA-Z0-9_]", "_");
        if (dbUrl.isEmpty()) throw new Exception("আগে Settings থেকে Firebase URL সেট করো!");
        if (dbUrl.endsWith("/")) dbUrl = dbUrl.substring(0, dbUrl.length() - 1);
        String endpoint = dbUrl + "/antibsr_v2/" + user + "/profiles.json" + (secret.isEmpty() ? "" : "?auth=" + secret);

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
        File out = new File(getExportDir(), "AntiBSR_Backup_" + System.currentTimeMillis() + ".zip");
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
                if (o.optString("ua").isEmpty()) { o.put("ua", generateAuthenticNativeUA()); fixed++; }
                if (o.optString("fp_mode").isEmpty()) { o.put("fp_mode", "native"); fixed++; }
                arr.put(i, o);
            }
            saveProfiles(ctx, arr);
            return "Doctor Auto-Repair সম্পন্ন ✅ (প্রোফাইল: " + arr.length() + ", ফিক্সড ফিল্ড: " + fixed + ")";
        } catch (Exception e) {
            return "Repair Err: " + e.getMessage();
        }
    }
}
