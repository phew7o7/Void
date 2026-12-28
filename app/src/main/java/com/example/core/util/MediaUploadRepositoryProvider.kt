package com.example.core.util

import android.content.Context
import com.example.data.repository.FirebaseMediaUploadRepository
import com.example.data.repository.MediaUploadRepository

object MediaUploadRepositoryProvider {
    fun create(context: Context): MediaUploadRepository {
        return FirebaseMediaUploadRepository(context = context.applicationContext)
    }
}
