package com.cuevas.lexa.domain.model

data class LegalCase(
    val id: String,
    val clientId: String,
    val title: String,
    val caseNumber: String?,
    val area: String,
    val status: String,
    val description: String?,
    val openedOn: String
)
