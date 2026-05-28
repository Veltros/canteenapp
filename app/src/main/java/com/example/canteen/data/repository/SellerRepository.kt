package com.example.canteen.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

class SellerRepository(
    private val firestore: FirebaseFirestore
) {

    suspend fun submitSellerRequest(
        userId: String,
        userName: String,
        canteenName: String,
        description: String
    ): Result<String> {
        return try {
            val requestData = hashMapOf(
                "userId" to userId,
                "userName" to userName,
                "canteenName" to canteenName,
                "description" to description,
                "status" to "pending",
                "createdAt" to Timestamp.Companion.now()
            )

            val docRef = firestore.collection("seller_requests")
                .add(requestData)
                .await()

            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getPendingSellerRequests(): Result<List<Map<String, Any>>> {
        return try {
            val snapshot = firestore.collection("seller_requests")
                .whereEqualTo("status", "pending")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .await()

            val requests = snapshot.documents.map { doc ->
                val data = doc.data ?: mapOf()
                data + ("id" to doc.id)
            }
            Result.success(requests)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateSellerRequestStatus(requestId: String, status: String): Result<Unit> {
        return try {
            firestore.collection("seller_requests")
                .document(requestId)
                .update("status", status)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}