package com.kutirakushala.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.kutirakushala.data.model.AppUser
import kotlinx.coroutines.tasks.await

class AuthRepository {
    private val auth = FirebaseAuth.getInstance()
    private val db   = FirebaseFirestore.getInstance()

    val currentUserId get() = auth.currentUser?.uid

    /**
     * FIX: Both buyers AND sellers are now saved to Firestore users collection.
     * Previously buyers were being created in Auth but not written to Firestore
     * because the role check was happening before the write in some flows.
     */
    suspend fun signUp(
        email: String,
        password: String,
        name: String,
        phone: String,
        role: String,
        location: String
    ): String {
        // Step 1: Create Firebase Auth account
        val result = auth.createUserWithEmailAndPassword(email, password).await()
        val uid    = result.user!!.uid

        // Step 2: ALWAYS write to Firestore regardless of role (buyer or seller)
        // FIX: use a plain map instead of data class to avoid Firestore @DocumentId issues
        val userMap = mapOf(
            "uid"      to uid,
            "name"     to name,
            "phone"    to phone,
            "role"     to role,
            "location" to location
        )
        db.collection("users").document(uid).set(userMap).await()
        return uid
    }

    /** Returns role ("buyer"|"seller") on success */
    suspend fun signIn(email: String, password: String): String {
        val result = auth.signInWithEmailAndPassword(email, password).await()
        val uid    = result.user!!.uid
        val doc    = db.collection("users").document(uid).get().await()
        return doc.getString("role") ?: "buyer"
    }

    suspend fun getUser(uid: String): AppUser? {
        return try {
            val doc = db.collection("users").document(uid).get().await()
            if (!doc.exists()) return null
            AppUser(
                uid      = doc.id,
                name     = doc.getString("name") ?: "",
                phone    = doc.getString("phone") ?: "",
                role     = doc.getString("role") ?: "buyer",
                location = doc.getString("location") ?: ""
            )
        } catch (e: Exception) { null }
    }

    fun signOut() = auth.signOut()

    fun isLoggedIn() = auth.currentUser != null

    // ── Address management ────────────────────────────────────────────────────

    suspend fun saveAddress(uid: String, label: String, fullAddress: String, isDefault: Boolean): String {
        // If marking this as default, clear existing defaults first
        if (isDefault) {
            val existing = db.collection("users").document(uid)
                .collection("addresses").whereEqualTo("isDefault", true).get().await()
            existing.documents.forEach { it.reference.update("isDefault", false).await() }
        }
        val map = mapOf("label" to label, "fullAddress" to fullAddress, "isDefault" to isDefault)
        val ref = db.collection("users").document(uid).collection("addresses").add(map).await()
        return ref.id
    }

    suspend fun getAddresses(uid: String): List<com.kutirakushala.data.model.Address> {
        return try {
            val snap = db.collection("users").document(uid).collection("addresses").get().await()
            snap.documents.mapNotNull { doc ->
                com.kutirakushala.data.model.Address(
                    id          = doc.id,
                    label       = doc.getString("label") ?: "",
                    fullAddress = doc.getString("fullAddress") ?: "",
                    isDefault   = doc.getBoolean("isDefault") ?: false
                )
            }.sortedByDescending { it.isDefault }
        } catch (e: Exception) { emptyList() }
    }

    suspend fun deleteAddress(uid: String, addressId: String) {
        db.collection("users").document(uid).collection("addresses").document(addressId).delete().await()
    }

    suspend fun setDefaultAddress(uid: String, addressId: String) {
        val col = db.collection("users").document(uid).collection("addresses")
        val all = col.get().await()
        all.documents.forEach { doc ->
            col.document(doc.id).update("isDefault", doc.id == addressId).await()
        }
    }

    suspend fun getCurrentUserRole(): String? {
        val uid = currentUserId ?: return null
        return try {
            val doc = db.collection("users").document(uid).get().await()
            doc.getString("role")
        } catch (e: Exception) { null }
    }

    suspend fun getCurrentUser(): AppUser? {
        val uid = currentUserId ?: return null
        return getUser(uid)
    }
}
