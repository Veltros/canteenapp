package com.example.canteen.ui.screen

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.canteen.R
import com.example.canteen.data.repository.FirebaseRepository
import com.example.canteen.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(navController: NavController) {

    // 🌗 Color scheme variables
    val bgColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    val outlineVariant = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val repository = remember { FirebaseRepository(context) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {

        Card(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = surfaceColor
            ),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                val isDarkMode = LocalDarkMode.current

// 🍴 LOGO
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(
                            id = if (isDarkMode) R.drawable.logo_canteen_light
                            else R.drawable.logo_canteen_dark
                        ),
                        contentDescription = "Logo Canteen",
                        modifier = Modifier.size(150.dp)
                    )
                }

                Spacer(modifier = Modifier.height(40.dp))

                // 📧 EMAIL
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email", color = onSurfaceVariant) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoading,
                    shape = RoundedCornerShape(8.dp),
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

                // 🔒 PASSWORD
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password", color = onSurfaceVariant) },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoading,
                    shape = RoundedCornerShape(8.dp),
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

                // 🔥 SIGN IN BUTTON
                Button(
                    onClick = {
                        if (email.isEmpty() || password.isEmpty()) {
                            Toast.makeText(
                                context,
                                "Isi semua field",
                                Toast.LENGTH_SHORT
                            ).show()
                            return@Button
                        }

                        isLoading = true

                        scope.launch {
                            // ⚠️ HARDCODE TOTAL: langsung cek email
                            if (email == "admin@gmail.com" && password == "admin123") {
                                val sharedPref = context.getSharedPreferences("user_session", Context.MODE_PRIVATE)
                                sharedPref.edit().apply {
                                    putString("email", email)
                                    putString("name", "Admin")
                                    putString("role", "admin")
                                    apply()
                                }

                                Toast.makeText(context, "Login Admin berhasil!", Toast.LENGTH_SHORT).show()
                                navController.navigate("admin_home") {
                                    popUpTo("login") { inclusive = true }
                                }
                                isLoading = false
                                return@launch
                            }

                            // Login normal (Firebase) untuk user lain
                            val result = repository.login(email, password)

                            result.onSuccess { user ->
                                val sharedPref = context.getSharedPreferences("user_session", Context.MODE_PRIVATE)
                                sharedPref.edit().apply {
                                    putString("email", user.email)
                                    putString("name", user.name)
                                    putString("role", user.role)
                                    putString("profile_image", user.profileImage)  // 🔥 Simpan URL foto profil
                                    apply()
                                }

                                Toast.makeText(context, "Login berhasil! Role: ${user.role}", Toast.LENGTH_SHORT).show()

                                when (user.role) {
                                    "admin" -> navController.navigate("admin_home") {
                                        popUpTo("login") { inclusive = true }
                                    }
                                    "seller" -> navController.navigate("seller_home") {
                                        popUpTo("login") { inclusive = true }
                                    }
                                    else -> navController.navigate("home") {
                                        popUpTo("login") { inclusive = true }
                                    }
                                }
                            }

                            result.onFailure { error ->
                                Toast.makeText(context, "Login gagal: ${error.message}", Toast.LENGTH_SHORT).show()
                            }

                            isLoading = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = YellowPrimary,
                        contentColor = Color.Black  // Tetap hitam untuk kontras
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(8.dp),
                    enabled = !isLoading
                ) {

                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Color.Black
                        )
                    } else {
                        Text(
                            text = "sign in",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // 📝 SIGN UP
                Row(
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Don't have an account? ",
                        color = onSurfaceVariant,
                        fontSize = 14.sp
                    )

                    Text(
                        text = "Sign up",
                        color = YellowPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            navController.navigate("register")
                        }
                    )
                }
            }
        }
    }
}