package com.cuevas.lexa.data.remote

import com.cuevas.lexa.data.remote.model.AgendaRecord
import com.cuevas.lexa.data.remote.model.NewAgendaItem
import com.cuevas.lexa.data.supabase.SupabaseClientProvider
import io.github.jan.supabase.postgrest.from

class AgendaRemoteDataSource {
    private val client get() = SupabaseClientProvider.client

    suspend fun getAgendaItems(): List<AgendaRecord> =
        client.from("lexa_agenda").select().decodeList<AgendaRecord>()

    suspend fun createAgendaItem(value: NewAgendaItem): AgendaRecord =
        client.from("lexa_agenda").insert(value) {
            select()
        }.decodeSingle<AgendaRecord>()

    suspend fun setCompleted(id: String, completed: Boolean) {
        client.from("lexa_agenda").update({
            set("is_completed", completed)
        }) {
            filter {
                eq("id", id)
            }
        }
    }

    suspend fun deleteAgendaItem(id: String) {
        client.from("lexa_agenda").delete {
            filter {
                eq("id", id)
            }
        }
    }
}
