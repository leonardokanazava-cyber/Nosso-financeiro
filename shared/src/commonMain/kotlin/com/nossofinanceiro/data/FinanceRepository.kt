package com.nossofinanceiro.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.filter.eq
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

data class FinanceTransaction(
    val description: String,
    val kind: String,
    val amountMinor: Long
)

class FinanceRepository {
    private val client get() = SupabaseProvider.client

    private suspend fun workspaceId(): String {
        val userId = client.auth.currentSessionOrNull()?.user?.id
            ?: error("Sua sessão expirou. Entre novamente.")
        val memberships = client.postgrest["workspace_members"].select {
            eq("user_id", userId)
        }.decodeList<JsonObject>()
        return memberships.firstOrNull()?.get("workspace_id")?.toString()?.trim('"')
            ?: error("Não encontramos seu espaço financeiro. Saia e entre novamente.")
    }

    suspend fun recentTransactions(): List<FinanceTransaction> {
        val workspace = workspaceId()
        val rows = client.postgrest["transactions"].select {
            eq("workspace_id", workspace)
            order("occurred_on", Order.DESCENDING)
            limit(30)
        }.decodeList<JsonObject>()
        return rows.mapNotNull { row ->
            val description = row["description"]?.toString()?.trim('"') ?: return@mapNotNull null
            val kind = row["kind"]?.toString()?.trim('"') ?: "expense"
            val amount = row["amount_minor"]?.toString()?.toLongOrNull() ?: 0L
            FinanceTransaction(description, kind, amount)
        }
    }

    suspend fun addTransaction(description: String, amountMinor: Long, kind: String) {
        require(description.isNotBlank()) { "Informe uma descrição." }
        require(amountMinor > 0) { "Informe um valor maior que zero." }
        val workspace = workspaceId()
        client.postgrest["transactions"].insert(buildJsonObject {
            put("workspace_id", workspace)
            put("description", description.trim())
            put("amount_minor", amountMinor)
            put("kind", kind)
            put("status", "confirmed")
            put("person_scope", "personal")
            put("installments", 1)
        })
    }
}
