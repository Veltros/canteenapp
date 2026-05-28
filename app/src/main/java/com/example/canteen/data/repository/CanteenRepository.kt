package com.example.canteen.data.repository

import com.example.canteen.data.Canteen
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class CanteenRepository(
    private val firestore: FirebaseFirestore
) {

    suspend fun getCanteenByOwnerId(ownerId: String): Result<Canteen?> {
        return try {
            val snapshot = firestore.collection("canteens")
                .whereEqualTo("ownerId", ownerId)
                .limit(1)
                .get()
                .await()

            if (snapshot.documents.isNotEmpty()) {
                val doc = snapshot.documents[0]
                val canteen = Canteen(
                    id = doc.id,
                    name = doc.getString("name") ?: "",
                    ownerId = doc.getString("ownerId") ?: "",
                    ownerName = doc.getString("ownerName") ?: ""
                )
                Result.success(canteen)
            } else {
                Result.success(null)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAllCanteens(): Result<List<Canteen>> {
        return try {
            val snapshot = firestore.collection("canteens")
                .get()
                .await()

            val canteens = snapshot.documents.map { doc ->
                Canteen(
                    id = doc.id,
                    name = doc.getString("name") ?: "",
                    ownerId = doc.getString("ownerId") ?: "",
                    ownerName = doc.getString("ownerName") ?: ""
                )
            }
            Result.success(canteens)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createCanteen(
        name: String,
        ownerId: String,
        ownerName: String
    ): Result<String> {
        return try {
            val canteenData = hashMapOf(
                "name" to name,
                "ownerId" to ownerId,
                "ownerName" to ownerName,
                "createdAt" to Timestamp.Companion.now()
            )

            val docRef = firestore.collection("canteens").add(canteenData).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}