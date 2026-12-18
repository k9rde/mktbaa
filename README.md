<div align="center">
  <img src="docs/assets/icon.png" alt="مكتبتي" width="110" height="110" style="border-radius: 26px;" />
  <h1>مكتبتي — نظام الطباعة الذكي لمكتبات الجامعات والمطابع</h1>
  <p>
    <a href="https://github.com/k9rde/mktbaa/releases/latest">
      <img src="https://img.shields.io/github/v/release/k9rde/mktbaa?style=for-the-badge&color=38BDF8" alt="Latest Release" />
    </a>
    <img src="https://img.shields.io/badge/Platform-Android%20%2B%20Web%20PWA-2DD4BF?style=for-the-badge" alt="Platform" />
    <a href="https://k9rde.github.io/mktbaa/mktbaa.apk">
      <img src="https://img.shields.io/badge/Download-APK-0EA5E9?style=for-the-badge" alt="Download APK" />
    </a>
  </p>
  <p><strong>اربط مكتبتك بالطلاب خلال ثوانٍ:</strong> باركود QR خاص بالمكتبة، استقبال طلبات الطباعة لحظياً مع تنبيه صوتي، طباعة مباشرة عبر Wi-Fi وUSB-OTG، وصفحة ويب فورية للزبائن بدون تثبيت.</p>
</div>

---

## المميزات الرئيسية

| الميزة | الوصف |
| :--- | :--- |
| **دخول Google وإعداد المكتبة** | تسجيل دخول سريع عبر Credential Manager وتوليد رابط وباركود QR والانتقال إليه فورياً |
| **شاشة الباركود والتصدير** | عرض الـ QR بحجم كبير وحفظه ومشاركته كصورة PNG أو ملصق PDF جاهز للتعليق |
| **استقبال الطلبات لحظياً** | مزامنة فورية عبر Firestore مع تنبيه صوتي وتحديث الحالة بضغطة واحدة |
| **الطباعة المزدوجة** | فصل طابعة الملون عن الأبيض وأسود والبحث عن طابعات Wi-Fi وUSB-OTG وطباعة تجريبية |
| **صفحة الزبون (Web PWA)** | رفع أي ملف (PDF / Word / Excel / PowerPoint / صور / أي ملف حتى 50MB)، خيارات ملون/عادي، وجه/وجهين، وتجليد مع أيقونة السعر النهائي اللحظي |
| **تحديثات داخل التطبيق** | فحص وتحميل وتثبيت الإصدارات الجديدة مباشرة داخل التطبيق مع شريط تقدم حي |

---

## واجهات النظام

| لوحة الطلبات والباركود | إدارة الطابعات والأسعار | صفحة الزبون (Web PWA) |
| :---: | :---: | :---: |
| **تتبع حي وتنبيه فوري** | **فحص طابعات Wi-Fi وUSB** | **رفع أي ملف وحساب السعر لحظياً** |
| واجهة Dark Liquid Glass ليليّة زجاجية مع تحكم حي بالشفافية | تسعير دقيق للورقة (عادي/ملون، وجه/وجهين) وسعر التجليد | بطاقات Dark Liquid Glass بخيارات كاملة وأيقونة السعر النهائي المرتبة |

---

## روابط التحميل والتشغيل

- **صفحة التحميل الرسمية:** `https://k9rde.github.io/mktbaa/?v=1.0.0`
- **رابط تحميل APK المباشر:** `https://k9rde.github.io/mktbaa/mktbaa.apk`
- **صفحة الزبون (Web PWA):** `https://k9rde.github.io/mktbaa/m/`
- **سياسة الخصوصية:** `https://k9rde.github.io/mktbaa/privacy.html`

---

## إعداد Firebase والنشر (GitHub Secrets + Cloud Functions)

1. **تفعيل Storage وFCM وCloud Functions (الحذف التلقائي بعد 7 أيام):**
   - فعّل **Firebase Storage** من لوحة Firebase Console ثم انشر قواعد التخزين: `firebase deploy --only storage`
   - فعّل **Cloud Functions** وانشر دوال الترقيم التلقائي والحذف التلقائي بعد 7 أيام: `cd functions && npm install && firebase deploy --only functions`
2. **إعداد مفتاح التوقيع الدائم في GitHub Secrets (لمنع تعارض التثبيت):**
   - **الطريقة السريعة (سرّ واحد من متصفح الهاتف):** أضف `DEBUG_KEYSTORE_BASE64` في **GitHub Repository → Settings → Secrets and variables → Actions** لتوقيع التحديثات فوق النسخ المثبتة بسهولة.
   - **أو للنشر على Google Play:** أنشئ مفتاحاً دائماً مرة واحدة فقط:
     ```bash
     keytool -genkeypair -v -keystore my-upload-key.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
     base64 -w 0 my-upload-key.jks
     ```
     ثم أضف `KEYSTORE_BASE64`، `STORE_PASSWORD`، `KEY_ALIAS`، و`KEY_PASSWORD` في GitHub Secrets.
   - **اختياري لربط Firebase عند الحاجة:** `GOOGLE_SERVICES_JSON` (ناتج `base64 -w 0 app/google-services.json`).

---

<div align="center">
  <h3 style="color:#38BDF8;">للتواصل مع المطور</h3>
  <p>
    <a href="https://wa.me/9647746088000">
      <img src="https://img.shields.io/badge/WhatsApp-25D366?style=for-the-badge&logo=whatsapp&logoColor=white" alt="WhatsApp" height="44" />
    </a>
    &nbsp;&nbsp;
    <a href="https://instagram.com/0nusn">
      <img src="https://img.shields.io/badge/Instagram-E1306C?style=for-the-badge&logo=instagram&logoColor=white" alt="Instagram" height="44" />
    </a>
  </p>
</div>
