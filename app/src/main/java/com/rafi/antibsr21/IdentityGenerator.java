package com.rafi.antibsr21;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.URL;
import java.util.Random;

public class IdentityGenerator {

    private static final String[] FIRST = {"Liam","Noah","Ethan","Mason","Lucas","Owen","Caleb","Ryan","Leo","Jack","Aiden","Henry","Maya","Emma","Aria","Chloe","Nora","Zoe","Hannah","Grace","Lily","Elena"};
    private static final String[] LAST = {"Miller","Davis","Wilson","Clark","Carter","Brooks","Hayes","Reed","Cole","Grant","Parker","Bennett","Ward","Turner","Morgan","Cooper","Bell","Murphy","Bailey"};
    private static final String[] MONTHS = {"Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec"};

    // Built-in Unlimited Instant Offline AI Identity Generator (Zero External API Required!)
    public static JSONObject generateOfflineIdentity() {
        JSONObject res = new JSONObject();
        Random r = new Random();
        try {
            String fn = FIRST[r.nextInt(FIRST.length)];
            String ln = LAST[r.nextInt(LAST.length)];
            String uname = (fn + ln + (100 + r.nextInt(8999))).toLowerCase();
            if (uname.length() > 14) uname = uname.substring(0, 14);
            int yr = 1990 + r.nextInt(13), mn = r.nextInt(12), dy = 1 + r.nextInt(28);
            res.put("name", fn + " " + ln);
            res.put("x_user", uname);
            res.put("x_email", uname + "@duck.com");
            res.put("x_pass", fn.substring(0, 2) + "#" + (100000 + r.nextInt(899999)) + ln.substring(0, 2).toLowerCase() + "!");
            res.put("dob", dy + " " + MONTHS[mn] + " " + yr);
            res.put("source", "Offline AI");
        } catch (Exception ignored) {}
        return res;
    }

    public static String checkXStatus4Api(String username) {
        String u = (username == null ? "" : username.trim().replace("@", ""));
        if (u.isEmpty()) return "NEW";
        String[] eps = {
            "https://cdn.syndication.twimg.com/timeline/profile?screen_name=" + u,
            "https://publish.twitter.com/oembed?url=https://twitter.com/" + u,
            "https://api.fxtwitter.com/" + u,
            "https://api.vxtwitter.com/" + u
        };
        for (String ep : eps) {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(ep).openConnection();
                c.setRequestProperty("User-Agent", "Mozilla/5.0");
                c.setConnectTimeout(4500); c.setReadTimeout(4500);
                int code = c.getResponseCode();
                if (code == 200) return "LIVE";
                if (code == 404 || code == 403) return "SUSPENDED";
            } catch (Exception ignored) {}
        }
        return "CHECK";
    }

    public static JSONObject fetchIpDetails(String proxyStr) {
        JSONObject out = new JSONObject();
        long t0 = System.currentTimeMillis();
        try {
            HttpURLConnection c;
            String s = proxyStr == null ? "" : proxyStr.trim();
            if (s.isEmpty()) {
                c = (HttpURLConnection) new URL("http://ip-api.com/json/?fields=status,country,city,query,isp").openConnection();
            } else {
                Proxy.Type pt = s.startsWith("socks") ? Proxy.Type.SOCKS : Proxy.Type.HTTP;
                String clean = s.replaceFirst("^(socks5|socks4|https|http)://", "");
                if (clean.contains("@")) clean = clean.substring(clean.indexOf("@") + 1);
                String[] parts = clean.split(":");
                Proxy proxy = new Proxy(pt, new InetSocketAddress(parts[0], Integer.parseInt(parts[1])));
                c = (HttpURLConnection) new URL("http://ip-api.com/json/?fields=status,country,city,query,isp").openConnection(proxy);
            }
            c.setConnectTimeout(6000); c.setReadTimeout(6000);
            int code = c.getResponseCode();
            long ms = System.currentTimeMillis() - t0;
            if (code == 200) {
                BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
                StringBuilder sb = new StringBuilder(); String l;
                while ((l = br.readLine()) != null) sb.append(l);
                br.close();
                JSONObject j = new JSONObject(sb.toString());
                out.put("ok", true); out.put("ms", ms);
                out.put("ip", j.optString("query")); out.put("country", j.optString("country"));
                out.put("city", j.optString("city")); out.put("isp", j.optString("isp"));
                return out;
            }
            out.put("ok", false); out.put("err", "HTTP " + code);
        } catch (Exception e) {
            try { out.put("ok", false); out.put("err", e.getMessage()); } catch (Exception ignored) {}
        }
        return out;
    }
}
