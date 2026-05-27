package com.example.canteen.ui.screen.admin

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.canteen.data.FirebaseRepository
import com.example.canteen.data.MenuItem
import com.example.canteen.ui.screen.buyer.MenuGridCard
import com.example.canteen.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun AdminHomeScreen(navController: NavController) {

    val context = LocalContext.current
    val repository = remember { FirebaseRepository() }
    val scope = rememberCoroutineScope()

    val sharedPref = context.getSharedPreferences("user_session", Context.MODE_PRIVATE)
    val adminName = sharedPref.getString("name", "Admin") ?: "Admin"

    var searchQuery by remember { mutableStateOf("") }
    var menuList by remember { mutableStateOf<List<MenuItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var pendingSellerCount by remember { mutableStateOf(0) }
    var pendingMenuCount by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        scope.launch {
            repository.getPendingSellerRequests().onSuccess { pendingSellerCount = it.size }
            repository.getPendingMenuRequests().onSuccess { pendingMenuCount = it.size }
            repository.getAllMenu().onSuccess { menuList = it }
            isLoading = false
        }
    }

    Scaffold { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(GrayBg)
                .padding(paddingValues)
        ) {
            // ── Top Bar (Buyer Style + Logout) ──────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(White)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(40.dp).clip(CircleShape).background(YellowPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(adminName.firstOrNull()?.uppercase() ?: "A", fontWeight = FontWeight.Bold, color = Black)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Halo, $adminName 👑", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("Administrator", fontSize = 12.sp, color = GrayText)
                    }
                }

                IconButton(onClick = { navController.navigate("admin_profile") }) {
                    Icon(Icons.Default.Person, null, tint = Black)
                }
            }

            // ── Admin Quick Actions ──────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminQuickAction(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.PersonAdd,
                    label = "Seller Req",
                    badge = pendingSellerCount,
                    onClick = { navController.navigate("admin_seller_requests") }
                )
                AdminQuickAction(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Restaurant,
                    label = "Menu Req",
                    badge = pendingMenuCount,
                    onClick = { navController.navigate("admin_menu_requests") }
                )
            }

            // ── Search Bar ────────────────────────────────────────
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari makanan...") },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = GrayText) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = White, unfocusedContainerColor = White,
                    focusedBorderColor = YellowPrimary, unfocusedBorderColor = GrayInput
                )
            )

            // ── Menu Grid (Monitoring Only) ───────────────────────
            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = YellowPrimary)
                }
            } else {
                val filtered = menuList.filter { it.name.contains(searchQuery, ignoreCase = true) }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filtered) { item ->
                        MenuGridCard(
                            item = item,
                            onClick = { navController.navigate("menu_detail/${item.id}") },
                            actionButton = null // Admin tidak ada aksi di grid home
                        )
                    }
                }
            }
        }
    }
}

@Composable

fun AdminQuickAction(modifier: Modifier, icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, badge: Int = 0, onClick: () -> Unit) {
    Card(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Box(modifier = Modifier.padding(10.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icon, null, tint = YellowPrimary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.height(4.dp))
                Text(label, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = Black, maxLines = 1)
            }
            if (badge > 0) {
                Box(modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp).size(16.dp).clip(CircleShape).background(RedError), contentAlignment = Alignment.Center) {
                    Text(badge.toString(), color = White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable

fun AdminHomeScreenPreview() { AdminHomeScreen(navController = rememberNavController()) }