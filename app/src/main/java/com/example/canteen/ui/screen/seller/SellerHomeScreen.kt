package com.example.canteen.ui.screen.seller

import android.content.Context
import android.widget.Toast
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
import com.example.canteen.ui.component.SellerBottomNavBar
import com.example.canteen.ui.screen.buyer.MenuGridCard
import com.example.canteen.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun SellerHomeScreen(navController: NavController) {

    val context = LocalContext.current
    val repository = remember { FirebaseRepository() }
    val scope = rememberCoroutineScope()

    val sharedPref = context.getSharedPreferences("user_session", Context.MODE_PRIVATE)
    val sellerName = sharedPref.getString("name", "Seller") ?: "Seller"

    var searchQuery by remember { mutableStateOf("") }
    var menuList by remember { mutableStateOf<List<MenuItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var canteenId by remember { mutableStateOf("") }
    var canteenName by remember { mutableStateOf("") }
    var pendingOrderCount by remember { mutableStateOf(0) }

    fun loadData() {
        scope.launch {
            repository.getCurrentUser().onSuccess { user ->
                repository.getCanteenByOwnerId(user.id).onSuccess { canteen ->
                    if (canteen != null) {
                        canteenId = canteen.id
                        canteenName = canteen.name
                        repository.getOrdersForSeller(canteen.id).onSuccess { orders ->
                            pendingOrderCount = orders.count { it.status == "pending" }
                        }
                    }
                }
            }
            repository.getAllMenu().onSuccess { menuList = it }
            isLoading = false
        }
    }

    LaunchedEffect(Unit) { loadData() }

    Scaffold(
        bottomBar = {
            SellerBottomNavBar(
                navController = navController,
                currentRoute = "seller_home",
                pendingOrderCount = pendingOrderCount
            )
        }
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(GrayBg)
                .padding(paddingValues)
        ) {
            // ── Top Bar (Buyer Style) ───────────────────────────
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
                        Text(sellerName.firstOrNull()?.uppercase() ?: "S", fontWeight = FontWeight.Bold, color = Black)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Halo, $sellerName 👋", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(if (canteenName.isNotEmpty()) "🏪 $canteenName" else "Seller Mode", fontSize = 12.sp, color = GrayText)
                    }
                }
                IconButton(onClick = { navController.navigate("profile") }) {
                    Icon(Icons.Default.Person, null, tint = Black)
                }
            }

            // ── Seller Quick Actions ──────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.MenuBook,
                    label = "Kelola Menu",
                    onClick = { navController.navigate("seller_menu") }
                )
                QuickActionCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Receipt,
                    label = "Pesanan Masuk",
                    badge = pendingOrderCount,
                    onClick = { navController.navigate("seller_orders") }
                )
            }

            // ── Search Bar ────────────────────────────────────────
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari menu...") },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = GrayText) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = White, unfocusedContainerColor = White,
                    focusedBorderColor = YellowPrimary, unfocusedBorderColor = GrayInput
                )
            )

            // ── Menu Grid ─────────────────────────────────────────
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
                        val isMine = item.canteenId == canteenId
                        MenuGridCard(
                            item = item,
                            onClick = { navController.navigate("menu_detail/${item.id}") },
                            actionButton = {
                                if (isMine) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Button(
                                            onClick = { navController.navigate("edit_menu/${item.id}") },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3)),
                                            contentPadding = PaddingValues(0.dp)
                                        ) {
                                            Icon(Icons.Default.Edit, null, modifier = Modifier.size(14.dp))
                                        }
                                        Button(
                                            onClick = {
                                                scope.launch {
                                                    repository.deleteMenu(item.id).onSuccess { loadData() }
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = RedError),
                                            contentPadding = PaddingValues(0.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, null, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QuickActionCard(modifier: Modifier, icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, badge: Int = 0, onClick: () -> Unit) {
    Card(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Box(modifier = Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = YellowPrimary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(label, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            if (badge > 0) {
                Box(modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp).size(18.dp).clip(CircleShape).background(RedError), contentAlignment = Alignment.Center) {
                    Text(badge.toString(), color = White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun SellerHomeScreenPreview() { SellerHomeScreen(navController = rememberNavController()) }