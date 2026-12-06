package com.nossofinanceiro.data

import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.postgrest.postgrest
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

data class AiTransactionSuggestion(
    val description: String,
    val amount: Double,
    val date: String?,
    val kind: String,
    val merchant: String?,
    val confidence: String
)

data class AiAttachmentAnalysis(
    val summary: String,
    val extractedText: String,
    val transactions: List<AiTransactionSuggestion>,
    val warnings: List<String>
)

class FinanceAiRepository {
    private val client get() = SupabaseProvider.client

    suspend fun analyzeAttachment(fileName: String, mimeType: String, bytes: ByteArray): AiAttachmentAnalysis {
        require(bytes.isNotEmpty()) { "O arquivo está vazio." }
        require(bytes.size <= 15 * 1024 * 1024) { "Para análise, envie arquivos de até 15 MB por vez." }
        require(mimeType != "image/heic") { "Esta foto está em HEIC. No iPhone, compartilhe ou salve como JPEG e envie novamente." }
        val response = client.functions.invoke(
            function = "finance-ai-analyze",
            body = buildJsonObject {
                put("fileName", fileName)
                put("mimeType", mimeType)
                put("base64", encodeBase64(bytes))
            }
        )
        val payload = Json.parseToJsonElement(response.bodyAsText()).jsonObject
        val rootError = payload["error"]?.jsonPrimitive?.contentOrNull
        if (response.status.value !in 200..299 || rootError != null) {
            error(rootError ?: "Não foi possível analisar o arquivo. Tente novamente.")
        }
        val result = payload["result"]?.jsonObject ?: error("A análise não retornou dados.")
        val rows = result["transactions"]?.jsonArray?.mapNotNull { element ->
            val row = element.jsonObject
            val amount = row["amount"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull() ?: return@mapNotNull null
            val description = row["description"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val kind = row["kind"]?.jsonPrimitive?.contentOrNull ?: "expense"
            if (description.isBlank() || amount <= 0 || kind !in listOf("income", "expense")) return@mapNotNull null
            AiTransactionSuggestion(
                description = description,
                amount = amount,
                date = row["date"]?.jsonPrimitive?.contentOrNull?.takeIf { it != "null" && it.isNotBlank() },
                kind = kind,
                merchant = row["merchant"]?.jsonPrimitive?.contentOrNull?.takeIf { it != "null" && it.isNotBlank() },
                confidence = row["confidence"]?.jsonPrimitive?.contentOrNull ?: "medium"
            )
        } ?: emptyList()
        val warnings = result["warnings"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull } ?: emptyList()
        return AiAttachmentAnalysis(
            summary = result["summary"]?.jsonPrimitive?.contentOrNull ?: "Análise concluída.",
            extractedText = payload["extractedText"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            transactions = rows,
            warnings = warnings
        )
    }

    private fun encodeBase64(bytes: ByteArray): String {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        val output = StringBuilder(((bytes.size + 2) / 3) * 4)
        var index = 0
        while (index < bytes.size) {
            val a = bytes[index++].toInt() and 0xff
            val hasB = index < bytes.size
            val b = if (hasB) bytes[index++].toInt() and 0xff else 0
            val hasC = index < bytes.size
            val c = if (hasC) bytes[index++].toInt() and 0xff else 0
            output.append(alphabet[a shr 2])
            output.append(alphabet[((a and 0x03) shl 4) or (b shr 4)])
            output.append(if (hasB) alphabet[((b and 0x0f) shl 2) or (c shr 6)] else '=')
            output.append(if (hasC) alphabet[c and 0x3f] else '=')
        }
        return output.toString()
    }
}
