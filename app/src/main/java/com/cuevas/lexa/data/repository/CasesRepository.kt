package com.cuevas.lexa.data.repository

import com.cuevas.lexa.data.remote.CasesRemoteDataSource
import com.cuevas.lexa.data.remote.model.CaseRecord
import com.cuevas.lexa.data.remote.model.ClientRecord
import com.cuevas.lexa.data.remote.model.NewCase
import com.cuevas.lexa.data.remote.model.NewClient

class CasesRepository(
    private val remote: CasesRemoteDataSource = CasesRemoteDataSource()
) {
    suspend fun getCases(): List<CaseRecord> = remote.getCases()

    suspend fun getClients(): List<ClientRecord> = remote.getClients()

    suspend fun createCase(
        ownerId: String,
        clientName: String,
        clientEmail: String?,
        clientPhone: String?,
        title: String,
        caseNumber: String?,
        area: String,
        description: String?
    ): CaseRecord {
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
            )
        } catch (error: Throwable) {
            runCatching { remote.deleteClient(client.id) }
            throw error
        }
    }
}
