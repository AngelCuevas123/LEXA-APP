package com.cuevas.lexa.data.repository

import com.cuevas.lexa.data.remote.CasesRemoteDataSource
import com.cuevas.lexa.data.remote.model.CaseRecord
import com.cuevas.lexa.domain.model.Client
import com.cuevas.lexa.domain.model.LegalCase
import com.cuevas.lexa.data.remote.model.ClientRecord
import com.cuevas.lexa.data.remote.model.NewCase
import com.cuevas.lexa.data.remote.model.NewClient

class CasesRepository(
    private val remote: CasesRemoteDataSource = CasesRemoteDataSource()
) {
    suspend fun getCases(): List<LegalCase> = remote.getCases().map { it.toDomain() }

    suspend fun getClients(): List<Client> = remote.getClients().map { it.toDomain() }

    suspend fun createCase(
        ownerId: String,
        clientName: String,
        clientEmail: String?,
        clientPhone: String?,
        title: String,
        caseNumber: String?,
        area: String,
        description: String?
    ): LegalCase {
        val client = remote.createClient(
            NewClient(
                ownerId = ownerId,
                fullName = clientName.trim(),
                email = clientEmail?.trim()?.takeIf(String::isNotEmpty),
                phone = clientPhone?.trim()?.takeIf(String::isNotEmpty)
            )
        )

        return try {
            remote.createCase(
                NewCase(
                    ownerId = ownerId,
                    clientId = client.id,
                    title = title.trim(),
                    caseNumber = caseNumber?.trim()?.takeIf(String::isNotEmpty),
                    area = area,
                    description = description?.trim()?.takeIf(String::isNotEmpty)
                )
            ).toDomain()
        } catch (error: Exception) {
            runCatching { remote.deleteClient(client.id) }
            throw error
        }
    }
}

private fun ClientRecord.toDomain() = Client(
    id = id,
    fullName = fullName,
    email = email,
    phone = phone
)

private fun CaseRecord.toDomain() = LegalCase(
    id = id,
    clientId = clientId,
    title = title,
    caseNumber = caseNumber,
    area = area,
    status = status,
    description = description,
    openedOn = openedOn
)
