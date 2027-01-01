package com.debrit.tv.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AllDebridEnvelope<T>(
    val status: String,
    val data: T? = null,
    val error: AllDebridError? = null
)

@Serializable
data class AllDebridError(
    val code: String = "",
    val message: String = ""
)

@Serializable
data class AllDebridUnlockData(
    val link: String = "",
    val host: String = "",
    val filename: String = "",
    val filesize: Long = 0L,
    val id: String = "",
    val delayed: Int = 0
)

@Serializable
data class AllDebridDelayedData(
    val link: String = "",
    val status: Int = 0
)

@Serializable
data class AllDebridMagnetUploadData(
    val magnets: List<AllDebridUploadedMagnet> = emptyList()
)

@Serializable
data class AllDebridUploadedMagnet(
    val magnet: String = "",
    val hash: String = "",
    val name: String = "",
    val size: Long = 0L,
    val ready: Boolean = false,
    val id: Long = 0L
)

@Serializable
data class AllDebridMagnetStatusData(
    val magnets: List<AllDebridMagnetStatus> = emptyList()
)

@Serializable
data class AllDebridMagnetStatus(
    val id: Long = 0L,
    val filename: String = "",
    val size: Long = 0L,
    val status: String = "",
    val statusCode: Int = 0,
    val links: List<AllDebridMagnetLink> = emptyList()
)

@Serializable
data class AllDebridMagnetLink(
    val link: String = "",
    val filename: String = "",
    val size: Long = 0L
)

data class ResolvedDebridStream(
    val directUrl: String,
    val filename: String,
    val sizeBytes: Long,
    val isReady: Boolean
)
