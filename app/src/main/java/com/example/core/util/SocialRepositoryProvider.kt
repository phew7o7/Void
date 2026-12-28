package com.example.core.util

import com.example.data.repository.SocialRepository
import com.example.data.repository.SocialRepositoryImpl
import com.google.firebase.firestore.FirebaseFirestore

object SocialRepositoryProvider {
    val instance: SocialRepository by lazy {
        SocialRepositoryImpl(
            firestore = FirebaseFirestore.getInstance()
        )
    }
}
