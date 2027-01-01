package com.debrit.tv.core.player

import android.content.Context
import android.media.AudioFormat
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.AudioCapabilities

@UnstableApi
object PassthroughHelper {

    fun inspectCapabilities(context: Context): AudioPassthroughReport {
        val capabilities = AudioCapabilities.getCapabilities(context)
        val encodings = capabilities.supportedEncodings

        return AudioPassthroughReport(
            supportsAc3 = encodings.contains(AudioFormat.ENCODING_AC3),
            supportsEac3 = encodings.contains(AudioFormat.ENCODING_E_AC3),
            supportsEac3JocAtmos = encodings.contains(AudioFormat.ENCODING_E_AC3_JOC),
            supportsTrueHd = encodings.contains(AudioFormat.ENCODING_DOLBY_TRUEHD),
            supportsDts = encodings.contains(AudioFormat.ENCODING_DTS),
            supportsDtsHd = encodings.contains(AudioFormat.ENCODING_DTS_HD)
        )
    }

    fun mapFormatToMedia3Encoding(encoding: Int): Int = when (encoding) {
        AudioFormat.ENCODING_AC3 -> C.ENCODING_AC3
        AudioFormat.ENCODING_E_AC3 -> C.ENCODING_E_AC3
        AudioFormat.ENCODING_E_AC3_JOC -> C.ENCODING_E_AC3_JOC
        AudioFormat.ENCODING_DOLBY_TRUEHD -> C.ENCODING_DOLBY_TRUEHD
        AudioFormat.ENCODING_DTS -> C.ENCODING_DTS
        AudioFormat.ENCODING_DTS_HD -> C.ENCODING_DTS_HD
        else -> C.ENCODING_INVALID
    }
}
