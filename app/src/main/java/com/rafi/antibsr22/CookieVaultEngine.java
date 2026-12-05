package com.rafi.antibsr22;

import android.content.Context;
import android.webkit.CookieManager;
import android.webkit.WebStorage;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.util.LinkedHashMap;
import java.util.Map;

public class CookieVaultEngine {

    private static final String[] X_URLS = {
        "https://x.com/", "https://mobile.x.com/", "https://ads.x.com/",
        "https://twitter.com/", "https://api.x.com/"
    };

    private static File getVaultFile(Context ctx, String profileId) {
        File dir = new File(ProfileStore.getInternalRoot(ctx), "cookie_vaults");
        if (!dir.exists()) dir.mkdirs();
        String safe = (profileId == null ? "def" : profileId).replaceAll("[^a-zA-Z0-9_-]", "_");
        return new File(dir, safe + ".json");
    }

    // Read ALL X/Twitter cookies from Android CookieManager instantly (including HttpOnly auth_token!)
    public static JSONObject readLiveXCookies() {
        JSONObject out = new JSONObject();
        try {
            CookieManager cm = CookieManager.getInstance();
            cm.flush();
            Map<String, String> map = new LinkedHashMap<>();
            for (String u : X_URLS) {
                String raw = cm.getCookie(u);
                if (raw == null || raw.trim().isEmpty()) continue;
                for (String part : raw.split(";")) {
                    String p = part.trim();
                    int eq = p.indexOf('=');
                    if (eq > 0) {
                        String k = p.substring(0, eq).trim();
                        String v = p.substring(eq + 1).trim();
                        if (!k.isEmpty() && !v.isEmpty()) map.put(k, v);
                    }
                }
            }
            StringBuilder hdr = new StringBuilder();
            JSONArray jsonArr = new JSONArray();
            String authToken = "";
            for (Map.Entry<String, String> en : map.entrySet()) {
                String k = en.getKey(), v = en.getValue();
                if (hdr.length() > 0) hdr.append("; ");
                hdr.append(k).append("=").append(v);
                if ("auth_token".equals(k)) authToken = v;
                JSONObject cj = new JSONObject();
                cj.put("domain", ".x.com");
                cj.put("name", k);
                cj.put("value", v);
                cj.put("path", "/");
                cj.put("secure", true);
                cj.put("httpOnly", "auth_token".equals(k));
                jsonArr.put(cj);
            }
            out.put("count", map.size());
            out.put("authToken", authToken);
            out.put("header", hdr.toString());
            out.put("json", jsonArr.toString(2));
        } catch (Exception ignored) {}
        return out;
    }

    // Snapshot active profile's cookies into secure internal vault before switching!
    public static void snapshotProfileCookies(Context ctx, String profileId) {
        if (profileId == null || profileId.isEmpty()) return;
        try {
            JSONObject live = readLiveXCookies();
            if (live.optInt("count", 0) > 0) {
                File f = getVaultFile(ctx, profileId);
                FileOutputStream fos = new FileOutputStream(f);
                fos.write(live.toString().getBytes("UTF-8"));
                fos.close();

                String tok = live.optString("authToken", "");
                if (!tok.isEmpty()) {
                    JSONObject upd = new JSONObject()
                        .put("auth_token", tok)
                        .put("cookies_header", live.optString("header"))
                        .put("cookies_json", live.optString("json"));
                    ProfileStore.updateProfileFields(ctx, profileId, upd);
                }
            }
        } catch (Exception ignored) {}
    }

    // Wipe global WebView state completely so ZERO cookies/storage leak between profiles!
    public static void wipeGlobalWebViewState() {
        try {
            CookieManager cm = CookieManager.getInstance();
            cm.removeAllCookies(null);
            cm.flush();
            WebStorage.getInstance().deleteAllData();
        } catch (Exception ignored) {}
    }

    // Restore ONLY this profile's isolated cookies into CookieManager!
    public static int restoreProfileCookies(Context ctx, String profileId, String fallbackHeader) {
        wipeGlobalWebViewState();
        String dataToLoad = fallbackHeader;
        try {
            File f = getVaultFile(ctx, profileId);
            if (f.exists()) {
                BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
                StringBuilder sb = new StringBuilder(); String l;
                while ((l = br.readLine()) != null) sb.append(l);
                br.close();
                JSONObject saved = new JSONObject(sb.toString());
                if (!saved.optString("header").isEmpty()) dataToLoad = saved.optString("header");
            }
        } catch (Exception ignored) {}
        return importCookiesToLiveManager(dataToLoad);
    }

    // Import auth_token, Header string, Pure JSON, or Netscape into CookieManager cleanly!
    public static int importCookiesToLiveManager(String rawInput) {
        if (rawInput == null || rawInput.trim().isEmpty()) return 0;
        String raw = rawInput.trim();
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        int count = 0;

        try {
            if (raw.startsWith("[")) {
                JSONArray arr = new JSONArray(raw);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject c = arr.optJSONObject(i);
                    if (c == null) continue;
                    String k = c.optString("name").trim(), v = c.optString("value").trim();
                    if (k.isEmpty() || v.isEmpty()) continue;
                    String dom = c.optString("domain", ".x.com").trim();
                    setCookieBoth(cm, k, v, dom, "auth_token".equals(k) || c.optBoolean("httpOnly", false));
                    count++;
                }
            } else if (raw.contains("\t") && raw.contains("\n")) {
                for (String line : raw.split("\n")) {
                    String t = line.trim();
                    if (t.isEmpty() || t.startsWith("#")) continue;
                    String[] cols = t.split("\t");
                    if (cols.length >= 7) {
                        setCookieBoth(cm, cols[5], cols[6], cols[0], "auth_token".equals(cols[5]));
                        count++;
                    }
                }
            } else if (!raw.contains("=") && raw.length() >= 28) {
                String cleanTok = raw.replace(";", "").trim();
                setCookieBoth(cm, "auth_token", cleanTok, ".x.com", true);
                count++;
            } else {
                for (String part : raw.split(";")) {
                    String p = part.trim();
                    int eq = p.indexOf('=');
                    if (eq > 0) {
                        String k = p.substring(0, eq).trim(), v = p.substring(eq + 1).trim();
                        if (!k.isEmpty() && !v.isEmpty()) {
                            setCookieBoth(cm, k, v, ".x.com", "auth_token".equals(k));
                            count++;
                        }
                    }
                }
            }
            cm.flush();
        } catch (Exception ignored) {}
        return count;
    }

    private static void setCookieBoth(CookieManager cm, String k, String v, String domain, boolean httpOnly) {
        String dom = (domain == null || domain.isEmpty()) ? ".x.com" : domain;
        String cookieStr = k + "=" + v + "; Domain=" + dom + "; Path=/; Secure" + (httpOnly ? "; HttpOnly" : "") + "; SameSite=None";
        cm.setCookie("https://x.com/", cookieStr);
        if ("auth_token".equals(k) || "ct0".equals(k)) {
            String twStr = k + "=" + v + "; Domain=.twitter.com; Path=/; Secure" + (httpOnly ? "; HttpOnly" : "") + "; SameSite=None";
            cm.setCookie("https://twitter.com/", twStr);
        }
    }
}
