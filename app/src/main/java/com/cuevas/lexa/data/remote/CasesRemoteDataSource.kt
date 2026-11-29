package com.cuevas.lexa.data.remote

import com.cuevas.lexa.data.remote.model.CaseRecord
import com.cuevas.lexa.data.remote.model.ClientRecord
import com.cuevas.lexa.data.remote.model.NewCase
import com.cuevas.lexa.data.remote.model.NewClient
import com.cuevas.lexa.data.supabase.SupabaseClientProvider
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.result.decodeList
import io.github.jan.supabase.postgrest.result.decodeSingle

/**
 * Remote source for the first LEXA workspace module.
 * Row Level Security is the authority for ownership; ownerId is also sent
 * explicitly so every inserted row is associated with the active account.
 */
class CasesRemoteDataSource {
    private val client get() = SupabaseClientProvider.client

    suspend fun getCases(): List<CaseRecord> =
        client.from("lexa_cases").select().decodeList<CaseRecord>()

    suspend fun getClients(): List<ClientRecord> =
        client.from("lexa_clients").select().decodeList<ClientRecord>()

    suspend fun createClient(value: NewClient): ClientRecord =
        client.from("lexa_clients").insert(value) {
            select()
        }.decodeSingle<ClientRecord>()

    suspend fun createCase(value: NewCase): CaseRecord =
        client.from("lexa_cases").insert(value) {
            select()
        }.decodeSingle<CaseRecord>()

    suspend fun deleteClient(id: String) {
        client.from("lexa_clients").delete {
            filter {
                eq("id", id)
            }
        }
    }
}
