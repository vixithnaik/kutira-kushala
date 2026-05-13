package com.kutirakushala.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * OpenRouter-backed AI repository.
 * Replaces the Gemini SDK — uses plain HTTP (no extra dependency).
 * Default model: deepseek/deepseek-v4-flash  (fast + cheap)
 */
class GeminiRepository(private val apiKey: String) {

    companion object {
        private const val BASE_URL  = "https://openrouter.ai/api/v1/chat/completions"
        private const val MODEL     = "deepseek/deepseek-v4-flash"
        private const val APP_NAME  = "Kutira-Kushala"
        private const val APP_URL   = "https://kutirakushala.com"

        private val SYSTEM_PROMPT = """
            You are Kushala AI, the assistant for Kutira-Kushala — a marketplace connecting
            India's cottage industry producers with bulk buyers.
            You help BUYERS find producers, understand products, and draft inquiry messages.
            You help SELLERS write product descriptions, suggest wholesale prices, and reply to buyers.
            Keep responses under 120 words. Be practical and grounded in Indian cottage industry context.
            Prices in INR only. Never invent producer names or contact details.
        """.trimIndent()
    }

    // Conversation history for the multi-turn chatbot session
    private val chatHistory = mutableListOf<Pair<String, String>>()

    // ─── Core HTTP call ───────────────────────────────────────────────────────

    private suspend fun complete(
        systemPrompt: String,
        messages: List<Pair<String, String>>,
        maxTokens: Int = 256
    ): String = withContext(Dispatchers.IO) {
        val messagesJson = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPrompt))
            messages.forEach { (role, content) ->
                put(JSONObject().put("role", role).put("content", content))
            }
        }

        val bodyStr = JSONObject()
            .put("model", MODEL)
            .put("max_tokens", maxTokens)
            .put("messages", messagesJson)
            .toString()

        val conn = (URL(BASE_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Authorization", "Bearer $apiKey")
            setRequestProperty("HTTP-Referer", APP_URL)
            setRequestProperty("X-Title", APP_NAME)
            connectTimeout = 20_000
            readTimeout    = 30_000
        }

        conn.outputStream.use { it.write(bodyStr.toByteArray()) }

        val code   = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val raw    = BufferedReader(InputStreamReader(stream)).use { it.readText() }

        if (code !in 200..299) {
            val msg = try { JSONObject(raw).optString("error", raw) } catch (_: Exception) { raw }
            throw Exception("OpenRouter $code: $msg")
        }

        JSONObject(raw)
            .getJSONArray("choices")
            .getJSONObject(0)
            .getJSONObject("message")
            .getString("content")
            .trim()
    }

    // ─── Chatbot ──────────────────────────────────────────────────────────────

    suspend fun chat(userMessage: String): String {
        chatHistory.add("user" to userMessage)
        val reply = complete(SYSTEM_PROMPT, chatHistory.toList())
        chatHistory.add("assistant" to reply)
        return reply
    }

    // ─── AI Writing Tools ─────────────────────────────────────────────────────

    suspend fun generateProductDescription(
        productName: String, material: String, category: String
    ): String = complete(
        SYSTEM_PROMPT,
        listOf("user" to "Write a 2-3 sentence wholesale product description. " +
            "Product: $productName, Material: $material, Category: $category. " +
            "Professional tone, focus on bulk suitability. No price.")
    )

    suspend fun suggestPrice(
        productName: String, material: String, hoursOfWork: Float
    ): String = complete(
        SYSTEM_PROMPT,
        listOf("user" to "Suggest a fair wholesale INR price for: Product=$productName, " +
            "Material=$material, Labor=~${hoursOfWork}hrs/unit. " +
            "Format: \"₹X–₹Y per [unit]\" then one sentence of reasoning.")
    )

    // ─── In-App Chat AI Assist ────────────────────────────────────────────────

    suspend fun suggestSellerReply(
        buyerMessage: String, productName: String,
        capacity: Int, capacityUnit: String, price: Double
    ): String = complete(
        SYSTEM_PROMPT,
        listOf("user" to "Buyer said: \"$buyerMessage\". " +
            "My product: $productName, capacity: $capacity $capacityUnit/week, price: ₹$price/unit. " +
            "Write a warm 2-3 sentence professional reply ending with an order invitation.")
    )

    suspend fun suggestBuyerInquiry(
        businessName: String, productName: String, buyerLocation: String
    ): String = complete(
        SYSTEM_PROMPT,
        listOf("user" to "I'm a bulk buyer from $buyerLocation interested in $productName from $businessName. " +
            "Write a concise professional inquiry (2-3 sentences) about bulk pricing, MOQ, and availability.")
    )
}
