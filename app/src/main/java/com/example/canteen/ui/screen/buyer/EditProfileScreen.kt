package com.example.canteen.ui.screen.buyer

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import com.example.canteen.data.repository.FirebaseRepository
import com.example.canteen.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(navController: NavController) {

    // 🌗 Color scheme variables
    val bgColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    val outlineVariant = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    val disabledBg = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)

    val context = LocalContext.current
    val repository = remember { FirebaseRepository(context) }
    val scope = rememberCoroutineScope()

    val sharedPref = context.getSharedPreferences("user_session", Context.MODE_PRIVATE)
    val userEmail = sharedPref.getString("email", "") ?: ""
    val currentName = sharedPref.getString("name", "") ?: ""
    val savedProfileImage = sharedPref.getString("profile_image", null)

    var nameInput by remember { mutableStateOf(currentName) }
    var isLoading by remember { mutableStateOf(false) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // 🔥 State untuk foto profil
    var profileImageUri by remember { mutableStateOf<Uri?>(null) }
    var hasNewImage by remember { mutableStateOf(false) }

    // 🔥 Launcher untuk buka galeri
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            profileImageUri = it
            hasNewImage = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Edit Profil",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = surfaceColor,
                    titleContentColor = onSurfaceColor,
                    navigationIconContentColor = onSurfaceColor
                )
            )
        },
        containerColor = bgColor
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {

            // ── Avatar Section ─────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(surfaceColor)
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    // Avatar lingkaran
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clip(CircleShape)
                            .background(YellowPrimary)
                            .border(3.dp, surfaceColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (profileImageUri != null) {
                            // 🔥 Tampilkan gambar baru yang dipilih
                            Image(
                                painter = rememberAsyncImagePainter(profileImageUri),
                                contentDescription = "Foto Profil",
                                modifier = Modifier
                                    .size(100.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else if (!savedProfileImage.isNullOrEmpty()) {
                            // 🔥 Tampilkan gambar dari URL yang sudah disimpan
                            Image(
                                painter = rememberAsyncImagePainter(savedProfileImage),
                                contentDescription = "Foto Profil",
                                modifier = Modifier
                                    .size(100.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            // Tampilkan inisial
                            Text(
                                text = nameInput.firstOrNull()?.toString()?.uppercase()
                                    ?: currentName.firstOrNull()?.toString()?.uppercase()
                                    ?: "?",
                                fontSize = 40.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    // 🔥 Tombol kamera
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(onSurfaceColor.copy(alpha = 0.7f))
                            .border(2.dp, surfaceColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(
                            onClick = {
                                imagePickerLauncher.launch("image/*")
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Default.CameraAlt,
                                contentDescription = "Ganti Foto",
                                tint = surfaceColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ── Form Section ───────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                // Nama
                Text(
                    "Nama",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = onSurfaceVariant
                )
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    placeholder = { Text("Masukkan nama kamu") },
                    singleLine = true,
                    trailingIcon = {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = null,
                            tint = onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = YellowPrimary,
                        unfocusedBorderColor = outlineVariant,
                        focusedContainerColor = surfaceColor,
                        unfocusedContainerColor = surfaceColor,
                        focusedTextColor = onSurfaceColor,
                        unfocusedTextColor = onSurfaceColor
                    )
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Email (read-only)
                Text(
                    "Email",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = onSurfaceVariant
                )
                OutlinedTextField(
                    value = userEmail,
                    onValueChange = {},
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    readOnly = true,
                    enabled = false,
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledBorderColor = outlineVariant,
                        disabledContainerColor = disabledBg,
                        disabledTextColor = onSurfaceVariant
                    )
                )
                Text(
                    "Email tidak dapat diubah",
                    fontSize = 11.sp,
                    color = onSurfaceVariant.copy(alpha = 0.7f)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Feedback messages
                successMessage?.let {
                    Text(it, fontSize = 13.sp, color = GreenSuccess)
                }
                errorMessage?.let {
                    Text(it, fontSize = 13.sp, color = RedError)
                }

                // Tombol Simpan
                Button(
                    onClick = {
                        if (nameInput.isBlank()) {
                            errorMessage = "Nama tidak boleh kosong"
                            return@Button
                        }
                        isLoading = true
                        errorMessage = null
                        successMessage = null

                        scope.launch {
                            val userId = repository.getCurrentUserId()
                            if (userId != null) {
                                var hasError = false

                                // 🔥 Upload gambar ke Cloudinary jika ada gambar baru
                                if (hasNewImage && profileImageUri != null) {
                                    repository.uploadProfileImage(profileImageUri!!)
                                        .onSuccess { imageUrl ->
                                            // Simpan URL ke Firestore
                                            repository.updateUserProfileImage(userId, imageUrl)
                                            // Simpan URL ke SharedPreferences
                                            sharedPref.edit()
                                                .putString("profile_image", imageUrl)
                                                .apply()
                                        }
                                        .onFailure {
                                            errorMessage = "Gagal upload foto profil"
                                            hasError = true
                                        }
                                }

                                // 🔥 Simpan nama
                                if (!hasError) {
                                    repository.updateUserName(userId, nameInput.trim())
                                        .onSuccess {
                                            sharedPref.edit()
                                                .putString("name", nameInput.trim())
                                                .apply()
                                            successMessage = "Profil berhasil diperbarui!"
                                        }
                                        .onFailure {
                                            errorMessage = "Gagal menyimpan nama"
                                        }
                                }
                            } else {
                                errorMessage = "Sesi tidak ditemukan, silakan login ulang."
                            }
                            isLoading = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = YellowPrimary,
                        contentColor = Color.Black
                    ),
                    enabled = !isLoading
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.Black,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Simpan Perubahan", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}