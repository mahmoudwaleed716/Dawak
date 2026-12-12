package com.example.util

import java.security.MessageDigest

object SecurityUtils {
    private const val SALT = "risha_secure_salt_2026_x9k"

    fun hashPassword(password: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val combined = password.trim() + SALT
        val bytes = md.digest(combined.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyPassword(inputPassword: String, storedHash: String): Boolean {
        return hashPassword(inputPassword) == storedHash
    }
}
