package com.courseadvisor.core.security

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class SecureEnvelopeException(message: String, cause: Throwable? = null) : Exception(message, cause)

enum class EnvelopeKind(val fileExtension: String) {
    PLAN("caplan"),
    CATALOG("cacatalog")
}

/**
 * "Encrypt Data" for files exchanged between Admin, Student and Advisor.
 *
 * - Key derivation: PBKDF2-HMAC-SHA256 (120k iterations, 16-byte random salt) from a shared passphrase.
 * - Cipher: AES-256-GCM (12-byte random IV, 128-bit tag). GCM authenticates the content, so any
 *   tampering or a wrong passphrase is detected on open.
 * - The envelope header (magic, version, kind) is bound as AAD so a catalog cannot be
 *   swapped in where a plan is expected.
 */
object SecureEnvelope {
    const val MAGIC = "COURSEADVISOR-SECURE"
    const val VERSION = 1
    private const val KDF = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    const val MIN_PASSPHRASE_LENGTH = 6

    @Serializable
    data class Envelope(
        val magic: String,
        val version: Int,
        val kind: String,
        val kdf: String,
        val iterations: Int,
        val salt: String,
        val iv: String,
        val ciphertext: String
    )

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = false }
    private val random = SecureRandom()

    fun seal(plaintext: String, passphrase: CharArray, kind: EnvelopeKind): String {
        if (passphrase.size < MIN_PASSPHRASE_LENGTH) {
            throw SecureEnvelopeException("Passphrase must be at least $MIN_PASSPHRASE_LENGTH characters.")
        }
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val key = deriveKey(passphrase, salt, ITERATIONS)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        cipher.updateAAD(aad(kind.name, VERSION))
        val ct = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))

        val b64 = Base64.getEncoder()
        return json.encodeToString(
            Envelope.serializer(),
            Envelope(
                magic = MAGIC,
                version = VERSION,
                kind = kind.name,
                kdf = KDF,
                iterations = ITERATIONS,
                salt = b64.encodeToString(salt),
                iv = b64.encodeToString(iv),
                ciphertext = b64.encodeToString(ct)
            )
        )
    }

    fun open(envelopeText: String, passphrase: CharArray, expectedKind: EnvelopeKind): String {
        val envelope = try {
            json.decodeFromString(Envelope.serializer(), envelopeText.trim())
        } catch (e: Exception) {
            throw SecureEnvelopeException("Not a CourseAdvisor secure file.", e)
        }
        if (envelope.magic != MAGIC) throw SecureEnvelopeException("Not a CourseAdvisor secure file.")
        if (envelope.version != VERSION) throw SecureEnvelopeException("Unsupported file version ${envelope.version}.")
        if (envelope.kind != expectedKind.name) {
            throw SecureEnvelopeException(
                "Wrong file type: expected ${expectedKind.name.lowercase()}, got ${envelope.kind.lowercase()}."
            )
        }
        if (envelope.kdf != KDF) throw SecureEnvelopeException("Unsupported key derivation ${envelope.kdf}.")

        return try {
            val b64 = Base64.getDecoder()
            val salt = b64.decode(envelope.salt)
            val iv = b64.decode(envelope.iv)
            val ct = b64.decode(envelope.ciphertext)
            val key = deriveKey(passphrase, salt, envelope.iterations)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            cipher.updateAAD(aad(envelope.kind, envelope.version))
            String(cipher.doFinal(ct), Charsets.UTF_8)
        } catch (e: AEADBadTagException) {
            throw SecureEnvelopeException("Wrong passphrase, or the file has been tampered with.", e)
        } catch (e: IllegalArgumentException) {
            throw SecureEnvelopeException("Corrupted secure file.", e)
        }
    }

    private fun deriveKey(passphrase: CharArray, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(passphrase, salt, iterations, KEY_BITS)
        try {
            val bytes = SecretKeyFactory.getInstance(KDF).generateSecret(spec).encoded
            return SecretKeySpec(bytes, "AES")
        } finally {
            spec.clearPassword()
        }
    }

    private fun aad(kind: String, version: Int) = "$MAGIC|$version|$kind".toByteArray(Charsets.UTF_8)
}
