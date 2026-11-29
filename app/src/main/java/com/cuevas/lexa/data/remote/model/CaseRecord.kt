package com.cuevas.lexa.data.remote.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CaseRecord(
    val id: String,
    @SerialName("owner_id") val ownerId: String,
    @SerialName("client_id") val clientId: String,
    val title: String,
    @SerialName("case_number") val caseNumber: String? = null,
    val area: String,
    val status: String,
    val description: String? = null,
    @SerialName("opened_on") val openedOn: String,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class NewCase(
    @SerialName("owner_id") val ownerId: String,
    @SerialName("client_id") val clientId: String,
    val title: String,
    @SerialName("case_number") val caseNumber: String? = null,
    val area: String = "General",
    val status: String = "Activo",
    val description: String? = null
)
