# অফিস খরচের হিসাব (Android, Kotlin + Firebase)

**যা আছে:** ইমেইল/পাসওয়ার্ড লগইন, পাসওয়ার্ড রিসেট, খরচ যোগ (কাকে, কেন, কোন খাতে, কত, কোন মাধ্যমে), নিজের খাত ও নাম যোগ, রঙ চিহ্ন, সব জায়গায় ফিল্টার, মাস শেষে হিসাব মেলানো, ক্লাউড ব্যাকআপ/রিস্টোর (Firestore), অফলাইনে কাজ, CSV এক্সপোর্ট।

## ধাপ ১: Firebase সেট করুন (ফোনের ব্রাউজারেও হবে)
1. https://console.firebase.google.com → **Create project** (Analytics বন্ধ রাখুন)
2. প্রজেক্টে **Add app → Android**। Package name লিখুন: `com.office.khoroch` → Register → **google-services.json ডাউনলোড করুন**
3. **Build → Authentication → Get started → Email/Password → Enable**
4. **Build → Firestore Database → Create database** (লোকেশন asia-south1 বা asia-southeast1)
5. Firestore-এর **Rules** ট্যাবে নিচেরটা বসিয়ে **Publish** করুন (প্রত্যেকে শুধু নিজের ডাটা দেখতে পাবে):

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{uid}/{document=**} {
      allow read, write: if request.auth != null && request.auth.uid == uid;
    }
  }
}
```

## ধাপ ২ (ক): কম্পিউটার ছাড়া, শুধু ফোনে APK বানান (GitHub Actions)
1. github.com-এ ফ্রি অ্যাকাউন্ট খুলুন → **New repository** (Private) ।
2. **Add file → Upload files**: `OfficeKhoroch.zip` (এই জিপটাই, খুলবেন না) এবং `google-services.json` আপলোড করে Commit করুন।
3. **Add file → Create new file**: নাম দিন `.github/workflows/build.yml`, সাথের `build.yml` ফাইলের লেখা পেস্ট করে Commit করুন।
4. **Actions** ট্যাবে বিল্ড চলবে (৫–১০ মিনিট)। সবুজ টিক এলে রান খুলে নিচে **Artifacts → office-khoroch-apk** ডাউনলোড করুন।
5. জিপ খুলে `app-debug.apk` ইনস্টল করুন (ফোনে "Install unknown apps" অনুমতি দিন)।

ফোনের ব্রাউজারে GitHub-এ সমস্যা হলে "Desktop site" চালু করুন। প্রতিবার নতুন করে বিল্ড করলে আগের অ্যাপ মুছে নতুনটা ইনস্টল করতে হতে পারে; ডাটা ক্লাউডে থাকায় কিছু হারাবে না।

## ধাপ ২ (খ): কম্পিউটারে Android Studio দিয়ে
1. জিপ খুলে Android Studio-তে **Open** করুন।
2. `google-services.json` ফাইলটি `app/` ফোল্ডারে রাখুন।
3. Gradle Sync শেষে **Build → Build Bundle(s)/APK(s) → Build APK(s)**।

## ডাটা কোথায় থাকে
`users/{uid}/expenses/*` ও `users/{uid}/meta/settings` (খাত, নাম, মাসিক ব্যালেন্স)। একই ইমেইলে লগইন করলে যেকোনো ফোনে সব ফিরে আসে।
