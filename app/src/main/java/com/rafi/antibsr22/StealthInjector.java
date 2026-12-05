package com.rafi.antibsr22;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

public class StealthInjector {

    // Generates either X-Safe Stealth JS (0-Masking) OR Full Masking JS (Hardware/Canvas/WebGL/WebRTC/Battery)
    public static String buildStealthJs(Context ctx, JSONObject profile) {
        SharedPreferences sp = ctx.getSharedPreferences("ABSR_V22", Context.MODE_PRIVATE);
        boolean fullMask = sp.getBoolean("stealth_full_mask", false);
        boolean blockWebrtc = sp.getBoolean("stealth_webrtc_off", true);

        StringBuilder sb = new StringBuilder();
        sb.append("(function(){try{");
        // Always hide navigator.webdriver cleanly
        sb.append("Object.defineProperty(navigator,'webdriver',{get:()=>false,configurable:true});");

        if (blockWebrtc) {
            sb.append("if(window.RTCPeerConnection){window.RTCPeerConnection=function(){throw new Error('Blocked');};}");
            sb.append("if(window.webkitRTCPeerConnection){window.webkitRTCPeerConnection=function(){throw new Error('Blocked');};}");
        }

        if (fullMask) {
            String pid = profile != null ? profile.optString("id", "def") : "def";
            int seed = Math.abs(pid.hashCode());
            int[] coresList = {4, 6, 8};
            int[] memList = {4, 6, 8};
            String[] gpus = {
                "Adreno (TM) 740", "Adreno (TM) 730", "Adreno (TM) 650",
                "Mali-G715 MC7", "Mali-G610 MC6", "Mali-G78 MP14"
            };
            int cores = coresList[seed % coresList.length];
            int mem = memList[(seed / 3) % memList.length];
            String gpu = gpus[(seed / 7) % gpus.length];
            int noise = (seed % 5) + 1;

            sb.append("Object.defineProperty(navigator,'hardwareConcurrency',{get:()=>").append(cores).append(",configurable:true});");
            sb.append("Object.defineProperty(navigator,'deviceMemory',{get:()=>").append(mem).append(",configurable:true});");
            sb.append("if(navigator.getBattery){navigator.getBattery=()=>Promise.resolve({charging:true,chargingTime:0,dischargingTime:Infinity,level:0.89});}");

            // Subtle deterministic per-profile Canvas noise
            sb.append("const _toData=HTMLCanvasElement.prototype.toDataURL;");
            sb.append("HTMLCanvasElement.prototype.toDataURL=function(){try{const c=this.getContext('2d');if(c){c.fillStyle='rgba(255,255,255,0.00").append(noise).append(")';c.fillRect(0,0,1,1);}}catch(e){}return _toData.apply(this,arguments);};");

            // WebGL Vendor/Renderer mask
            sb.append("const _gp=WebGLRenderingContext.prototype.getParameter;");
            sb.append("WebGLRenderingContext.prototype.getParameter=function(p){if(p===37445)return 'Qualcomm';if(p===37446)return '").append(gpu).append("';return _gp.apply(this,arguments);};");
        }

        sb.append("}catch(e){}})();");
        return sb.toString();
    }
}
