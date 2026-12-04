# 🦊 Anti BSR 2.1 — Firefox GeckoView Engine (~90 MB ARM64)

**Anti BSR 2.1** হলো আলাদা প্যাকেজ (`com.rafi.antibsr.v21`) ও আলাদা অরেঞ্জ-সায়ান লোগোযুক্ত **Firefox GeckoView 134.x** অ্যান্টি-ডিটেক্ট ব্রাউজার।

### ✅ v2.1-এ যে বড় ৩টা ব্লকার স্থায়ীভাবে ফিক্স করা হয়েছে:
1. **🍪 100% Working Cookie Import & Export:** GeckoView 134-এর `firstPartyDomain: null` ও `partitionKey: {}` ফিক্স যুক্ত করায় এখন প্রতিটি কনটেইনারের `auth_token` ও `ct0` নিখুঁতভাবে এক্সপোর্ট ও ইমপোর্ট হয়।
2. **📢 Native Popup / `View post ↗` Fix (`onNewSession`):** X Ads Manager-এর **View post ↗** এবং সব `target="_blank"` লিংক এখন Chrome-এর মতোই নতুন ট্যাবে অটোমেটিক ওপেন হয়।
3. **🚀 বিল্ট-ইন আসল V2 X-Card Poster + অফলাইন AI:** ব্রাউজারের নিচের **`🚀V2`** বাটনে চাপ দিলেই তোমার আসল V2 বুকমার্কলেট সরাসরি পেজ কনটেক্সটে (CSP-Free) চালু হয়। কোনো API Key ছাড়াই আনলিমিটেড নাম, পাসওয়ার্ড, DOB ও ভাইরাল পোস্ট জেনারেট হয়।
