package com.example.canteen.data.repository

import com.example.canteen.data.User
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class AuthRepository(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) {

    suspend fun register(
        email: String,
        password: String,
        name: String,
        role: String = "buyer"
    ): Result<String> {
        return try {
            val authResult = auth.createUserWithEmailAndPassword(email, password).await()
            val userId = authResult.user?.uid ?: throw Exception("User ID is null")

            val userData = hashMapOf(
                "email" to email,
                "name" to name,
                "role" to role,
                "createdAt" to Timestamp.Companion.now()
            )

            firestore.collection("users")
                .document(userId)
                .set(userData)
                .await()

            Result.success(userId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun login(email: String, password: String): Result<User> {
        return try {
            val authResult = auth.signInWithEmailAndPassword(email, password).await()
            val userId = authResult.user?.uid ?: throw Exception("User ID is null")

            val userDoc = firestore.collection("users")
                .document(userId)
                .get()
                .await()

            val user = User(
                id = userId,
                email = userDoc.getString("email") ?: "",
                name = userDoc.getString("name") ?: "",
                role = userDoc.getString("role") ?: "buyer",  // ✅ Tambah koma
                profileImage = userDoc.getString("profileImage") ?: ""  // ✅ Tambah ini
            )

            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun logout() {
        auth.signOut()
    }

    fun getCurrentUserId(): String? = auth.currentUser?.uid

    fun isUserLoggedIn(): Boolean = auth.currentUser != null

    suspend fun getUserById(userId: String): Result<User> {
        return try {
            val userDoc = firestore.collection("users")
                .document(userId)
                .get()
                .await()

            if (userDoc.exists()) {
                val user = User(
                    id = userId,
                    email = userDoc.getString("email") ?: "",
                    name = userDoc.getString("name") ?: "",
                    role = userDoc.getString("role") ?: "buyer",  // ✅ Tambah koma
                    profileImage = userDoc.getString("profileImage") ?: ""  // ✅ Tambah ini
                )
                Result.success(user)
            } else {
                Result.failure(Exception("User not found"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getCurrentUser(): Result<User> {
        val userId = getCurrentUserId() ?: return Result.failure(Exception("Not logged in"))
        return getUserById(userId)
    }

    suspend fun updateUserRole(userId: String, role: String): Result<Unit> {
        return try {
            firestore.collection("users")
                .document(userId)
                .update("role", role)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateUserName(userId: String, newName: String): Result<Unit> {
        return try {
            firestore.collection("users")
                .document(userId)
                .update("name", newName)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}