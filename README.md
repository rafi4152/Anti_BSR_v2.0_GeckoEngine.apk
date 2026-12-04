# 🦊 Anti BSR v2.0 (X-Pro Ultimate • GeckoView Engine)

**Anti BSR v2.0** হলো অ্যান্ড্রয়েডের জন্য নির্মিত একটি নেটিভ **Mozilla GeckoView (Firefox C++ Engine)** ভিত্তিক প্রফেশনাল অ্যান্টি-ডিটেক্ট ব্রাউজার, যা বিশেষভাবে X (Twitter) মার্কেটিং, মাল্টি-অ্যাকাউন্ট ম্যানেজমেন্ট এবং হাই-স্পিড মোবাইল ওয়ার্কফ্লোর জন্য অপ্টিমাইজ করা।

---

## 🚀 মূল ফিচারসমূহ (Core Features)

### 🦊 ১. রিয়েল ব্রাউজার ইঞ্জিন ও অ্যান্টি-ডিটেক্ট সিকিউরিটি
* **Native Mozilla GeckoView Engine:** সাধারণ `System WebView` বাদ দিয়ে আসল Firefox C++ ইঞ্জিন ব্যবহার করা হয়েছে, ফলে X-এর Arkose Labs ডিটেকশন ও WebView ব্লক এড়ানো সহজ হয়।
* **Isolated Profile Containers (`contextId`):** প্রতিটি প্রোফাইলের কুকি, ক্যাশ ও সেশন সম্পূর্ণ আলাদা কনটেইনারে থাকে।
* **Authentic Firefox Mobile User-Agent:** ডিভাইসের রিয়েল TLS/JA4 ফিঙ্গারপ্রিন্টের সাথে সামঞ্জস্যপূর্ণ আসল Firefox Android User-Agent।
* **WebRTC Leak Block & Stealth:** নেটিভ `media.peerconnection.enabled: false` এবং `dom.webdriver.enabled: false`।
* **Per-Profile Native Proxy:** প্রতিটি প্রোফাইলের জন্য আলাদা HTTP / HTTPS / SOCKS5 প্রক্সি (`ip:port:user:pass`) রাউটিং সাপোর্ট।

### 🎛️ ২. প্রো কন্ট্রোল রুম ও প্রোফাইল ম্যানেজার
* **Folder System & Independent Serial:** প্রতিটি ফোল্ডারে (যেমন: Twitter, Facebook) স্বাধীনভাবে `#1` থেকে সিরিয়াল শুরু হয় এবং ফোল্ডার-ভিত্তিক কাস্টম নাম প্যাটার্ন ও স্টার্ট লিংক সেট করা যায়।
* **Bulk Profile Creator (1 – 10,000):** এক ক্লিকে হাজার হাজার প্রোফাইল ও লাইন-বাই-লাইন বাল্ক প্রক্সি অ্যাসাইন।
* **1-Click Organize & Search:** এলোমেলো প্রোফাইল এক ক্লিকে সিরিয়াল সাজানো, নোট সেভ ও ট্র্যাশ রিস্টোর।
* **4-API X Live Checker:** বাইরে থেকেই চেক করা যায় কোন X অ্যাকাউন্ট `🟢 LIVE` আর কোনটি `🔴 SUSPENDED`।
* **Performance & Animation Tuner:** লো-র‍্যাম/মিড-রেঞ্জ ফোনের (Realme C55 / Note 50) জন্য X অ্যানিমেশন কমানো (`prefersReducedMotion`) এবং আল্ট্রা-স্পিড মোড।

### 🚀 ৩. ফ্লোটিং সুপার ডক ও বিল্ট-ইন এক্সটেনশন (`antibsr_ext`)
* **🚀 V2 X-Card Auto-Post + XRay + Pin:** ফ্লোটিং বাটন থেকে ১ ট্যাপে Ads Card URI ক্যাপচার, অটো পোস্ট ও পিন।
* **🤖 Built-in AI Assistant:** Gemini API Key সেট করে লাইভ AI পোস্ট তৈরি, অথবা API ছাড়াই ১০০% অফলাইন নাম, পাসওয়ার্ড, DOB ও ভাইরাল হুক জেনারেটর।
* **🎬 Smart Video Sniffer:** X (`video.twimg.com`) বা যেকোনো সাইটের `.mp4` / `.m3u8` ভিডিও লিংক অটো ডিটেক্ট।
* **🐛 1-Tap Bug Snapshot:** যেকোনো পেজে সমস্যা হলে URL, UA ও এরর লগসহ ১ ট্যাপে বাগ রিপোর্ট সেভ ও Downloads ফোল্ডারে এক্সপোর্ট।

### 🍪 ৪. ফুল `HttpOnly` কুকি ভল্ট ও মিডিয়া সাপোর্ট
* **Full Cookie Export & Import:** `auth_token` ও `ct0` সহ সব `HttpOnly` কুকি **Header String (Google Sheets Ready)**, **Pure JSON** এবং **Netscape** ফরম্যাটে কপি/ইম্পোর্ট।
* **Auto Credential Capture:** সাইনআপ/লগইনের সময় `@username`, Email ও Password অটো ডিটেক্ট ও সেভ।
* **Native File Upload & Auto Camera/Mic:** X Ads ও পোস্টে সরাসরি Android File Manager থেকে ইমেজ/ভিডিও আপলোড এবং ফেস/হ্যান্ড ভেরিফিকেশনের জন্য অটো ক্যামেরা-মাইক পারমিশন।
* **Firefox `.xpi` Extension Support:** সরাসরি `addons.mozilla.org` বা যেকোনো `.xpi` লিংক থেকে এক্সটেনশন ও কাস্টম JS ইনস্টল।

### ☁️ ৫. Firebase ক্লাউড সিঙ্ক ও ফুল ZIP ব্যাকআপ
* **Quota-Safe Firebase Sync:** ব্যাচ REST সিঙ্ক হওয়ায় Firebase ফ্রি লিমিট দ্রুত শেষ হয় না; Admin/Workspace ইউজার আইডি দিয়ে মাল্টি-ডিভাইস সিঙ্ক সম্ভব।
* **Full Offline ZIP Backup/Restore:** সব প্রোফাইল ও সেটিং এক ZIP ফাইলে ব্যাকআপ ও অন্য ফোনে রিস্টোর।

---

## 🏗️ অটো বিল্ড (GitHub Actions)
এই রেপোতে কোড পুশ করলেই `.github/workflows/build-v2.yml` অটোমেটিক লেটেস্ট **Mozilla GeckoView** দিয়ে **`Anti_BSR_v2.0_GeckoEngine.apk`** বিল্ড করে **Actions → Artifacts** সেকশনে আপলোড করে।
