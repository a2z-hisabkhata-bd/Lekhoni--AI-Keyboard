# লেখনী এআই কিবোর্ড

## চালানো
1. server/worker.js Cloudflare Worker-এ তুলুন, ANTHROPIC_API_KEY secret হিসেবে দিন। API কী কখনো অ্যাপে রাখবেন না।
2. app/build.gradle.kts-এ AI_URL এবং applicationId বদলান।
3. Android Studio-তে ফোল্ডারটি খুলে ফোনে Run করুন।

## প্লে স্টোরে দেওয়ার আগে
- Worker-এ ব্যবহারসীমা (rate limit) ও অ্যাপ যাচাই (Play Integrity) যোগ করুন, নইলে অন্য কেউ ঠিকানাটি ব্যবহার করে আপনার খরচ বাড়াতে পারে।
- প্রাইভেসি পলিসির ওয়েব লিংক দিন এবং Data safety ফর্মে জানান যে লেখা সার্ভারে যায়।
- Build > Generate Signed App Bundle দিয়ে .aab বানান; keystore যত্নে রাখুন।
- 512x512 আইকন, 1024x500 ফিচার ছবি ও স্ক্রিনশট লাগবে।
- নতুন ব্যক্তিগত ডেভেলপার অ্যাকাউন্টে আগে ক্লোজড টেস্টিং করতে হয় (১২ জন, ১৪ দিন)।
