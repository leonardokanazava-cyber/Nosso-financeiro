package com.nossofinanceiro.data

import io.github.jan.supabase.functions.functions
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

data class FinanceChatReply(val conversationId: String, val reply: String)
data class FinanceChatHistory(val conversationId: String?, val messages: List<Pair<String, String>>)

class FinanceChatRepository {
    private val client get() = SupabaseProvider.client

    suspend fun loadHistory(): FinanceChatHistory {
        val response = client.functions.invoke(function = "finance-assistant-chat", body = buildJsonObject { put("mode", "history") })
        val payload = Json.parseToJsonElement(response.bodyAsText()).jsonObject
        val error = payload["error"]?.jsonPrimitive?.contentOrNull
        if (response.status.value !in 200..299 || error != null) throw IllegalStateException(error ?: "Não foi possível carregar o histórico.")
        val messages = payload["messages"]?.jsonArray?.map { item ->
            val row = item.jsonObject
            (row["sender"]?.jsonPrimitive?.contentOrNull ?: "assistant") to (row["text"]?.jsonPrimitive?.contentOrNull ?: "")
        } ?: emptyList()
        return FinanceChatHistory(payload["conversationId"]?.jsonPrimitive?.contentOrNull, messages)
    }

    suspend fun send(message: String, conversationId: String?): FinanceChatReply {
        val response = client.functions.invoke(
            function = "finance-assistant-chat",
            body = buildJsonObject {
                put("message", message)
                if (conversationId != null) put("conversationId", conversationId)
            }
        )
        val payload = Json.parseToJsonElement(response.bodyAsText()).jsonObject
        val error = payload["error"]?.jsonPrimitive?.contentOrNull
        if (response.status.value !in 200..299 || error != null) {
            throw IllegalStateException(error ?: "Não foi possível enviar a mensagem.")
        }
        return FinanceChatReply(
            conversationId = payload["conversationId"]?.jsonPrimitive?.contentOrNull
                ?: throw IllegalStateException("A conversa não retornou um identificador."),
            reply = payload["reply"]?.jsonPrimitive?.contentOrNull
                ?: "Não consegui formular uma resposta."
        )
    }
}