package com.nossofinanceiro.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

data class FinanceTransaction(
    val description: String,
    val kind: String,
    val amountMinor: Long,
    val occurredOn: String,
    val installments: Int
)
data class FinanceAccount(val name: String, val type: String, val balanceMinor: Long)
data class FinanceCard(val name: String, val issuer: String, val limitMinor: Long, val closingDay: Int, val dueDay: Int)
data class FinanceDebt(val name: String, val creditor: String, val totalMinor: Long, val remainingMinor: Long, val installmentsLeft: Int)
data class RecurringExpense(val name: String, val amountMinor: Long, val dueDay: Int, val paymentMethod: String)

class FinanceRepository {
    private val client get() = SupabaseProvider.client
    private suspend fun workspaceId(): String {
        val userId = client.auth.currentSessionOrNull()?.user?.id ?: error("Sua sessão expirou. Entre novamente.")
        val memberships = client.postgrest["workspace_members"].select {
            filter { eq("user_id", userId) }
        }.decodeList<JsonObject>()
        return memberships.firstOrNull()?.get("workspace_id")?.toString()?.trim('"')
            ?: error("Não encontramos seu espaço financeiro. Saia e entre novamente.")
    }
    private fun JsonObject.str(key: String, fallback: String = "") = this[key]?.toString()?.trim('"') ?: fallback
    private fun JsonObject.long(key: String) = this[key]?.toString()?.toLongOrNull() ?: 0L
    private fun JsonObject.int(key: String) = this[key]?.toString()?.toIntOrNull() ?: 0

    suspend fun recentTransactions(): List<FinanceTransaction> {
        val workspace = workspaceId()
        val rows = client.postgrest["transactions"].select {
            filter { eq("workspace_id", workspace) }
            order("occurred_on", Order.DESCENDING)
            limit(1000)
        }.decodeList<JsonObject>()
        return rows.mapNotNull { row ->
            val description = row.str("description").ifBlank { return@mapNotNull null }
            FinanceTransaction(description, row.str("kind", "expense"), row.long("amount_minor"), row.str("occurred_on"), row.int("installments").coerceAtLeast(1))
        }
    }
    suspend fun addTransaction(description: String, amountMinor: Long, kind: String, installments: Int = 1, occurredOn: String? = null): String {
        require(description.isNotBlank()) { "Informe uma descrição." }
        require(amountMinor > 0) { "Informe um valor maior que zero." }
        require(kind in listOf("income", "expense")) { "Tipo de lançamento inválido." }
        require(installments in 1..48) { "Informe de 1 a 48 parcelas." }
        val randomHex = kotlin.random.Random.nextLong().toULong().toString(16).padStart(16, '0') + kotlin.random.Random.nextLong().toULong().toString(16).padStart(16, '0')
        val transactionId = randomHex.substring(0,8)+"-"+randomHex.substring(8,12)+"-4"+randomHex.substring(13,16)+"-a"+randomHex.substring(17,20)+"-"+randomHex.substring(20,32)
        client.postgrest["transactions"].insert(buildJsonObject {
            put("id", transactionId); put("workspace_id", workspaceId()); put("description", description.trim())
            put("amount_minor", amountMinor); put("kind", kind); put("status", "confirmed")
            put("person_scope", "personal"); put("installments", installments)
            if (!occurredOn.isNullOrBlank()) put("occurred_on", occurredOn)
        })
        return transactionId
    }
    suspend fun accounts(): List<FinanceAccount> {
        val w=workspaceId()
        return client.postgrest["financial_accounts"].select { filter { eq("workspace_id",w); eq("is_active",true) } }
            .decodeList<JsonObject>().map { FinanceAccount(it.str("name"),it.str("account_type"),it.long("opening_balance_minor")) }
    }
    suspend fun addAccount(name:String,type:String,balanceMinor:Long) {
        require(name.isNotBlank() && balanceMinor>=0)
        client.postgrest["financial_accounts"].insert(buildJsonObject {
            put("workspace_id",workspaceId());put("name",name.trim());put("account_type",type)
            put("opening_balance_minor",balanceMinor);put("currency_code","BRL");put("is_active",true)
        })
    }
    suspend fun cards(): List<FinanceCard> {
        val w=workspaceId()
        return client.postgrest["cards"].select { filter { eq("workspace_id",w);eq("is_active",true) } }
            .decodeList<JsonObject>().map { FinanceCard(it.str("name"),it.str("issuer"),it.long("credit_limit_minor"),it.int("closing_day"),it.int("due_day")) }
    }
    suspend fun addCard(name:String,issuer:String,limitMinor:Long,closing:Int,due:Int) {
        require(name.isNotBlank() && limitMinor>0 && closing in 1..31 && due in 1..31)
        client.postgrest["cards"].insert(buildJsonObject {
            put("workspace_id",workspaceId());put("name",name.trim());put("issuer",issuer.trim())
            put("credit_limit_minor",limitMinor);put("closing_day",closing);put("due_day",due);put("is_active",true)
        })
    }
    suspend fun recurringExpenses(): List<RecurringExpense> {
        val w=workspaceId()
        return client.postgrest["recurring_expenses"].select { filter { eq("workspace_id",w);eq("is_active",true) } }
            .decodeList<JsonObject>().map { RecurringExpense(it.str("name"),it.long("amount_minor"),it.int("due_day"),it.str("payment_method")) }
    }
    suspend fun addRecurring(name:String,amount:Long,dueDay:Int,payment:String) {
        require(name.isNotBlank() && amount>0 && dueDay in 1..31)
        client.postgrest["recurring_expenses"].insert(buildJsonObject {
            put("workspace_id",workspaceId());put("name",name.trim());put("amount_minor",amount)
            put("due_day",dueDay);put("payment_method",payment);put("is_active",true)
        })
    }
    suspend fun debts(): List<FinanceDebt> {
        val w=workspaceId()
        return client.postgrest["debts"].select { filter { eq("workspace_id",w);eq("status","open") } }
            .decodeList<JsonObject>().map { FinanceDebt(it.str("name"),it.str("creditor"),it.long("total_minor"),it.long("remaining_minor"),it.int("remaining_installments")) }
    }
    suspend fun addDebt(name:String,creditor:String,total:Long,remaining:Long,installments:Int) {
        require(name.isNotBlank() && total>0 && remaining in 0..total && installments>=0)
        client.postgrest["debts"].insert(buildJsonObject {
            put("workspace_id",workspaceId());put("name",name.trim());put("creditor",creditor.trim())
            put("total_minor",total);put("remaining_minor",remaining);put("remaining_installments",installments);put("status","open")
        })
    }

    suspend fun uploadTransactionAttachment(
        transactionId: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ) {
        require(transactionId.isNotBlank() && fileName.isNotBlank())
        require(bytes.isNotEmpty() && bytes.size <= 20 * 1024 * 1024) { "O arquivo deve ter até 20 MB." }
        val mediaKind = when {
            mimeType.startsWith("image/") -> "image"
            mimeType.startsWith("audio/") -> "audio"
            mimeType == "application/pdf" -> "document"
            else -> error("Formato não permitido. Use imagem, áudio ou PDF.")
        }
        val workspace = workspaceId()
        val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val path = "$workspace/$transactionId/${kotlin.random.Random.nextLong()}-$safeName"
        client.storage["transaction-attachments"].upload(path, bytes) { contentType = io.ktor.http.ContentType.parse(mimeType) }
        client.postgrest["transaction_attachments"].insert(buildJsonObject {
            put("workspace_id", workspace)
            put("transaction_id", transactionId)
            put("storage_path", path)
            put("file_name", fileName)
            put("mime_type", mimeType)
            put("media_kind", mediaKind)
            put("file_size_bytes", bytes.size)
        })
    }
}
