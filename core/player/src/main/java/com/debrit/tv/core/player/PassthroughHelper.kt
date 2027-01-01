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

        return AudioPassthroughReport(
            supportsAc3 = capabilities.supportsEncoding(AudioFormat.ENCODING_AC3),
            supportsEac3 = capabilities.supportsEncoding(AudioFormat.ENCODING_E_AC3),
            supportsEac3JocAtmos = capabilities.supportsEncoding(AudioFormat.ENCODING_E_AC3_JOC),
            supportsTrueHd = capabilities.supportsEncoding(AudioFormat.ENCODING_DOLBY_TRUEHD),
            supportsDts = capabilities.supportsEncoding(AudioFormat.ENCODING_DTS),
            supportsDtsHd = capabilities.supportsEncoding(AudioFormat.ENCODING_DTS_HD)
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