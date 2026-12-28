package com.example.core.util

import com.example.data.repository.FcmTokenRepository
import com.example.data.repository.FcmTokenRepositoryImpl

object FcmTokenRepositoryProvider {
    val instance: FcmTokenRepository by lazy {
        FcmTokenRepositoryImpl()
    }
}
