package com.huang.qingka.data.prefs

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.nio.ByteBuffer
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts sensitive strings (API keys) using Android Keystore AES-256-GCM.
 */
class KeyCipher {

  companion object {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "qingka_api_key_aes_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val TAG_LENGTH_BITS = 128
  }

  private fun getOrCreateSecretKey(): SecretKey {
    val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
    if (existing != null) return existing

    val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
    val spec = KeyGenParameterSpec.Builder(
      KEY_ALIAS,
      KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
    )
      .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
      .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
      .setKeySize(256)
      .build()
    generator.init(spec)
    return generator.generateKey()
  }

  fun encrypt(plainText: String): String {
    if (plainText.isEmpty()) return ""
    return runCatching {
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
      val iv = cipher.iv
      val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
      val buffer = ByteBuffer.allocate(4 + iv.size + encrypted.size)
      buffer.putInt(iv.size)
      buffer.put(iv)
      buffer.put(encrypted)
      Base64.getEncoder().encodeToString(buffer.array())
    }.getOrElse { "" }
  }

  fun decrypt(cipherText: String): String {
    if (cipherText.isEmpty()) return ""
    return runCatching {
      val bytes = Base64.getDecoder().decode(cipherText)
      val buffer = ByteBuffer.wrap(bytes)
      val ivLen = buffer.int
      if (ivLen !in 12..32) return ""
      val iv = ByteArray(ivLen)
      buffer.get(iv)
      val encrypted = ByteArray(buffer.remaining())
      buffer.get(encrypted)

      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(TAG_LENGTH_BITS, iv))
      String(cipher.doFinal(encrypted), Charsets.UTF_8)
    }.getOrElse { "" }
  }
}
