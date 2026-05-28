package com.example.canteen.data.repository

import com.example.canteen.data.CartItem
import com.example.canteen.data.Order
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class OrderRepository(
    private val firestore: FirebaseFirestore
) {

    suspend fun createOrder(
        userId: String,
        userName: String,
        items: List<CartItem>,
        totalPrice: Int
    ): Result<String> {
        return try {
            val orderItems = items.map { item ->
                hashMapOf(
                    "menuId" to item.menuId,
                    "name" to item.name,
                    "price" to item.price,
                    "quantity" to item.quantity,
                    "imageUrl" to item.imageUrl,
                    "canteenId" to item.canteenId,
                    "canteenName" to item.canteenName
                )
            }

            val firstItem = items.firstOrNull()
            val canteenId = firstItem?.canteenId ?: ""
            val canteenName = firstItem?.canteenName ?: ""

            val orderData = hashMapOf(
                "userId" to userId,
                "userName" to userName,
                "canteenId" to canteenId,
                "canteenName" to canteenName,
                "items" to orderItems,
                "totalPrice" to totalPrice,
                "status" to "pending",
                "createdAt" to Timestamp.Companion.now()
            )

            val docRef = firestore.collection("orders").add(orderData).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getOrdersByUser(userId: String): Result<List<Order>> {
        return try {
            val snapshot = firestore.collection("orders")
                .whereEqualTo("userId", userId)
                .get()
                .await()

            val orders = snapshot.documents.map { doc -> doc.toOrder() }
                .sortedByDescending { it.createdAt }
            Result.success(orders)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getOrdersForSeller(canteenId: String): Result<List<Order>> {
        return try {
            val snapshot = firestore.collection("orders")
                .whereEqualTo("canteenId", canteenId)
                .get()
                .await()

            val orders = snapshot.documents.map { doc -> doc.toOrder() }
                .sortedByDescending { it.createdAt }
            Result.success(orders)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getCompletedOrdersForSeller(canteenId: String): Result<List<Order>> {
        return try {
            val snapshot = firestore.collection("orders")
                .whereEqualTo("canteenId", canteenId)
                .whereIn("status", listOf("done", "completed", "selesai"))
                .get()
                .await()

            val orders = snapshot.documents.map { doc -> doc.toOrder() }
                .sortedByDescending { it.createdAt }
            Result.success(orders)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(orderId: String, status: String): Result<Unit> {
        return try {
            firestore.collection("orders")
                .document(orderId)
                .update("status", status)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun DocumentSnapshot.toOrder(): Order {
        val itemsList = (get("items") as? List<Map<String, Any>>)?.map {
            CartItem(
                menuId = it["menuId"] as? String ?: "",
                name = it["name"] as? String ?: "",
                price = (it["price"] as? Long)?.toInt() ?: 0,
                quantity = (it["quantity"] as? Long)?.toInt() ?: 0,
                imageUrl = it["imageUrl"] as? String ?: "",
                canteenId = it["canteenId"] as? String ?: "",
                canteenName = it["canteenName"] as? String ?: ""
            )
        } ?: emptyList()

        return Order(
            id = id,
            userId = getString("userId") ?: "",
            userName = getString("userName") ?: "",
            items = itemsList,
            totalPrice = getLong("totalPrice")?.toInt() ?: 0,
            status = getString("status") ?: "pending",
            canteenId = getString("canteenId") ?: "",
            canteenName = getString("canteenName") ?: "",
            createdAt = getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis()
        )
    }
}