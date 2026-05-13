package com.kutirakushala.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.kutirakushala.data.model.ChatThread
import com.kutirakushala.data.model.InAppMessage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class InAppChatRepository {
    private val db = FirebaseFirestore.getInstance()

    // ─── Thread management ────────────────────────────────────────────────────

    /**
     * Get or create a chat thread between a buyer and a seller's business.
     * Thread ID is deterministic: "buyerUid_sellerUid" so we never duplicate.
     */
    suspend fun getOrCreateThread(
        buyerUid: String,
        buyerName: String,
        sellerUid: String,
        sellerName: String,
        businessName: String
    ): String {
        val threadId = "${buyerUid}_${sellerUid}"
        val ref      = db.collection("chatThreads").document(threadId)
        val snap     = ref.get().await()

        if (!snap.exists()) {
            val thread = mapOf(
                "buyerUid"        to buyerUid,
                "buyerName"       to buyerName,
                "sellerUid"       to sellerUid,
                "sellerName"      to sellerName,
                "businessName"    to businessName,
                "lastMessage"     to "Thread started",
                "lastMessageRole" to "system",
                "buyerUnread"     to 0,
                "sellerUnread"    to 0
            )
            ref.set(thread).await()
        }
        return threadId
    }

    // FIX 2 & 3: Removed all `orderBy("updatedAt")` and `orderBy("sentAt")` calls.
    // These require composite Firestore indexes that don't exist yet, causing the
    // query to return silently empty results ("No conversations yet" / "No messages yet").
    // Instead we sort client-side after the snapshot arrives — no index needed.

    /** Get all threads for a buyer (real-time Flow, sorted client-side) */
    fun getBuyerThreads(buyerUid: String): Flow<List<ChatThread>> = callbackFlow {
        val listener = db.collection("chatThreads")
            .whereEqualTo("buyerUid", buyerUid)
            // No orderBy — sorted client-side below
            .addSnapshotListener { snap, _ ->
                val threads = snap?.documents?.mapNotNull { doc ->
                    try {
                        ChatThread(
                            id              = doc.id,
                            buyerUid        = doc.getString("buyerUid") ?: "",
                            buyerName       = doc.getString("buyerName") ?: "",
                            sellerUid       = doc.getString("sellerUid") ?: "",
                            sellerName      = doc.getString("sellerName") ?: "",
                            businessName    = doc.getString("businessName") ?: "",
                            lastMessage     = doc.getString("lastMessage") ?: "",
                            lastMessageRole = doc.getString("lastMessageRole") ?: "buyer",
                            buyerUnread     = (doc.getLong("buyerUnread") ?: 0).toInt(),
                            sellerUnread    = (doc.getLong("sellerUnread") ?: 0).toInt(),
                        )
                    } catch (e: Exception) { null }
                } ?: emptyList()

                // Client-side sort: newest updatedAt first (nulls last)
                val sorted = threads.sortedByDescending { it.updatedAt }
                trySend(sorted)
            }
        awaitClose { listener.remove() }
    }

    /** Get all threads for a seller (real-time Flow, sorted client-side) */
    fun getSellerThreads(sellerUid: String): Flow<List<ChatThread>> = callbackFlow {
        val listener = db.collection("chatThreads")
            .whereEqualTo("sellerUid", sellerUid)
            // No orderBy — sorted client-side below
            .addSnapshotListener { snap, _ ->
                val threads = snap?.documents?.mapNotNull { doc ->
                    try {
                        ChatThread(
                            id              = doc.id,
                            buyerUid        = doc.getString("buyerUid") ?: "",
                            buyerName       = doc.getString("buyerName") ?: "",
                            sellerUid       = doc.getString("sellerUid") ?: "",
                            sellerName      = doc.getString("sellerName") ?: "",
                            businessName    = doc.getString("businessName") ?: "",
                            lastMessage     = doc.getString("lastMessage") ?: "",
                            lastMessageRole = doc.getString("lastMessageRole") ?: "seller",
                            buyerUnread     = (doc.getLong("buyerUnread") ?: 0).toInt(),
                            sellerUnread    = (doc.getLong("sellerUnread") ?: 0).toInt(),
                        )
                    } catch (e: Exception) { null }
                } ?: emptyList()

                val sorted = threads.sortedByDescending { it.updatedAt }
                trySend(sorted)
            }
        awaitClose { listener.remove() }
    }

    // ─── Messages ─────────────────────────────────────────────────────────────

    /** Real-time messages flow for a thread (sorted client-side by clientTimestamp) */
    fun getMessages(threadId: String): Flow<List<InAppMessage>> = callbackFlow {
        val listener = db.collection("chatThreads")
            .document(threadId)
            .collection("messages")
            // No orderBy("sentAt") — that composite index doesn't exist, causing empty results.
            // We sort client-side by clientTimestamp (a plain Long) which requires no index.
            .addSnapshotListener { snap, _ ->
                val messages = snap?.documents?.mapNotNull { doc ->
                    try {
                        InAppMessage(
                            id             = doc.id,
                            threadId       = threadId,
                            senderUid      = doc.getString("senderUid") ?: "",
                            senderName     = doc.getString("senderName") ?: "",
                            senderRole     = doc.getString("senderRole") ?: "buyer",
                            text           = doc.getString("text") ?: "",
                            isAiSuggestion = doc.getBoolean("isAiSuggestion") ?: false,
                            clientTimestamp = doc.getLong("clientTimestamp") ?: 0L
                        )
                    } catch (e: Exception) { null }
                } ?: emptyList()

                // Sort ascending by client-side timestamp — messages arrive in order
                val sorted = messages.sortedBy { it.clientTimestamp }
                trySend(sorted)
            }
        awaitClose { listener.remove() }
    }

    /** Send a message and update thread metadata */
    suspend fun sendMessage(
        threadId: String,
        senderUid: String,
        senderName: String,
        senderRole: String,   // "buyer" | "seller" | "ai"
        text: String,
        isAiSuggestion: Boolean = false
    ) {
        // Include clientTimestamp (plain Long) so we can sort without a composite index
        val msgMap = mapOf(
            "threadId"        to threadId,
            "senderUid"       to senderUid,
            "senderName"      to senderName,
            "senderRole"      to senderRole,
            "text"            to text,
            "isAiSuggestion"  to isAiSuggestion,
            "clientTimestamp" to System.currentTimeMillis()
        )

        // Add the message
        db.collection("chatThreads")
            .document(threadId)
            .collection("messages")
            .add(msgMap)
            .await()

        // Update thread metadata (lastMessage + unread count)
        val unreadField = if (senderRole == "buyer") "sellerUnread" else "buyerUnread"
        db.collection("chatThreads").document(threadId).update(
            mapOf(
                "lastMessage"     to text.take(60),
                "lastMessageRole" to senderRole,
                unreadField       to com.google.firebase.firestore.FieldValue.increment(1)
            )
        ).await()
    }

    /** Mark messages as read for a given role */
    suspend fun markRead(threadId: String, role: String) {
        val field = if (role == "buyer") "buyerUnread" else "sellerUnread"
        db.collection("chatThreads").document(threadId)
            .update(field, 0).await()
    }

    /** Increment profile view count for a business */
    suspend fun incrementProfileView(businessId: String) {
        try {
            db.collection("businesses").document(businessId)
                .update("profileViews",
                    com.google.firebase.firestore.FieldValue.increment(1)).await()
        } catch (_: Exception) {}
    }

    /** Increment contact tap count */
    suspend fun incrementContactTap(businessId: String) {
        try {
            db.collection("businesses").document(businessId)
                .update("contactTaps",
                    com.google.firebase.firestore.FieldValue.increment(1)).await()
        } catch (_: Exception) {}
    }

    /** Fetch product catalog for a seller — used in chat to match product name + price */
    suspend fun getProductsForBusiness(sellerUid: String): List<com.kutirakushala.data.model.Product> {
        return try {
            val snap = db.collection("businesses").document(sellerUid)
                .collection("products").get().await()
            snap.documents.mapNotNull { doc ->
                try {
                    com.kutirakushala.data.model.Product(
                        id             = doc.id,
                        businessId     = sellerUid,
                        name           = doc.getString("name") ?: "",
                        description    = doc.getString("description") ?: "",
                        category       = doc.getString("category") ?: "Craft",
                        imageUrl       = doc.getString("imageUrl") ?: "",
                        wholesalePrice = doc.getDouble("wholesalePrice") ?: 0.0,
                        minOrder       = (doc.getLong("minOrder") ?: 1).toInt(),
                        unit           = doc.getString("unit") ?: "piece"
                    )
                } catch (e: Exception) { null }
            }
        } catch (e: Exception) { emptyList() }
    }
}