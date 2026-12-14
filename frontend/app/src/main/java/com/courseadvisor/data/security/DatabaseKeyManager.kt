package com.courseadvisor.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * "Encrypt Data" for the on-device database.
 *
 * A random 256-bit database passphrase is generated once, wrapped (AES-GCM) with a
 * non-exportable key that lives in the Android Keystore, and stored only in wrapped form.
 * The unwrapped passphrase is handed to SQLCipher so the whole Room database is encrypted at rest.
 */
object DatabaseKeyManager {
    private const val KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "courseadvisor_db_wrap_key"
    private const val PREFS = "courseadvisor_secure_prefs"
    private const val PREF_WRAPPED = "wrapped_db_key"
    private const val PREF_IV = "wrapped_db_key_iv"
    private const val PREF_DB_ENCRYPTED = "db_encrypted_v1"

    class DbKey(val passphrase: ByteArray, val newlyCreated: Boolean)

    fun getOrCreatePassphrase(context: Context): DbKey {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val wrapped = prefs.getString(PREF_WRAPPED, null)
        val iv = prefs.getString(PREF_IV, null)

        if (wrapped != null && iv != null) {
            runCatching {
                return DbKey(unwrap(Base64.decode(wrapped, Base64.NO_WRAP), Base64.decode(iv, Base64.NO_WRAP)), false)
            }
            // Keystore key lost (e.g. backup restored on another device): the old DB is unreadable.
        }

        val raw = ByteArray(32).also { SecureRandom().nextBytes(it) }
        // Hex text passphrase: stable across SQLCipher APIs and never contains NUL bytes.
        val passphrase = raw.joinToString("") { "%02x".format(it) }.toByteArray(Charsets.UTF_8)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateWrapKey())
        val ct = cipher.doFinal(passphrase)
        prefs.edit()
            .putString(PREF_WRAPPED, Base64.encodeToString(ct, Base64.NO_WRAP))
            .putString(PREF_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .apply()
        return DbKey(passphrase, true)
    }

    /**
     * Previous app versions stored a plaintext SQLite DB, and a new key makes any existing
     * encrypted DB unreadable. In both cases remove the stale file so Room can recreate it
     * (curriculum is re-imported from assets; student progress starts fresh once).
     */
    fun prepareDatabaseFile(context: Context, dbName: String, keyWasJustCreated: Boolean) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val dbFile = context.getDatabasePath(dbName)
        val alreadyEncrypted = prefs.getBoolean(PREF_DB_ENCRYPTED, false)
        if (dbFile.exists() && (!alreadyEncrypted || keyWasJustCreated || isPlaintextSqlite(dbFile))) {
            context.deleteDatabase(dbName)
        }
        prefs.edit().putBoolean(PREF_DB_ENCRYPTED, true).apply()
    }

    fun hasStoredKey(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).contains(PREF_WRAPPED) &&
            runCatching { keyStore().containsAlias(KEY_ALIAS) }.getOrDefault(false)

    fun isDatabaseEncrypted(context: Context, dbName: String): Boolean {
        val f = context.getDatabasePath(dbName)
        return f.exists() && !isPlaintextSqlite(f)
    }

    private fun isPlaintextSqlite(file: File): Boolean = runCatching {
        file.inputStream().use { input ->
            val header = ByteArray(16)
            input.read(header) == 16 && String(header, 0, 15, Charsets.US_ASCII) == "SQLite format 3"
        }
    }.getOrDefault(false)

    private fun unwrap(ct: ByteArray, iv: ByteArray): ByteArray {
        val key = keyStore().getKey(KEY_ALIAS, null) as SecretKey
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return cipher.doFinal(ct)
    }

    private fun keyStore(): KeyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }

    private fun getOrCreateWrapKey(): SecretKey {
        val ks = keyStore()
        (ks.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }
}
