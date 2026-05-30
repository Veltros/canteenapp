package com.example.canteen.ui.screen.buyer

import android.content.Context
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.canteen.data.repository.FirebaseRepository
import com.example.canteen.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(navController: NavController) {

    val context = LocalContext.current
    val repository = remember { FirebaseRepository(context) }
    val scope = rememberCoroutineScope()

    val sharedPref = context.getSharedPreferences("user_session", Context.MODE_PRIVATE)
    val userEmail = sharedPref.getString("email", "") ?: ""
    val currentName = sharedPref.getString("name", "") ?: ""

    var nameInput by remember { mutableStateOf(currentName) }
    var isLoading by remember { mutableStateOf(false) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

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
                    containerColor = White,
                    titleContentColor = Black,
                    navigationIconContentColor = Black
                )
            )
        },
        containerColor = GrayBg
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
                    .background(White)
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    // Avatar lingkaran inisial
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clip(CircleShape)
                            .background(YellowPrimary)
                            .border(3.dp, White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = nameInput.firstOrNull()?.toString()?.uppercase()
                                ?: currentName.firstOrNull()?.toString()?.uppercase()
                                ?: "?",
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold,
                            color = White
                        )
                    }

                    // Tombol kamera (belum berfungsi)
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Black.copy(alpha = 0.7f))
                            .border(2.dp, White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.CameraAlt,
                            contentDescription = "Ganti Foto",
                            tint = White,
                            modifier = Modifier.size(16.dp)
                        )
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
                    color = GrayText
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
                            tint = GrayText,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = YellowPrimary,
                        unfocusedBorderColor = GrayInput,
                        focusedContainerColor = White,
                        unfocusedContainerColor = White
                    )
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Email (read-only)
                Text(
                    "Email",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = GrayText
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
                        disabledBorderColor = GrayInput,
                        disabledContainerColor = GrayBg,
                        disabledTextColor = GrayText
                    )
                )
                Text(
                    "Email tidak dapat diubah",
                    fontSize = 11.sp,
                    color = GrayText.copy(alpha = 0.7f)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Feedback messages
                successMessage?.let {
                    Text(it, fontSize = 13.sp, color = Color(0xFF4CAF50))
                }
                errorMessage?.let {
                    Text(it, fontSize = 13.sp, color = Color(0xFFF44336))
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
                                repository.updateUserName(userId, nameInput.trim())
                                    .onSuccess {
                                        // Update sharedPref lokal
                                        sharedPref.edit()
                                            .putString("name", nameInput.trim())
                                            .apply()
                                        successMessage = "Profil berhasil diperbarui!"
                                    }
                                    .onFailure {
                                        errorMessage = "Gagal menyimpan, coba lagi."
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
                        contentColor = Black
                    ),
                    enabled = !isLoading
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Black,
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