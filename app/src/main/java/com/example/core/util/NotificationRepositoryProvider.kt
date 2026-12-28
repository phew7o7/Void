package com.example.core.util

import com.example.data.repository.NotificationRepository
import com.example.data.repository.NotificationRepositoryImpl
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

object NotificationRepositoryProvider {
    val instance: NotificationRepository by lazy {
        NotificationRepositoryImpl(
            firestore = FirebaseFirestore.getInstance(),
            firebaseAuth = FirebaseAuth.getInstance()
        )
    }
}
