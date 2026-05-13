package com.kutirakushala.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

enum class UserRole { BUYER, SELLER }

// FIX: Use no-arg constructor with mutable fields for Firestore deserialization
// @DocumentId must be on a mutable var, not val, for Firestore to inject it
data class AppUser(
    @DocumentId var uid: String = "",
    val name: String = "",
    val phone: String = "",
    val role: String = "buyer",
    val location: String = ""
)

/** A saved delivery address for a buyer */
data class Address(
    @DocumentId var id: String = "",
    val label: String = "",          // e.g. "Home", "Office", "Warehouse"
    val fullAddress: String = "",    // street + city + pin
    val isDefault: Boolean = false
)

data class Business(
    @DocumentId var id: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val ownerPhone: String = "",
    val businessName: String = "",
    val skillArea: String = "",
    val location: String = "",
    val profileImageUrl: String = "",
    val teamPhotoUrls: List<String> = emptyList(), // Team / family photos
    val capacityThisWeek: Int = 0,
    val capacityUnit: String = "",
    val capacityReady: Boolean = false,
    val category: String = "Craft",
    val bio: String = "",
    val businessDescription: String = "",   // shown on buyer cards
    val tags: String = "",                  // comma-separated tags
    val priceRangeMin: Double = 0.0,        // min wholesale price
    val priceRangeMax: Double = 0.0,        // max wholesale price
    val yearsInBusiness: Int = 0,           // experience indicator
    // Dashboard analytics fields - incremented server-side
    val profileViews: Int = 0,
    val contactTaps: Int = 0,
    @ServerTimestamp val updatedAt: Date? = null
)

data class Product(
    @DocumentId var id: String = "",
    val businessId: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "Craft",
    val imageUrl: String = "",
    val wholesalePrice: Double = 0.0,
    val minOrder: Int = 1,
    val unit: String = "piece",
    // ── Inventory fields ──────────────────────────────────────────────────────
    val stockQty: Int = 0,               // Current stock on hand
    val reorderThreshold: Int = 5,       // Alert when stock falls below this
    val rawMaterials: String = "",       // Comma-separated ingredients/materials
    val productionTime: Int = 0,         // Days to produce one batch
    val batchSize: Int = 1,              // Units produced per batch
    val storageNote: String = ""         // Storage tips / conditions
)

// ── In-App Chat ────────────────────────────────────────────────────────────────

/** A chat thread between a buyer and a seller */
data class ChatThread(
    @DocumentId var id: String = "",
    val buyerUid: String = "",
    val buyerName: String = "",
    val sellerUid: String = "",
    val sellerName: String = "",
    val businessName: String = "",
    val lastMessage: String = "",
    val lastMessageRole: String = "buyer",   // "buyer" | "seller" | "ai"
    val buyerUnread: Int = 0,
    val sellerUnread: Int = 0,
    @ServerTimestamp val updatedAt: Date? = null
)

/** A single message inside a ChatThread */
data class InAppMessage(
    @DocumentId var id: String = "",
    val threadId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderRole: String = "buyer",        // "buyer" | "seller" | "ai"
    val text: String = "",
    val isAiSuggestion: Boolean = false,     // true = AI-generated suggestion card
    @ServerTimestamp val sentAt: Date? = null,
    // FIX: Plain Long written by client — sorts messages without a composite index
    val clientTimestamp: Long = 0L
)

/** AI chatbot session message (local-only, not stored in Firestore) */
data class ChatMessage(
    val role: String = "user",               // "user" | "model"
    val text: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

val PRODUCT_CATEGORIES = listOf("All", "Food", "Craft", "Textile", "Other")

// ── Orders ─────────────────────────────────────────────────────────────────────

enum class OrderStatus {
    PENDING,    // Buyer placed, seller not yet responded
    ACCEPTED,   // Seller confirmed
    DECLINED,   // Seller declined
    COMPLETED   // Delivered/done
}

data class Order(
    @DocumentId var id: String = "",
    val threadId: String = "",
    val buyerUid: String = "",
    val buyerName: String = "",
    val sellerUid: String = "",
    val sellerName: String = "",
    val businessName: String = "",
    val productName: String = "",
    val quantity: Int = 0,
    val unit: String = "pieces",
    val pricePerUnit: Double = 0.0,
    val totalPrice: Double = 0.0,
    val note: String = "",
    val status: String = OrderStatus.PENDING.name,
    val expectedDelivery: String = "",   // Set by seller when accepting
    val deliveryAddress: String = "",    // Set by buyer when placing order
    val clientTimestamp: Long = 0L,
    @ServerTimestamp val createdAt: Date? = null
)
