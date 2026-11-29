package com.cuevas.lexa.data.remote.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AgendaRecord(
    val id: String,
    @SerialName("owner_id") val ownerId: String,
    @SerialName("case_id") val caseId: String? = null,
    val title: String,
    val description: String? = null,
    @SerialName("due_at") val dueAt: String,
    @SerialName("reminder_at") val reminderAt: String? = null,
    @SerialName("is_completed") val isCompleted: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class NewAgendaItem(
    @SerialName("owner_id") val ownerId: String,
    @SerialName("case_id") val caseId: String? = null,
    val title: String,
    val description: String? = null,
    @SerialName("due_at") val dueAt: String,
    @SerialName("reminder_at") val reminderAt: String? = null
)
