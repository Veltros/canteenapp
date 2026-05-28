package com.example.canteen.data.repository

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

class CloudinaryRepository(private val context: Context) {

    private val cloudName = "dhnnefcto"
    private val uploadPreset = "canteen"
    private val uploadUrl = "https://api.cloudinary.com/v1_1/$cloudName/image/upload"

    private val client = OkHttpClient()

    /**
     * Upload gambar dari URI lokal ke Cloudinary.
     * Return: secure URL gambar yang bisa disimpan ke Firestore.
     */
    suspend fun uploadImage(imageUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            // Baca bytes dari URI
            val inputStream = context.contentResolver.openInputStream(imageUri)
                ?: return@withContext Result.failure(Exception("Tidak bisa membuka file gambar"))
            val imageBytes = inputStream.readBytes()
            inputStream.close()

            // Deteksi tipe file (jpg/png/webp)
            val mimeType = context.contentResolver.getType(imageUri) ?: "image/jpeg"

            // Build multipart request
            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(
                    "file",
                    "upload.jpg",
                    imageBytes.toRequestBody(mimeType.toMediaTypeOrNull())
                )
                .addFormDataPart("upload_preset", uploadPreset)
                .build()

            val request = Request.Builder()
                .url(uploadUrl)
                .post(requestBody)
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string()
                ?: return@withContext Result.failure(Exception("Response kosong dari Cloudinary"))

            if (!response.isSuccessful) {
                return@withContext Result.failure(Exception("Upload gagal: ${response.code} - $responseBody"))
            }

            val json = JSONObject(responseBody)
            val secureUrl = json.getString("secure_url")

            Result.success(secureUrl)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}