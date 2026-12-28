package com.example.core.util

import com.example.data.repository.ConversationRepository
import com.example.data.repository.ConversationRepositoryImpl
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

object ConversationRepositoryProvider {
    val instance: ConversationRepository by lazy {
        ConversationRepositoryImpl(
            firestore = FirebaseFirestore.getInstance(),
            firebaseAuth = FirebaseAuth.getInstance(),
            socialRepository = SocialRepositoryProvider.instance
        )
    }
}
