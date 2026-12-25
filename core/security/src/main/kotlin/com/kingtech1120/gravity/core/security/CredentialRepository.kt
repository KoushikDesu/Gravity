package com.kingtech1120.gravity.core.security

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

interface CredentialRepository {
    suspend fun saveApiKey(providerId: String, rawApiKey: String)
    suspend fun getMaskedApiKey(providerId: String): String?
    suspend fun hasApiKey(providerId: String): Boolean
    suspend fun deleteApiKey(providerId: String)
    suspend fun readDecryptedApiKey(providerId: String): String?
}

@Singleton
class AndroidKeystoreCredentialRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cryptoManager: KeystoreCryptoManager,
) : CredentialRepository {

    private val prefs by lazy {
        context.getSharedPreferences(VAULT_PREFS_NAME, Context.MODE_PRIVATE)
    }

    override suspend fun saveApiKey(providerId: String, rawApiKey: String) = withContext(Dispatchers.IO) {
        val trimmed = rawApiKey.trim()
        require(trimmed.isNotEmpty()) { "API key must not be blank" }
        val encrypted = cryptoManager.encrypt(trimmed)
        val masked = maskKey(trimmed)
        prefs.edit()
            .putString(keyForCipher(providerId), encrypted)
            .putString(keyForMask(providerId), masked)
            .apply()
    }

    override suspend fun getMaskedApiKey(providerId: String): String? = withContext(Dispatchers.IO) {
        prefs.getString(keyForMask(providerId), null)
    }

    override suspend fun hasApiKey(providerId: String): Boolean = withContext(Dispatchers.IO) {
        prefs.contains(keyForCipher(providerId))
    }

    override suspend fun deleteApiKey(providerId: String) = withContext(Dispatchers.IO) {
        prefs.edit()
            .remove(keyForCipher(providerId))
            .remove(keyForMask(providerId))
            .apply()
    }

    override suspend fun readDecryptedApiKey(providerId: String): String? = withContext(Dispatchers.IO) {
        val cipher = prefs.getString(keyForCipher(providerId), null) ?: return@withContext null
        cryptoManager.decrypt(cipher)
    }

    private fun keyForCipher(providerId: String) = "enc_$providerId"
    private fun keyForMask(providerId: String) = "mask_$providerId"

    companion object {
        private const val VAULT_PREFS_NAME = "gravity_keystore_vault"

        fun maskKey(raw: String): String {
            if (raw.length <= 10) return "••••••••"
            val prefix = raw.take(6)
            val suffix = raw.takeLast(4)
            return "$prefix••••••••$suffix"
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SecurityModule {
    @Binds
    @Singleton
    abstract fun bindCredentialRepository(
        impl: AndroidKeystoreCredentialRepository,
    ): CredentialRepository
}
