# Keep DeviceAdminReceiver and BroadcastReceivers referenced in manifest
-keep class com.powerlock.security.admin.PowerLockDeviceAdminReceiver { *; }
-keep class com.powerlock.security.receiver.BootAndShutdownReceiver { *; }
-keep class com.powerlock.security.service.PowerGuardService { *; }
-keep class com.google.mlkit.vision.face.** { *; }
-dontwarn com.google.mlkit.**
