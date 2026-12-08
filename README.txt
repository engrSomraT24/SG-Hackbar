SG Hackbar — Android Studio প্রজেক্ট
==================================
1) app/src/main/res/values/config.xml খুলে start_url-এ আপনার সাইটের লিংক বসান
   (যেমন https://yoursite.com/?p=sg_door)। লিংক https হতে হবে।
2) Android Studio (Hedgehog বা নতুন) → File → Open → এই SGHackbar ফোল্ডার।
   প্রথমবার Gradle sync-এ ইন্টারনেট লাগবে।
3) Build → Build Bundle(s)/APK(s) → Build APK(s)
   APK পাবেন: app/build/outputs/apk/debug/app-debug.apk
   (রিলিজ/সাইন করা APK: Build → Generate Signed Bundle / APK)

অ্যাপের নাম: SG Hackbar | আইকন: Sigma Team লোগো | প্যাকেজ: com.sigma.sghackbar
