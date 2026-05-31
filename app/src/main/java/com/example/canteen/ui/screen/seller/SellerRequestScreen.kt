package com.example.canteen.ui.screen.seller

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
fun SellerRequestScreen(navController: NavController) {

    // 🌗 Color scheme variables
    val bgColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    val outlineVariant = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

    val context = LocalContext.current
    val repository = remember { FirebaseRepository(context) }
    val scope = rememberCoroutineScope()

    var canteenName by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Ajukan Jadi Seller 🏪", fontWeight = FontWeight.Bold, color = onSurfaceColor)
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, "Kembali", tint = onSurfaceColor)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = surfaceColor)
            )
        },
        containerColor = bgColor
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Spacer(modifier = Modifier.height(20.dp))

            // 📝 Deskripsi
            Text(
                text = "Isi form di bawah untuk membuka kantin kamu sendiri",
                fontSize = 14.sp,
                color = onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Spacer(modifier = Modifier.height(32.dp))

            // 🏪 Nama Kantin
            OutlinedTextField(
                value = canteenName,
                onValueChange = { canteenName = it },
                label = { Text("Nama Kantin") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = YellowPrimary,
                    unfocusedBorderColor = outlineVariant,
                    focusedContainerColor = surfaceColor,
                    unfocusedContainerColor = surfaceColor,
                    focusedTextColor = onSurfaceColor,
                    unfocusedTextColor = onSurfaceColor,
                    focusedLabelColor = YellowPrimary,
                    unfocusedLabelColor = onSurfaceVariant
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 📄 Deskripsi
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Deskripsi (kenapa kamu mau jadi seller?)") },
                modifier = Modifier.fillMaxWidth().height(120.dp),
                enabled = !isLoading,
                shape = RoundedCornerShape(12.dp),
                maxLines = 4,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = YellowPrimary,
                    unfocusedBorderColor = outlineVariant,
                    focusedContainerColor = surfaceColor,
                    unfocusedContainerColor = surfaceColor,
                    focusedTextColor = onSurfaceColor,
                    unfocusedTextColor = onSurfaceColor,
                    focusedLabelColor = YellowPrimary,
                    unfocusedLabelColor = onSurfaceVariant
                )
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 🔥 Tombol Kirim
            Button(
                onClick = {
                    if (canteenName.isBlank() || description.isBlank()) {
                        Toast.makeText(context, "Isi semua field", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    isLoading = true
                    scope.launch {
                        val userResult = repository.getCurrentUser()
                        userResult.onSuccess { user ->
                            val result = repository.submitSellerRequest(
                                userId = user.id,
                                userName = user.name,
                                canteenName = canteenName,
                                description = description
                            )
                            result.onSuccess {
                                Toast.makeText(
                                    context,
                                    "Request berhasil dikirim! Tunggu persetujuan admin 🎉",
                                    Toast.LENGTH_LONG
                                ).show()
                                navController.popBackStack()
                            }
                            result.onFailure { error ->
                                Toast.makeText(
                                    context,
                                    "Gagal: ${error.message}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                        userResult.onFailure {
                            Toast.makeText(context, "Silakan login ulang", Toast.LENGTH_SHORT).show()
                        }
                        isLoading = false
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = YellowPrimary,
                    contentColor = Color.Black
                ),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.Black)
                } else {
                    Text("Kirim Request", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            TextButton(
                onClick = { navController.popBackStack() },
                enabled = !isLoading
            ) {
                Text("Kembali", color = onSurfaceVariant)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}