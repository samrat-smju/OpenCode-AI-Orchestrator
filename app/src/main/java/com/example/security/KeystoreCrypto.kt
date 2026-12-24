package com.example.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.ByteBuffer
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts API keys and server credentials with an AES-256-GCM key stored in Android Keystore.
 *
 * Encryption intentionally fails closed: the app never falls back to a hard-coded key.
 */
class KeystoreCrypto {
  companion object {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "opencode_companion_master_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val GCM_IV_BYTES = 12
    private const val PREFIX_KEYSTORE = "ks1:"
    private const val PREFIX_TEST_ONLY = "jvm1:"
  }

  private fun getOrCreateSecretKey(): SecretKey {
    val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
    if (existing != null) return existing

    val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
    val spec = KeyGenParameterSpec.Builder(
      KEY_ALIAS,
      KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
    )
      .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
      .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
      .setKeySize(256)
      .build()
    keyGenerator.init(spec)
    return keyGenerator.generateKey()
  }

  fun encrypt(plaintext: String): String {
    if (plaintext.isEmpty()) return ""

    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
    val iv = cipher.iv
    check(iv.size == GCM_IV_BYTES) { "Unexpected Android Keystore AES-GCM IV length." }

    val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
    val payload = ByteBuffer.allocate(Int.SIZE_BYTES + iv.size + ciphertext.size)
      .putInt(iv.size)
      .put(iv)
      .put(ciphertext)
      .array()

    return PREFIX_KEYSTORE + Base64.encodeToString(payload, Base64.NO_WRAP)
  }

  fun decrypt(encoded: String): String {
    if (encoded.isEmpty()) return ""

    // Never accept the old test-only format: it used a fixed key embedded in the application.
    if (encoded.startsWith(PREFIX_TEST_ONLY)) return ""
    // Preserve compatibility with pre-encryption values from older local installs.
    if (!encoded.startsWith(PREFIX_KEYSTORE)) return encoded

    return try {
      val payload = Base64.decode(encoded.removePrefix(PREFIX_KEYSTORE), Base64.NO_WRAP)
      val buffer = ByteBuffer.wrap(payload)
      if (buffer.remaining() < Int.SIZE_BYTES) return ""
      val ivSize = buffer.int
      if (ivSize != GCM_IV_BYTES || buffer.remaining() <= ivSize) return ""

      val iv = ByteArray(ivSize)
      buffer.get(iv)
      val ciphertext = ByteArray(buffer.remaining())
      buffer.get(ciphertext)

      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(
        Cipher.DECRYPT_MODE,
        getOrCreateSecretKey(),
        GCMParameterSpec(GCM_TAG_BITS, iv),
      )
      String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    } catch (_: Exception) {
      ""
    }
  }

  fun maskKey(plaintext: String): String {
    if (plaintext.isBlank()) return "Not configured"
    if (plaintext.length <= 8) return "••••••••"
    return "${plaintext.take(4)}••••••${plaintext.takeLast(4)}"
  }
}
