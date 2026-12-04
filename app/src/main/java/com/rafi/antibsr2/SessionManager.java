package com.rafi.antibsr2;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;
import org.mozilla.geckoview.GeckoRuntime;
import org.mozilla.geckoview.GeckoRuntimeSettings;
import org.mozilla.geckoview.GeckoSession;
import org.mozilla.geckoview.WebExtension;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SessionManager {

    public static class ActiveProfileSession {
        public String profileId;
        public String profileName;
        public String startedAt;
        public String launchedVia;
        public boolean desktopMode;
        public List<GeckoSession> tabs = new ArrayList<>();
        public List<String> tabTitles = new ArrayList<>();
        public List<String> tabUrls = new ArrayList<>();
        public List<Boolean> tabCanGoBack = new ArrayList<>();
        public int activeTabIdx = 0;
    }

    private static GeckoRuntime sRuntime;
    private static WebExtension.Port sPort;
    private static JSONObject sPendingConfig;
    private static final Map<String, ActiveProfileSession> sRunning = new LinkedHashMap<>();

    public interface PortMessageHandler {
        void onMessage(JSONObject msg);
    }

    private static PortMessageHandler sHandler;

    public static void setPortMessageHandler(PortMessageHandler h) {
        sHandler = h;
    }

    public static GeckoRuntime getOrInitRuntime(Context ctx) {
        Context app = ctx.getApplicationContext();
        if (sRuntime == null) {
            try {
                SharedPreferences sp = app.getSharedPreferences("ABSR_V2", Context.MODE_PRIVATE);
                boolean redMotion = sp.getBoolean("reduce_motion", true);
                boolean webrtcOff = sp.getBoolean("global_webrtc_off", true);
                boolean dnt = sp.getBoolean("global_dnt", false);
                File cfg = new File(app.getFilesDir(), "geckoview-config.yaml");
                String yaml = "prefs:\n"
                    + "  dom.webdriver.enabled: false\n"
                    + "  media.peerconnection.enabled: " + (webrtcOff ? "false" : "true") + "\n"
                    + "  privacy.resistFingerprinting: false\n"
                    + "  privacy.donottrackheader.enabled: " + (dnt ? "true" : "false") + "\n"
                    + "  ui.prefersReducedMotion: " + (redMotion ? "1" : "0") + "\n"
                    + "  general.smoothScroll: true\n";
                FileOutputStream fos = new FileOutputStream(cfg);
                fos.write(yaml.getBytes("UTF-8"));
                fos.close();

                GeckoRuntimeSettings settings = new GeckoRuntimeSettings.Builder()
                    .javaScriptEnabled(true)
                    .aboutConfigEnabled(true)
                    .consoleOutput(false)
                    .configFilePath(cfg.getAbsolutePath())
                    .build();
                sRuntime = GeckoRuntime.create(app, settings);
            } catch (Exception e) {
                sRuntime = GeckoRuntime.create(app);
            }
        }

        sRuntime.getWebExtensionController()
            .ensureBuiltIn("resource://android/assets/antibsr_ext/", "antibsr@rafi.pro")
            .accept(ext -> {
                if (ext == null) return;
                ext.setMessageDelegate(new WebExtension.MessageDelegate() {
                    @Override
                    public void onConnect(WebExtension.Port port) {
                        sPort = port;
                        port.setDelegate(new WebExtension.PortDelegate() {
                            @Override public void onPortMessage(Object message, WebExtension.Port p) {
                                if (message instanceof JSONObject && sHandler != null) {
                                    sHandler.onMessage((JSONObject) message);
                                }
                            }
                            @Override public void onDisconnect(WebExtension.Port p) {
                                if (sPort == p) sPort = null;
                            }
                        });
                        // Immediately flush queued config once port connects!
                        if (sPendingConfig != null) {
                            try { port.postMessage(sPendingConfig); } catch (Exception ignored) {}
                        }
                    }
                }, "antibsr_native");
            }, err -> ProfileStore.logBug(app, "EXT_INIT_ERR", String.valueOf(err)));

        return sRuntime;
    }

    public static void setAndPostConfig(JSONObject cfg) {
        sPendingConfig = cfg;
        postToExt(cfg);
    }

    public static boolean isPortReady() {
        return sPort != null;
    }

    public static void postToExt(JSONObject obj) {
        if (sPort == null || obj == null) return;
        try { sPort.postMessage(obj); } catch (Exception ignored) {}
    }

    public static boolean isRunning(String profileId) {
        return profileId != null && sRunning.containsKey(profileId);
    }

    public static ActiveProfileSession getRunning(String profileId) {
        return sRunning.get(profileId);
    }

    public static int getRunningCount() {
        return sRunning.size();
    }

    public static ActiveProfileSession startOrGetSession(JSONObject profile) {
        String pid = profile.optString("id", "default");
        ActiveProfileSession existing = sRunning.get(pid);
        if (existing != null) return existing;
        ActiveProfileSession s = new ActiveProfileSession();
        s.profileId = pid;
        s.profileName = profile.optString("name", "Profile");
        s.startedAt = ProfileStore.bdTimeShort();
        String px = profile.optString("proxy", "").trim();
        s.launchedVia = px.isEmpty() ? "Direct IP" : ("Proxy " + px.split(":")[0]);
        s.desktopMode = profile.optBoolean("desktop", false);
        sRunning.put(pid, s);
        return s;
    }

    public static void stopProfile(Context ctx, String profileId) {
        ActiveProfileSession s = sRunning.remove(profileId);
        if (s != null) {
            for (GeckoSession tab : s.tabs) {
                try { tab.close(); } catch (Exception ignored) {}
            }
            s.tabs.clear();
            ProfileStore.recordProfileExit(ctx.getApplicationContext(), profileId);
        }
    }

    public static void stopAll(Context ctx) {
        List<String> keys = new ArrayList<>(sRunning.keySet());
        for (String k : keys) stopProfile(ctx, k);
    }
}
