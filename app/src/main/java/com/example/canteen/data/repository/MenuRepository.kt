package com.example.canteen.data.repository

import com.example.canteen.data.MenuItem
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

class MenuRepository(
    private val firestore: FirebaseFirestore
) {

    suspend fun getAllMenu(): Result<List<MenuItem>> {
        return try {
            val snapshot = firestore.collection("menu")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .await()

            val menuList = snapshot.documents.map { doc ->
                MenuItem(
                    id = doc.id,
                    canteenId = doc.getString("canteenId") ?: "",
                    canteenName = doc.getString("canteenName") ?: "",
                    name = doc.getString("name") ?: "",
                    price = doc.getLong("price")?.toInt() ?: 0,
                    imageUrl = doc.getString("imageUrl") ?: "",
                    category = doc.getString("category") ?: ""
                )
            }
            Result.success(menuList)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getMenuByCanteen(canteenId: String): Result<List<MenuItem>> {
        return try {
            val snapshot = firestore.collection("menu")
                .whereEqualTo("canteenId", canteenId)
                .get()
                .await()

            val menuList = snapshot.documents.map { doc ->
                MenuItem(
                    id = doc.id,
                    canteenId = doc.getString("canteenId") ?: "",
                    canteenName = doc.getString("canteenName") ?: "",
                    name = doc.getString("name") ?: "",
                    price = doc.getLong("price")?.toInt() ?: 0,
                    imageUrl = doc.getString("imageUrl") ?: "",
                    category = doc.getString("category") ?: ""
                )
            }.sortedByDescending { it.id }
            Result.success(menuList)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getMenuById(menuId: String): Result<MenuItem> {
        return try {
            val doc = firestore.collection("menu")
                .document(menuId)
                .get()
                .await()

            if (doc.exists()) {
                val menu = MenuItem(
                    id = doc.id,
                    canteenId = doc.getString("canteenId") ?: "",
                    canteenName = doc.getString("canteenName") ?: "",
                    name = doc.getString("name") ?: "",
                    price = doc.getLong("price")?.toInt() ?: 0,
                    imageUrl = doc.getString("imageUrl") ?: "",
                    category = doc.getString("category") ?: ""
                )
                Result.success(menu)
            } else {
                Result.failure(Exception("Menu not found"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addMenu(
        canteenId: String,
        canteenName: String,
        name: String,
        price: Int,
        imageUrl: String,
        category: String
    ): Result<String> {
        return try {
            val menuData = hashMapOf(
                "canteenId" to canteenId,
                "canteenName" to canteenName,
                "name" to name,
                "price" to price,
                "imageUrl" to imageUrl,
                "category" to category,
                "createdAt" to Timestamp.Companion.now()
            )

            val docRef = firestore.collection("menu").add(menuData).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateMenu(
        menuId: String,
        name: String,
        price: Int,
        imageUrl: String,
        category: String
    ): Result<Unit> {
        return try {
            val updates = hashMapOf<String, Any>(
                "name" to name,
                "price" to price,
                "imageUrl" to imageUrl,
                "category" to category
            )

            firestore.collection("menu")
                .document(menuId)
                .update(updates)
                .await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteMenu(menuId: String): Result<Unit> {
        return try {
            firestore.collection("menu")
                .document(menuId)
                .delete()
                .await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}