package com.example.canteen.ui.screen.admin

import android.content.Context
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import coil.compose.rememberAsyncImagePainter
import com.example.canteen.data.MenuItem
import com.example.canteen.data.repository.FirebaseRepository
import com.example.canteen.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun AdminHomeScreen(navController: NavController) {

    // 🌗 Color scheme variables
    val bgColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    val outlineVariant = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

    val context = LocalContext.current
    val repository = remember { FirebaseRepository(context) }
    val scope = rememberCoroutineScope()

    val sharedPref = context.getSharedPreferences("user_session", Context.MODE_PRIVATE)
    val adminName = sharedPref.getString("name", "Admin") ?: "Admin"
    val profileImage = sharedPref.getString("profile_image", null)

    val isDarkMode = LocalDarkMode.current
    val toggleDarkMode = LocalOnDarkModeToggle.current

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

    val filteredMenu = remember(menuList, searchQuery) {
        menuList.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    Scaffold(
        bottomBar = {
            AdminBottomNavBar(
                navController = navController,
                currentRoute = "admin_home"
            )
        },
        containerColor = bgColor
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // ── Top Bar ───────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(surfaceColor)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // 🔥 Avatar dengan foto profil
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(YellowPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!profileImage.isNullOrEmpty()) {
                            Image(
                                painter = rememberAsyncImagePainter(profileImage),
                                contentDescription = "Foto Profil",
                                modifier = Modifier.size(40.dp).clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Text(
                                adminName.firstOrNull()?.uppercase() ?: "A",
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Halo, $adminName 👋", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = onSurfaceColor)
                        Text("👑 Admin Mode", fontSize = 12.sp, color = onSurfaceVariant)
                    }
                }

                // 🔥 Switch dark mode
                IconButton(onClick = { toggleDarkMode() }) {
                    Icon(
                        imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                        contentDescription = if (isDarkMode) "Light Mode" else "Dark Mode",
                        tint = onSurfaceColor
                    )
                }
            }

            // ── Quick Actions ─────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminQuickActionCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.PersonAdd,
                    label = "Seller Request",
                    badge = pendingSellerCount,
                    onClick = { navController.navigate("admin_seller_requests") }
                )
                AdminQuickActionCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Restaurant,
                    label = "Menu Request",
                    badge = pendingMenuCount,
                    onClick = { navController.navigate("admin_menu_requests") }
                )
            }

            // ── Search Bar ────────────────────────────────────────
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari menu...", color = onSurfaceVariant) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = onSurfaceVariant) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = surfaceColor,
                    unfocusedContainerColor = surfaceColor,
                    focusedBorderColor = YellowPrimary,
                    unfocusedBorderColor = outlineVariant,
                    focusedTextColor = onSurfaceColor,
                    unfocusedTextColor = onSurfaceColor
                )
            )

            // ── Menu Grid (view only) ─────────────────────────────
            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = YellowPrimary)
                    }
                }

                menuList.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.NoFood, null, modifier = Modifier.size(64.dp), tint = outlineVariant)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Belum ada menu", color = onSurfaceVariant, fontSize = 16.sp)
                        }
                    }
                }

                else -> {
                    if (filteredMenu.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Tidak ditemukan \"$searchQuery\"", color = onSurfaceVariant, fontSize = 14.sp)
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filteredMenu) { item ->
                                AdminMenuViewCard(item = item)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Admin Menu View Card (read only) ──────────────────────────────────────────
@Composable
fun AdminMenuViewCard(item: MenuItem) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    val bgColor = MaterialTheme.colorScheme.background

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            if (item.imageUrl.isNotEmpty()) {
                Image(
                    painter = rememberAsyncImagePainter(item.imageUrl),
                    contentDescription = item.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Fastfood, null, tint = YellowPrimary, modifier = Modifier.size(32.dp))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(item.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, color = onSurfaceColor)
            Text(item.canteenName, fontSize = 11.sp, color = onSurfaceVariant, maxLines = 1)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Rp ${String.format("%,d", item.price).replace(',', '.')}",
                color = YellowPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
    }
}

// ── Admin Quick Action Card ───────────────────────────────────────────────────
@Composable
fun AdminQuickActionCard(
    modifier: Modifier,
    icon: ImageVector,
    label: String,
    badge: Int = 0,
    onClick: () -> Unit
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)

    Card(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Box(modifier = Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = YellowPrimary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(label, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = onSurfaceColor)
            }
            if (badge > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-4).dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(RedError),
                    contentAlignment = Alignment.Center
                ) {
                    Text(badge.toString(), color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ── Admin Bottom Nav Bar ──────────────────────────────────────────────────────
@Composable
fun AdminBottomNavBar(navController: NavController, currentRoute: String) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)

    NavigationBar(containerColor = surfaceColor) {
        NavigationBarItem(
            selected = currentRoute == "admin_home",
            onClick = { navController.navigate("admin_home") },
            icon = { Icon(Icons.Default.Home, null) },
            label = { Text("Home") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = YellowPrimary,
                selectedTextColor = YellowPrimary,
                unselectedIconColor = onSurfaceVariant,
                unselectedTextColor = onSurfaceVariant,
                indicatorColor = YellowPrimary.copy(alpha = 0.2f)
            )
        )
        NavigationBarItem(
            selected = currentRoute == "admin_seller_requests",
            onClick = { navController.navigate("admin_seller_requests") },
            icon = { Icon(Icons.Default.PersonAdd, null) },
            label = { Text("Seller") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = YellowPrimary,
                selectedTextColor = YellowPrimary,
                unselectedIconColor = onSurfaceVariant,
                unselectedTextColor = onSurfaceVariant,
                indicatorColor = YellowPrimary.copy(alpha = 0.2f)
            )
        )
        NavigationBarItem(
            selected = currentRoute == "admin_menu_requests",
            onClick = { navController.navigate("admin_menu_requests") },
            icon = { Icon(Icons.Default.Restaurant, null) },
            label = { Text("Menu") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = YellowPrimary,
                selectedTextColor = YellowPrimary,
                unselectedIconColor = onSurfaceVariant,
                unselectedTextColor = onSurfaceVariant,
                indicatorColor = YellowPrimary.copy(alpha = 0.2f)
            )
        )
        NavigationBarItem(
            selected = currentRoute == "admin_profile",
            onClick = { navController.navigate("admin_profile") },
            icon = { Icon(Icons.Default.Person, null) },
            label = { Text("Profile") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = YellowPrimary,
                selectedTextColor = YellowPrimary,
                unselectedIconColor = onSurfaceVariant,
                unselectedTextColor = onSurfaceVariant,
                indicatorColor = YellowPrimary.copy(alpha = 0.2f)
            )
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun AdminHomeScreenPreview() {
    AdminHomeScreen(navController = rememberNavController())
}