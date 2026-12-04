package com.rafi.antibsr21;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

public class CookieSqliteHelper {

    public static JSONObject extractXCookiesFromGeckoSqlite(Context ctx, String profileId) {
        JSONObject result = new JSONObject();
        try {
            File dbFile = findCookiesSqlite(ctx.getFilesDir());
            if (dbFile == null || !dbFile.exists()) dbFile = findCookiesSqlite(ctx.getDataDir());
            if (dbFile == null || !dbFile.exists()) return result;

            SQLiteDatabase db = SQLiteDatabase.openDatabase(dbFile.getAbsolutePath(), null, SQLiteDatabase.OPEN_READONLY);
            String sql = "SELECT name, value, host, path, expiry, isSecure, isHttpOnly, originAttributes FROM moz_cookies WHERE host LIKE '%x.com%' OR host LIKE '%twitter.com%'";
            Cursor c = db.rawQuery(sql, null);
            String ctxTag = (profileId != null && !profileId.isEmpty()) ? ("absr_" + profileId) : "";

            Map<String, JSONObject> matched = new LinkedHashMap<>();
            Map<String, JSONObject> fallback = new LinkedHashMap<>();

            while (c.moveToNext()) {
                String name = c.getString(0);
                String val = c.getString(1);
                String host = c.getString(2);
                String path = c.getString(3);
                long exp = c.getLong(4);
                boolean sec = c.getInt(5) == 1;
                boolean http = c.getInt(6) == 1;
                String oa = c.isNull(7) ? "" : c.getString(7);

                JSONObject obj = new JSONObject();
                obj.put("name", name);
                obj.put("value", val);
                obj.put("domain", host);
                obj.put("path", path != null ? path : "/");
                obj.put("expirationDate", exp);
                obj.put("secure", sec);
                obj.put("httpOnly", http);

                if (!ctxTag.isEmpty() && oa.contains(ctxTag)) matched.put(name + "|" + host, obj);
                else fallback.put(name + "|" + host, obj);
            }
            c.close();
            db.close();

            Map<String, JSONObject> map = !matched.isEmpty() ? matched : fallback;
            if (map.isEmpty()) return result;

            StringBuilder hdr = new StringBuilder();
            JSONArray jsonArr = new JSONArray();
            String authToken = "";
            for (JSONObject o : map.values()) {
                String k = o.optString("name"), v = o.optString("value");
                if (hdr.length() > 0) hdr.append("; ");
                hdr.append(k).append("=").append(v);
                if ("auth_token".equals(k) && !v.isEmpty()) authToken = v;
                jsonArr.put(o);
            }
            result.put("count", map.size());
            result.put("authToken", authToken);
            result.put("header", hdr.toString());
            result.put("json", jsonArr.toString(2));
        } catch (Exception e) {
            ProfileStore.logBug(ctx, "SQLITE_CK_ERR", e.toString());
        }
        return result;
    }

    private static File findCookiesSqlite(File dir) {
        if (dir == null || !dir.exists() || !dir.isDirectory()) return null;
        File[] list = dir.listFiles();
        if (list == null) return null;
        for (File f : list) {
            if (f.isFile() && "cookies.sqlite".equals(f.getName())) return f;
            if (f.isDirectory()) {
                File sub = findCookiesSqlite(f);
                if (sub != null) return sub;
            }
        }
        return null;
    }
}
