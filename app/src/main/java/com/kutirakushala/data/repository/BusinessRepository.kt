package com.kutirakushala.data.repository

import android.net.Uri
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.kutirakushala.data.model.Business
import com.kutirakushala.data.model.Product
import kotlinx.coroutines.tasks.await

class BusinessRepository {
    private val db      = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()

    suspend fun createBusiness(business: Business): String {
        // Use map to avoid @DocumentId annotation issues with Firestore
        val map = mapOf(
            "ownerUid"            to business.ownerUid,
            "ownerName"           to business.ownerName,
            "ownerPhone"          to business.ownerPhone,
            "businessName"        to business.businessName,
            "skillArea"           to business.skillArea,
            "location"            to business.location,
            "profileImageUrl"     to business.profileImageUrl,
            "teamPhotoUrls"       to business.teamPhotoUrls,
            "capacityThisWeek"    to business.capacityThisWeek,
            "capacityUnit"        to business.capacityUnit,
            "capacityReady"       to business.capacityReady,
            "category"            to business.category,
            "bio"                 to business.bio,
            "businessDescription" to business.businessDescription,
            "tags"                to business.tags,
            "priceRangeMin"       to business.priceRangeMin,
            "priceRangeMax"       to business.priceRangeMax,
            "yearsInBusiness"     to business.yearsInBusiness,
            "profileViews"        to 0,
            "contactTaps"         to 0
        )
        db.collection("businesses").document(business.ownerUid).set(map).await()
        return business.ownerUid
    }

    suspend fun updateBusiness(business: Business) {
        db.collection("businesses").document(business.id).set(business).await()
    }

    suspend fun getBusiness(uid: String): Business? {
        return try {
            val doc = db.collection("businesses").document(uid).get().await()
            if (!doc.exists()) return null
            Business(
                id               = doc.id,
                ownerUid         = doc.getString("ownerUid") ?: "",
                ownerName        = doc.getString("ownerName") ?: "",
                ownerPhone       = doc.getString("ownerPhone") ?: "",
                businessName     = doc.getString("businessName") ?: "",
                skillArea        = doc.getString("skillArea") ?: "",
                location         = doc.getString("location") ?: "",
                profileImageUrl  = doc.getString("profileImageUrl") ?: "",
                teamPhotoUrls    = doc.get("teamPhotoUrls") as? List<String> ?: emptyList(),
                capacityThisWeek = (doc.getLong("capacityThisWeek") ?: 0).toInt(),
                capacityUnit     = doc.getString("capacityUnit") ?: "",
                capacityReady    = doc.getBoolean("capacityReady") ?: false,
                category         = doc.getString("category") ?: "Craft",
                bio              = doc.getString("bio") ?: "",
                businessDescription = doc.getString("businessDescription") ?: "",
                tags             = doc.getString("tags") ?: "",
                priceRangeMin    = doc.getDouble("priceRangeMin") ?: 0.0,
                priceRangeMax    = doc.getDouble("priceRangeMax") ?: 0.0,
                yearsInBusiness  = (doc.getLong("yearsInBusiness") ?: 0).toInt(),
                profileViews     = (doc.getLong("profileViews") ?: 0).toInt(),
                contactTaps      = (doc.getLong("contactTaps") ?: 0).toInt()
            )
        } catch (e: Exception) { null }
    }

    suspend fun updateCapacity(businessId: String, units: Int, ready: Boolean) {
        db.collection("businesses").document(businessId).update(
            mapOf("capacityThisWeek" to units, "capacityReady" to ready)
        ).await()
    }

    suspend fun getAllBusinesses(category: String? = null): List<Business> {
        return try {
            val snap = if (category != null && category != "All")
                db.collection("businesses").whereEqualTo("category", category).get().await()
            else
                db.collection("businesses").get().await()

            snap.documents.mapNotNull { doc ->
                try {
                    Business(
                        id               = doc.id,
                        ownerUid         = doc.getString("ownerUid") ?: "",
                        ownerName        = doc.getString("ownerName") ?: "",
                        ownerPhone       = doc.getString("ownerPhone") ?: "",
                        businessName     = doc.getString("businessName") ?: "",
                        skillArea        = doc.getString("skillArea") ?: "",
                        location         = doc.getString("location") ?: "",
                        profileImageUrl  = doc.getString("profileImageUrl") ?: "",
                        teamPhotoUrls    = doc.get("teamPhotoUrls") as? List<String> ?: emptyList(),
                        capacityThisWeek = (doc.getLong("capacityThisWeek") ?: 0).toInt(),
                        capacityUnit     = doc.getString("capacityUnit") ?: "",
                        capacityReady    = doc.getBoolean("capacityReady") ?: false,
                        category         = doc.getString("category") ?: "Craft",
                        bio              = doc.getString("bio") ?: "",
                        businessDescription = doc.getString("businessDescription") ?: "",
                        tags             = doc.getString("tags") ?: "",
                        priceRangeMin    = doc.getDouble("priceRangeMin") ?: 0.0,
                        priceRangeMax    = doc.getDouble("priceRangeMax") ?: 0.0,
                        yearsInBusiness  = (doc.getLong("yearsInBusiness") ?: 0).toInt(),
                        profileViews     = (doc.getLong("profileViews") ?: 0).toInt(),
                        contactTaps      = (doc.getLong("contactTaps") ?: 0).toInt()
                    )
                } catch (e: Exception) { null }
            }
        } catch (e: Exception) { emptyList() }
    }

    fun listenToProducts(
        businessId: String,
        onUpdate: (List<Product>) -> Unit
    ): com.google.firebase.firestore.ListenerRegistration {
        return db.collection("businesses").document(businessId)
            .collection("products")
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                val products = snap.documents.mapNotNull { doc ->
                    try {
                        Product(
                            id               = doc.id,
                            businessId       = doc.getString("businessId") ?: "",
                            name             = doc.getString("name") ?: "",
                            description      = doc.getString("description") ?: "",
                            category         = doc.getString("category") ?: "Craft",
                            imageUrl         = doc.getString("imageUrl") ?: "",
                            wholesalePrice   = doc.getDouble("wholesalePrice") ?: 0.0,
                            minOrder         = (doc.getLong("minOrder") ?: 1).toInt(),
                            unit             = doc.getString("unit") ?: "piece",
                            stockQty         = (doc.getLong("stockQty") ?: 0).toInt(),
                            reorderThreshold = (doc.getLong("reorderThreshold") ?: 5).toInt(),
                            rawMaterials     = doc.getString("rawMaterials") ?: "",
                            productionTime   = (doc.getLong("productionTime") ?: 0).toInt(),
                            batchSize        = (doc.getLong("batchSize") ?: 1).toInt(),
                            storageNote      = doc.getString("storageNote") ?: ""
                        )
                    } catch (e: Exception) { null }
                }
                onUpdate(products)
            }
    }

    suspend fun addProduct(businessId: String, product: Product): String {
        val map = mapOf(
            "businessId"       to businessId,
            "name"             to product.name,
            "description"      to product.description,
            "category"         to product.category,
            "imageUrl"         to product.imageUrl,
            "wholesalePrice"   to product.wholesalePrice,
            "minOrder"         to product.minOrder,
            "unit"             to product.unit,
            "stockQty"         to product.stockQty,
            "reorderThreshold" to product.reorderThreshold,
            "rawMaterials"     to product.rawMaterials,
            "productionTime"   to product.productionTime,
            "batchSize"        to product.batchSize,
            "storageNote"      to product.storageNote
        )
        val ref = db.collection("businesses").document(businessId)
            .collection("products").add(map).await()
        return ref.id
    }

    suspend fun getProducts(businessId: String): List<Product> {
        return try {
            val snap = db.collection("businesses").document(businessId)
                .collection("products").get().await()
            snap.documents.mapNotNull { doc ->
                try {
                    Product(
                        id               = doc.id,
                        businessId       = doc.getString("businessId") ?: "",
                        name             = doc.getString("name") ?: "",
                        description      = doc.getString("description") ?: "",
                        category         = doc.getString("category") ?: "Craft",
                        imageUrl         = doc.getString("imageUrl") ?: "",
                        wholesalePrice   = doc.getDouble("wholesalePrice") ?: 0.0,
                        minOrder         = (doc.getLong("minOrder") ?: 1).toInt(),
                        unit             = doc.getString("unit") ?: "piece",
                        stockQty         = (doc.getLong("stockQty") ?: 0).toInt(),
                        reorderThreshold = (doc.getLong("reorderThreshold") ?: 5).toInt(),
                        rawMaterials     = doc.getString("rawMaterials") ?: "",
                        productionTime   = (doc.getLong("productionTime") ?: 0).toInt(),
                        batchSize        = (doc.getLong("batchSize") ?: 1).toInt(),
                        storageNote      = doc.getString("storageNote") ?: ""
                    )
                } catch (e: Exception) { null }
            }
        } catch (e: Exception) { emptyList() }
    }

    suspend fun deleteProduct(businessId: String, productId: String) {
        db.collection("businesses").document(businessId)
            .collection("products").document(productId).delete().await()
    }

    suspend fun updateProduct(businessId: String, product: Product) {
        val map = mapOf(
            "name"             to product.name,
            "description"      to product.description,
            "category"         to product.category,
            "wholesalePrice"   to product.wholesalePrice,
            "minOrder"         to product.minOrder,
            "unit"             to product.unit,
            "stockQty"         to product.stockQty,
            "reorderThreshold" to product.reorderThreshold,
            "rawMaterials"     to product.rawMaterials,
            "productionTime"   to product.productionTime,
            "batchSize"        to product.batchSize,
            "storageNote"      to product.storageNote
        )
        db.collection("businesses").document(businessId)
            .collection("products").document(product.id).update(map).await()
    }

    suspend fun updateStockQty(businessId: String, productId: String, newQty: Int) {
        db.collection("businesses").document(businessId)
            .collection("products").document(productId)
            .update("stockQty", newQty).await()
    }

    suspend fun uploadProfileImage(uid: String, uri: Uri): String {
        val ref = storage.reference.child("profiles/$uid.jpg")
        ref.putFile(uri).await()
        return ref.downloadUrl.await().toString()
    }

    /** Upload one team/family photo; index keeps filenames unique per slot */
    suspend fun uploadTeamPhoto(uid: String, index: Int, uri: Uri): String {
        val ref = storage.reference.child("teams/$uid/photo_$index.jpg")
        ref.putFile(uri).await()
        return ref.downloadUrl.await().toString()
    }

    suspend fun uploadProductImage(productId: String, uri: Uri): String {
        val ref = storage.reference.child("products/$productId.jpg")
        ref.putFile(uri).await()
        return ref.downloadUrl.await().toString()
    }

    /** Persist the imageUrl field on an existing product document */
    suspend fun updateProductImageUrl(businessId: String, productId: String, url: String) {
        db.collection("businesses").document(businessId)
            .collection("products").document(productId)
            .update("imageUrl", url).await()
    }
}
