package com.example.canteen.ui.screen.seller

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
import com.example.canteen.ui.component.SellerBottomNavBar
import com.example.canteen.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun SellerHomeScreen(navController: NavController) {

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
    val sellerName = sharedPref.getString("name", "Seller") ?: "Seller"
    val profileImage = sharedPref.getString("profile_image", null)  // 🔥 Foto profil

    val isDarkMode = LocalDarkMode.current
    val toggleDarkMode = LocalOnDarkModeToggle.current

    var searchQuery by remember { mutableStateOf("") }
    var menuList by remember { mutableStateOf<List<MenuItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var canteenId by remember { mutableStateOf("") }
    var canteenName by remember { mutableStateOf("") }
    var pendingOrderCount by remember { mutableStateOf(0) }
    var showDeleteDialog by remember { mutableStateOf<MenuItem?>(null) }

    suspend fun loadData() {
        isLoading = true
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
        if (canteenId.isNotEmpty()) {
            repository.getMenuByCanteen(canteenId).onSuccess { menuList = it }
        } else {
            repository.getAllMenu().onSuccess { menuList = it }
        }
        isLoading = false
    }

    LaunchedEffect(Unit) {
        scope.launch { loadData() }
    }

    // Dialog konfirmasi hapus
    showDeleteDialog?.let { itemToDelete ->
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            icon = { Icon(Icons.Default.Warning, null, tint = RedError) },
            title = { Text("Hapus Menu", fontWeight = FontWeight.Bold) },
            text = { Text("Yakin ingin menghapus \"${itemToDelete.name}\"?") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = null
                        scope.launch {
                            repository.deleteMenu(itemToDelete.id).onSuccess {
                                loadData()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedError)
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null }) { Text("Batal") }
            }
        )
    }

    Scaffold(
        bottomBar = {
            SellerBottomNavBar(
                navController = navController,
                currentRoute = "seller_home",
                pendingOrderCount = pendingOrderCount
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
                                sellerName.firstOrNull()?.uppercase() ?: "S",
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            "Halo, $sellerName 👋",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = onSurfaceColor
                        )
                        Text(
                            if (canteenName.isNotEmpty()) "🏪 $canteenName" else "Seller Mode",
                            fontSize = 12.sp,
                            color = onSurfaceVariant
                        )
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

            // ── Quick Action: Kelola Menu ────────────────────────
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clickable { navController.navigate("seller_menu") },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = surfaceColor),
                elevation = CardDefaults.cardElevation(1.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.MenuBook, null, tint = YellowPrimary, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Kelola Menu", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = onSurfaceColor)
                    Spacer(modifier = Modifier.weight(1f))
                    Icon(Icons.Default.ChevronRight, null, tint = onSurfaceVariant)
                }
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

            // ── Menu Grid ─────────────────────────────────────────
            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = YellowPrimary)
                    }
                }

                menuList.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.NoFood, null,
                                modifier = Modifier.size(64.dp),
                                tint = onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Belum ada menu", color = onSurfaceVariant, fontSize = 16.sp)
                        }
                    }
                }

                else -> {
                    val filtered = menuList.filter {
                        it.name.contains(searchQuery, ignoreCase = true)
                    }

                    if (filtered.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                "Tidak ditemukan \"$searchQuery\"",
                                color = onSurfaceVariant,
                                fontSize = 14.sp
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filtered) { item ->
                                val isMine = item.canteenId == canteenId
                                SellerMenuCard(
                                    item = item,
                                    isMine = isMine,
                                    onClick = { navController.navigate("menu_detail/${item.id}") },
                                    onEdit = { navController.navigate("edit_menu/${item.id}") },
                                    onDelete = { showDeleteDialog = item }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Seller Menu Card ──────────────────────────────────────────────────────────
@Composable
fun SellerMenuCard(
    item: MenuItem,
    isMine: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    val bgColor = MaterialTheme.colorScheme.background

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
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

            if (isMine) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = onEdit,
                        modifier = Modifier.weight(1f).height(34.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3)),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(Icons.Default.Edit, null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onDelete,
                        modifier = Modifier.weight(1f).height(34.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RedError),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(Icons.Default.Delete, null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Hapus", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun SellerHomeScreenPreview() {
    SellerHomeScreen(navController = rememberNavController())
}