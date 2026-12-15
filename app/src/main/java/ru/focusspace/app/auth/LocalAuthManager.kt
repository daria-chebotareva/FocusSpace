package ru.focusspace.app.auth

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Device-local demo authentication. Passwords are salted and derived with PBKDF2; plaintext is never stored. */
class LocalAuthManager(context: Context) {
    private val prefs = context.getSharedPreferences("focus_auth", Context.MODE_PRIVATE)
    val isSignedIn: Boolean get() = prefs.getBoolean("signed_in", false)
    val hasAccount: Boolean get() = prefs.getString("password_hash", null) != null
    val email: String get() = prefs.getString("email", "") ?: ""

    @Synchronized fun register(email: String, password: String): Result<Unit> = runCatching {
        require(email.contains('@') && email.substringAfter('@').contains('.')) { "Введите корректный email" }
        require(password.length >= 8) { "Пароль должен содержать минимум 8 символов" }
        require(prefs.getString("password_hash", null) == null) { "Локальная учётная запись уже создана" }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        prefs.edit().putString("email", email.trim().lowercase())
            .putString("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString("password_hash", derive(password, salt))
            .putBoolean("signed_in", true).apply()
    }

    @Synchronized fun signIn(email: String, password: String): Result<Unit> = runCatching {
        val savedEmail = prefs.getString("email", null) ?: error("Сначала зарегистрируйтесь на этом устройстве")
        require(savedEmail == email.trim().lowercase()) { "Неверный email или пароль" }
        val salt = Base64.decode(prefs.getString("salt", ""), Base64.DEFAULT)
        val expected = prefs.getString("password_hash", "") ?: ""
        require(MessageDigest.isEqual(derive(password, salt).toByteArray(), expected.toByteArray())) { "Неверный email или пароль" }
        prefs.edit().putBoolean("signed_in", true).apply()
    }

    fun signOut() { prefs.edit().putBoolean("signed_in", false).apply() }

    /** Clears only local login credentials; Room data (tasks, goals and notes) is preserved. */
    fun resetAccount() { prefs.edit().clear().apply() }

    private fun derive(password: String, salt: ByteArray): String {
        val spec = PBEKeySpec(password.toCharArray(), salt, 120_000, 256)
        return try { Base64.encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded, Base64.NO_WRAP) }
        finally { spec.clearPassword() }
    }
}
