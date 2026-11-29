package com.cuevas.lexa.data.remote.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class EvidenceRecord(
    val id: String,
    @SerialName("owner_id") val ownerId: String,
    @SerialName("case_id") val caseId: String,
    @SerialName("file_path") val filePath: String,
    @SerialName("file_name") val fileName: String,
    @SerialName("mime_type") val mimeType: String,
    @SerialName("file_size") val fileSize: Long,
    val sha256: String,
    val notes: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerialName("captured_at") val capturedAt: String,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class NewEvidence(
    @SerialName("owner_id") val ownerId: String,
    @SerialName("case_id") val caseId: String,
    @SerialName("file_path") val filePath: String,
    @SerialName("file_name") val fileName: String,
    @SerialName("mime_type") val mimeType: String,
    @SerialName("file_size") val fileSize: Long,
    val sha256: String,
    val notes: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerialName("captured_at") val capturedAt: String
)
