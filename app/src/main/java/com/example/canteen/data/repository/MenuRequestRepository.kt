package com.example.canteen.data.repository

import com.example.canteen.data.MenuRequest
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

class MenuRequestRepository(
    private val firestore: FirebaseFirestore
) {

    suspend fun submitMenuRequest(
        sellerId: String,
        sellerName: String,
        canteenId: String,
        canteenName: String,
        name: String,
        price: Int,
        imageUrl: String,
        category: String
    ): Result<String> {
        return try {
            val requestData = hashMapOf(
                "sellerId" to sellerId,
                "sellerName" to sellerName,
                "canteenId" to canteenId,
                "canteenName" to canteenName,
                "name" to name,
                "price" to price,
                "imageUrl" to imageUrl,
                "category" to category,
                "status" to "pending",
                "type" to "add",
                "createdAt" to Timestamp.Companion.now()
            )

            val docRef = firestore.collection("menu_requests")
                .add(requestData)
                .await()

            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitMenuEditRequest(
        sellerId: String,
        sellerName: String,
        canteenId: String,
        canteenName: String,
        menuId: String,
        name: String,
        price: Int,
        imageUrl: String,
        category: String
    ): Result<String> {
        return try {
            val requestData = hashMapOf(
                "sellerId" to sellerId,
                "sellerName" to sellerName,
                "canteenId" to canteenId,
                "canteenName" to canteenName,
                "menuId" to menuId,
                "name" to name,
                "price" to price,
                "imageUrl" to imageUrl,
                "category" to category,
                "status" to "pending",
                "type" to "edit",
                "createdAt" to Timestamp.Companion.now()
            )

            val docRef = firestore.collection("menu_requests")
                .add(requestData)
                .await()

            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitMenuDeleteRequest(
        sellerId: String,
        sellerName: String,
        canteenId: String,
        canteenName: String,
        menuId: String,
        menuName: String
    ): Result<String> {
        return try {
            val requestData = hashMapOf(
                "sellerId" to sellerId,
                "sellerName" to sellerName,
                "canteenId" to canteenId,
                "canteenName" to canteenName,
                "menuId" to menuId,
                "name" to menuName,
                "status" to "pending",
                "type" to "delete",
                "createdAt" to Timestamp.Companion.now()
            )

            val docRef = firestore.collection("menu_requests")
                .add(requestData)
                .await()

            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getPendingMenuRequests(): Result<List<MenuRequest>> {
        return try {
            val snapshot = firestore.collection("menu_requests")
                .whereEqualTo("status", "pending")
                .get()
                .await()

            val requests = snapshot.documents.map { doc ->
                MenuRequest(
                    id = doc.id,
                    sellerId = doc.getString("sellerId") ?: "",
                    sellerName = doc.getString("sellerName") ?: "",
                    canteenId = doc.getString("canteenId") ?: "",
                    canteenName = doc.getString("canteenName") ?: "",
                    menuId = doc.getString("menuId") ?: "",
                    name = doc.getString("name") ?: "",
                    price = doc.getLong("price")?.toInt() ?: 0,
                    imageUrl = doc.getString("imageUrl") ?: "",
                    category = doc.getString("category") ?: "",
                    status = doc.getString("status") ?: "pending",
                    type = doc.getString("type") ?: "add",
                    createdAt = doc.getTimestamp("createdAt")?.toDate()?.time
                        ?: System.currentTimeMillis()
                )
            }.sortedByDescending { it.createdAt }
            Result.success(requests)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getMenuRequestsBySeller(sellerId: String): Result<List<MenuRequest>> {
        return try {
            val snapshot = firestore.collection("menu_requests")
                .whereEqualTo("sellerId", sellerId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .await()

            val requests = snapshot.documents.map { doc ->
                MenuRequest(
                    id = doc.id,
                    sellerId = doc.getString("sellerId") ?: "",
                    sellerName = doc.getString("sellerName") ?: "",
                    canteenId = doc.getString("canteenId") ?: "",
                    canteenName = doc.getString("canteenName") ?: "",
                    menuId = doc.getString("menuId") ?: "",
                    name = doc.getString("name") ?: "",
                    price = doc.getLong("price")?.toInt() ?: 0,
                    imageUrl = doc.getString("imageUrl") ?: "",
                    category = doc.getString("category") ?: "",
                    status = doc.getString("status") ?: "pending",
                    type = doc.getString("type") ?: "add",
                    createdAt = doc.getTimestamp("createdAt")?.toDate()?.time
                        ?: System.currentTimeMillis()
                )
            }
            Result.success(requests)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resolveMenuRequest(request: MenuRequest, approved: Boolean): Result<Unit> {
        return try {
            val newStatus = if (approved) "approved" else "rejected"

            firestore.collection("menu_requests")
                .document(request.id)
                .update("status", newStatus)
                .await()

            if (approved) {
                when (request.type) {
                    "add" -> {
                        val menuData = hashMapOf(
                            "canteenId" to request.canteenId,
                            "canteenName" to request.canteenName,
                            "name" to request.name,
                            "price" to request.price,
                            "imageUrl" to request.imageUrl,
                            "category" to request.category,
                            "createdAt" to Timestamp.Companion.now()
                        )
                        firestore.collection("menu").add(menuData).await()
                    }
                    "edit" -> {
                        if (request.menuId.isNotEmpty()) {
                            val updates = hashMapOf<String, Any>(
                                "name" to request.name,
                                "price" to request.price,
                                "imageUrl" to request.imageUrl,
                                "category" to request.category
                            )
                            firestore.collection("menu")
                                .document(request.menuId)
                                .update(updates)
                                .await()
                        }
                    }
                    "delete" -> {
                        if (request.menuId.isNotEmpty()) {
                            firestore.collection("menu")
                                .document(request.menuId)
                                .delete()
                                .await()
                        }
                    }
                }
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}