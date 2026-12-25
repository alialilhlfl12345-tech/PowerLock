# PowerLock – حماية الطاقة

تطبيق أمان حقيقي لنظام Android مبني باستخدام **Kotlin** و**Jetpack Compose** و**Material 3** بواجهة **Cyber Security / Glassmorphism** مع دعم كامل للغتين **العربية (RTL)** و**الإنجليزية (LTR)**.

---

## 1. الإمكانيات الرسمية المنفّذة فعلياً

- **اكتشاف إصدار Android وإمكانياته** (`DeviceSecurityInspector`): يتحقق من إصدار النظام، التصحيح الأمني، حالة قفل الشاشة (`KeyguardManager.isDeviceSecure`)، جاهزية البصمة (`BiometricManager`)، صلاحية `Device Admin`، وضع `Device Owner`، إذن الإشعارات (`POST_NOTIFICATIONS`)، واستثناء تحسين البطارية.
- **بوابة مصادقة أصلية** (`AuthManager`): تعتمد كلياً على `BiometricPrompt` وقفل الجهاز الأصلي (PIN / Pattern / Password / Fingerprint) مع معالجة التوافق بين **Android 10 (API 29)** و**Android 11+ (API 30+)**. لا يقوم التطبيق أبداً بتخزين رمز PIN أو كلمة المرور.
- **حماية الإعدادات وتعطيل الحماية**: كل تعديل حساس (إيقاف الحماية، تغيير التشغيل التلقائي، التنبيهات، القفل التلقائي عند الفشل، سياسات Device Owner، مسح السجل، إلغاء Device Admin) يتطلب مصادقة حديثة عبر قفل الجهاز.
- **مدير الجهاز (`PowerLockDeviceAdminReceiver`)**:
  - قفل فوري للطوارئ عبر `DevicePolicyManager.lockNow()`.
  - القفل التلقائي عند تكرار محاولات التحقق الفاشلة داخل التطبيق.
  - مراقبة محاولات فك قفل النظام الفاشلة عبر `watch-login`.
  - تسجيل وإرسال تنبيه فوري عند محاولة تعطيل صلاحية `Device Admin`.
- **دعم وضع مالك الجهاز (`Device Owner`)**: عند إعداد التطبيق بهذه الصلاحية الرسمية، يفعّل سياسات:
  - `UserManager.DISALLOW_SAFE_BOOT` (منع الوضع الآمن).
  - `UserManager.DISALLOW_FACTORY_RESET` (منع إعادة ضبط المصنع من الإعدادات).
- **خدمة الحراسة الأمامية (`PowerGuardService`)**: خدمة `specialUse` متوافقة مع Android 14/15 بإشعار دائم، وتستمع لأحداث إطفاء الشاشة وفتح القفل وبث `ACTION_SHUTDOWN`.
- **استمرارية بعد إعادة التشغيل (`Direct Boot`)**: يتم حفظ الإعدادات وسجل الأحداث داخل `createDeviceProtectedStorageContext()` مع مستقبل `LOCKED_BOOT_COMPLETED` و`BOOT_COMPLETED` لاستعادة الخدمة بعد إعادة تشغيل الهاتف وتسجيل حدث الإقلاع.
- **اختبار مستوى الحماية الفعلي**: فحص حي لجميع طبقات الأمان مع عرض النتائج (`ناجح / تحذير / فشل / غير مدعوم`) وأزرار إصلاح مباشرة.

---

## 2. حدود نظام Android الرسمية (بكل شفافية)

> لا يتيح نظام Android للتطبيقات العادية حظر **زر الطاقة المادي** أو **قائمة إيقاف التشغيل (Power Menu)** أو **إعادة التشغيل القسرية** دون صلاحيات النظام/الشركة المصنّعة أو Root.
> هذا التطبيق **لا يستخدم Root**، **ولا يدّعي حظر زر الطاقة على الهواتف العادية**، **ولا يعرض أزراراً وهمية أو شاشات تزييف**.
> حتى في وضع **Device Owner** الرسمي، يمكنك حظر الوضع الآمن وإعادة ضبط المصنع من الإعدادات، لكن زر الطاقة المادي يبقى تحت سيطرة نواة Android.

---

## 3. تفعيل وضع Device Owner (اختياري – للأجهزة المهيأة حديثاً)

على جهاز **مُعاد ضبطه حديثاً ولا يحتوي على أي حساب Google أو حساب شخصي**، شغّل الأمر التالي عبر ADB:

```bash
# لإصدار Release
adb shell dpm set-device-owner com.powerlock.security/com.powerlock.security.admin.PowerLockDeviceAdminReceiver

# لإصدار Debug
adb shell dpm set-device-owner com.powerlock.security.debug/com.powerlock.security.admin.PowerLockDeviceAdminReceiver
```

---

## 4. فتح المشروع والبناء والاختبار

1. افتح المجلد `PowerLock` في **Android Studio**.
2. الحد الأدنى المدعوم: **Android 10 (API 29)** — الهدف: **API 35 (Android 15)**.
3. لبناء نسخة Debug وتشغيل الاختبارات من سطر الأوامر:

```bash
./gradlew testDebugUnitTest assembleDebug
```

سيتم إنتاج ملف APK في المسار:
`app/build/outputs/apk/debug/app-debug.apk`
