package infrastructure.persistence

import jakarta.persistence.AttributeConverter
import jakarta.persistence.Converter
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Chiffre une colonne en AES-256-GCM (vecteur d’initialisation aléatoire, préfixé au texte chiffré).
 * La clé vient de la propriété carhms.data-key (variable d’environnement CARHMS_DATA_KEY), jamais de la base.
 */
@Converter
class EncryptedStringConverter : AttributeConverter<String?, String?> {

    override fun convertToDatabaseColumn(attribute: String?): String? {
        if (attribute == null) return null
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, iv))
        return PREFIX + Base64.getEncoder().encodeToString(iv + cipher.doFinal(attribute.toByteArray(Charsets.UTF_8)))
    }

    override fun convertToEntityAttribute(dbData: String?): String? {
        if (dbData == null || !dbData.startsWith(PREFIX)) return dbData
        val bytes = Base64.getDecoder().decode(dbData.removePrefix(PREFIX))
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, bytes, 0, IV_BYTES))
        return String(cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES), Charsets.UTF_8)
    }

    private fun key(): SecretKeySpec = keySpec ?: error("Clé de chiffrement non configurée (carhms.data-key)")

    companion object {
        private const val PREFIX = "enc:"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val IV_BYTES = 12
        private const val TAG_BITS = 128
        private val random = SecureRandom()

        @Volatile
        private var keySpec: SecretKeySpec? = null

        /** Appelé au démarrage par DataProtectionConfig; la phrase secrète est dérivée en clé de 256 bits. */
        fun configure(secret: String) {
            require(secret.length >= 16) { "carhms.data-key doit compter au moins 16 caractères" }
            val digest = MessageDigest.getInstance("SHA-256").digest(secret.toByteArray(Charsets.UTF_8))
            keySpec = SecretKeySpec(digest, "AES")
        }
    }
}
