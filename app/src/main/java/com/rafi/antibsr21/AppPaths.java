package com.rafi.antibsr21;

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
        return Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageManager();
    }

    public static File getWorkspaceDir(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences("ABSR_V21", Context.MODE_PRIVATE);
        String custom = sp.getString("path_workspace", DEFAULT_FOLDER).trim();
        File target = new File(custom.isEmpty() ? DEFAULT_FOLDER : custom);
        if (ensureWritable(target)) return target;
        File fb = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "AntiBSR_21");
        if (ensureWritable(fb)) return fb;
        File internal = new File(ctx.getExternalFilesDir(null), "AntiBSR_21");
        internal.mkdirs();
        return internal;
    }

    public static File getBackupDir(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences("ABSR_V21", Context.MODE_PRIVATE);
        String custom = sp.getString("path_backup", "").trim();
        File d = custom.isEmpty() ? new File(getWorkspaceDir(ctx), "Backups_2.1") : new File(custom);
        if (ensureWritable(d)) return d;
        File fb = new File(getWorkspaceDir(ctx), "Backups_2.1");
        fb.mkdirs();
        return fb;
    }

    public static String getDownloadSubDir(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences("ABSR_V21", Context.MODE_PRIVATE);
        String sub = sp.getString("path_download_sub", "AntiBSR_Downloads").trim();
        return sub.isEmpty() ? "AntiBSR_Downloads" : sub;
    }

    public static File getHotPatchFile(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences("ABSR_V21", Context.MODE_PRIVATE);
        String custom = sp.getString("path_hotpatch", "").trim();
        File f = custom.isEmpty() ? new File(getWorkspaceDir(ctx), "hotpatch_21.js") : new File(custom);
        if (!f.exists()) {
            try {
                if (f.getParentFile() != null) f.getParentFile().mkdirs();
                FileOutputStream fos = new FileOutputStream(f);
                fos.write(DEFAULT_HOTPATCH.getBytes("UTF-8"));
                fos.close();
            } catch (Exception ignored) {}
        }
        return f;
    }

    public static File getBugReportFile(Context ctx) {
        File f = new File(getWorkspaceDir(ctx), "bug_report_21.txt");
        if (f.getParentFile() != null) f.getParentFile().mkdirs();
        return f;
    }

    public static String readHotPatchCode(Context ctx) {
        try {
            File f = getHotPatchFile(ctx);
            if (!f.exists() || f.length() > 250000) return "";
            BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
            StringBuilder sb = new StringBuilder(); String line;
            while ((line = br.readLine()) != null) sb.append(line).append("\n");
            br.close();
            return sb.toString();
        } catch (Exception e) { return ""; }
    }

    private static boolean ensureWritable(File dir) {
        try {
            if (!dir.exists()) dir.mkdirs();
            if (!dir.exists() || !dir.isDirectory()) return false;
            File test = new File(dir, ".write_test");
            FileOutputStream fos = new FileOutputStream(test); fos.write(1); fos.close(); test.delete();
            return true;
        } catch (Exception e) { return false; }
    }

    private static final String DEFAULT_HOTPATCH =
        "// 🦊 Anti BSR 2.1 (Firefox Engine) Hot-Patch File (hotpatch_21.js)\n" +
        "// DO NOT modify navigator.webdriver/Canvas/WebGL. Keep under 100 KB. Always end with return false;\n" +
        "try {\n  // Custom JS here\n} catch (e) {}\nreturn false;\n";
}
