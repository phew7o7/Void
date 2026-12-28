package com.example.core.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import com.example.domain.model.Post

/**
 * Helper for building and launching native Android Sharesheet intents for VOID posts.
 */
object PostShareHelper {

    fun buildPostReference(postId: String, communityId: String? = null): String {
        return if (!communityId.isNullOrBlank()) {
            "void://post/$postId?communityId=$communityId"
        } else {
            "void://post/$postId"
        }
    }

    fun buildShareText(post: Post, communityName: String? = null): String {
        val origin = if (!communityName.isNullOrBlank()) {
            "${post.authorDisplayName} in $communityName"
        } else {
            "${post.authorDisplayName} on VOID"
        }
        val snippet = post.content.trim()
        val ref = buildPostReference(post.id)
        return "$origin:\n\n\"$snippet\"\n\n$ref"
    }

    fun buildShareIntent(post: Post, communityName: String? = null): Intent {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "VOID Echo by ${post.authorDisplayName}")
            putExtra(Intent.EXTRA_TEXT, buildShareText(post, communityName))
        }
        return Intent.createChooser(sendIntent, "Share echo via")
    }

    fun sharePost(
        context: Context,
        post: Post,
        communityName: String? = null
    ): Result<Unit> {
        return try {
            val chooserIntent = buildShareIntent(post, communityName)
            if (context !is Activity) {
                chooserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooserIntent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
