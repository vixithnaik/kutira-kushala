package com.kutirakushala.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.kutirakushala.data.model.Order
import com.kutirakushala.data.model.OrderStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class OrderRepository {
    private val db = FirebaseFirestore.getInstance()
    private val orders = db.collection("orders")

    /** Place a new order (buyer action) */
    suspend fun placeOrder(order: Order): String {
        val map = mapOf(
            "threadId"      to order.threadId,
            "buyerUid"      to order.buyerUid,
            "buyerName"     to order.buyerName,
            "sellerUid"     to order.sellerUid,
            "sellerName"    to order.sellerName,
            "businessName"  to order.businessName,
            "productName"   to order.productName,
            "quantity"      to order.quantity,
            "unit"          to order.unit,
            "pricePerUnit"  to order.pricePerUnit,
            "totalPrice"    to order.totalPrice,
            "note"          to order.note,
            // Use the status from the Order object — ACCEPTED for chat-flow orders,
            // PENDING for direct buyer-placed orders
            "status"        to order.status.ifBlank { OrderStatus.PENDING.name },
            "deliveryAddress" to order.deliveryAddress,
            "clientTimestamp" to System.currentTimeMillis()
        )
        val ref = orders.add(map).await()
        return ref.id
    }

    /** Update order status (seller action) */
    suspend fun updateStatus(orderId: String, status: OrderStatus) {
        orders.document(orderId).update("status", status.name).await()
    }

    /** Accept order with an expected delivery date */
    suspend fun acceptWithDelivery(orderId: String, expectedDelivery: String) {
        orders.document(orderId).update(
            mapOf(
                "status"           to OrderStatus.ACCEPTED.name,
                "expectedDelivery" to expectedDelivery
            )
        ).await()
    }

    /** Real-time orders for a buyer, sorted client-side */
    fun getBuyerOrders(buyerUid: String): Flow<List<Order>> = callbackFlow {
        val listener = orders
            .whereEqualTo("buyerUid", buyerUid)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents?.mapNotNull { doc ->
                    try {
                        Order(
                            id            = doc.id,
                            threadId      = doc.getString("threadId") ?: "",
                            buyerUid      = doc.getString("buyerUid") ?: "",
                            buyerName     = doc.getString("buyerName") ?: "",
                            sellerUid     = doc.getString("sellerUid") ?: "",
                            sellerName    = doc.getString("sellerName") ?: "",
                            businessName  = doc.getString("businessName") ?: "",
                            productName   = doc.getString("productName") ?: "",
                            quantity      = (doc.getLong("quantity") ?: 0).toInt(),
                            unit          = doc.getString("unit") ?: "pieces",
                            pricePerUnit  = doc.getDouble("pricePerUnit") ?: 0.0,
                            totalPrice    = doc.getDouble("totalPrice") ?: 0.0,
                            note          = doc.getString("note") ?: "",
                            status           = doc.getString("status") ?: OrderStatus.PENDING.name,
                            expectedDelivery = doc.getString("expectedDelivery") ?: "",
                            deliveryAddress  = doc.getString("deliveryAddress") ?: "",
                            clientTimestamp  = doc.getLong("clientTimestamp") ?: 0L
                        )
                    } catch (e: Exception) { null }
                } ?: emptyList()
                trySend(list.sortedByDescending { it.clientTimestamp })
            }
        awaitClose { listener.remove() }
    }

    /** Real-time orders for a seller, sorted client-side */
    fun getSellerOrders(sellerUid: String): Flow<List<Order>> = callbackFlow {
        val listener = orders
            .whereEqualTo("sellerUid", sellerUid)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents?.mapNotNull { doc ->
                    try {
                        Order(
                            id            = doc.id,
                            threadId      = doc.getString("threadId") ?: "",
                            buyerUid      = doc.getString("buyerUid") ?: "",
                            buyerName     = doc.getString("buyerName") ?: "",
                            sellerUid     = doc.getString("sellerUid") ?: "",
                            sellerName    = doc.getString("sellerName") ?: "",
                            businessName  = doc.getString("businessName") ?: "",
                            productName   = doc.getString("productName") ?: "",
                            quantity      = (doc.getLong("quantity") ?: 0).toInt(),
                            unit          = doc.getString("unit") ?: "pieces",
                            pricePerUnit  = doc.getDouble("pricePerUnit") ?: 0.0,
                            totalPrice    = doc.getDouble("totalPrice") ?: 0.0,
                            note          = doc.getString("note") ?: "",
                            status           = doc.getString("status") ?: OrderStatus.PENDING.name,
                            expectedDelivery = doc.getString("expectedDelivery") ?: "",
                            deliveryAddress  = doc.getString("deliveryAddress") ?: "",
                            clientTimestamp  = doc.getLong("clientTimestamp") ?: 0L
                        )
                    } catch (e: Exception) { null }
                } ?: emptyList()
                trySend(list.sortedByDescending { it.clientTimestamp })
            }
        awaitClose { listener.remove() }
    }
}