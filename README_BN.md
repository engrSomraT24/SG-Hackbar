# SG Hackbar — APK প্রজেক্ট

শুধু SG Hackbar দিয়ে বানানো Android অ্যাপ। সার্ভার, PHP বা লগইন লাগে না — পুরোটা ফোনেই চলে।

## ফোল্ডার কাঠামো

```
SG-Hackbar-APK/
├─ .github/workflows/build-apk.yml   GitHub-এ APK বানানোর স্ক্রিপ্ট
├─ app/
│  ├─ build.gradle                   অ্যাপের কনফিগ (নাম/ভার্সন/minSdk)
│  └─ src/main/
│     ├─ AndroidManifest.xml
│     ├─ java/com/sigma/hackbar/MainActivity.java   WebView, ছবি আপলোড, iframe খোলা
│     ├─ assets/hackbar/index.html   ← পুরো SG Hackbar (HTML+CSS+JS)
│     └─ res/                        আইকন, থিম, অ্যাপের নাম
├─ build.gradle, settings.gradle, gradle.properties
└─ README_BN.md
```

## GitHub দিয়ে APK বানানো (কম্পিউটার/Android Studio লাগে না)

1. github.com-এ নতুন রিপোজিটরি খুলুন (Private রাখাই ভালো)।
2. এই ফোল্ডারের **ভেতরের সব ফাইল** (`.github` ফোল্ডারসহ) রিপোজিটরির রুটে আপলোড করুন।
   মোবাইল ব্রাউজারে `.github` আপলোড না হলে: Add file → Create new file → নাম দিন
   `.github/workflows/build-apk.yml` → `build-apk.yml`-এর লেখা পেস্ট করুন।
3. **Actions** ট্যাব → **Build SG Hackbar APK** → **Run workflow** (আপলোডের পর নিজে থেকেও চলে)।
4. ৩–৫ মিনিট পর রান শেষে নিচে **Artifacts → SG-Hackbar-APK** থেকে ডাউনলোড করুন, জিপ খুলে `SG-Hackbar.apk` ইনস্টল করুন
   (ফোনে "Unknown sources" অনুমতি দিতে হবে)।

> Google AI Studio দিয়ে সরাসরি APK বানানো যায় না (ওটা ওয়েব অ্যাপ বানায়)। তাই GitHub পথটাই ব্যবহার করুন।

## অ্যাপে যা যা কাজ করে

- URL বক্স, সব বাটন, Custom Write, থিম/রং/ফন্ট সেটিংস, বাটন সাজানো।
- ওয়েবসাইট Hackbar-এর ভেতরে সরাসরি খোলে (X-Frame-Options বাদ দিয়ে), কুকি ধরে রাখে।
- **ছবি থেকে অটো ডিজাইন**: ছবি আপলোড, পাশের ঘরে নিজের টেক্সট, লেখা/রং/হুবুহু ছবি মোড।
- কপি/পেস্ট ফোনের ক্লিপবোর্ডে। ব্যাক বোতাম: সেটিংস বন্ধ → Hackbar-এর `<`। **Exit** বাটনে অ্যাপ বন্ধ।

## Gemini API কী (AI ডিজাইনের জন্য) — এই কপিতে কী বসানো আছে

কী `assets/hackbar/index.html`-এ `SG_DEFAULT_KEY` নামে বসানো। **APK বা রিপোজিটরি কাউকে দেবেন না, রিপোজিটরি Private রাখুন** — APK খুললে কী পড়া যায়। কী বদলাতে ওই লাইনটা এডিট করুন।
কী কাজ না করলে (ভুল/বন্ধ/লিমিট শেষ) অ্যাপ ফোনেই রং বিশ্লেষণ করে (AI ছাড়া)।

## নাম/আইকন/ভার্সন বদলানো

- অ্যাপের নাম: `app/src/main/res/values/strings.xml`
- ভার্সন: `app/build.gradle` → `versionCode` / `versionName`
- আইকন: `app/src/main/res/drawable/ic_launcher_foreground.xml`
- Hackbar বদলালে: `app/src/main/assets/hackbar/index.html`

## জানা সীমা

- APK ডিবাগ কী দিয়ে সাইন হয়: ইনস্টল হয়, কিন্তু Play Store-এ দিতে নিজের keystore লাগবে।
  প্রতিবার নতুন রান একই সাইন কী ব্যবহার করে না, তাই নতুন APK ইনস্টলের আগে পুরনোটা আনইনস্টল করতে হতে পারে।
- আগের PHP সংস্করণের সার্ভার-প্রক্সি মোড (পেজ সার্ভারের মাধ্যমে আনা) এখানে নেই; অ্যাপ সরাসরি ফোন থেকে পেজ খোলে।
- এই প্রজেক্ট আমি Android SDK ছাড়া তৈরি করেছি, তাই GitHub-এ প্রথম বিল্ডে ছোটখাটো এরর এলে লগ পাঠান।
