package com.example.canteen.data.repository

import com.example.canteen.data.CartItem
import com.example.canteen.data.MenuItem
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class CartRepository(
    private val firestore: FirebaseFirestore
) {

    suspend fun addToCart(userId: String, menuItem: MenuItem, quantity: Int = 1): Result<Unit> {
        return try {
            val cartRef = firestore.collection("carts")
                .document(userId)
                .collection("items")

            val existing = cartRef
                .whereEqualTo("menuId", menuItem.id)
                .get()
                .await()

            if (existing.documents.isNotEmpty()) {
                val doc = existing.documents[0]
                val currentQty = doc.getLong("quantity")?.toInt() ?: 0
                cartRef.document(doc.id)
                    .update("quantity", currentQty + quantity)
                    .await()
            } else {
                val cartItem = hashMapOf(
                    "menuId" to menuItem.id,
                    "name" to menuItem.name,
                    "price" to menuItem.price,
                    "quantity" to quantity,
                    "imageUrl" to menuItem.imageUrl,
                    "canteenId" to menuItem.canteenId,
                    "canteenName" to menuItem.canteenName
                )
                cartRef.add(cartItem).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getCartItems(userId: String): Result<List<CartItem>> {
        return try {
            val snapshot = firestore.collection("carts")
                .document(userId)
                .collection("items")
                .get()
                .await()

            val items = snapshot.documents.map { doc ->
                CartItem(
                    id = doc.id,
                    menuId = doc.getString("menuId") ?: "",
                    name = doc.getString("name") ?: "",
                    price = doc.getLong("price")?.toInt() ?: 0,
                    quantity = doc.getLong("quantity")?.toInt() ?: 1,
                    imageUrl = doc.getString("imageUrl") ?: "",
                    canteenId = doc.getString("canteenId") ?: "",
                    canteenName = doc.getString("canteenName") ?: ""
                )
            }
            Result.success(items)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateCartQuantity(userId: String, itemId: String, quantity: Int): Result<Unit> {
        return try {
            firestore.collection("carts")
                .document(userId)
                .collection("items")
                .document(itemId)
                .update("quantity", quantity)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun removeFromCart(userId: String, itemId: String): Result<Unit> {
        return try {
            firestore.collection("carts")
                .document(userId)
                .collection("items")
                .document(itemId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun clearCart(userId: String): Result<Unit> {
        return try {
            val items = firestore.collection("carts")
                .document(userId)
                .collection("items")
                .get()
                .await()
            val batch = firestore.batch()
            items.documents.forEach { doc ->
                batch.delete(doc.reference)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getCartCount(userId: String): Result<Int> {
        return try {
            val snapshot = firestore.collection("carts")
                .document(userId)
                .collection("items")
                .get()
                .await()
            val count = snapshot.documents.sumOf { doc ->
                doc.getLong("quantity")?.toInt() ?: 0
            }
            Result.success(count)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}