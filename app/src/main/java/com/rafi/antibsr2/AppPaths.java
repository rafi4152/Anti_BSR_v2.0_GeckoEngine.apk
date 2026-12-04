package com.rafi.antibsr2;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Environment;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;

public class AppPaths {

    public static final String DEFAULT_FOLDER = "/storage/emulated/0/\uD83D\uDFE2My-Anti-Browser\uD83D\uDFE2";

    public static boolean hasAllFilesAccess() {
        if (Build.VERSION.SDK_INT >= 30) {
            return Environment.isExternalStorageManager();
        }
        return true;
    }

    public static File getWorkspaceDir(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences("ABSR_V2", Context.MODE_PRIVATE);
        String custom = sp.getString("path_workspace", DEFAULT_FOLDER).trim();
        File target = new File(custom.isEmpty() ? DEFAULT_FOLDER : custom);
        if (ensureWritable(target)) return target;

        // Safe fallback if Android 11+ All-Files permission not granted yet
        File fb = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "AntiBSR_Pro");
        if (ensureWritable(fb)) return fb;

        File internal = new File(ctx.getExternalFilesDir(null), "AntiBSR_Pro");
        internal.mkdirs();
        return internal;
    }

    public static File getBackupDir(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences("ABSR_V2", Context.MODE_PRIVATE);
        String custom = sp.getString("path_backup", "").trim();
        File d = custom.isEmpty() ? new File(getWorkspaceDir(ctx), "Backups") : new File(custom);
        if (ensureWritable(d)) return d;
        File fb = new File(getWorkspaceDir(ctx), "Backups");
        fb.mkdirs();
        return fb;
    }

    public static String getDownloadSubDir(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences("ABSR_V2", Context.MODE_PRIVATE);
        String sub = sp.getString("path_download_sub", "AntiBSR_Downloads").trim();
        return sub.isEmpty() ? "AntiBSR_Downloads" : sub;
    }

    public static File getHotPatchFile(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences("ABSR_V2", Context.MODE_PRIVATE);
        String custom = sp.getString("path_hotpatch", "").trim();
        File f = custom.isEmpty() ? new File(getWorkspaceDir(ctx), "hotpatch.js") : new File(custom);
        if (!f.exists()) {
            try {
                if (f.getParentFile() != null) f.getParentFile().mkdirs();
                FileOutputStream fos = new FileOutputStream(f);
                fos.write(DEFAULT_HOTPATCH_TEMPLATE.getBytes("UTF-8"));
                fos.close();
            } catch (Exception ignored) {}
        }
        return f;
    }

    public static File getBugReportFile(Context ctx) {
        File f = new File(getWorkspaceDir(ctx), "bug_report.txt");
        if (f.getParentFile() != null) f.getParentFile().mkdirs();
        return f;
    }

    public static String readHotPatchCode(Context ctx) {
        try {
            File f = getHotPatchFile(ctx);
            if (!f.exists() || f.length() > 250000) return "";
            BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line).append("\n");
            br.close();
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private static boolean ensureWritable(File dir) {
        try {
            if (!dir.exists()) dir.mkdirs();
            if (!dir.exists() || !dir.isDirectory()) return false;
            File test = new File(dir, ".write_test");
            FileOutputStream fos = new FileOutputStream(test);
            fos.write(1);
            fos.close();
            test.delete();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static final String DEFAULT_HOTPATCH_TEMPLATE =
        "// =========================================================================\n" +
        "// 🦊 ANTI BSR v2.0 PRO — INSTANT HOT-PATCH ENGINE (hotpatch.js)\n" +
        "// =========================================================================\n" +
        "// 📌 এই ফাইলটা এডিট করে সেভ দিলেই ব্রাউজার রিলোড করলে ১০ সেকেন্ডে আপডেট হবে!\n" +
        "//    কোনো নতুন APK বিল্ড বা GitHub Push লাগবে না।\n" +
        "//\n" +
        "// 🤖 AI EDITING GUARDRAILS (যেকোনো AI-কে এই ফাইল এডিট করতে দিলে এই নিয়ম মানবে):\n" +
        "//   1. MAX SIZE LIMIT: 150 KB-এর নিচে রাখবে, নাহলে পেজ লোড স্লো হবে।\n" +
        "//   2. DO NOT MODIFY navigator.webdriver / Canvas / WebGL — নাহলে BrowserScan-এ\n" +
        "//      'Masking detected' আসবে! (Native GeckoView C++ এগুলো নিজেই হ্যান্ডেল করে।)\n" +
        "//   3. SAFE ARGUMENTS AVAILABLE: (browser, stg, isX)\n" +
        "//      - browser.runtime.sendMessage({ type: 'BUG_SNAPSHOT', url: location.href, note: '...' })\n" +
        "//      - browser.runtime.sendMessage({ type: 'DOWNLOAD_URL', url: 'https://...' })\n" +
        "//   4. RETURN VALUE:\n" +
        "//      - return false; -> অ্যাপের বিল্ট-ইন PRO Dock চালু থাকবে (Recommended)\n" +
        "//      - return true;  -> শুধু তোমার নিজের কাস্টম Dock চালু হবে (বিল্ট-ইন অফ থাকবে)\n" +
        "//   5. AUTO SELF-HEAL: এই ফাইলে কোনো Syntax Error হলে অ্যাপ ক্র্যাশ করবে না;\n" +
        "//      অটোমেটিক বিল্ট-ইন Dock চালু হবে এবং এররটা পাশের bug_report.txt-এ সেভ হবে!\n" +
        "// =========================================================================\n\n" +
        "// উদাহরণ: নিচে তোমার নিজের ছোট্ট অটোমেশন বা X কাস্টম স্ক্রিপ্ট বসাতে পারো:\n" +
        "try {\n" +
        "  // Custom logic goes here...\n" +
        "} catch (e) {\n" +
        "  console.error('HotPatch Error:', e);\n" +
        "}\n\n" +
        "return false;\n";
}
