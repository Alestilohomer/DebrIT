package com.debrit.tv.core.player

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

object ExternalPlayerLauncher {

    fun launch(
        context: Context,
        request: PlaybackMediaRequest,
        preferredPackage: String
    ): Result<Unit> = runCatching {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(request.streamUrl), "video/*")
            setPackage(preferredPackage)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra("title", request.title)
            putExtra("position", request.startPositionMs)
            if (!request.subtitleUrl.isNullOrBlank()) {
                putExtra("subs", arrayOf(Uri.parse(request.subtitleUrl)))
                putExtra("subs.name", arrayOf("Subtítulo"))
            }
        }

        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            val fallback = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(request.streamUrl), "video/*")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        }
    }
}
