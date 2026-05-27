package com.example.canteen.ui.screen.admin

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.canteen.data.FirebaseRepository
import com.example.canteen.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminProfileScreen(navController: NavController) {

    val context = LocalContext.current
    val repository = remember { FirebaseRepository() }
    val scope = rememberCoroutineScope()

    val sharedPref = context.getSharedPreferences("user_session", Context.MODE_PRIVATE)
    val adminName = sharedPref.getString("name", "Admin") ?: "Admin"
    val adminEmail = sharedPref.getString("email", "") ?: ""

    var pendingSellerCount by remember { mutableStateOf(0) }
    var pendingMenuCount by remember { mutableStateOf(0) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        scope.launch {
            repository.getPendingSellerRequests().onSuccess { pendingSellerCount = it.size }
            repository.getPendingMenuRequests().onSuccess { pendingMenuCount = it.size }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            icon = { Icon(Icons.Default.Logout, null, tint = RedError) },
            title = { Text("Logout") },
            text = { Text("Yakin ingin keluar dari akun admin?") },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        sharedPref.edit().clear().apply()
                        repository.logout()
                        navController.navigate("login") { popUpTo(0) { inclusive = true } }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedError)
                ) { Text("Logout") }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("Batal") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profil Admin", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = White, titleContentColor = Black)
            )
        },
        containerColor = GrayBg
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {

            // ── Header ────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(White)
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(CircleShape)
                            .background(YellowPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = adminName.firstOrNull()?.uppercase() ?: "A",
                            fontSize = 38.sp,
                            fontWeight = FontWeight.Bold,
                            color = Black
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(adminName, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Black)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(adminEmail, fontSize = 13.sp, color = GrayText)
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = YellowPrimary)
                    ) {
                        Text(
                            "👑 Administrator",
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                            fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Black
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ── Info Akun ─────────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(White)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    "SISTEM",
                    fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    color = GrayText, letterSpacing = 1.sp,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
                AdminInfoRow(icon = Icons.Default.PersonAdd, label = "Pending Seller", value = "$pendingSellerCount request")
                HorizontalDivider(modifier = Modifier.padding(start = 36.dp), color = GrayBg)
                AdminInfoRow(icon = Icons.Default.Restaurant, label = "Pending Menu", value = "$pendingMenuCount request")
                Spacer(modifier = Modifier.height(8.dp))
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ── Navigasi Admin ────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(White)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    "MANAJEMEN",
                    fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    color = GrayText, letterSpacing = 1.sp,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
                AdminNavRow(
                    icon = Icons.Default.People,
                    label = "Seller Requests",
                    onClick = { navController.navigate("admin_seller_requests") }
                )
                HorizontalDivider(modifier = Modifier.padding(start = 36.dp), color = GrayBg)
                AdminNavRow(
                    icon = Icons.Default.Restaurant,
                    label = "Menu Requests",
                    onClick = { navController.navigate("admin_menu_requests") }
                )
                HorizontalDivider(modifier = Modifier.padding(start = 36.dp), color = GrayBg)
                AdminNavRow(
                    icon = Icons.Default.MenuBook,
                    label = "Monitoring Semua Menu",
                    onClick = { navController.navigate("admin_menu") }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ── Logout ────────────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(White)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                TextButton(
                    onClick = { showLogoutDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Logout, null, tint = RedError, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Logout Sistem", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = RedError)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun AdminInfoRow(icon: ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = GrayText, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(label, fontSize = 11.sp, color = GrayText)
            Text(value, fontSize = 14.sp, color = Black, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun AdminNavRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = GrayText, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text(label, fontSize = 14.sp, color = Black, fontWeight = FontWeight.Medium)
            }
            Icon(Icons.Default.ChevronRight, null, tint = GrayText, modifier = Modifier.size(18.dp))
        }
    }
}