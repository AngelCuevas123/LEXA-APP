package com.cuevas.lexa.data.remote

import com.cuevas.lexa.data.remote.model.EvidenceRecord
import com.cuevas.lexa.data.remote.model.NewEvidence
import com.cuevas.lexa.data.supabase.SupabaseClientProvider
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType

class EvidenceRemoteDataSource {
    private val client get() = SupabaseClientProvider.client

    suspend fun getEvidence(): List<EvidenceRecord> =
        client.from("lexa_evidence").select().decodeList<EvidenceRecord>()

    suspend fun uploadEvidence(path: String, bytes: ByteArray, mimeType: String) {
        client.storage.from("lexa-evidence").upload(path, bytes) {
            contentType = ContentType.parse(mimeType)
        }
    }

    suspend fun downloadEvidence(path: String): ByteArray =
        client.storage.from("lexa-evidence").downloadAuthenticated(path)

    suspend fun createEvidence(value: NewEvidence): EvidenceRecord =
        client.from("lexa_evidence").insert(value) {
            select()
        }.decodeSingle<EvidenceRecord>()
}
