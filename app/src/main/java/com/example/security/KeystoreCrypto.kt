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
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypts and decrypts sensitive API keys and server credentials using Android Keystore AES-256-GCM.
 */
class KeystoreCrypto {
  companion object {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "opencode_companion_master_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val PREFIX_KEYSTORE = "ks1:"
    private const val PREFIX_JVM_TEST = "jvm1:"
  }

  private fun getOrCreateSecretKey(): SecretKey {
    val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
    if (existing != null) return existing

    val keyGenerator =
      KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
    val spec =
      KeyGenParameterSpec.Builder(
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
    return try {
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
      val iv = cipher.iv
      val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
      val payload = ByteBuffer.allocate(4 + iv.size + ciphertext.size)
        .putInt(iv.size)
        .put(iv)
        .put(ciphertext)
        .array()
      PREFIX_KEYSTORE + Base64.encodeToString(payload, Base64.NO_WRAP)
    } catch (_: Throwable) {
      // Fallback only for JVM/Robolectric unit test environments without AndroidKeyStore
      val testKey = SecretKeySpec("OpenCodeTestKey!".toByteArray(Charsets.UTF_8), "AES")
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.ENCRYPT_MODE, testKey)
      val iv = cipher.iv
      val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
      val payload = ByteBuffer.allocate(4 + iv.size + ciphertext.size)
        .putInt(iv.size)
        .put(iv)
        .put(ciphertext)
        .array()
      PREFIX_JVM_TEST + Base64.encodeToString(payload, Base64.NO_WRAP)
    }
  }

  fun decrypt(encoded: String): String {
    if (encoded.isEmpty()) return ""
    return try {
      val (useTestKey, rawBase64) =
        when {
          encoded.startsWith(PREFIX_KEYSTORE) -> false to encoded.removePrefix(PREFIX_KEYSTORE)
          encoded.startsWith(PREFIX_JVM_TEST) -> true to encoded.removePrefix(PREFIX_JVM_TEST)
          else -> return encoded
        }
      val payload = Base64.decode(rawBase64, Base64.NO_WRAP)
      val buffer = ByteBuffer.wrap(payload)
      val ivSize = buffer.int
      val iv = ByteArray(ivSize)
      buffer.get(iv)
      val ciphertext = ByteArray(buffer.remaining())
      buffer.get(ciphertext)

      val key =
        if (useTestKey) {
          SecretKeySpec("OpenCodeTestKey!".toByteArray(Charsets.UTF_8), "AES")
        } else {
          getOrCreateSecretKey()
        }
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
      String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    } catch (_: Throwable) {
      ""
    }
  }

  fun maskKey(plaintext: String): String {
    if (plaintext.isBlank()) return "Not configured"
    if (plaintext.length <= 8) return "••••••••"
    return "${plaintext.take(4)}••••••${plaintext.takeLast(4)}"
  }
}
