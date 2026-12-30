package com.powerlock.security

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.powerlock.security.data.SecurityRepository
import com.powerlock.security.model.AppLanguage
import com.powerlock.security.security.DeviceOwnerPolicyManager
import com.powerlock.security.security.DeviceSecurityInspector
import com.powerlock.security.security.EncryptedPhotoStorage
import com.powerlock.security.security.IntruderDetectionManager
import com.powerlock.security.security.NotificationHelper

class PowerLockApp : Application() {

    lateinit var repository: SecurityRepository
        private set
    lateinit var inspector: DeviceSecurityInspector
        private set
    lateinit var policyManager: DeviceOwnerPolicyManager
        private set
    lateinit var encryptedPhotoStorage: EncryptedPhotoStorage
        private set
    lateinit var intruderDetectionManager: IntruderDetectionManager
        private set

    override fun onCreate() {
        super.onCreate()
        repository = SecurityRepository(this)
        inspector = DeviceSecurityInspector(this)
        policyManager = DeviceOwnerPolicyManager(this)
        encryptedPhotoStorage = EncryptedPhotoStorage(this)
        intruderDetectionManager = IntruderDetectionManager(this, encryptedPhotoStorage)
        NotificationHelper.ensureChannels(this)
        applyLanguage(repository.settings.value.appLanguage)
    }

    companion object {
        @Volatile
        private var fallbackRepository: SecurityRepository? = null

        fun repository(context: android.content.Context): SecurityRepository {
            val app = context.applicationContext as? PowerLockApp
            if (app != null) return app.repository
            return fallbackRepository ?: synchronized(this) {
                fallbackRepository ?: SecurityRepository(context).also { fallbackRepository = it }
            }
        }

        fun applyLanguage(language: AppLanguage) {
            val locales = if (language == AppLanguage.SYSTEM) {
                LocaleListCompat.getEmptyLocaleList()
            } else {
                LocaleListCompat.forLanguageTags(language.tag)
            }
            AppCompatDelegate.setApplicationLocales(locales)
        }
    }
}
