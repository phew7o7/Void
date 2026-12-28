package com.example.domain.model

import java.util.Locale

object GuestAccountUtil {

    fun generateGuestDisplayName(uid: String): String {
        val clean = uid.filter { it.isLetterOrDigit() }
        val suffix = if (clean.length >= 4) {
            clean.takeLast(4).uppercase(Locale.ROOT)
        } else {
            (uid.hashCode().toLong() and 0xFFFF).toString(16).padStart(4, '0').uppercase(Locale.ROOT)
        }
        return "Guest-$suffix"
    }

    fun isGuestDisplayName(displayName: String): Boolean {
        return displayName.startsWith("Guest-") && displayName.length <= 30
    }
}
